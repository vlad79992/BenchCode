package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.auth_benchcube
import org.codebench.composewebapp.resources.ic_expand_more
import org.codebench.composewebapp.resources.mockup_notebook
import org.codebench.composewebapp.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun AppTopBar(onOpenSettings: () -> Unit, onOpenSolutions: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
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
            IconButton(onClick = onOpenSolutions) {
                Icon(painterResource(Res.drawable.mockup_notebook), "Мои решения")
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

@Preview(name = "Шапка BenchCode", widthDp = 960, showBackground = true)
@Composable
private fun AppTopBarPreview() {
    AppTheme { AppTopBar(onOpenSettings = {}, onOpenSolutions = {}) }
}
