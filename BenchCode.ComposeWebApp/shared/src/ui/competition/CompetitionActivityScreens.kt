package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.competition.CompetitionRepository
import org.codebench.composewebapp.data.competition.LeaderboardSubmission
import org.codebench.composewebapp.data.competition.Submission
import org.codebench.composewebapp.ui.competition.components.RankingTable
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.preview.*
import org.koin.compose.koinInject
import kotlin.math.roundToLong

@Composable
internal fun AllSubmissionsScreen(onBack: () -> Unit) {
    val repository = koinInject<CompetitionRepository>()
    val scope = rememberCoroutineScope()
    var submissions by remember { mutableStateOf<List<Submission>?>(null) }
    var selected by remember { mutableStateOf<Submission?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(0) }
    var hasMore by remember { mutableStateOf(false) }
    fun request(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = failure.message ?: "Не удалось загрузить отправки."
            } finally {
                busy = false
            }
        }
    }
    fun load(reset: Boolean) = request {
        val next = if (reset) 1 else page + 1
        val items = repository.mySubmissions(next)
        submissions =
            if (reset) items else (submissions.orEmpty() + items).distinctBy(Submission::id)
        page = next
        hasMore = items.size == 20
    }
    LaunchedEffect(repository) { load(true) }
    selected?.let { submission ->
        TaskSubmissionsScreen(
            title = null,
            submissions = emptyList(),
            selected = submission,
            busy = false,
            error = null,
            hasMore = false,
            onBack = { selected = null },
            onOpen = {},
            onLoadMore = {},
            onRetry = {},
        )
        return
    }
    TrackScreenView("/my-solutions")
    CompositionLocalProvider(
        LocalMockupCanGoBack provides true,
        LocalMockupAction provides { action -> if (action == "back" || action == "home") onBack() },
    ) {
        MySolutionsContent(
            items =
                submissions.orEmpty().map {
                    SolutionListItem(
                        competition =
                            it.competitionName
                                ?: it.competitionId?.let { id -> "Соревнование $id" }.orEmpty(),
                        task =
                            it.taskName
                                ?: it.taskId?.let { id -> "Задача №$id" }
                                ?: "Отправка №${it.id}",
                        submission = it,
                    )
                },
            onOpen = { item ->
                request {
                    val submission = item.submission
                    val competitionId = submission.competitionId
                    val taskId = submission.taskId
                    selected =
                        if (competitionId != null && taskId != null)
                            repository.submission(submission.id)
                        else submission
                }
            },
            busy = busy,
            error = error,
            onRetry = { load(true) },
            onLoadMore = if (hasMore) ({ load(false) }) else null,
        )
    }
}

@Composable
internal fun CompetitionLeaderboardScreen(
    id: String,
    title: String,
    fromManagement: Boolean,
    taskId: String? = null,
    onBack: () -> Unit,
) {
    val repository = koinInject<CompetitionRepository>()
    var rows by remember(id, taskId) { mutableStateOf<List<LeaderboardRank>?>(null) }
    var totalTests by remember(id, taskId) { mutableStateOf<Int?>(null) }
    var error by remember(id, taskId) { mutableStateOf<String?>(null) }
    var reload by remember(id, taskId) { mutableIntStateOf(0) }
    LaunchedEffect(id, taskId, reload) {
        error = null
        try {
            val leaderboard = repository.leaderboard(id)
            totalTests = leaderboard.tasks.firstOrNull { it.taskId == taskId }?.totalTests
            rows = leaderboard.participants.mapNotNull { participant ->
                val name = participant.displayName ?: participant.userId
                if (taskId == null) {
                    val best = participant.submissions.filter { it.verdict == 0 }
                        .groupBy { it.taskId }
                        .values.map { it.minWith(bestSubmissionOrder) }
                    LeaderboardRank(
                        name,
                        best.size,
                        best.takeIf { it.isNotEmpty() && it.all { item -> item.timeMilliseconds != null } }
                            ?.sumOf { it.timeMilliseconds ?: 0.0 },
                        best.takeIf { it.isNotEmpty() && it.all { item -> item.memoryBytes != null } }
                            ?.maxOf { it.memoryBytes ?: 0L },
                    )
                } else {
                    val best = participant.submissions.filter { it.taskId == taskId }
                        .minWithOrNull(bestSubmissionOrder) ?: return@mapNotNull null
                    LeaderboardRank(name, best.passedTests, best.timeMilliseconds, best.memoryBytes)
                }
            }.sortedWith(
                compareByDescending<LeaderboardRank> { it.score ?: -1 }
                    .thenBy { it.timeMs ?: Double.POSITIVE_INFINITY }
                    .thenBy { it.memoryBytes ?: Long.MAX_VALUE }
                    .thenBy { it.displayName },
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.message ?: "Не удалось загрузить рейтинг."
        }
    }
    TrackScreenView(if (taskId == null) "/competition/leaderboard" else "/task/leaderboard", taskId ?: id)
    LeaderboardContent(title, fromManagement, taskRanking = taskId != null, onBack = onBack) {
        when {
            error != null -> CompetitionError(error.orEmpty()) { reload++ }
            rows == null -> CircularProgressIndicator()
            rows.orEmpty().isEmpty() -> Text("Пока нет результатов.")
            else -> LeaderboardRows(rows.orEmpty(), taskId != null, totalTests)
        }
    }
}

private val bestSubmissionOrder =
    compareByDescending<LeaderboardSubmission> { it.passedTests ?: -1 }
        .thenBy { it.verdict != 0 }
        .thenBy { it.timeMilliseconds ?: Double.POSITIVE_INFINITY }
        .thenBy { it.memoryBytes ?: Long.MAX_VALUE }
        .thenBy { it.submittedAt }

@Composable
private fun LeaderboardRows(rows: List<LeaderboardRank>, taskRanking: Boolean, totalTests: Int? = null) {
    RankingTable(
        headers = listOf("№", "Участник", if (taskRanking) "Тесты" else "Решено",
            if (taskRanking) "Время" else "Сумма времени",
            if (taskRanking) "Память" else "Пик памяти"),
        weights = listOf(0.7f, 3.4f, 1.4f, 1.6f, 1.5f),
        rows = rows.mapIndexed { index, row ->
            listOf(
                (index + 1).toString(),
                row.displayName,
                row.score?.let { if (taskRanking && totalTests != null) "$it / $totalTests" else "$it" } ?: "—",
                row.timeMs?.let { "${it.roundToLong()} мс" } ?: "—",
                row.memoryBytes?.let { "${(it / 1024.0).roundToLong()} КиБ" } ?: "—",
            )
        },
        rankColumn = true,
    )
}

private data class LeaderboardRank(
    val displayName: String,
    val score: Int?,
    val timeMs: Double?,
    val memoryBytes: Long?,
)

@Composable
internal fun TaskLeaderboardDemo(title: String, onBack: () -> Unit) {
    LeaderboardContent(title, taskRanking = true, onBack = onBack) {
        LeaderboardRows(
            listOf(
                LeaderboardRank("Анна Иванова", 4, 18.0, 2_500_000L),
                LeaderboardRank("Платон Гаврилов", 3, 25.0, 2_800_000L),
            ),
            taskRanking = true,
            totalTests = 4,
        )
    }
}

@Preview(name = "Рейтинг — десктоп", widthDp = 1280, heightDp = 850)
@Composable
private fun CompetitionLeaderboardPreview() {
    LeaderboardMockup()
}
