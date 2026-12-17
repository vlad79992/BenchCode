package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.data.competition.CompetitionSummary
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
fun CompetitionMainScreen(competitionId: String, isOwner: Boolean) {
    val viewModel = koinViewModel<CompetitionMainScreenViewModel> { parametersOf(competitionId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current
    val isCurrentScreen =
        backstack.lastOrNull() == AppRoute.CompetitionMainScreen(competitionId, isOwner)
    LaunchedEffect(isCurrentScreen) {
        if (isCurrentScreen) viewModel.load()
    }
    var showLeaderboard by remember { mutableStateOf(false) }
    var showSolutions by remember { mutableStateOf(false) }
    var createTask by remember { mutableStateOf(false) }
    var editTask by remember { mutableStateOf<TaskSummary?>(null) }
    var deleteTask by remember { mutableStateOf<TaskSummary?>(null) }
    val taskEditor by viewModel.taskEditor.collectAsStateWithLifecycle()
    val competition = state.competition
    LaunchedEffect(editTask?.id) {
        editTask?.let { viewModel.loadTaskForEdit(it.id) }
    }
    val closeTaskEditor = {
        editTask = null
        viewModel.clearTaskEditor()
        viewModel.clearActionError()
        viewModel.load()
    }
    if (showSolutions) {
        AllSubmissionsScreen {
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
    editTask?.let { selectedTask ->
        when {
            taskEditor.taskId != selectedTask.id || taskEditor.loading ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            taskEditor.error != null ->
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(taskEditor.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    Button(onClick = { viewModel.loadTaskForEdit(selectedTask.id) }) {
                        Text("Повторить")
                    }
                    TextButton(onClick = closeTaskEditor) { Text("К задачам") }
                }
            taskEditor.draft != null && competition != null -> {
                val original = taskEditor.draft!!
                TaskEditorScreen(
                    competition =
                        CompetitionDraft(
                            competition.name,
                            competition.description.orEmpty(),
                            competition.deadline.orEmpty(),
                            competition.defaultTimeLimitMs,
                            competition.defaultMemoryLimitMb,
                        ),
                    initial = original.toTaskDraft(),
                    onBack = closeTaskEditor,
                    saving = state.saving,
                    serverError = state.actionError,
                ) { updated ->
                    viewModel.updateTask(
                        taskEditor.taskId ?: selectedTask.id,
                        updated.toCreateTaskRequest(original.orderNo),
                    ) {
                        editTask = null
                    }
                }
            }
            else ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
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
            onPublish = if (isOwner && competition?.status == 0) viewModel::publish else null,
            onLeaderboard = { showLeaderboard = true },
            onEdit = if (isOwner) ({ editTask = it }) else null,
            onDelete = if (isOwner) ({ deleteTask = it }) else null,
        ) { taskId ->
            backstack.add(AppRoute.TaskDetails(competitionId, taskId, isOwner))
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
    onEdit: ((TaskSummary) -> Unit)? = null,
    onDelete: ((TaskSummary) -> Unit)? = null,
    onLeaderboard: (() -> Unit)? = null,
    onOpen: (String) -> Unit,
) {
    val competition = state.competition
    if (state.loading || state.error != null || competition == null) {
        ScreenMockup {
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
        if (state.tasks.isEmpty()) {
            MockupCaption("В соревновании пока нет задач.")
        } else if (onAdd == null) {
            val solvedCount = state.tasks.count { it.isSolved }
            MockupCaption("Решено $solvedCount из ${state.tasks.size}")
        }
        val badges = listOf("C", "P", "A")
        state.tasks.forEachIndexed { index, task ->
            val open = { onOpen(task.id) }
            val remove = onDelete?.let { delete -> { if (!state.saving) delete(task) } }
            val edit = onEdit?.let { editTask -> { editTask(task) } }
            if (onAdd != null) {
                ManagedTaskCard(
                    number = index + 1,
                    name = task.name,
                    languages = task.allowedLanguages,
                    tests = "Публичных тестов: ${task.publicTestsCount}",
                    actionLabel = "Открыть",
                    onOpen = open,
                    onEdit = edit,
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
            tasks = tasks,
        )
    }
}

private fun CreateTaskRequest.toTaskDraft() =
    TaskDraft(
        name = name,
        statement = statementMarkdown,
        timeMs = timeLimitMs,
        memoryMb = memoryLimitMb,
        languages = allowedLanguages,
        publicTests =
            tests.filter(CreateTestRequest::isPublic).map {
                TestDraft(it.inputText, it.expectedOutputText)
            },
        hiddenTests =
            tests.filterNot(CreateTestRequest::isPublic).map {
                TestDraft(it.inputText, it.expectedOutputText)
            },
    )

private fun TaskDraft.toCreateTaskRequest(orderNo: Int) =
    CreateTaskRequest(
        name = name,
        orderNo = orderNo,
        statementMarkdown = statement,
        timeLimitMs = timeMs,
        memoryLimitMb = memoryMb,
        allowedLanguages = languages,
        tests =
            (publicTests.map { true to it } + hiddenTests.map { false to it }).mapIndexed {
                index,
                (isPublic, test) ->
                CreateTestRequest(index + 1, isPublic, test.input, test.output)
            },
    )

@Preview(name = "Соревнование — компьютер", widthDp = 1440, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun CompetitionMainPreview() {
    MockupTheme {
        CompetitionContent(
            state =
                CompetitionState(
                    competition =
                        CompetitionSummary(id = "CPP101", name = "Первые шаги в программировании"),
                    tasks =
                        listOf(
                            TaskSummary("sum", "Сумма диапазона", "Зачтено", isSolved = true),
                            TaskSummary("max", "Максимальное число", "Доступна"),
                        ),
                    loading = false,
                ),
            onRetry = {},
            onOpen = {},
        )
    }
}
