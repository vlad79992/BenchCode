package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import org.codebench.composewebapp.data.competition.CompetitionRepository
import org.codebench.composewebapp.data.competition.Submission
import org.codebench.composewebapp.ui.competition.components.RankingTable
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.preview.*
import org.koin.compose.koinInject

@Composable
internal fun AllSubmissionsScreen(onOpenSettings: (() -> Unit)? = null, onBack: () -> Unit) {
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
                        competition = it.competitionId?.let { id -> "Соревнование $id" }.orEmpty(),
                        task = it.taskId?.let { id -> "Задача №$id" } ?: "Отправка №${it.id}",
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
            onOpenSettings = onOpenSettings,
        )
    }
}

@Composable
internal fun CompetitionLeaderboardScreen(
    id: String,
    title: String,
    fromManagement: Boolean,
    onBack: () -> Unit,
) {
    val repository = koinInject<CompetitionRepository>()
    var rows by remember(id) { mutableStateOf<List<LeaderboardRank>?>(null) }
    var error by remember(id) { mutableStateOf<String?>(null) }
    var reload by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, reload) {
        error = null
        try {
            rows = repository.leaderboard(id).participants
                .map { participant ->
                    LeaderboardRank(
                        place = 0,
                        displayName = participant.displayName ?: participant.userId,
                        solvedTasks = participant.submissions
                            .asSequence()
                            .filter { it.verdict == 0 }
                            .map { it.taskId }
                            .distinct()
                            .count(),
                    )
                }
                .sortedByDescending(LeaderboardRank::solvedTasks)
                .mapIndexed { index, row -> row.copy(place = index + 1) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = failure.message ?: "Не удалось загрузить рейтинг."
        }
    }
    TrackScreenView("/competition/leaderboard", id)
    LeaderboardContent(title, fromManagement, onBack) {
        when {
            error != null -> CompetitionError(error.orEmpty()) { reload++ }
            rows == null -> CircularProgressIndicator()
            else -> {
                MockupCaption("Участников в рейтинге: ${rows.orEmpty().size}")
                LeaderboardRows(rows.orEmpty())
            }
        }
    }
}

@Composable
private fun LeaderboardRows(rows: List<LeaderboardRank>) {
    if (rows.isEmpty()) {
        Text("В соревновании пока нет участников.")
        return
    }
    RankingTable(
        headers = listOf("№", "Участник", "Решено"),
        weights = listOf(0.7f, 3.4f, 1.4f),
        rows = rows.map {
            listOf(it.place.toString(), it.displayName, it.solvedTasks.toString())
        },
        rankColumn = true,
    )
}

private data class LeaderboardRank(
    val place: Int,
    val displayName: String,
    val solvedTasks: Int,
)

@Preview(name = "Рейтинг — десктоп", widthDp = 1280, heightDp = 850)
@Composable
private fun CompetitionLeaderboardPreview() {
    LeaderboardMockup()
}
