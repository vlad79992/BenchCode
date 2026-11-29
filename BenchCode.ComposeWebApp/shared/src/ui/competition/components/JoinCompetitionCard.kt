package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.ic_link
import org.codebench.composewebapp.ui.auth.AuthArtwork
import org.codebench.composewebapp.ui.competition.viewmodels.JoinState
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun JoinCompetitionCard(code: TextFieldState, join: JoinState, onJoin: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(24.dp)) {
            // Сохраняем maxWidth, пока this ещё BoxWithConstraintsScope
            val currentMaxWidth = maxWidth

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Присоединиться к соревнованию",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "Введите код, который вам выдал преподаватель или организатор.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            state = code,
                            modifier = Modifier.widthIn(min = 220.dp, max = 340.dp),
                            label = { Text("Введите код") },
                            placeholder = { Text("Код соревнования") },
                            lineLimits = TextFieldLineLimits.SingleLine, // <-- было singleLine = true
                            enabled = !join.loading,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                            ),
                        )
                        Button(onClick = onJoin, enabled = !join.loading) {
                            if (join.loading) LoadingIndicator(Modifier.size(18.dp))
                            else Icon(
                                painterResource(Res.drawable.ic_link),
                                null,
                                Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Присоединиться к соревнованию")
                        }
                    }
                    join.error?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                if (currentMaxWidth >= 720.dp) AuthArtwork(Modifier.width(260.dp)) // <-- было maxWidth
            }
        }
    }
}