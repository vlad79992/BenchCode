package org.codebench.composewebapp.ui.competition.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.competition.CompetitionRepository
import org.codebench.composewebapp.data.competition.Submission
import org.codebench.composewebapp.data.competition.TaskDetails
import org.codebench.composewebapp.ui.competition.starterCode

internal data class TaskState(
    val task: TaskDetails? = null,
    val nextTaskId: String? = null,
    val language: Int? = null,
    val code: String = "",
    val canUndo: Boolean = false,
    val result: Submission? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val publicTestRequested: Boolean = false,
    val publicResult: Submission? = null,
    val submissions: List<Submission>? = null,
    val submissionPage: Int = 0,
    val hasMoreSubmissions: Boolean = false,
    val openedSubmission: Submission? = null,
)

internal class TaskViewModel(
    private val competitionId: String,
    private val taskId: String,
    private val isOwner: Boolean,
    private val repository: CompetitionRepository,
) : ViewModel() {
    private val drafts = mutableMapOf<Int, String>()
    private val history = mutableMapOf<Int, ArrayDeque<String>>()
    private val mutableState = MutableStateFlow(TaskState())
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    fun load() = runRequest {
        val task = repository.task(taskId)
        val restore = state.value.task == null
        val latest =
            if (restore) requestOptional { repository.latestTaskSolution(taskId) } else null
        val restoredLanguage = latest?.language?.takeIf { it in task.allowedLanguages }
        val restoredCode = latest?.code
        if (restoredLanguage != null && restoredCode != null) {
            drafts[restoredLanguage] = restoredCode
        }
        mutableState.update { it.copy(task = task) }
        (state.value.language?.takeIf { it in task.allowedLanguages }
                ?: restoredLanguage
                ?: task.allowedLanguages.firstOrNull())
            ?.let(::select)

        val nextId = requestOptional {
            val tasks = repository.tasks(competitionId).sortedBy { it.orderNo }
            val index = tasks.indexOfFirst { it.id == taskId }
            if (index < 0) null else tasks.drop(index + 1).firstOrNull { !it.isArchived }?.id
        }
        mutableState.update { it.copy(nextTaskId = nextId) }
    }

    private suspend fun <T> requestOptional(action: suspend () -> T): T? =
        try {
            action()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

    fun edit(code: String) {
        val current = state.value
        val language = current.language ?: return
        if (code == current.code) return
        val previous = history.getOrPut(language) { ArrayDeque() }
        if (previous.size == 30) previous.removeFirst()
        previous.addLast(current.code)
        drafts[language] = code
        select(language)
    }

    fun undo() {
        val language = state.value.language ?: return
        drafts[language] = history[language]?.removeLastOrNull() ?: return
        select(language)
    }

    fun select(language: Int) {
        mutableState.update {
            it.copy(
                language = language,
                code = drafts[language] ?: starterCode(language),
                canUndo = history[language]?.isNotEmpty() == true,
            )
        }
    }

    fun submit(onAccepted: () -> Unit) {
        val current = state.value
        val language = current.language ?: return
        if (current.code.isBlank() || current.busy) return
        runRequest {
            val submitted = repository.submit(taskId, language, current.code)
            mutableState.update { it.copy(result = submitted) }
            onAccepted()
            refreshUntilFinished(submitted)
        }
    }

    fun testPublic(onAccepted: () -> Unit) {
        val current = state.value
        val language = current.language ?: return
        if (current.code.isBlank() || current.busy) return
        runRequest {
            repository.testPublic(taskId, language, current.code)
            mutableState.update { it.copy(publicTestRequested = true) }
            onAccepted()
        }
    }

    fun dismissPublicTestMessage() {
        mutableState.update { it.copy(publicTestRequested = false) }
    }

    fun loadSubmissions(reset: Boolean = false) = runRequest {
        val page = if (reset) 1 else state.value.submissionPage + 1
        val submissions =
            repository.myTaskSubmissions(
                taskId,
                page,
                includeSubmitterNames = isOwner,
            )
        mutableState.update {
            it.copy(
                submissions =
                    if (reset) submissions
                    else (it.submissions.orEmpty() + submissions).distinctBy(Submission::id),
                submissionPage = page,
                hasMoreSubmissions = submissions.size == 20,
                openedSubmission = null,
            )
        }
    }

    fun openSubmission(submission: Submission) = runRequest {
        val details = repository.submission(submission.id)
        mutableState.update { it.copy(openedSubmission = details) }
    }

    fun closeSubmission() {
        mutableState.update { it.copy(openedSubmission = null) }
    }

    fun refresh() {
        val result = state.value.result ?: return
        runRequest { refreshUntilFinished(result) }
    }

    private suspend fun refreshUntilFinished(initial: Submission) {
        var result = initial
        repeat(15) {
            if (result.status != 0) return
            delay(2000)
            result = repository.submission(result.id)
            mutableState.update { it.copy(result = result) }
        }
    }

    private fun runRequest(action: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.update {
                    it.copy(error = failure.message ?: "Не удалось связаться с сервером")
                }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }
}
