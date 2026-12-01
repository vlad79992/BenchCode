package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.codebench.composewebapp.data.competition.CompetitionSummary
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.mockup_contest_shape
import org.codebench.composewebapp.resources.mockup_participant
import org.codebench.composewebapp.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun <T> CompetitionGrid(items: List<T>, card: @Composable (T, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns =
            when {
                maxWidth >= 900.dp -> 3
                maxWidth >= 590.dp -> 2
                else -> 1
            }
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            items.chunked(columns).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    group.forEach { item -> card(item, Modifier.weight(1f)) }
                    repeat(columns - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun CompetitionCard(
    item: CompetitionSummary,
    modifier: Modifier = Modifier,
    coverIndex: Int = 0,
    onOpen: () -> Unit,
) {
    CompetitionTileCard(
        title = item.name,
        start = item.createdAt?.let(::formatDeadline),
        end = item.deadline?.let(::formatDeadline),
        status =
            when (item.status) {
                0 -> "Черновик"
                1 -> "Активно"
                2 -> "Завершено"
                else -> null
            },
        coverIndex = coverIndex,
        modifier = modifier,
        startLabel = "Создано",
        organizer = item.permission == 0,
        onOpen = onOpen,
    )
}

@Composable
internal fun CompetitionTileCard(
    title: String,
    start: String?,
    end: String?,
    status: String?,
    coverIndex: Int,
    modifier: Modifier = Modifier,
    participants: Int? = null,
    startLabel: String = "Начало",
    organizer: Boolean = false,
    onOpen: () -> Unit,
) {
    val covers = listOf(Color(0xFFF4F2FA), Color(0xFFFDEFE7), Color(0xFFE8F5EF))
    val draft = status == "Черновик"
    OutlinedCard(
        modifier,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFFDDDCE8)),
        colors =
            CardDefaults.outlinedCardColors(
                containerColor = Color.White,
                contentColor = Color(0xFF26243B),
            ),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Surface(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().height(140.dp),
                shape = RoundedCornerShape(16.dp),
                color = covers[coverIndex.coerceIn(covers.indices)],
            ) {
                Box {
                    Box(Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
                        val shape = painterResource(Res.drawable.mockup_contest_shape)
                        if (organizer) {
                            Icon(shape, null, Modifier.size(70.dp), tint = Color.White)
                        } else Image(shape, null, Modifier.size(70.dp))
                        Text(
                            title.take(1).uppercase(),
                            color = Color(0xFF293990),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (status != null) {
                        Box(Modifier.align(Alignment.TopStart).padding(16.dp)) {
                            CompetitionStatusChip(status)
                        }
                    }
                }
            }
            Text(
                title,
                Modifier.padding(horizontal = 8.dp)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "Открыть $title",
                        onClick = onOpen,
                    ),
                style = MaterialTheme.typography.titleLarge,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CompetitionDate(startLabel, start, Modifier.weight(1.15f))
                CompetitionDate("Конец", end, Modifier.weight(1f))
                if (participants != null) {
                    Row(
                        Modifier.padding(start = 4.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painterResource(Res.drawable.mockup_participant),
                            "Участники",
                            Modifier.size(20.dp),
                            tint = Color(0xFF656274),
                        )
                        Text(
                            participants.toString(),
                            color = Color(0xFF656274),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(44.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = if (draft) Color(0xFFE8E7EC) else Color(0xFF5046C8),
                        contentColor = if (draft) Color(0xFF494653) else Color.White,
                    ),
            ) {
                Text(if (draft) "Редактировать" else "Открыть")
            }
        }
    }
}

@Composable
private fun CompetitionDate(title: String, date: String?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = Color(0xFF656274))
        Text(date ?: "—", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CompetitionStatusChip(status: String) {
    val (fill, ink) =
        when (status) {
            "Активно" -> Color(0xFFCCF2DB) to Color(0xFF0D5632)
            "Черновик" -> Color(0xFFFFE1A8) to Color(0xFF713608)
            else -> Color(0xFFE3DFFF) to Color(0xFF45347E)
        }
    Surface(shape = CircleShape, color = fill, contentColor = ink) {
        Box(
            Modifier.heightIn(min = 32.dp).padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                status,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private fun formatDeadline(iso: String): String {
    val parts = iso.substringBefore('T').split('-')
    val month = parts.getOrNull(1)?.toIntOrNull()
    val day = parts.getOrNull(2)?.toIntOrNull()
    if (parts.size != 3 || month == null || month !in 1..12 || day == null) return iso
    val months =
        listOf(
            "янв.",
            "февр.",
            "марта",
            "апр.",
            "мая",
            "июня",
            "июля",
            "авг.",
            "сент.",
            "окт.",
            "нояб.",
            "дек.",
        )
    val time = iso.substringAfter('T', "")
    val hour = time.substringBefore(':').toIntOrNull()
    val minute = time.substringAfter(':', "").take(2)
    val clock = if (hour != null && minute.length == 2) ", $hour:$minute" else ""
    return "$day ${months[month - 1]}$clock"
}

@Preview(name = "Карточка соревнования", widthDp = 440, heightDp = 380, showBackground = true)
@Composable
private fun CompetitionCardPreview() {
    AppTheme {
        CompetitionTileCard(
            title = "C++: базовый спринт",
            start = "25 нояб., 09:00",
            end = "4 дек., 18:00",
            status = "Активно",
            coverIndex = 0,
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            participants = 24,
            onOpen = {},
        )
    }
}
