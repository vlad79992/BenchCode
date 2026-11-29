package org.codebench.composewebapp.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.settings.viewmodels.SettingsViewModel
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@PreviewLightDark
@Composable
fun Settings() {
    val viewmodel = koinViewModel<SettingsViewModel>()
    val counter by viewmodel.counter.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TextButton(onClick = { backstack.removeAt(backstack.lastIndex) }) { Text("Назад") }
        Text(
            text = "Кликов сохранено в DataStore: $counter",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = { viewmodel.incrementCounter() },
            modifier = Modifier.width(200.dp)
        ) {
            Text("Сохранить клик")
        }

        Spacer(modifier = Modifier.height(8.dp))
        LoadingIndicator(modifier = Modifier.height(150.dp).width(150.dp))
    }
}
