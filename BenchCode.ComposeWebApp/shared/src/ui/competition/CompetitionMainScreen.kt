package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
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
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun CompetitionMainScreen(competitionId: String, isOwner: Boolean) {
    val viewModel = koinViewModel<CompetitionMainScreenViewModel> { parametersOf(competitionId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current
    var showLeaderboard by remember { mutableStateOf(false) }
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

    if (showLeaderboard && competition != null) {
        CompetitionLeaderboardScreen(competitionId, competition.name) { showLeaderboard = false }
        return
    }
    if (createTask && competition != null && isOwner) {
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
                    ) { editTask = null }
                }
            }
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }
    CompetitionContent(
        state,
        { backstack.removeAt(backstack.lastIndex) },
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
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAdd: (() -> Unit)? = null,
    onPublish: (() -> Unit)? = null,
    onEdit: ((TaskSummary) -> Unit)? = null,
    onDelete: ((TaskSummary) -> Unit)? = null,
    onLeaderboard: (() -> Unit)? = null,
    onOpen: (String) -> Unit,
) {
    CompetitionPage("Соревнования", "К вводу кода", onBack) {
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> CompetitionError(state.error.orEmpty(), onRetry)
            else -> {
                state.competition?.let { competition ->
                    Text(
                        competition.name,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Card(
                        Modifier.fillMaxWidth(),
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                    ) {
                        Row(
                            Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        competition.name.firstOrNull()?.uppercase() ?: "•",
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                val status =
                                    when (competition.status) {
                                        0 -> "Черновик"
                                        1 -> "В процессе"
                                        2 -> "Завершено"
                                        else -> null
                                    }
                                status?.let {
                                    Text(
                                        it,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Text(
                                    "Код соревнования: ${competition.id}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                competition.deadline?.let {
                                    Text(
                                        "До ${it.replace('T', ' ').take(16)} UTC",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                competition.description?.let { Text(it) }
                            }
                        }
                    }
                }
                if (onLeaderboard != null)
                    OutlinedButton(onClick = onLeaderboard) {
                        Text("Таблица лидеров")
                    }
                Text(
                    "Задачи",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                state.actionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (onAdd != null || onPublish != null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (onAdd != null)
                            Button(onClick = onAdd, enabled = !state.saving) {
                                Text("Добавить задачу")
                            }
                        if (onPublish != null)
                            FilledTonalButton(
                                onClick = onPublish,
                                enabled = state.tasks.isNotEmpty() && !state.saving,
                            ) {
                                Text("Опубликовать")
                            }
                    }
                }
                if (state.tasks.isEmpty()) Text("В соревновании пока нет задач")
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.tasks.forEachIndexed { index, task ->
                        Card(
                            onClick = { onOpen(task.id) },
                            modifier = Modifier.fillMaxWidth(),
                            colors =
                                CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            (index + 1).toString(),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        task.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val statusColor =
                                        if (task.status.startsWith("Ошибка")) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    Surface(
                                        shape = MaterialTheme.shapes.extraLarge,
                                        color = statusColor,
                                    ) {
                                        Text(
                                            task.status,
                                            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    }
                                }
                                Button(onClick = { onOpen(task.id) }) {
                                    Text("Открыть")
                                }
                                if (onEdit != null) {
                                    TextButton(
                                        onClick = { onEdit(task) },
                                        enabled = !state.saving,
                                    ) {
                                        Text("Изменить")
                                    }
                                }
                                if (onDelete != null) {
                                    DeleteContestItemButton("Удалить задачу ${task.name}") {
                                        if (!state.saving) onDelete(task)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun CreateTaskRequest.toTaskDraft() =
    TaskDraft(
        name = name,
        statement = statementMarkdown,
        timeMs = timeLimitMs,
        memoryMb = memoryLimitMb,
        languages = allowedLanguages,
        publicTests = tests.filter(CreateTestRequest::isPublic).map { TestDraft(it.inputText, it.expectedOutputText) },
        hiddenTests = tests.filterNot(CreateTestRequest::isPublic).map { TestDraft(it.inputText, it.expectedOutputText) },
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
            (publicTests.map { true to it } + hiddenTests.map { false to it })
                .mapIndexed { index, (isPublic, test) ->
                    CreateTestRequest(index + 1, isPublic, test.input, test.output)
                },
    )

@PreviewScreenSizes
@Composable
private fun CompetitionMainPreview() {
    MaterialTheme {
        CompetitionContent(
            CompetitionState(
                competition = CompetitionSummary("demo", "Тренировочное соревнование", status = 1),
                tasks = listOf(TaskSummary("task-1", "Сумма двух чисел", "Доступна")),
                loading = false,
            ),
            {},
            {},
            onOpen = {},
        )
    }
}
