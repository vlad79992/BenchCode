package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.ui.competition.TaskDemoScreen

@Composable
fun MockupDemo(startScreen: String = "home") {
    val history = remember(startScreen) { mutableStateListOf(startScreen) }
    val screen = history.last()
    fun open(destination: String) {
        if (destination == screen) return
        if (destination == "home") history.clear()
        history.add(destination)
    }
    var contest by remember { mutableStateOf(contestNames.first()) }
    var task by remember { mutableStateOf("Сумма диапазона") }
    val stateHolder = rememberSaveableStateHolder()
    var selectedAction by remember { mutableStateOf<String?>(null) }
    CompositionLocalProvider(
        LocalMockupCanGoBack provides (history.size > 1),
        LocalMockupAction provides
            { action ->
                when {
                    action.startsWith("competition:") -> {
                        contest = action.substringAfter(":")
                        open("competition")
                    }
                    action.startsWith("manage:") -> {
                        contest = action.substringAfter(":")
                        open("manage")
                    }
                    action.startsWith("task:") -> {
                        task = action.substringAfter(":")
                        open("task")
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
                            "task" -> open(action)
                            "Создать соревнование" -> open("create")
                            "К задачам" -> open("competition")
                            "back" ->
                                if (history.size > 1) history.removeAt(history.lastIndex)
                                else open("home")
                            "Опубликовать",
                            "Сохранить черновик",
                            "Сохранить задачу" -> open("manage")
                            else -> selectedAction = action
                        }
                }
            },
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
                        TaskDemoScreen(task, onHome = { open("home") }) {
                            open("competition")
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

@Preview(name = "BenchCode — интерактивное демо", widthDp = 1280, heightDp = 900)
@Composable
fun MockupFlowPreview() {
    MockupDemo()
}
