package org.codebench.composewebapp.student

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.navigation.StudentRoute
import org.codebench.composewebapp.shared.submitOnEnter
import org.codebench.composewebapp.student.viewmodels.CompetitionSelectionViewModel
import org.codebench.composewebapp.student.viewmodels.JoinState
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CompetitionSelection() {
    val viewModel = koinViewModel<CompetitionSelectionViewModel>()
    val backstack = LocalNavBackStack.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.competitionId) {
        state.competitionId?.let { id ->
            backstack.add(StudentRoute.CompetitionMainScreen(id))
            viewModel.consumeNavigation()
        }
    }

    CompetitionSelectionContent(viewModel.competitionId, state, viewModel::join)
}

@Composable
private fun CompetitionSelectionContent(
    code: TextFieldState,
    state: JoinState,
    onJoin: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        OutlinedTextField(
            state = code,
            modifier = Modifier.submitOnEnter(onJoin),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            onKeyboardAction = { onJoin() },
            label = { Text("Код соревнования") },
        )
        Button(
            onClick = onJoin,
            enabled = !state.loading,
            modifier = Modifier.width(200.dp),
        ) {
            Text(if (state.loading) "Открываем…" else "Перейти")
        }
        state.error?.let { Text(it) }
    }
}

@PreviewScreenSizes
@Composable
private fun CompetitionSelectionPreview() {
    MaterialTheme { CompetitionSelectionContent(rememberTextFieldState(), JoinState(), {}) }
}
