package org.codebench.composewebapp.ui.competition.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.competition.CompetitionRepository
import org.codebench.composewebapp.data.competition.CompetitionSummary
import org.codebench.composewebapp.data.competition.CreateTaskRequest
import org.codebench.composewebapp.data.competition.TaskSummary

internal data class CompetitionState(
    val competition: CompetitionSummary? = null,
    val tasks: List<TaskSummary> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val saving: Boolean = false,
    val actionError: String? = null,
)

internal class CompetitionMainScreenViewModel(
    private val competitionId: String,
    private val repository: CompetitionRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CompetitionState())
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun createTask(task: CreateTaskRequest, onSaved: () -> Unit) = change {
        repository.createTask(competitionId, task)
        onSaved()
    }

    fun publish() = change { repository.publish(competitionId) }

    fun deleteTask(taskId: Int) = change { repository.deleteTask(competitionId, taskId) }

    fun clearActionError() {
        mutableState.update { it.copy(actionError = null) }
    }

    private fun change(action: suspend () -> Unit) {
        if (state.value.saving) return
        mutableState.update { it.copy(saving = true, actionError = null) }
        viewModelScope.launch {
            try {
                action()
                load()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.update {
                    it.copy(
                        saving = false,
                        actionError = failure.message ?: "Не удалось сохранить изменения",
                    )
                }
            }
        }
    }

    fun load() {
        mutableState.value = CompetitionState()
        viewModelScope.launch {
            try {
                val competition = repository.competition(competitionId)
                mutableState.value =
                    CompetitionState(competition, repository.tasks(competitionId), loading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value =
                    CompetitionState(
                        loading = false,
                        error = failure.message ?: "Не удалось загрузить задачи",
                    )
            }
        }
    }
}
