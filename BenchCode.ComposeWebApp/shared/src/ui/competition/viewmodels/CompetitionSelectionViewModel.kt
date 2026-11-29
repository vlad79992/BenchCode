package org.codebench.composewebapp.ui.competition.viewmodels

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.competition.CompetitionRepository
import org.codebench.composewebapp.data.competition.CompetitionSummary

internal data class CompetitionsState(
    val scope: String = "joined",
    val items: List<CompetitionSummary> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

internal data class JoinState(
    val loading: Boolean = false,
    val error: String? = null,
    val competitionId: String? = null,
)

internal class CompetitionSelectionViewModel(private val repository: CompetitionRepository) :
    ViewModel() {
    val competitionId = TextFieldState()
    private val mutableState = MutableStateFlow(JoinState())
    val state = mutableState.asStateFlow()

    fun join() {
        if (state.value.loading) return
        val code = competitionId.text.toString().trim().uppercase()
        if (!code.matches(Regex("[A-Z0-9]{6}"))) {
            mutableState.value = JoinState(error = "Введите код из шести символов")
            return
        }
        mutableState.value = JoinState(loading = true)
        viewModelScope.launch {
            try {
                mutableState.value = JoinState(competitionId = repository.join(code).id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value =
                    JoinState(error = failure.message ?: "Не удалось открыть соревнование")
            }
        }
    }

    fun consumeNavigation() {
        mutableState.value = JoinState()
    }

    private val mutableCompetitions = MutableStateFlow(CompetitionsState())
    val competitions = mutableCompetitions.asStateFlow()

    init {
        loadCompetitions()
    }

    fun selectScope(scope: String) {
        if (scope == mutableCompetitions.value.scope) return
        mutableCompetitions.value = CompetitionsState(scope = scope)
        loadCompetitions()
    }

    fun loadCompetitions() {
        val scope = mutableCompetitions.value.scope
        mutableCompetitions.value = mutableCompetitions.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val items = repository.myCompetitions(scope)
                mutableCompetitions.value =
                    mutableCompetitions.value.copy(items = items, loading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableCompetitions.value =
                    mutableCompetitions.value.copy(
                        loading = false,
                        error = failure.message ?: "Не удалось загрузить соревнования",
                    )
            }
        }
    }

    fun create(name: String, onCreated: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.create(name)
                loadCompetitions()
                onCreated()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableCompetitions.value =
                    mutableCompetitions.value.copy(
                        error = failure.message ?: "Не удалось создать соревнование"
                    )
            }
        }
    }
}
