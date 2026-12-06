package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.mockup_copy
import org.codebench.composewebapp.resources.mockup_create_star
import org.codebench.composewebapp.ui.competition.*
import org.jetbrains.compose.resources.painterResource

private const val competitions = "Мои соревнования"
private const val sprint = "C++: базовый спринт"
private val taskNames =
    listOf("Сумма диапазона", "Разворот массива", "Поиск элемента", "Числа Фибоначчи")

@Composable internal fun TeacherCompetitionsMockup() = HomeMockup(organizing = true)

@Composable
internal fun TeacherCompetitionMockup(
    contest: String = sprint,
    draft: CompetitionDraft? = null,
    onAddTask: () -> Unit = {},
    onEditTask: (Int) -> Unit = {},
    onDeleteTask: (Int) -> Unit = {},
    onPublish: () -> Unit = {},
) {
    val navigate = LocalMockupAction.current
    CompetitionManagementContent(
        title = contest,
        code = draft?.code ?: "CPP101",
        deadline = draft?.deadline,
        onLeaderboard = { navigate("management-leaderboard") },
        onEdit = { navigate(if (draft == null) "manage:$contest" else "edit-contest") },
        sample = true,
    ) {
        if (draft != null) {
            var pendingDelete by remember(draft.code) { mutableStateOf<Int?>(null) }
            if (draft.description.isNotBlank()) Text(draft.description)
            MockupHeading("Задачи")
            if (draft.tasks.isEmpty()) MockupCaption("Задач пока нет. Добавьте задачу с тестами.")
            draft.tasks.forEachIndexed { index, task ->
                ManagedTaskCard(
                    number = index + 1,
                    name = task.name,
                    languages = task.languages,
                    tests =
                        "Публичных тестов: ${task.publicTests.size} · Скрытых: ${task.hiddenTests.size}",
                    actionLabel = "Редактировать",
                    onOpen = { onEditTask(index) },
                    onResults = if (draft.published) ({ navigate("ranking") }) else null,
                    onDelete = if (draft.published) null else ({ pendingDelete = index }),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onAddTask) { Text("Добавить задачу") }
                if (!draft.published) {
                    FilledTonalButton(onClick = onPublish, enabled = draft.tasks.isNotEmpty()) {
                        Text("Опубликовать")
                    }
                } else MockupPill("Активно", ScreenColors.positive, ScreenColors.positiveText)
            }
            pendingDelete?.let { index ->
                AlertDialog(
                    onDismissRequest = { pendingDelete = null },
                    title = { Text("Удалить задачу?") },
                    text = {
                        Text("Задача «${draft.tasks[index].name}» и её тесты будут удалены.")
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                pendingDelete = null
                                onDeleteTask(index)
                            }
                        ) {
                            Text("Удалить")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
                    },
                )
            }
            return@CompetitionManagementContent
        }
        MockupHeading("Задачи")
        taskNames.forEachIndexed { index, name ->
            ContestMockupRow(
                name,
                "C++ · 1 с · 256 МБ",
                badge = listOf("C", "P", "A", "C")[index],
                action = "Решения",
                destination = "ranking",
            )
        }
    }
}

@Composable
internal fun ManagedTaskCard(
    number: Int,
    name: String,
    languages: List<Int>,
    tests: String,
    actionLabel: String,
    onOpen: () -> Unit,
    onResults: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
) {
    MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card) {
        MockupHeading("$number · $name")
        if (languages.isNotEmpty())
            MockupCaption(languages.joinToString(transform = ::languageName))
        MockupCaption(tests)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(onClick = onOpen) { Text(actionLabel) }
            if (onResults != null) TextButton(onClick = onResults) { Text("Решения") }
            if (onEdit != null) TextButton(onClick = onEdit) { Text("Изменить") }
            if (onDelete != null) DeleteContestItemButton("Удалить задачу $name", onDelete)
        }
    }
}

@Composable
internal fun CompetitionManagementContent(
    title: String,
    code: String,
    deadline: String?,
    onLeaderboard: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    sample: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenMockup(onOpenSettings = onOpenSettings) {
        MockupTitle(title, "$competitions / Управление")
        CopyCompetitionBanner(code, onLeaderboard, onEdit, deadline, sample)
        content()
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CopyCompetitionBanner(
    code: String,
    onLeaderboard: () -> Unit,
    onEdit: (() -> Unit)?,
    deadline: String?,
    sample: Boolean,
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }
    MockupPanel(Modifier.fillMaxWidth(), ScreenColors.selected) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Код: $code",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            copied = true
                        }
                    ) {
                        Icon(
                            painterResource(Res.drawable.mockup_copy),
                            if (copied) "Код скопирован" else "Копировать код соревнования",
                            tint = ScreenColors.purple,
                        )
                    }
                }
                val schedule =
                    when {
                        sample && deadline == null -> "24 участника · до 15 декабря, 18:00"
                        deadline.isNullOrBlank() -> "Без срока окончания"
                        else -> "Окончание: $deadline"
                    }
                MockupCaption(if (copied) "Код скопирован · $schedule" else schedule)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = onLeaderboard) {
                    Icon(
                        painterResource(Res.drawable.mockup_create_star),
                        null,
                        Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Таблица лидеров")
                }
                if (onEdit != null) Button(onClick = onEdit) { Text("Редактировать") }
            }
        }
    }
}

@Composable
internal fun StudentCodeMockup(student: String = "Дмитрий Иванов") {
    val navigate = LocalMockupAction.current
    val canGoBack = LocalMockupCanGoBack.current
    SolutionReviewScreen(
        demoSubmissionExamples.first().copy(id = "1042"),
        title = student,
        breadcrumb = "Участники / Сумма диапазона",
        backLabel = "К списку студентов",
    ) {
        if (canGoBack) navigate("back") else navigate("alphabetical")
    }
}

@PreviewScreenSizes
@Composable
private fun TeacherCompetitionsPreview() = TeacherCompetitionsMockup()

@Preview(name = "Управление соревнованием — компьютер", widthDp = 1440, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun TeacherCompetitionPreview() =
    TeacherCompetitionMockup(
        draft = CompetitionDraft(sprint, "", "", 1000, 256, "CPP101", demoTasks, published = true)
    )

@PreviewScreenSizes @Composable private fun StudentCodePreview() = StudentCodeMockup()
