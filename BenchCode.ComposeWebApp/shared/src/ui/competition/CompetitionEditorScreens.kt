package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import kotlin.time.Instant
import org.codebench.composewebapp.data.competition.PythonLanguageId
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.mockup_trash
import org.codebench.composewebapp.ui.preview.*
import org.jetbrains.compose.resources.painterResource

internal data class TestDraft(val input: String, val output: String)

internal data class TaskDraft(
    val name: String,
    val statement: String,
    val timeMs: Int,
    val memoryMb: Int,
    val languages: List<Int>,
    val publicTests: List<TestDraft>,
    val hiddenTests: List<TestDraft>,
)

internal data class CompetitionDraft(
    val name: String,
    val description: String,
    val deadline: String,
    val timeMs: Int,
    val memoryMb: Int,
    val code: String = "",
    val tasks: List<TaskDraft> = emptyList(),
    val published: Boolean = false,
)

@Composable
internal fun CompetitionEditorScreen(
    initial: CompetitionDraft? = null,
    onBack: (() -> Unit)? = null,
    saving: Boolean = false,
    serverError: String? = null,
    onSave: (CompetitionDraft) -> Unit = {},
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.description.orEmpty()) }
    val initialDeadline =
        remember(initial?.deadline) {
            val value = initial?.deadline.orEmpty().trim()
            val parts = value.split(' ', limit = 2)
            val previewDate = parts.first().split('.')
            runCatching { Instant.parse(value).toString().replace('T', ' ').take(16) }
                .getOrDefault(
                    if (previewDate.size == 3) {
                        previewDate.reversed().joinToString("-") + " " + parts.getOrElse(1) { "" }
                    } else value
                )
        }
    var deadlineDate by rememberSaveable {
        mutableStateOf(initialDeadline.substringBefore(' '))
    }
    var deadlineTime by rememberSaveable {
        mutableStateOf(initialDeadline.substringAfter(' ', ""))
    }
    var time by rememberSaveable { mutableStateOf((initial?.timeMs ?: 1000).toString()) }
    var memory by rememberSaveable { mutableStateOf((initial?.memoryMb ?: 256).toString()) }
    var error by rememberSaveable { mutableStateOf("") }
    EditorScreen(onBack) {
        MockupTitle(
            if (initial == null) "Создать соревнование" else "Редактировать соревнование",
            "Мои соревнования / Организую",
        )
        MockupColumns(
            left = {
                MockupHeading("Основная информация")
                EditorField("Название соревнования", name, { name = it }, singleLine = true)
                EditorField("Описание", description, { description = it }, minLines = 2)
                MockupHeading("Расписание")
                CompetitionDeadlineFields(
                    date = deadlineDate,
                    time = deadlineTime,
                    onDateChange = { deadlineDate = it },
                    onTimeChange = { deadlineTime = it },
                    onClear = {
                        deadlineDate = ""
                        deadlineTime = ""
                    },
                    enabled = !saving,
                )
                MockupHeading("Лимиты")
                EditorLimits(time, memory, { time = it }, { memory = it })
                if (initial == null) MockupCaption("Код соревнования создаётся автоматически.")
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                serverError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    enabled = !saving,
                    onClick = {
                        val timeMs = time.toIntOrNull()
                        val memoryMb = memory.toIntOrNull()
                        val hasDeadline = deadlineDate.isNotBlank() || deadlineTime.isNotBlank()
                        val serverDeadline = "${deadlineDate}T${deadlineTime.trim()}:00Z"
                        error =
                            when {
                                name.isBlank() -> "Введите название соревнования."
                                timeMs == null ||
                                    memoryMb == null ||
                                    timeMs <= 0 ||
                                    memoryMb <= 0 ->
                                    "Лимиты должны быть положительными целыми числами."
                                hasDeadline &&
                                    runCatching { Instant.parse(serverDeadline) }.isFailure ->
                                    "Выберите дату и укажите время завершения в формате ЧЧ:ММ (UTC)."
                                else -> ""
                            }
                        if (error.isEmpty() && timeMs != null && memoryMb != null) {
                            onSave(
                                (initial ?: CompetitionDraft("", "", "", timeMs, memoryMb)).copy(
                                    name = name.trim(),
                                    description = description.trim(),
                                    deadline =
                                        when {
                                            !hasDeadline -> ""
                                            onBack != null -> serverDeadline
                                            else ->
                                                "${formatEditorDate(deadlineDate)} ${deadlineTime.trim()}"
                                        },
                                    timeMs = timeMs,
                                    memoryMb = memoryMb,
                                )
                            )
                        }
                    },
                ) {
                    Text(if (initial == null) "Сохранить черновик" else "Сохранить изменения")
                }
            },
            right = {
                MockupHeading("Что дальше")
                MockupCaption(
                    "После сохранения черновика добавьте задачи. Затем опубликуйте соревнование и поделитесь кодом."
                )
                OrganizerArtwork(Modifier.align(Alignment.CenterHorizontally).size(240.dp, 168.dp))
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompetitionDeadlineFields(
    date: String,
    time: String,
    onDateChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
    onClear: () -> Unit,
    enabled: Boolean,
) {
    var calendarOpen by rememberSaveable { mutableStateOf(false) }
    Text("Дата завершения", style = MaterialTheme.typography.labelLarge)
    OutlinedButton(
        onClick = { calendarOpen = true },
        enabled = enabled,
    ) {
        Text(if (date.isBlank()) "Выбрать дату" else formatEditorDate(date))
    }
    OutlinedTextField(
        value = time,
        onValueChange = onTimeChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Время завершения (UTC)") },
        placeholder = { Text("ЧЧ:ММ") },
        singleLine = true,
        enabled = enabled,
    )
    if (date.isNotBlank() || time.isNotBlank()) {
        TextButton(onClick = onClear, enabled = enabled) { Text("Убрать срок") }
    } else {
        MockupCaption("Срок завершения необязателен.")
    }
    if (calendarOpen) {
        val selectedDate = runCatching { Instant.parse("${date}T00:00:00Z") }.getOrNull()
        val picker =
            rememberDatePickerState(initialSelectedDateMillis = selectedDate?.toEpochMilliseconds())
        DatePickerDialog(
            onDismissRequest = { calendarOpen = false },
            confirmButton = {
                TextButton(
                    enabled = picker.selectedDateMillis != null,
                    onClick = {
                        picker.selectedDateMillis?.let { millis ->
                            onDateChange(Instant.fromEpochMilliseconds(millis).toString().take(10))
                        }
                        calendarOpen = false
                    },
                ) {
                    Text("Выбрать")
                }
            },
            dismissButton = {
                TextButton(onClick = { calendarOpen = false }) { Text("Отмена") }
            },
        ) {
            DatePicker(state = picker, title = null, headline = null, showModeToggle = false)
        }
    }
}

private fun formatEditorDate(isoDate: String): String =
    isoDate.split('-').reversed().joinToString(".")

@Composable
internal fun TaskEditorScreen(
    competition: CompetitionDraft? = null,
    initial: TaskDraft? = null,
    onBack: (() -> Unit)? = null,
    saving: Boolean = false,
    serverError: String? = null,
    onSave: (TaskDraft) -> Unit = {},
) {
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    var statement by rememberSaveable { mutableStateOf(initial?.statement.orEmpty()) }
    var time by rememberSaveable {
        mutableStateOf((initial?.timeMs ?: competition?.timeMs ?: 1000).toString())
    }
    var memory by rememberSaveable {
        mutableStateOf((initial?.memoryMb ?: competition?.memoryMb ?: 256).toString())
    }
    var languages by remember { mutableStateOf(initial?.languages ?: listOf(0, 1, 2)) }
    val publicTests = remember {
        mutableStateListOf<TestDraft>().apply { addAll(initial?.publicTests.orEmpty()) }
    }
    val hiddenTests = remember {
        mutableStateListOf<TestDraft>().apply { addAll(initial?.hiddenTests.orEmpty()) }
    }
    var preview by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf("") }
    EditorScreen(onBack) {
        MockupTitle(
            if (initial == null) "Добавить задачу" else "Редактировать задачу",
            competition?.name ?: "Мои соревнования",
        )
        MockupColumns(
            left = {
                EditorField("Название задачи", name, { name = it }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !preview,
                        onClick = { preview = false },
                        label = { Text("Редактирование") },
                    )
                    FilterChip(
                        selected = preview,
                        onClick = { preview = true },
                        label = { Text("Предпросмотр") },
                    )
                }
                if (preview) {
                    MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card) {
                        TaskMarkdown(statement.ifBlank { "Здесь появится условие задачи." })
                    }
                } else
                    EditorField("Условие · Markdown", statement, { statement = it }, minLines = 6)
                MockupHeading("Лимиты задачи")
                EditorLimits(time, memory, { time = it }, { memory = it })
                MockupHeading("Разрешённые языки")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (language in listOf(0, 1, 2, PythonLanguageId)) {
                        FilterChip(
                            selected = language in languages,
                            onClick = {
                                languages = if (language in languages) languages - language
                                else (languages + language).sorted()
                            },
                            label = { Text(languageName(language)) },
                        )
                    }
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                serverError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    enabled = !saving,
                    onClick = {
                        val timeMs = time.toIntOrNull()
                        val memoryMb = memory.toIntOrNull()
                        error =
                            when {
                                name.isBlank() || statement.isBlank() ->
                                    "Заполните название и условие задачи."
                                timeMs == null ||
                                    memoryMb == null ||
                                    timeMs <= 0 ||
                                    memoryMb <= 0 ->
                                    "Укажите положительные лимиты времени и памяти."
                                languages.isEmpty() -> "Выберите хотя бы один язык."
                                publicTests.isEmpty() && hiddenTests.isEmpty() ->
                                    "Добавьте хотя бы один тест."
                                else -> ""
                            }
                        if (error.isEmpty() && timeMs != null && memoryMb != null) {
                            onSave(
                                TaskDraft(
                                    name.trim(),
                                    statement,
                                    timeMs,
                                    memoryMb,
                                    languages,
                                    publicTests.toList(),
                                    hiddenTests.toList(),
                                )
                            )
                        }
                    },
                ) {
                    Text("Сохранить задачу")
                }
            },
            right = {
                MockupHeading("Проверка решения")
                TestSection(
                    true,
                    publicTests,
                    publicTests.size + hiddenTests.size < 100,
                    { publicTests.add(it) },
                    { publicTests.removeAt(it) },
                )
                TestSection(
                    false,
                    hiddenTests,
                    publicTests.size + hiddenTests.size < 100,
                    { hiddenTests.add(it) },
                    { hiddenTests.removeAt(it) },
                )
            },
        )
    }
}

@Composable
private fun EditorScreen(onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    ScreenMockup(
        onBack = onBack,
        body = content,
    )
}

@Composable
private fun TestSection(
    public: Boolean,
    tests: List<TestDraft>,
    canAdd: Boolean,
    onAdd: (TestDraft) -> Unit,
    onRemove: (Int) -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    var output by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    var openedTest by remember { mutableStateOf<TestDraft?>(null) }
    val scroll = rememberScrollState()
    LaunchedEffect(tests.size) {
        if (tests.isNotEmpty() && scroll.maxValue != Int.MAX_VALUE)
            scroll.animateScrollTo(scroll.maxValue)
    }
    MockupPanel(
        Modifier.fillMaxWidth(),
        if (public) ScreenColors.card else ScreenColors.peach.copy(alpha = 0.45f),
    ) {
        MockupHeading(if (public) "Публичные примеры" else "Скрытые тесты")
        MockupCaption(
            if (public) "Участник видит примеры в условии и может запустить проверку на них."
            else "Используются после отправки. Входные данные и ответ видит только организатор."
        )
        if (tests.isNotEmpty()) {
            MockupCaption("Добавленные тесты · ${tests.size}")
            Column(
                Modifier.fillMaxWidth().heightIn(max = 164.dp).verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tests.forEachIndexed { index, test ->
                    Surface(color = Color.White, shape = MaterialTheme.shapes.medium) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                Modifier.weight(1f)
                                    .clickable { openedTest = test }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    if (public) "Пример ${index + 1}"
                                    else "Скрытый тест ${index + 1}"
                                )
                                MockupCaption(
                                    "Вход: ${test.input.lineSequence().firstOrNull().orEmpty()} · Вывод: ${test.output.lineSequence().firstOrNull().orEmpty()}"
                                )
                            }
                            DeleteContestItemButton("Удалить тест ${index + 1}") { onRemove(index) }
                        }
                    }
                }
            }
        }
        EditorField("Входные данные", input, { input = it })
        EditorField(
            "Ожидаемый вывод",
            output,
            {
                output = it
                error = false
            },
        )
        if (error) Text("Укажите ожидаемый вывод.", color = MaterialTheme.colorScheme.error)
        if (!canAdd) MockupCaption("Достигнут лимит в 100 тестов на задачу.")
        Button(
            enabled = canAdd,
            onClick = {
                if (output.isEmpty()) error = true
                else {
                    onAdd(TestDraft(input, output))
                    input = ""
                    output = ""
                    error = false
                }
            },
        ) {
            Text(if (public) "Добавить публичный пример" else "Добавить скрытый тест")
        }
    }
    openedTest?.let { test ->
        AlertDialog(
            onDismissRequest = { openedTest = null },
            title = { Text(if (public) "Публичный пример" else "Скрытый тест") },
            text = {
                Column(
                    Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Входные данные")
                    Text(test.input.ifEmpty { "Пусто" }, fontFamily = FontFamily.Monospace)
                    Text("Ожидаемый вывод")
                    Text(test.output, fontFamily = FontFamily.Monospace)
                }
            },
            confirmButton = { TextButton(onClick = { openedTest = null }) { Text("Закрыть") } },
        )
    }
}

@Composable
internal fun DeleteContestItemButton(label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(painterResource(Res.drawable.mockup_trash), label, tint = ScreenColors.negativeText)
    }
}

@Composable
private fun EditorField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    singleLine: Boolean = false,
    minLines: Int = 1,
) {
    OutlinedTextField(
        value,
        onChange,
        modifier,
        label = { Text(label) },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = if (singleLine) 1 else maxOf(minLines, 5),
    )
}

@Composable
private fun EditorLimits(
    time: String,
    memory: String,
    onTime: (String) -> Unit,
    onMemory: (String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        EditorField("Время, мс", time, onTime, Modifier.weight(1f), singleLine = true)
        EditorField("Память, МБ", memory, onMemory, Modifier.weight(1f), singleLine = true)
    }
}

@Composable
internal fun TaskMarkdown(statement: String) {
    var code = false
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        statement.lineSequence().forEach { line ->
            when {
                line.startsWith("```") -> code = !code
                code -> Text(line, fontFamily = FontFamily.Monospace)
                line.startsWith("#") ->
                    Text(line.trimStart('#', ' '), style = MaterialTheme.typography.titleLarge)
                line.startsWith("- ") || line.startsWith("* ") -> Text("•  ${line.drop(2)}")
                else -> Text(line)
            }
        }
    }
}

@Preview(name = "Создание соревнования — десктоп", widthDp = 1280, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun CreateCompetitionPreview() = CompetitionEditorScreen()

@Preview(name = "Задача с тестами — десктоп", widthDp = 1280, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun TaskFormPreview() =
    TaskEditorScreen(
        initial =
            TaskDraft(
                "Сумма диапазона",
                "Даны числа a и b.",
                1000,
                256,
                listOf(0, 1, 2),
                listOf(TestDraft("3 7", "25"), TestDraft("1 5", "15"), TestDraft("0 0", "0")),
                listOf(TestDraft("-2 2", "0")),
            )
    )
