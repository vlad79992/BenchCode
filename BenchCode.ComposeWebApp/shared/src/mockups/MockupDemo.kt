package org.codebench.composewebapp.mockups

import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.student.TaskDemoScreen

@Composable
fun MockupDemo(startScreen: String = "home") {
    var screen by remember(startScreen) { mutableStateOf(startScreen) }
    var contest by remember { mutableStateOf(contestNames.first()) }
    var task by remember { mutableStateOf("Сумма диапазона") }
    val stateHolder = rememberSaveableStateHolder()
    var selectedAction by remember { mutableStateOf<String?>(null) }
    CompositionLocalProvider(
        LocalMockupAction provides
            { action ->
                when {
                    action.startsWith("competition:") -> {
                        contest = action.substringAfter(":")
                        screen = "competition"
                    }
                    action.startsWith("manage:") -> {
                        contest = action.substringAfter(":")
                        screen = "manage"
                    }
                    action.startsWith("task:") -> {
                        task = action.substringAfter(":")
                        screen = "task"
                    }
                    else ->
                        when (action) {
                            "home",
                            "organizing",
                            "solutions",
                            "leaderboard",
                            "management-leaderboard",
                            "profile",
                            "teacher",
                            "create",
                            "task-form",
                            "manage",
                            "ranking",
                            "alphabetical",
                            "code",
                            "competition",
                            "task" -> screen = action
                            "Создать соревнование" -> screen = "create"
                            "К задачам" -> screen = "competition"
                            "Опубликовать",
                            "Сохранить черновик",
                            "Сохранить задачу" -> screen = "manage"
                            else -> selectedAction = action
                        }
                }
            }
    ) {
        stateHolder.SaveableStateProvider(screen) {
            when (screen) {
                "organizing" -> HomeMockup(organizing = true)
                "solutions" -> MySolutionsMockup()
                "leaderboard" -> LeaderboardMockup()
                "management-leaderboard" -> LeaderboardMockup(fromManagement = true)
                "profile" -> ScreenMockup { MiniProfileMockup() }
                "teacher" -> TeacherCompetitionsMockup()
                "create" -> CreateCompetitionMockup()
                "task-form" -> TaskFormMockup()
                "manage" -> TeacherCompetitionMockup(contest)
                "ranking" -> TeacherResultsMockup()
                "alphabetical" -> TeacherResultsMockup(alphabetical = true)
                "code" -> StudentCodeMockup()
                "competition" -> StudentCompetitionMockup(contest)
                "task" ->
                    key(task) {
                        TaskDemoScreen(task, onHome = { screen = "home" }) {
                            screen = "competition"
                        }
                    }
                else -> HomeMockup()
            }
        }
        selectedAction?.let { action ->
            MockupTheme {
                AlertDialog(
                    onDismissRequest = { selectedAction = null },
                    title = { Text(action) },
                    text = { Text("Это демонстрационный макет.") },
                    confirmButton = {
                        TextButton(onClick = { selectedAction = null }) { Text("Закрыть") }
                    },
                )
            }
        }
    }
}

@Composable
private fun StudentCompetitionMockup(contest: String = contestNames.first()) {
    ScreenMockup {
        MockupTitle(contest, "Мои соревнования / $contest")
        MockupPanel(Modifier.fillMaxWidth(), ScreenColors.hero) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContestBadge("C", Modifier.size(90.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        MockupHeading("В процессе")
                        MockupCaption("Закроется 15 декабря 2026 г. в 18:00")
                        Text(
                            if (contest == contestNames.first())
                                "Первый контест по основам C++: ввод-вывод, циклы, массивы и функции."
                            else contest
                        )
                    }
                }
                MockupPill(
                    "✪  Таблица лидеров",
                    androidx.compose.ui.graphics.Color.White,
                    ScreenColors.purple,
                    action = "leaderboard",
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        MockupHeading("Задачи")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val tasks =
                listOf("Сумма диапазона", "Разворот массива", "Поиск элемента", "Числа Фибоначчи")
            val statuses = listOf("Проверяется", "Не решалась", "Решена", "Ошибка")
            val badges = listOf("C", "P", "A", "C")
            tasks.forEachIndexed { index, task ->
                ContestMockupRow(
                    task,
                    "C++ · 40 баллов",
                    status = statuses[index],
                    badge = badges[index],
                    destination = "task:$task",
                )
            }
        }
    }
}

@PreviewScreenSizes @Composable private fun StudentCompetitionPreview() = StudentCompetitionMockup()
