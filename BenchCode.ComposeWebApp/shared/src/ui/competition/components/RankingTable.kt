package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.codebench.composewebapp.ui.theme.AppTheme

@Composable
internal fun RankingTable(
    headers: List<String>,
    weights: List<Float>,
    rows: List<List<String>>,
    rankColumn: Boolean,
    onOpen: ((Int) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(24.dp)
    val line = Color(0xFFE3E1ED)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = Color.White,
        contentColor = Color(0xFF22223A),
        border = BorderStroke(1.dp, Color(0xFFDFDDED)),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().clip(shape)) {
            val width = maxWidth.coerceAtLeast(if (onOpen == null) 690.dp else 790.dp)
            Column(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).requiredWidth(width)
            ) {
                RankingRow(
                    headers,
                    weights,
                    header = true,
                    rankColumn = rankColumn,
                    actionColumn = onOpen != null,
                )
                rows.forEachIndexed { index, cells ->
                    HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = line)
                    RankingRow(
                        cells,
                        weights,
                        header = false,
                        rankColumn = rankColumn,
                        actionColumn = onOpen != null,
                        onOpen = onOpen?.let { open -> { open(index) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun RankingRow(
    cells: List<String>,
    weights: List<Float>,
    header: Boolean,
    rankColumn: Boolean,
    actionColumn: Boolean,
    onOpen: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (header) Color(0xFFF0EFF8) else Color.White)
            .heightIn(min = if (header) 57.dp else 88.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cells.forEachIndexed { i, text ->
            Box(Modifier.weight(weights[i]).padding(end = 8.dp)) {
                val rank = if (!header && rankColumn && i == 0) text.toIntOrNull() else null
                if (rank != null && rank in 1..3) {
                    val medals = listOf(Color(0xFFFFE4A1), Color(0xFFE3E7EE), Color(0xFFF4D6BF))
                    Surface(color = medals[rank - 1], shape = RoundedCornerShape(16.dp)) {
                        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Text(text, fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    val name = !header && i == if (rankColumn) 1 else 0
                    Text(
                        text,
                        color = if (header) Color(0xFF686B61) else Color(0xFF22223A),
                        fontSize = if (header) 14.sp else if (name) 18.sp else 16.sp,
                        fontWeight = if (name) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (actionColumn) {
            Box(Modifier.width(100.dp), contentAlignment = Alignment.CenterEnd) {
                if (onOpen != null) FilledTonalButton(onClick = onOpen) { Text("Код") }
            }
        }
    }
}

@Preview(name = "Таблица лидеров", widthDp = 1000, heightDp = 360, showBackground = true)
@Composable
private fun RankingTablePreview() {
    AppTheme {
        RankingTable(
            headers = listOf("№", "Участник", "Решено"),
            weights = listOf(1f, 4f, 2f),
            rows =
                listOf(
                    listOf("1", "Платон Гаврилов", "4 / 4"),
                    listOf("2", "Анна Иванова", "3 / 4"),
                ),
            rankColumn = true,
        )
    }
}
