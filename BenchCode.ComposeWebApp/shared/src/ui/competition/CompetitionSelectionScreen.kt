package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.data.competition.CompetitionSummary
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.ic_add
import org.codebench.composewebapp.ui.competition.components.AppTopBar
import org.codebench.composewebapp.ui.competition.components.CompetitionCard
import org.codebench.composewebapp.ui.competition.components.JoinCompetitionCard
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionSelectionViewModel
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionsState
import org.codebench.composewebapp.ui.competition.viewmodels.JoinState
import org.codebench.composewebapp.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CompetitionSelection() {
    val viewModel = koinViewModel<CompetitionSelectionViewModel>()
    val backstack = LocalNavBackStack.current
    val join by viewModel.state.collectAsStateWithLifecycle()
    val list by viewModel.competitions.collectAsStateWithLifecycle()
    LaunchedEffect(join.competitionId) {
        join.competitionId?.let { id ->
            backstack.add(AppRoute.CompetitionMainScreen(id))
            viewModel.consumeNavigation()
        }
    }

    CompetitionSelectionContent(
        viewModel.competitionId,
        join,
        list,
        viewModel::join,
        { backstack.add(AppRoute.Settings) },
        { id -> backstack.add(AppRoute.CompetitionMainScreen(id)) },
        viewModel::selectScope,
        viewModel::loadCompetitions,
    ) { name -> viewModel.create(name) {} }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun CompetitionSelectionContent(
    code: TextFieldState,
    join: JoinState,
    list: CompetitionsState,
    onJoin: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpen: (String) -> Unit,
    onSelectScope: (String) -> Unit,
    onRetry: () -> Unit,
    onCreate: (String) -> Unit,
) {
    var showCreate by remember { mutableStateOf(false) }
    val newName = rememberTextFieldState()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AppTopBar(onOpenSettings)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            JoinCompetitionCard(code, join, onJoin)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Мои соревнования",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Button(onClick = { showCreate = true }) {
                    Icon(painterResource(Res.drawable.ic_add), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Создать соревнование")
                }
            }
            SingleChoiceSegmentedButtonRow {
                listOf("joined" to "Участвую", "owned" to "Организую").forEachIndexed { index, pair ->
                    val (scope, label) = pair
                    SegmentedButton(
                        selected = list.scope == scope,
                        onClick = { onSelectScope(scope) },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                        colors =
                            SegmentedButtonDefaults.colors(
                                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        icon = {},
                    ) {
                        Text(label)
                    }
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
                list.items.isEmpty() ->
                    Text(
                        "Пока нет соревнований. Присоединитесь по коду выше.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                else ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        list.items.forEach { item -> CompetitionCard(item) { onOpen(item.id) } }
                    }
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Новое соревнование") },
            text = {
                OutlinedTextField(
                    state = newName,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название") },
                    lineLimits = TextFieldLineLimits.SingleLine,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.text.isNotBlank(),
                    onClick = {
                        onCreate(newName.text.toString().trim())
                        newName.edit { replace(0, length, "") }
                        showCreate = false
                    },
                ) {
                    Text("Создать")
                }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Отмена") } },
        )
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
                        CompetitionSummary("cpp", "C++: базовый спринт", "Первый контест по основам C++", 1, "2026-11-15T09:00:00Z"),
                        CompetitionSummary("py", "Python Challenge", "Практика по строкам и коллекциям", 1, "2026-11-15T09:00:00Z"),
                        CompetitionSummary("graph", "Алгоритмы на графах", "Обходы графов и кратчайшие пути", 1, "2026-11-15T09:00:00Z"),
                    ),
            ),
            {},
            {},
            {},
            {},
            {},
            {},
        )
    }
}