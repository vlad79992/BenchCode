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

@Composable
internal fun TeacherCompetitionsMockup() {
    ScreenMockup {
        MockupTitle("Ваши соревнования", "Преподаватель / $competitions", "Создать соревнование")
        MockupPanel(Modifier.fillMaxWidth(), ScreenColors.selected, padding = 30) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MockupHeading("Организуйте практику по программированию")
                    Text("Создавайте задачи и анализируйте решения.")
                }
                BoxWithConstraints {
                    if (maxWidth >= 200.dp) ContestArtwork(Modifier.size(156.dp, 126.dp))
                }
            }
        }
        val statuses =
            listOf(
                "В процессе · 24 участника",
                "Черновик · 0 участников",
                "Завершено · 18 участников",
            )
        contestNames.forEachIndexed { index, name -> ContestMockupRow(name, statuses[index]) }
    }
}

@Composable
internal fun TeacherCompetitionMockup(
    contest: String = sprint,
    draft: CompetitionDraft? = null,
    onAddTask: () -> Unit = {},
    onEditTask: (Int) -> Unit = {},
    onDeleteTask: (Int) -> Unit = {},
    onPublish: () -> Unit = {},
) {
    ScreenMockup {
        MockupTitle(contest, "$competitions / Управление")
        val navigate = LocalMockupAction.current
        if (draft != null) {
            var pendingDelete by remember(draft.code) { mutableStateOf<Int?>(null) }
            CopyCompetitionBanner(
                draft.code,
                { navigate("management-leaderboard") },
                { navigate("edit-contest") },
                draft.deadline,
            )
            if (draft.description.isNotBlank()) Text(draft.description)
            MockupHeading("Задачи")
            if (draft.tasks.isEmpty()) MockupCaption("Задач пока нет. Добавьте задачу с тестами.")
            draft.tasks.forEachIndexed { index, task ->
                MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card) {
                    MockupHeading("${index + 1} · ${task.name}")
                    MockupCaption(
                        task.languages.joinToString {
                            org.codebench.composewebapp.ui.competition.languageName(it)
                        }
                    )
                    MockupCaption(
                        "Публичных тестов: ${task.publicTests.size} · Скрытых: ${task.hiddenTests.size}"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(onClick = { onEditTask(index) }) { Text("Редактировать") }
                        if (draft.published)
                            TextButton(onClick = { navigate("ranking") }) { Text("Решения") }
                        if (!draft.published) {
                            DeleteContestItemButton("Удалить задачу ${task.name}") {
                                pendingDelete = index
                            }
                        }
                    }
                }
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
            return@ScreenMockup
        }
        CopyCompetitionBanner(
            code = "CPP101",
            onLeaderboard = { navigate("management-leaderboard") },
            onEdit = { navigate("manage:$contest") },
        )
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

@Suppress("DEPRECATION")
@Composable
private fun CopyCompetitionBanner(
    code: String,
    onLeaderboard: () -> Unit,
    onEdit: () -> Unit,
    deadline: String? = null,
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
                MockupCaption(
                    if (copied) "Код скопирован · 24 участника · до 15 декабря, 18:00"
                    else
                        when {
                            deadline == null -> "24 участника · до 15 декабря, 18:00"
                            deadline.isBlank() -> "Без срока окончания"
                            else -> "Окончание: $deadline"
                        }
                )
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
                Button(onClick = onEdit) { Text("Редактировать") }
            }
        }
    }
}

@Composable
internal fun StudentCodeMockup(student: String = "Дмитрий Иванов") {
    val navigate = LocalMockupAction.current
    val canGoBack = LocalMockupCanGoBack.current
    ScreenMockup {
        MockupTitle(student, "Участники / Сумма диапазона")
        MockupCaption("ИВТ01/246 · C++ · № 1042")
        SolutionReviewContent(
            demoSubmissionExamples.first().copy(id = "1042"),
            "К списку студентов",
        ) {
            if (canGoBack) navigate("back") else navigate("alphabetical")
        }
    }
}

@PreviewScreenSizes
@Composable
private fun TeacherCompetitionsPreview() = TeacherCompetitionsMockup()

@PreviewScreenSizes @Composable private fun TeacherCompetitionPreview() = TeacherCompetitionMockup()

@PreviewScreenSizes @Composable private fun StudentCodePreview() = StudentCodeMockup()
