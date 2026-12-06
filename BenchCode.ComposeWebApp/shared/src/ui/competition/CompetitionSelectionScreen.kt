package org.codebench.composewebapp.ui.competition

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.data.competition.CreateCompetitionRequest
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.competition.components.CompetitionCard
import org.codebench.composewebapp.ui.competition.components.CompetitionGrid
import org.codebench.composewebapp.ui.competition.components.JoinCompetitionControls
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionSelectionViewModel
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionsState
import org.codebench.composewebapp.ui.competition.viewmodels.JoinState
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.preview.*
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CompetitionSelection() {
    val viewModel = koinViewModel<CompetitionSelectionViewModel>()
    val backstack = LocalNavBackStack.current
    val join by viewModel.state.collectAsStateWithLifecycle()
    val list by viewModel.competitions.collectAsStateWithLifecycle()
    LaunchedEffect(join.competitionId) {
        join.competitionId?.let { id ->
            backstack.add(AppRoute.CompetitionMainScreen(id, join.isOwner))
            viewModel.consumeNavigation()
        }
    }

    CompetitionSelectionContent(
        viewModel.code,
        viewModel::editCode,
        join,
        list,
        viewModel::join,
        { backstack.add(AppRoute.Settings) },
        { id, isOwner -> backstack.add(AppRoute.CompetitionMainScreen(id, isOwner)) },
        viewModel::selectScope,
        viewModel::loadCompetitions,
    ) { request ->
        viewModel.create(request)
    }
}

@Composable
internal fun CompetitionSelectionContent(
    code: String,
    onCodeChange: (String) -> Unit,
    join: JoinState,
    list: CompetitionsState,
    onJoin: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpen: (String, Boolean) -> Unit,
    onSelectScope: (String) -> Unit,
    onRetry: () -> Unit,
    onCreate: (CreateCompetitionRequest) -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    var showSolutions by remember { mutableStateOf(false) }
    LaunchedEffect(join.competitionId) {
        if (join.competitionId != null) showCreate = false
    }
    if (showCreate) {
        TrackScreenView("/competitions/create")
        CompetitionEditorScreen(
            onBack = { showCreate = false },
            saving = join.loading,
            serverError = join.error,
        ) { draft ->
            onCreate(
                CreateCompetitionRequest(
                    name = draft.name,
                    description = draft.description.ifBlank { null },
                    deadline = draft.deadline.ifBlank { null },
                    defaultTimeLimitMs = draft.timeMs,
                    defaultMemoryLimitMb = draft.memoryMb,
                )
            )
        }
        return
    }
    if (showSolutions) {
        AllSubmissionsScreen(onOpenSettings = onOpenSettings) { showSolutions = false }
        return
    }
    TrackScreenView("/competitions")
    CompositionLocalProvider(
        LocalMockupAction provides
            { action ->
                when (action) {
                    "home" -> onSelectScope("joined")
                    "organizing" -> onSelectScope("owned")
                    "solutions" -> showSolutions = true
                }
            }
    ) {
        HomeScreenContent(
            organizing = list.scope == "owned",
            onCreate = { showCreate = true },
            joinControls = { compact ->
                JoinCompetitionControls(
                    compact,
                    code,
                    join.error,
                    onCodeChange,
                    onJoin,
                    join.loading,
                )
            },
            onOpenSettings = onOpenSettings,
        ) { filter ->
            val visible =
                list.items.filter { item ->
                    when (filter) {
                        "Активные" -> item.status == 1
                        "Черновики" -> item.status == 0
                        "Завершённые" -> item.status == 2
                        else -> true
                    }
                }
            when {
                list.loading -> CircularProgressIndicator()
                list.error != null -> CompetitionError(list.error.orEmpty(), onRetry)
                visible.isEmpty() -> MockupCaption("Соревнований с таким статусом пока нет.")
                else ->
                    CompetitionGrid(visible) { item, modifier ->
                        CompetitionCard(item, modifier, coverIndex = list.items.indexOf(item) % 3) {
                            onOpen(item.id, list.scope == "owned")
                        }
                    }
            }
        }
    }
}

@Preview(name = "Мои соревнования — компьютер", widthDp = 1440, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun CompetitionSelectionPreview() {
    HomeMockup()
}
