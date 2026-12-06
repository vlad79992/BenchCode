package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.data.competition.CompetitionSummary
import org.codebench.composewebapp.data.competition.CreateCompetitionRequest
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.competition.components.AppTopBar
import org.codebench.composewebapp.ui.competition.components.CompetitionCard
import org.codebench.composewebapp.ui.competition.components.CompetitionGrid
import org.codebench.composewebapp.ui.competition.components.JoinCompetitionCard
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionSelectionViewModel
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionsState
import org.codebench.composewebapp.ui.competition.viewmodels.JoinState
import org.codebench.composewebapp.ui.preview.CreateCompetitionButton
import org.codebench.composewebapp.ui.preview.OrganizerArtwork
import org.codebench.composewebapp.ui.preview.ScreenColors
import org.codebench.composewebapp.ui.theme.AppTheme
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
        viewModel.competitionId,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun CompetitionSelectionContent(
    code: TextFieldState,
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
    var filter by rememberSaveable(list.scope) { mutableStateOf("Все") }
    LaunchedEffect(join.competitionId) {
        if (join.competitionId != null) showCreate = false
    }
    if (showCreate) {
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
        AllSubmissionsScreen { showSolutions = false }
        return
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(onOpenSettings, { showSolutions = true })
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SingleChoiceSegmentedButtonRow {
                listOf("joined" to "Участвую", "owned" to "Организую").forEachIndexed { index, pair
                    ->
                    val (scope, label) = pair
                    SegmentedButton(
                        selected = list.scope == scope,
                        onClick = { onSelectScope(scope) },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                        colors =
                            SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                inactiveContainerColor =
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        icon = {},
                    ) {
                        Text(label)
                    }
                }
            }
            if (list.scope == "owned") {
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = ScreenColors.peach,
                ) {
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(24.dp)) {
                        val showArtwork = maxWidth >= 740.dp
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    "Проведите соревнование по программированию",
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                Text(
                                    "Добавьте задачи, поделитесь кодом с участниками и следите за их результатами."
                                )
                                CreateCompetitionButton { showCreate = true }
                            }
                            if (showArtwork) {
                                OrganizerArtwork(Modifier.size(330.dp, 231.dp))
                                Spacer(Modifier.width(56.dp))
                            }
                        }
                    }
                }
            } else JoinCompetitionCard(code, join, onJoin)
            Text(
                "Мои соревнования",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters =
                    if (list.scope == "owned") listOf("Все", "Активные", "Черновики", "Завершённые")
                    else listOf("Все", "Активные", "Завершённые")
                filters.forEach { option ->
                    FilterChip(
                        selected = filter == option,
                        onClick = { filter = option },
                        label = { Text(option) },
                    )
                }
            }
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
                list.loading ->
                    LoadingIndicator(Modifier.align(Alignment.CenterHorizontally).padding(24.dp))
                list.error != null ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(list.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = onRetry) { Text("Повторить") }
                    }
                visible.isEmpty() ->
                    Text(
                        "Соревнований с таким статусом пока нет.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                else ->
                    CompetitionGrid(visible) { item, modifier ->
                        CompetitionCard(item, modifier, coverIndex = list.items.indexOf(item) % 3) {
                            onOpen(item.id, list.scope == "owned")
                        }
                    }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@PreviewScreenSizes
@Composable
private fun CompetitionSelectionPreview() {
    AppTheme {
        CompetitionSelectionContent(
            rememberTextFieldState(),
            JoinState(),
            CompetitionsState(
                loading = false,
                items =
                    listOf(
                        CompetitionSummary(
                            "cpp",
                            "C++: базовый спринт",
                            "Первый контест по основам C++",
                            1,
                            "2026-11-15T09:00:00Z",
                        ),
                        CompetitionSummary(
                            "py",
                            "Python Challenge",
                            "Практика по строкам и коллекциям",
                            1,
                            "2026-11-15T09:00:00Z",
                        ),
                        CompetitionSummary(
                            "graph",
                            "Алгоритмы на графах",
                            "Обходы графов и кратчайшие пути",
                            1,
                            "2026-11-15T09:00:00Z",
                        ),
                    ),
            ),
            {},
            {},
            { _, _ -> },
            {},
            {},
            {},
        )
    }
}
