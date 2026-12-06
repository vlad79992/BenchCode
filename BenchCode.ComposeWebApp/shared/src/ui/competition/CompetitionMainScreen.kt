package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.data.competition.CreateTaskRequest
import org.codebench.composewebapp.data.competition.CreateTestRequest
import org.codebench.composewebapp.data.competition.TaskSummary
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionMainScreenViewModel
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionState
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.preview.*
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CompetitionMainScreen(competitionId: String) {
    val viewModel = koinViewModel<CompetitionMainScreenViewModel> { parametersOf(competitionId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current
    var showLeaderboard by remember { mutableStateOf(false) }
    var showSolutions by remember { mutableStateOf(false) }
    var createTask by remember { mutableStateOf(false) }
    var deleteTask by remember { mutableStateOf<TaskSummary?>(null) }
    val competition = state.competition
    val isOwner = competition?.permission == 0
    if (showSolutions) {
        AllSubmissionsScreen(onOpenSettings = { backstack.add(AppRoute.Settings) }) {
            showSolutions = false
        }
        return
    }
    if (showLeaderboard && competition != null) {
        CompetitionLeaderboardScreen(competitionId, competition.name, isOwner) {
            showLeaderboard = false
        }
        return
    }
    if (createTask && competition != null && isOwner) {
        TrackScreenView("/competitions/task/create")
        TaskEditorScreen(
            competition =
                CompetitionDraft(
                    competition.name,
                    competition.description.orEmpty(),
                    competition.deadline.orEmpty(),
                    competition.defaultTimeLimitMs,
                    competition.defaultMemoryLimitMb,
                ),
            onBack = {
                viewModel.clearActionError()
                createTask = false
            },
            saving = state.saving,
            serverError = state.actionError,
        ) { draft ->
            val tests = draft.publicTests.map { true to it } + draft.hiddenTests.map { false to it }
            viewModel.createTask(
                CreateTaskRequest(
                    name = draft.name,
                    orderNo = (state.tasks.maxOfOrNull { it.orderNo } ?: 0) + 1,
                    statementMarkdown = draft.statement,
                    timeLimitMs = draft.timeMs,
                    memoryLimitMb = draft.memoryMb,
                    allowedLanguages = draft.languages,
                    tests =
                        tests.mapIndexed { index, (isPublic, test) ->
                            CreateTestRequest(index + 1, isPublic, test.input, test.output)
                        },
                )
            ) {
                createTask = false
            }
        }
        return
    }
    TrackScreenView("/competition", competitionId)
    CompositionLocalProvider(
        LocalMockupCanGoBack provides true,
        LocalMockupAction provides
            { action ->
                when (action) {
                    "back",
                    "home" -> backstack.removeAt(backstack.lastIndex)
                    "solutions" -> showSolutions = true
                }
            },
    ) {
        CompetitionContent(
            state,
            viewModel::load,
            onAdd =
                if (isOwner)
                    ({
                        viewModel.clearActionError()
                        createTask = true
                    })
                else null,
            onPublish = if (isOwner && competition.status == 0) viewModel::publish else null,
            onLeaderboard = { showLeaderboard = true },
            onOpenSettings = { backstack.add(AppRoute.Settings) },
            onDelete = if (isOwner) ({ deleteTask = it }) else null,
        ) { taskId ->
            backstack.add(AppRoute.TaskDetails(competitionId, taskId))
        }
    }
    deleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { deleteTask = null },
            title = { Text("Убрать задачу из соревнования?") },
            text = { Text("Если у задачи «${task.name}» есть посылки, она будет архивирована.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTask = null
                        viewModel.deleteTask(task.id)
                    }
                ) {
                    Text("Подтвердить")
                }
            },
            dismissButton = { TextButton(onClick = { deleteTask = null }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun CompetitionContent(
    state: CompetitionState,
    onRetry: () -> Unit,
    onAdd: (() -> Unit)? = null,
    onPublish: (() -> Unit)? = null,
    onDelete: ((TaskSummary) -> Unit)? = null,
    onLeaderboard: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onOpen: (Int) -> Unit,
) {
    val competition = state.competition
    if (state.loading || state.error != null || competition == null) {
        ScreenMockup(onOpenSettings = onOpenSettings) {
            if (state.loading) CircularProgressIndicator()
            else CompetitionError(state.error ?: "Соревнование не найдено.", onRetry)
        }
        return
    }
    val tasks: @Composable ColumnScope.() -> Unit = {
        state.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (onAdd != null || onPublish != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onAdd != null)
                    Button(onClick = onAdd, enabled = !state.saving) { Text("Добавить задачу") }
                if (onPublish != null) {
                    FilledTonalButton(
                        onClick = onPublish,
                        enabled = state.tasks.isNotEmpty() && !state.saving,
                    ) {
                        Text("Опубликовать")
                    }
                }
            }
        }
        if (state.tasks.isEmpty()) MockupCaption("В соревновании пока нет задач.")
        val badges = listOf("C", "P", "A")
        state.tasks.forEachIndexed { index, task ->
            val open = { onOpen(task.id) }
            val remove = onDelete?.let { delete -> { if (!state.saving) delete(task) } }
            if (onAdd != null) {
                ManagedTaskCard(
                    number = index + 1,
                    name = task.name,
                    languages = task.allowedLanguages,
                    tests = "Публичных тестов: ${task.publicTestsCount}",
                    actionLabel = "Открыть",
                    onOpen = open,
                    onDelete = remove,
                )
            } else {
                ContestMockupRow(
                    title = task.name,
                    subtitle = task.allowedLanguages.joinToString(transform = ::languageName),
                    status = task.status,
                    badge = badges[index % badges.size],
                    onOpen = open,
                )
            }
        }
    }
    if (onAdd != null && onLeaderboard != null) {
        CompetitionManagementContent(
            title = competition.name,
            code = competition.id,
            deadline = competition.deadline,
            onLeaderboard = onLeaderboard,
            onOpenSettings = onOpenSettings,
        ) {
            competition.description?.let { Text(it) }
            MockupHeading("Задачи")
            tasks()
        }
    } else {
        StudentCompetitionContent(
            title = competition.name,
            status =
                when (competition.status) {
                    0 -> "Черновик"
                    1 -> "В процессе"
                    2 -> "Завершено"
                    else -> null
                },
            deadline = competition.deadline?.let { "До ${it.replace('T', ' ').take(16)} UTC" },
            description = competition.description,
            onLeaderboard = onLeaderboard,
            onOpenSettings = onOpenSettings,
            tasks = tasks,
        )
    }
}

@Preview(name = "Соревнование — компьютер", widthDp = 1440, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun CompetitionMainPreview() {
    StudentCompetitionMockup()
}
