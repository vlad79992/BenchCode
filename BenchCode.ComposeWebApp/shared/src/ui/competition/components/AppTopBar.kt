package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.auth_benchcube
import org.codebench.composewebapp.resources.ic_expand_more
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun AppTopBar(onOpenSettings: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
        val currentMaxWidth = maxWidth

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(painterResource(Res.drawable.auth_benchcube), null, Modifier.size(32.dp))
            Text(
                "BenchCode",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            if (currentMaxWidth >= 600.dp) {
                FilterChip(
                    selected = true,
                    onClick = {},
                    label = { Text("Соревнования") },
                    border = null,
                    colors =
                        FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                )
                FilterChip(
                    selected = false,
                    enabled = false,
                    onClick = {},
                    label = { Text("Мои решения") },
                    border = null,
                )
            }
            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "БК",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Icon(
                        painterResource(Res.drawable.ic_expand_more),
                        null,
                        Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}