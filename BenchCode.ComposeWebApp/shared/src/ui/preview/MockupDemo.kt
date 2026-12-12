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
import org.codebench.composewebapp.data.competition.PublicExample
import org.codebench.composewebapp.data.competition.Submission
import org.codebench.composewebapp.data.competition.SubmissionTestResult
import org.codebench.composewebapp.data.competition.TaskDetails
import org.codebench.composewebapp.ui.auth.LoginPreviewContent
import org.codebench.composewebapp.ui.auth.RegistrationPasswordPreviewContent
import org.codebench.composewebapp.ui.auth.RegistrationPreviewContent
import org.codebench.composewebapp.ui.competition.*
import org.codebench.composewebapp.ui.competition.TaskDemoScreen
import org.codebench.composewebapp.ui.competition.components.AccountMenuState
import org.codebench.composewebapp.ui.competition.components.LocalAccountMenu

@Composable
fun MockupDemo(startScreen: String = "home") {
    MockupTheme { MockupNavigation(startScreen) }
}

@Composable
private fun MockupNavigation(startScreen: String) {
    val history = remember(startScreen) { mutableStateListOf(startScreen) }
    val screen = history.last()
    fun open(destination: String) {
        if (destination == history.lastOrNull()) return
        if (destination == "home") history.clear()
        history.add(destination)
    }
    var contest by remember { mutableStateOf(contestNames.first()) }
    var task by remember { mutableStateOf("Сумма диапазона") }
    var demoEmail by remember { mutableStateOf("") }
    var selectedStudent by remember { mutableStateOf("Дмитрий Иванов") }
    val stateHolder = rememberSaveableStateHolder()
    val drafts = remember { mutableStateListOf<CompetitionDraft>() }
    val attempts = remember { mutableStateMapOf<Pair<String, String>, List<Submission>>() }
    var selectedDraft by remember { mutableStateOf<String?>(null) }
    var editingTask by remember { mutableStateOf<Int?>(null) }
    var joinedDraft by remember { mutableStateOf<String?>(null) }
    var hasNewResult by remember { mutableStateOf(false) }
    val draft = drafts.firstOrNull { it.code == selectedDraft }
    fun saveDraft(updated: CompetitionDraft) {
        val index = drafts.indexOfFirst { it.code == updated.code }
        if (index >= 0) drafts[index] = updated else drafts.add(updated)
    }
    fun openDraftForm(index: Int?) {
        editingTask = index
        stateHolder.removeState("task-form")
        open("task-form")
    }
    var selectedAction by remember { mutableStateOf<String?>(null) }
    CompositionLocalProvider(
        LocalAccountMenu provides
            AccountMenuState(
                name = "Александра Смирнова",
                email = "alexandra@example.test",
                onSignOut = {
                    history.clear()
                    open("signed-out")
                },
            ),
        LocalMockupHasResults provides hasNewResult,
        LocalMockupCanGoBack provides (history.size > 1),
        LocalMockupAction provides
            { action ->
                when {
                    action.startsWith("code:") -> {
                        selectedStudent = action.substringAfter(":")
                        open("code")
                    }
                    action.startsWith("edit-draft:") -> {
                        selectedDraft = action.substringAfter(":")
                        stateHolder.removeState("edit-contest")
                        open("edit-contest")
                    }
                    action.startsWith("draft:") -> {
                        selectedDraft = action.substringAfter(":")
                        open("manage")
                    }
                    action.startsWith("join-draft:") -> {
                        val code = action.substringAfter(":")
                        val item = drafts.firstOrNull { it.code == code && it.published }
                        if (item != null) {
                            joinedDraft = code
                            contest = item.name
                            selectedDraft = code
                            open("competition")
                        }
                    }
                    action.startsWith("competition:") -> {
                        selectedDraft = null
                        contest = action.substringAfter(":")
                        open("competition")
                    }
                    action.startsWith("manage:") || action.startsWith("edit-sample:") -> {
                        contest = action.substringAfter(":")
                        val existing = drafts.firstOrNull { it.name == contest }
                        if (existing == null) {
                            val code =
                                if (contest == contestNames.first()) "CPP101"
                                else
                                    "EX" +
                                        (contestNames.indexOf(contest) + 1)
                                            .toString()
                                            .padStart(4, '0')
                            saveDraft(
                                CompetitionDraft(
                                    contest,
                                    "",
                                    "",
                                    1000,
                                    256,
                                    code,
                                    if (contest == contestNames.first()) demoTasks else emptyList(),
                                    published = contest == contestNames.first(),
                                )
                            )
                            selectedDraft = code
                        } else selectedDraft = existing.code
                        if (action.startsWith("edit-sample:")) {
                            stateHolder.removeState("edit-contest")
                            open("edit-contest")
                        } else open("manage")
                    }
                    action.startsWith("task:") -> {
                        task = action.substringAfter(":")
                        open("task")
                    }
                    else ->
                        when (action) {
                            "home",
                            "organizing",
                            "leaderboard",
                            "management-leaderboard",
                            "profile",
                            "teacher",
                            "task-form",
                            "manage",
                            "ranking",
                            "alphabetical",
                            "code",
                            "competition",
                            "task" -> open(action)
                            "solutions" -> {
                                hasNewResult = false
                                open("solutions")
                            }
                            "Создать соревнование" -> {
                                stateHolder.removeState("new-competition")
                                open("new-competition")
                            }
                            "edit-contest" -> {
                                stateHolder.removeState("edit-contest")
                                open("edit-contest")
                            }
                            "К задачам" -> open("competition")
                            "back" ->
                                if (history.size > 1) history.removeAt(history.lastIndex)
                                else open("home")
                            else -> selectedAction = action
                        }
                }
            },
    ) {
        stateHolder.SaveableStateProvider(screen) {
            when (screen) {
                "signed-out" -> LoginPreviewContent({ open("home") }, { open("demo-register") })
                "demo-register" ->
                    RegistrationPreviewContent(
                        onContinue = { email ->
                            demoEmail = email
                            open("demo-password")
                        },
                        onBack = { open("signed-out") },
                    )
                "demo-password" ->
                    RegistrationPasswordPreviewContent(
                        email = demoEmail,
                        onContinue = { open("home") },
                        onBack = { open("demo-register") },
                    )
                "organizing" -> HomeMockup(organizing = true, drafts = drafts)
                "solutions" -> MySolutionsMockup(attempts)
                "leaderboard" -> LeaderboardMockup()
                "management-leaderboard" -> LeaderboardMockup(fromManagement = true)
                "profile" -> MiniProfileMockup()
                "teacher" -> TeacherCompetitionsMockup()
                "create",
                "new-competition",
                "edit-contest" ->
                    CompetitionEditorScreen(initial = draft.takeIf { screen == "edit-contest" }) {
                        saved ->
                        val entry =
                            if (saved.code.isBlank()) {
                                saved.copy(
                                    code = "BC" + (drafts.size + 1).toString().padStart(4, '0')
                                )
                            } else saved
                        saveDraft(entry)
                        selectedDraft = entry.code
                        contest = entry.name
                        history.removeAt(history.lastIndex)
                        open("manage")
                    }
                "task-form" ->
                    TaskEditorScreen(draft, editingTask?.let { draft?.tasks?.getOrNull(it) }) {
                        saved ->
                        if (draft != null) {
                            val tasks = draft.tasks.toMutableList()
                            val index = editingTask
                            if (index == null) tasks.add(saved) else tasks[index] = saved
                            saveDraft(draft.copy(tasks = tasks))
                        }
                        history.removeAt(history.lastIndex)
                        open("manage")
                    }
                "manage" ->
                    TeacherCompetitionMockup(
                        contest,
                        draft,
                        { openDraftForm(null) },
                        ::openDraftForm,
                        { index ->
                            if (draft != null)
                                saveDraft(
                                    draft.copy(
                                        tasks = draft.tasks.filterIndexed { i, _ -> i != index }
                                    )
                                )
                        },
                        { if (draft != null) saveDraft(draft.copy(published = true)) },
                    )
                "ranking" -> TeacherResultsMockup()
                "alphabetical" -> TeacherResultsMockup(alphabetical = true)
                "code" -> StudentCodeMockup(selectedStudent)
                "competition" -> StudentCompetitionMockup(contest, draft?.tasks)
                "task" ->
                    key(task) {
                        val key = (draft?.code ?: contest) to task
                        val custom =
                            draft
                                ?.tasks
                                ?.firstOrNull { it.name == task }
                                ?.let {
                                    TaskDetails(
                                        it.name,
                                        it.statement,
                                        it.timeMs,
                                        it.memoryMb,
                                        it.languages,
                                        it.publicTests.map { test ->
                                            PublicExample(test.input, test.output)
                                        },
                                    )
                                }
                        TaskDemoScreen(
                            task,
                            onHome = { open("home") },
                            onBack = {
                                if (history.size > 1) history.removeAt(history.lastIndex)
                                else open("competition")
                            },
                            details = custom,
                            onNext =
                                (draft?.tasks?.map { it.name } ?: demoStudentTaskNames)
                                    .let { names ->
                                        names
                                            .indexOf(task)
                                            .takeIf { it >= 0 }
                                            ?.let { names.getOrNull(it + 1) }
                                    }
                                    ?.let { next -> { task = next } },
                            submissions =
                                attempts[key]
                                    ?: if (detailsAreSample(custom, task)) demoSubmissionExamples
                                    else emptyList(),
                            totalTests =
                                draft
                                    ?.tasks
                                    ?.firstOrNull { it.name == task }
                                    ?.let {
                                        it.publicTests.size + it.hiddenTests.size
                                    },
                            onSubmitted = {
                                attempts[key] =
                                    listOf(it) +
                                        (attempts[key]
                                            ?: if (detailsAreSample(custom, task))
                                                demoSubmissionExamples
                                            else emptyList())
                                hasNewResult = true
                            },
                        )
                    }
                else ->
                    HomeMockup(
                        drafts = drafts.filter { it.code == joinedDraft },
                        joinable = drafts.filter { it.published },
                    )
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

private val demoAcceptedCode =
    """
    #include <iostream>

    int main() {
        long long a, b;
        std::cin >> a >> b;
        std::cout << (a + b) * (b - a + 1) / 2;
    }
    """
        .trimIndent()

internal val demoSubmissionExamples =
    listOf(
        Submission(
            "3",
            1,
            verdict = 0,
            timeMs = 18,
            memoryKb = 2458,
            language = 0,
            submittedAt = "2026-11-25 18:42",
            code = demoAcceptedCode,
            testResults = List(10) { SubmissionTestResult(0) },
        ),
        Submission(
            "2",
            1,
            verdict = 1,
            timeMs = 24,
            memoryKb = 3174,
            language = 0,
            submittedAt = "2026-11-25 18:30",
            code = demoAcceptedCode.replace(" / 2", ""),
            testResults = List(10) { SubmissionTestResult(if (it < 7) 0 else 1) },
        ),
        Submission(
            "1",
            1,
            verdict = 2,
            language = 0,
            submittedAt = "2026-11-25 18:12",
            code = demoAcceptedCode.replace("int main()", "int main("),
            compilerOutput = "Ошибка компиляции: ожидалась закрывающая скобка в объявлении main.",
        ),
    )

private fun detailsAreSample(details: TaskDetails?, task: String): Boolean =
    details == null && task == "Сумма диапазона"

internal val demoTasks =
    listOf(
        TaskDraft(
            "Сумма диапазона",
            "Выведите сумму всех целых чисел от a до b включительно.",
            1000,
            256,
            listOf(0, 1, 2),
            listOf(TestDraft("3 7", "25")),
            listOf(TestDraft("-2 2", "0")),
        )
    )

private val demoStudentTaskNames =
    listOf("Сумма диапазона", "Разворот массива", "Поиск элемента", "Числа Фибоначчи")

@Composable
internal fun StudentCompetitionMockup(
    contest: String = contestNames.first(),
    customTasks: List<TaskDraft>? = null,
) {
    val navigate = LocalMockupAction.current
    val tasks = customTasks?.map { it.name } ?: demoStudentTaskNames
    val statuses = listOf("Проверяется", "Не решалась", "Решена", "Ошибка")
    val badges = listOf("C", "P", "A", "C")
    StudentCompetitionContent(
        title = contest,
        status = "В процессе",
        deadline = "Закроется 15 декабря 2026 г. в 18:00",
        description =
            if (contest == contestNames.first())
                "Первый контест по основам C++: ввод-вывод, циклы, массивы и функции."
            else contest,
        onLeaderboard = { navigate("leaderboard") },
    ) {
        tasks.forEachIndexed { index, task ->
            ContestMockupRow(
                task,
                "C++",
                status = statuses[index % statuses.size],
                badge = badges[index % badges.size],
                destination = "task:$task",
            )
        }
    }
}

@Composable
internal fun StudentCompetitionContent(
    title: String,
    status: String?,
    deadline: String?,
    description: String?,
    onLeaderboard: (() -> Unit)?,
    tasks: @Composable ColumnScope.() -> Unit,
) {
    ScreenMockup {
        MockupTitle(title, "Мои соревнования / $title")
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
                    ContestBadge(title.firstOrNull()?.uppercase() ?: "•", Modifier.size(90.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        status?.let { MockupHeading(it) }
                        deadline?.let { MockupCaption(it) }
                        description?.let { Text(it) }
                    }
                }
                onLeaderboard?.let {
                    MockupPill(
                        "✪  Таблица лидеров",
                        androidx.compose.ui.graphics.Color.White,
                        ScreenColors.purple,
                        onClick = it,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        MockupHeading("Задачи")
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = tasks)
    }
}

@PreviewScreenSizes @Composable private fun StudentCompetitionPreview() = StudentCompetitionMockup()

@Preview(name = "BenchCode — интерактивное демо", widthDp = 1280, heightDp = 900)
@Composable
fun MockupFlowPreview() {
    MockupDemo()
}
