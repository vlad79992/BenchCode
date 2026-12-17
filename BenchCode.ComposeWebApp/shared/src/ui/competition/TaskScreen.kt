package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.core.files.codeFilePicker
import org.codebench.composewebapp.data.competition.*
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.auth_benchcube
import org.codebench.composewebapp.resources.jetbrains_mono_regular
import org.codebench.composewebapp.resources.mockup_create_star
import org.codebench.composewebapp.ui.competition.viewmodels.TaskState
import org.codebench.composewebapp.ui.competition.viewmodels.TaskViewModel
import org.codebench.composewebapp.ui.navigation.LocalGoalReached
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.preview.MockupTheme
import org.codebench.composewebapp.ui.preview.demoSubmissionExamples
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun TaskScreen(route: AppRoute.TaskDetails) {
    val viewModel = koinViewModel<TaskViewModel> { parametersOf(route) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current
    var showSubmissions by rememberSaveable { mutableStateOf(false) }
    var showLeaderboard by rememberSaveable { mutableStateOf(false) }
    if (showLeaderboard) {
        CompetitionLeaderboardScreen(
            route.competitionId,
            state.task?.name.orEmpty(),
            fromManagement = false,
            taskId = route.taskId,
        ) { showLeaderboard = false }
        return
    }
    if (showSubmissions) {
        LaunchedEffect(viewModel, state.task) {
            if (state.task != null && state.submissions == null && !state.busy) {
                viewModel.loadSubmissions(reset = true)
            }
        }
        TaskSubmissionsScreen(
            title = state.task?.name.orEmpty(),
            submissions = state.submissions,
            selected = state.openedSubmission,
            busy = state.busy,
            error = state.error,
            hasMore = state.hasMoreSubmissions,
            onBack = {
                if (state.openedSubmission != null) viewModel.closeSubmission()
                else showSubmissions = false
            },
            onOpen = viewModel::openSubmission,
            onLoadMore = { viewModel.loadSubmissions() },
            onRetry = { viewModel.loadSubmissions(reset = true) },
        )
        return
    }
    TrackScreenView("/task", route)
    val reachGoal = LocalGoalReached.current
    if (state.publicTestRequested) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPublicTestMessage,
            title = { Text("Публичные тесты") },
            text = {
                Text("Запрос принят. Сервер пока не возвращает результаты публичных тестов.")
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissPublicTestMessage) { Text("Закрыть") }
            },
        )
    }
    TaskContent(
        state,
        { backstack.removeAt(backstack.lastIndex) },
        viewModel::load,
        viewModel::edit,
        viewModel::undo,
        viewModel::select,
        { viewModel.submit { reachGoal("solution_submitted") } },
        viewModel::refresh,
        onTest = { viewModel.testPublic { reachGoal("public_tests_started") } },
        onLogo = {
            val home = backstack.indexOfLast { it == AppRoute.CompetitionSelection }
            if (home >= 0) {
                while (backstack.lastIndex > home) backstack.removeAt(backstack.lastIndex)
            }
        },
        onNext =
            state.nextTaskId?.let { taskId ->
                { backstack[backstack.lastIndex] = route.copy(taskId = taskId) }
            },
        onLeaderboard = { showLeaderboard = true }.takeUnless { route.isOwner },
        onSubmissions = {
            viewModel.loadSubmissions(reset = true)
            showSubmissions = true
        },
    )
}

@Composable
private fun TaskContent(
    state: TaskState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onEdit: (String) -> Unit,
    onUndo: () -> Unit,
    onSelect: (Int) -> Unit,
    onSubmit: () -> Unit,
    onRefresh: () -> Unit,
    onTest: (() -> Unit)? = null,
    onLogo: (() -> Unit)? = null,
    onSubmissions: (() -> Unit)? = null,
    onLeaderboard: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    TaskScreenTheme {
        CompetitionPage(null, "К задачам", onBack, onLogo) { mobileEditorHeight ->
            val task = state.task
            when {
                task != null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        TextButton(onClick = onBack) { Text("←  К задачам") }
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                task.name,
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (onLeaderboard != null) {
                                    FilledTonalButton(onClick = onLeaderboard) {
                                        Icon(painterResource(Res.drawable.mockup_create_star), null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Таблица лидеров")
                                    }
                                }
                                if (onSubmissions != null) {
                                    OutlinedButton(onClick = onSubmissions, enabled = !state.busy) {
                                        Text("Мои решения")
                                    }
                                }
                            }
                        }
                    }
                    if (mobileEditorHeight == null) {
                        Row(
                            Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                TaskStatement(task, Modifier.fillMaxWidth())
                            }
                            TaskEditor(
                                task,
                                state,
                                onBack,
                                onEdit,
                                onUndo,
                                onSelect,
                                onSubmit,
                                onRefresh,
                                onTest,
                                onNext,
                                null,
                                Modifier.weight(2.1f).fillMaxHeight(),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            TaskStatement(task, Modifier.fillMaxWidth())
                            TaskEditor(
                                task,
                                state,
                                onBack,
                                onEdit,
                                onUndo,
                                onSelect,
                                onSubmit,
                                onRefresh,
                                onTest,
                                onNext,
                                mobileEditorHeight,
                                Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                else -> {
                    TextButton(onClick = onBack) { Text("←  К задачам") }
                    if (state.error != null) CompetitionError(state.error.orEmpty(), onRetry)
                    else CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
internal fun CompetitionPage(
    label: String?,
    backLabel: String,
    onBack: () -> Unit,
    onLogo: (() -> Unit)? = null,
    body: @Composable ColumnScope.(Dp?) -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val desktopTask = label == null && maxWidth >= 896.dp && maxHeight >= 500.dp
            val pageScroll =
                if (desktopTask) Modifier
                else Modifier.imePadding().verticalScroll(rememberScrollState())
            val mobileEditorHeight =
                if (desktopTask) null else (maxHeight * 0.44f).coerceIn(220.dp, 420.dp)
            Column(
                Modifier.fillMaxSize()
                    .then(pageScroll)
                    .padding(
                        horizontal = if (maxWidth >= 840.dp) 48.dp else 20.dp,
                        vertical = if (label == null) 12.dp else 16.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(if (label == null) 16.dp else 20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val logo =
                        if (onLogo == null) Modifier
                        else
                            Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = "На главную",
                                onClick = onLogo,
                            )
                    Row(
                        logo,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painterResource(Res.drawable.auth_benchcube),
                            null,
                            Modifier.size(38.dp),
                        )
                        Text(
                            "BenchCode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (label != null && this@BoxWithConstraints.maxWidth >= 720.dp) {
                        Spacer(Modifier.width(48.dp))
                        FilledTonalButton(onClick = onBack) { Text("Соревнования") }
                    }
                    Spacer(Modifier.weight(1f))
                    if (label != null) TextButton(onClick = onBack) { Text(backLabel) }
                }
                HorizontalDivider()
                if (label != null) Text(label, style = MaterialTheme.typography.bodySmall)
                body(mobileEditorHeight)
            }
        }
    }
}

@Composable
internal fun CompetitionError(message: String, retry: () -> Unit) {
    Text(message, color = MaterialTheme.colorScheme.error)
    TextButton(onClick = retry) { Text("Повторить") }
}

@Composable
private fun TaskStatement(task: TaskDetails, modifier: Modifier) {
    OutlinedCard(
        modifier,
        shape = RoundedCornerShape(20.dp),
        colors =
            CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                "Условие задачи",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            TaskMarkdown(task.statementMarkdown)
            Text(
                "Ограничения",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Ограничение времени   ${task.timeLimitMs} мс")
                    Text("Ограничение памяти   ${task.memoryLimitMb} МБ")
                }
            }
            task.publicTests.forEachIndexed { index, example ->
                Text(
                    "Пример ${index + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExampleBox("Ввод", example.inputText.orEmpty(), Modifier.weight(1f))
                    ExampleBox("Вывод", example.expectedOutputText.orEmpty(), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExampleBox(label: String, value: String, modifier: Modifier) {
    Card(
        modifier,
        colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun TaskEditor(
    task: TaskDetails,
    state: TaskState,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onUndo: () -> Unit,
    onSelect: (Int) -> Unit,
    onSubmit: () -> Unit,
    onRefresh: () -> Unit,
    onTest: (() -> Unit)?,
    onNext: (() -> Unit)?,
    editorHeight: Dp?,
    modifier: Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var fileError by remember { mutableStateOf<String?>(null) }
    val openFile =
        codeFilePicker(
            onRead = { code ->
                fileError = null
                onEdit(code)
            },
            onError = { fileError = it },
        )
    val canSubmit = state.code.isNotBlank() && state.language != null && !state.busy
    OutlinedCard(
        modifier,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors =
            CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Редактор кода",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Box {
                        Button(
                            onClick = { expanded = true },
                            enabled = task.allowedLanguages.isNotEmpty(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Text(state.language?.let(::languageName) ?: "Нет языков")
                                val color = LocalContentColor.current
                                Canvas(Modifier.size(8.dp, 5.dp)) {
                                    drawPath(
                                        Path().apply {
                                            lineTo(size.width, 0f)
                                            lineTo(size.width / 2f, size.height)
                                            close()
                                        },
                                        color,
                                    )
                                }
                            }
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            task.allowedLanguages.forEach { language ->
                                DropdownMenuItem(
                                    text = { Text(languageName(language)) },
                                    onClick = {
                                        onSelect(language)
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                }
                TaskEditorToolbar(onUndo, state.canUndo, openFile)
            }
            val result = state.publicResult ?: state.result
            val overlap = if (result != null && result.status != 0) (-8).dp else 12.dp
            Column(
                modifier =
                    if (editorHeight == null) Modifier.weight(1f).fillMaxWidth() else Modifier,
                verticalArrangement = Arrangement.spacedBy(overlap),
            ) {
                val fieldSize =
                    if (editorHeight == null) Modifier.weight(1f) else Modifier.height(editorHeight)
                SolutionCodeField(
                    state.code,
                    state.language,
                    onEdit,
                    Modifier.fillMaxWidth().then(fieldSize),
                )
                when {
                    state.busy && result == null -> VerificationPending()
                    result?.status == 0 ->
                        VerificationPending(
                            onRefresh = onRefresh.takeUnless { state.publicResult != null },
                            refreshing = state.busy,
                        )
                    result != null -> {
                        val resultSize =
                            if (editorHeight == null)
                                Modifier.heightIn(max = 168.dp)
                                    .verticalScroll(rememberScrollState())
                            else Modifier
                        Box(resultSize) {
                            if (state.publicResult != null) PublicTestResult(result)
                            else VerificationResult(result, onBack, onNext)
                        }
                    }
                }
                if (!state.busy && result?.status != 0) {
                    val actionPadding = if (overlap < 0.dp) 12.dp - overlap else 0.dp
                    FlowRow(
                        Modifier.align(Alignment.End).padding(top = actionPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (onTest != null) {
                            OutlinedButton(
                                onClick = onTest,
                                enabled = canSubmit && task.publicTests.isNotEmpty(),
                            ) {
                                Text("Тестировать")
                            }
                        }
                        Button(onClick = onSubmit, enabled = canSubmit) {
                            Text("Отправить решение")
                        }
                    }
                }
            }
            fileError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SolutionCodeField(
    code: String,
    language: Int?,
    onEdit: (String) -> Unit,
    modifier: Modifier,
    label: String = "Код решения",
    readOnly: Boolean = false,
) {
    val editor = remember(language) { TextFieldState(code) }
    val currentOnEdit by rememberUpdatedState(onEdit)
    var synchronizedCode by remember(editor) { mutableStateOf(code) }
    LaunchedEffect(editor, code) {
        if (synchronizedCode != code) {
            synchronizedCode = code
            if (editor.text.toString() != code) {
                editor.edit {
                    val cursor = selection.end.coerceIn(0, code.length)
                    replace(0, length, code)
                    selection = TextRange(cursor)
                }
            }
        }
    }
    LaunchedEffect(editor) {
        snapshotFlow { editor.text.toString() }
            .collect { edited ->
                if (synchronizedCode != edited) {
                    synchronizedCode = edited
                    currentOnEdit(edited)
                }
            }
    }
    val autoIndent =
        remember(language) {
            InputTransformation {
                if (changes.changeCount == 1) {
                    val range = changes.getRange(0)
                    if (range.length == 1 && asCharSequence()[range.start] == '\n') {
                        val original = changes.getOriginalRange(0)
                        val indent =
                            nextLineIndent(originalText.toString(), original.start, language)
                        if (indent.isNotEmpty()) {
                            replace(range.end, range.end, indent)
                            selection = TextRange(range.end + indent.length)
                        }
                    }
                }
            }
        }
    OutlinedTextField(
        state = editor,
        modifier =
            modifier.onPreviewKeyEvent { event ->
                if (
                    readOnly ||
                        event.key != Key.Tab ||
                        event.type != KeyEventType.KeyDown ||
                        event.isShiftPressed ||
                        event.isAltPressed ||
                        event.isCtrlPressed ||
                        event.isMetaPressed
                ) {
                    return@onPreviewKeyEvent false
                }
                editor.edit {
                    val start = selection.min
                    replace(start, selection.max, codeIndent)
                    selection = TextRange(start + codeIndent.length)
                }
                true
            },
        inputTransformation = autoIndent,
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        textStyle =
            MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily(Font(Res.font.jetbrains_mono_regular)),
                fontSize = 14.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
            ),
        outputTransformation = codeHighlighting(language),
        label = { Text(label) },
        readOnly = readOnly,
    )
}

private const val codeIndent = "    "

private fun nextLineIndent(text: String, cursor: Int, language: Int?): String {
    val lineStart = if (cursor == 0) 0 else text.lastIndexOf('\n', cursor - 1) + 1
    val currentLine = text.substring(lineStart, cursor)
    val existingIndent = currentLine.takeWhile { it == ' ' || it == '\t' }
    val lastCharacter = currentLine.trimEnd().lastOrNull()
    val opensBlock =
        if (language == PythonLanguageId) lastCharacter == ':' else lastCharacter == '{'
    return existingIndent + if (opensBlock) codeIndent else ""
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun VerificationPending(onRefresh: (() -> Unit)? = null, refreshing: Boolean = true) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(horizontal = 22.dp, vertical = 8.dp).heightIn(min = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LoadingIndicator(
                modifier = Modifier.size(32.dp),
                color = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Проверяем решение…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Результат появится после выполнения тестов.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (onRefresh != null) {
                Button(onClick = onRefresh, enabled = !refreshing) { Text("Результат") }
            }
        }
    }
}

@Composable
private fun PublicTestResult(result: Submission) {
    val total = result.testResults.size
    val passed = result.testResults.count { it.verdict == 0 }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color =
            if (passed == total) acceptedResultBackground
            else MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Публичные тесты",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text("Пройдено $passed из $total тестов")
            Text(
                "Демонстрационный результат. В историю решений не добавляется.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun VerificationResult(result: Submission, onBack: () -> Unit, onNext: (() -> Unit)?) {
    val accepted = result.status == 1 && result.verdict == 0
    val metrics = buildList {
        if (result.testResults.isNotEmpty()) {
            add(
                "${result.testResults.count { it.verdict == 0 }} / ${result.testResults.size} тестов"
            )
        }
        result.timeMs?.let { add("$it мс") }
        result.memoryKb?.let {
            val tenthsOfMb = (it.toLong() * 10 + 512) / 1024
            add(if (tenthsOfMb < 10) "$it КБ" else "${tenthsOfMb / 10},${tenthsOfMb % 10} МБ")
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color =
            if (accepted) acceptedResultBackground else MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.heightIn(min = 160.dp).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (accepted) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Решение зачтено",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = acceptedResultTitle,
                    )
                    FilledTonalButton(onClick = onBack) { Text("К задачам") }
                }
            } else {
                Text(
                    resultLabel(result),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            if (metrics.isNotEmpty()) Text(metrics.joinToString("   ·   "))
            if (accepted) {
                Text(
                    "Все тесты пройдены. Решение учтено в рейтинге.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            result.compilerOutput
                ?.takeIf { it.isNotBlank() }
                ?.let { Text(it, fontFamily = FontFamily.Monospace) }
            if (!accepted || onNext != null) {
                FlowRow(
                    Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!accepted) FilledTonalButton(onClick = onBack) { Text("К задачам") }
                    if (onNext != null) Button(onClick = onNext) { Text("Следующая задача") }
                }
            }
        }
    }
}

internal fun languageName(language: Int): String =
    when (language) {
        0 -> "C++"
        1 -> "C#"
        2 -> "Java"
        PythonLanguageId -> "Python"
        else -> "Язык $language"
    }

internal fun resultLabel(result: Submission): String =
    when (result.status) {
        0 -> "Тестируется"
        1 ->
            when (result.verdict) {
                0 -> "Принято"
                1 -> "Неверный ответ"
                2 -> "Ошибка компиляции"
                3 -> "Ошибка выполнения"
                4 -> "Превышен лимит времени"
                5 -> "Превышен лимит памяти"
                else -> "Проверка завершена"
            }
        2 -> "Ошибка системы"
        else -> "Статус неизвестен"
    }

@Preview(name = "Задача — компьютер", widthDp = 1440, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun TaskScreenPreview() {
    TaskPreview()
}

@PreviewScreenSizes
@Composable
private fun TaskPendingPreview() {
    TaskPreview(Submission(id = "1", status = 0))
}

@PreviewScreenSizes
@Composable
private fun TaskResultPreview() {
    TaskPreview(Submission(id = "1", status = 1, verdict = 0, timeMs = 12, memoryKb = 128))
}

@Composable
private fun TaskPreview(result: Submission? = null) {
    MockupTheme {
        TaskDemoScreen(
            "Сумма диапазона",
            {},
            {},
            submissions = demoSubmissionExamples,
            initialResult = result,
        )
    }
}

@Composable
internal fun TaskDemoScreen(
    title: String,
    onHome: () -> Unit,
    onBack: () -> Unit,
    details: TaskDetails? = null,
    submissions: List<Submission> = emptyList(),
    totalTests: Int? = null,
    onSubmitted: (Submission) -> Unit = {},
    initialResult: Submission? = null,
    onNext: (() -> Unit)? = null,
) {
    var showLeaderboard by rememberSaveable { mutableStateOf(false) }
    var state by
        remember(title, details) {
            val initial =
                if (details == null) taskPreviewState(result = initialResult, title = title)
                else
                    TaskState(
                        task = details,
                        language = details.allowedLanguages.firstOrNull(),
                        code = details.allowedLanguages.firstOrNull()?.let(::starterCode).orEmpty(),
                    )
            val languages = initial.task?.allowedLanguages.orEmpty()
            val latest = submissions.firstOrNull { it.language in languages && it.code != null }
            mutableStateOf(
                if (latest == null) initial
                else initial.copy(language = latest.language, code = latest.code.orEmpty())
            )
        }
    val drafts =
        remember(title) {
            mutableMapOf<Int, String>().apply {
                state.language?.let { put(it, state.code) }
            }
        }
    val undo = remember(title) { mutableMapOf<Int, ArrayDeque<String>>() }
    var showHistory by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Submission?>(null) }
    fun select(language: Int) {
        state =
            state.copy(
                language = language,
                code = drafts[language] ?: starterCode(language),
                canUndo = undo[language]?.isNotEmpty() == true,
            )
    }
    val pending = (state.publicResult ?: state.result)?.takeIf { it.status == 0 }
    LaunchedEffect(pending?.id) {
        if (pending != null && pending !== initialResult) {
            kotlinx.coroutines.delay(750)
            val isPublic = state.publicResult != null
            val count = if (isPublic) state.task?.publicTests.orEmpty().size else totalTests ?: 10
            val finished =
                pending.copy(
                    status = 1,
                    verdict = 0,
                    timeMs = 18,
                    memoryKb = 2458,
                    testResults = List(count) { SubmissionTestResult(verdict = 0) },
                )
            if (isPublic) state = state.copy(publicResult = finished, busy = false)
            else {
                state = state.copy(result = finished, busy = false)
                onSubmitted(finished)
            }
        }
    }
    if (showHistory) {
        TaskSubmissionsScreen(
            title,
            submissions,
            selected,
            false,
            null,
            false,
            { if (selected == null) showHistory = false else selected = null },
            { selected = it },
            {},
            {},
        )
        return
    }
    if (showLeaderboard) {
        TaskLeaderboardDemo(title) { showLeaderboard = false }
        return
    }
    TaskContent(
        state,
        onBack,
        {},
        { code ->
            state.language?.let { language ->
                if (state.code != code) {
                    undo.getOrPut(language) { ArrayDeque() }.addLast(state.code)
                    drafts[language] = code
                    select(language)
                }
            }
        },
        {
            state.language?.let { language ->
                undo[language]?.removeLastOrNull()?.let { drafts[language] = it }
                select(language)
            }
        },
        ::select,
        {
            val language = state.language
            if (language != null && state.code.isNotBlank() && !state.busy) {
                val id = (submissions.size + 1).toString()
                state =
                    state.copy(
                        busy = true,
                        publicResult = null,
                        result =
                            Submission(
                                id,
                                status = 0,
                                language = language,
                                code = state.code,
                                submittedAt = kotlin.time.Clock.System.now().toString(),
                            ),
                    )
            }
        },
        {},
        onTest = {
            if (!state.busy && state.code.isNotBlank()) {
                state =
                    state.copy(busy = true, publicResult = Submission("public-check", status = 0))
            }
        },
        onLogo = onHome,
        onNext = onNext,
        onSubmissions = { showHistory = true },
        onLeaderboard = { showLeaderboard = true },
    )
}

private fun taskPreviewState(
    result: Submission? = null,
    title: String = "Сумма диапазона",
): TaskState {
    val (statement, example) =
        when (title) {
            "Разворот массива" ->
                "Выведите элементы массива в обратном порядке. В первой строке дано число элементов, во второй — сами элементы." to
                    PublicExample("3\n1 2 3", "3 2 1")
            "Поиск элемента" ->
                "В первой строке дано количество элементов и искомое число, во второй — массив. Выведите индекс первого совпадения, считая с нуля, или −1." to
                    PublicExample("4 7\n3 7 8 7", "1")
            "Числа Фибоначчи" ->
                "По номеру n выведите n-е число Фибоначчи. F(0) = 0, F(1) = 1." to
                    PublicExample("7", "13")
            else ->
                "Даны два целых числа a и b. Выведите сумму всех целых чисел от a до b включительно." to
                    PublicExample("3 7", "25")
        }
    return TaskState(
        task =
            TaskDetails(
                title,
                statement,
                1000,
                256,
                listOf(0, 1, 2, PythonLanguageId),
                listOf(example),
            ),
        language = 0,
        code = starterCode(0),
        result = result,
    )
}
