package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.data.competition.CompetitionSummary
import org.codebench.composewebapp.ui.competition.acceptedResultBackground
import org.codebench.composewebapp.ui.competition.acceptedResultTitle

@Composable
internal fun CompetitionCard(item: CompetitionSummary, onOpen: () -> Unit) {
    OutlinedCard(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Text(
                        item.name.firstOrNull()?.uppercase() ?: "•",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                item.description?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item.deadline?.let {
                    Text(
                        "Дедлайн ${formatDeadline(it)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            CompetitionStatusChip(item.status)
            Button(onClick = onOpen) { Text("Открыть") }
        }
    }
}

@Composable
private fun CompetitionStatusChip(status: Int?) {
    val active = status == 1
    Surface(
        shape = CircleShape,
        color = if (active) acceptedResultBackground else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Text(
            when (status) {
                1 -> "Активно"
                0 -> "Черновик"
                2 -> "Архив"
                else -> "—"
            },
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            color = if (active) acceptedResultTitle else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

private fun formatDeadline(iso: String): String {
    val parts = iso.substringBefore('T').split('-')
    val month = parts.getOrNull(1)?.toIntOrNull()
    val day = parts.getOrNull(2)?.toIntOrNull()
    if (parts.size != 3 || month == null || month !in 1..12 || day == null) return iso
    val months =
        listOf("янв.", "февр.", "марта", "апр.", "мая", "июня", "июля", "авг.", "сент.", "окт.", "нояб.", "дек.")
    val time = iso.substringAfter('T', "")
    val hour = time.substringBefore(':').toIntOrNull()
    val minute = time.substringAfter(':', "").take(2)
    val clock = if (hour != null && minute.length == 2) ", $hour:$minute" else ""
    return "$day ${months[month - 1]}$clock"
}
