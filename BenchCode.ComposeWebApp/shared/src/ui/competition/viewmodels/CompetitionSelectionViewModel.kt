package org.codebench.composewebapp.ui.competition.viewmodels

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.competition.CompetitionRepository
import org.codebench.composewebapp.data.competition.CompetitionSummary
import org.codebench.composewebapp.data.competition.CreateCompetitionRequest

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
    val isOwner: Boolean = false,
)

internal class CompetitionSelectionViewModel(private val repository: CompetitionRepository) :
    ViewModel() {
    var code by mutableStateOf("")
        private set

    fun editCode(value: String) {
        code = value
        if (!state.value.loading && state.value.error != null) consumeNavigation()
    }

    private val mutableState = MutableStateFlow(JoinState())
    val state = mutableState.asStateFlow()

    fun join() {
        if (state.value.loading) return
        val normalizedCode = code.trim().uppercase()
        if (!normalizedCode.matches(Regex("[A-HJ-NP-Z2-9]{6}"))) {
            mutableState.value = JoinState(error = "Введите код из шести символов")
            return
        }
        mutableState.value = JoinState(loading = true)
        viewModelScope.launch {
            try {
                mutableState.value = JoinState(competitionId = repository.join(normalizedCode).id)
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
                if (mutableCompetitions.value.scope == scope) {
                    mutableCompetitions.value =
                        mutableCompetitions.value.copy(items = items, loading = false)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (mutableCompetitions.value.scope == scope) {
                    mutableCompetitions.value =
                        mutableCompetitions.value.copy(
                            loading = false,
                            error = failure.message ?: "Не удалось загрузить соревнования",
                        )
                }
            }
        }
    }

    fun create(draft: CreateCompetitionRequest) {
        if (state.value.loading) return
        mutableState.value = JoinState(loading = true)
        viewModelScope.launch {
            try {
                val created = repository.create(draft)
                if (competitions.value.scope == "owned") loadCompetitions()
                else selectScope("owned")
                mutableState.value = JoinState(competitionId = created.id, isOwner = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value =
                    JoinState(error = failure.message ?: "Не удалось создать соревнование")
            }
        }
    }
}
