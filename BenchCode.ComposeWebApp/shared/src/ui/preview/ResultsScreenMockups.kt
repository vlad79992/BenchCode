package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.mockup_logout
import org.codebench.composewebapp.resources.mockup_medal
import org.jetbrains.compose.resources.painterResource

private val participants =
    listOf(
        "Платон Гаврилов",
        "Таисия Чегодаева",
        "Анна Иванова",
        "Дмитрий Петров",
        "Мария Соколова",
    )
private val tableWidths = listOf(42, 210, 120, 95, 100, 100)

@Composable
internal fun LeaderboardMockup(fromManagement: Boolean = false) {
    ScreenMockup {
        MockupTitle(
            "Таблица лидеров",
            "Мои соревнования / C++: базовый спринт",
            if (fromManagement) "К управлению" else "К задачам",
            if (fromManagement) "manage" else "competition",
        )
        MockupCaption("Результаты участников · 5 студентов")
        ParticipantsTable(teacher = false, alphabetical = false)
    }
}

@Composable
internal fun TeacherResultsMockup(alphabetical: Boolean = false) {
    ScreenMockup {
        MockupTitle("Участники и результаты", "Мои соревнования / C++: базовый спринт")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MockupTabs("Рейтинг", "По алфавиту", alphabetical)
            Text("Задача: Сумма диапазона")
        }
        ParticipantsTable(teacher = true, alphabetical = alphabetical)
    }
}

@Composable
private fun ParticipantsTable(teacher: Boolean, alphabetical: Boolean) {
    val headers =
        if (alphabetical) listOf("Студент", "Группа", "Тесты", "Статус", "Решение")
        else
            listOf("№", "Участник", "Группа", if (teacher) "Тесты" else "Решено", "Время", "Память")
    val baseWidths = if (alphabetical) tableWidths.drop(1) else tableWidths
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val rowPadding = 32
        val actionWidth = if (teacher) 88 else 0
        val extraWidth =
            (maxWidth.value.toInt() - 48 - rowPadding - actionWidth - baseWidths.sum())
                .coerceAtLeast(0)
        val widths = baseWidths.mapIndexed { index, width ->
            width +
                extraWidth / baseWidths.size +
                if (index == 0) extraWidth % baseWidths.size else 0
        }
        MockupPanel(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ParticipantRow(headers, widths, teacher, header = true)
                val order =
                    if (alphabetical)
                        participants.indices.sortedBy {
                            participants[it].substringAfterLast(' ').lowercase().replace('ё', 'е')
                        }
                    else participants.indices.toList()
                order.forEachIndexed { row, index ->
                    HorizontalDivider(color = ScreenColors.tableDivider)
                    val cells =
                        if (alphabetical) {
                            listOf(
                                participants[index],
                                "ИВТ01/246",
                                if (index == 4) "2 / 4" else "4 / 4",
                                if (index == 4) "Не решена" else "Решена",
                                "C++",
                            )
                        } else {
                            listOf(
                                (index + 1).toString(),
                                participants[index],
                                "ИВТ01/246",
                                if (index < 2) "4 / 4" else "3 / 4",
                                "${18 + index * 9} мс",
                                "${2 + index},4 МБ",
                            )
                        }
                    ParticipantRow(
                        cells,
                        widths,
                        teacher,
                        rank = if (alphabetical) null else index + 1,
                        striped = row % 2 == 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ParticipantRow(
    cells: List<String>,
    widths: List<Int>,
    teacher: Boolean,
    header: Boolean = false,
    rank: Int? = null,
    striped: Boolean = false,
) {
    Row(
        Modifier.width((widths.sum() + (if (teacher) 88 else 0) + 32).dp)
            .height(if (header) 42.dp else 68.dp)
            .then(if (header || striped) Modifier.background(ScreenColors.card) else Modifier)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        cells.forEachIndexed { index, text ->
            Box(Modifier.width(widths[index].dp).padding(end = 8.dp)) {
                if (header) MockupCaption(text)
                else if (index == 1 && rank != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (rank <= 3) {
                            val colors =
                                listOf(
                                    ScreenColors.medalGold,
                                    ScreenColors.medalSilver,
                                    ScreenColors.medalBronze,
                                )
                            val medals = listOf("Золото", "Серебро", "Бронза")
                            Image(
                                painterResource(Res.drawable.mockup_medal),
                                medals[rank - 1],
                                Modifier.size(20.dp),
                                colorFilter = ColorFilter.tint(colors[rank - 1]),
                            )
                        } else Spacer(Modifier.width(20.dp))
                        Text(text, style = MaterialTheme.typography.bodyMedium)
                    }
                } else Text(text, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (teacher) {
            Box(Modifier.width(88.dp)) {
                if (!header) MockupButton("Код", action = "code")
            }
        }
    }
}

@Composable
internal fun MiniProfileMockup() {
    MockupTheme {
        MockupPanel(Modifier.width(304.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MockupPill("БК", ScreenColors.profile)
                Column {
                    Text("Имя Фамилия", style = MaterialTheme.typography.titleMedium)
                    MockupCaption("user@mail.ru")
                }
            }
            HorizontalDivider(color = ScreenColors.border)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(Res.drawable.mockup_logout), null, Modifier.size(24.dp))
                MockupPill(
                    "Выйти из аккаунта",
                    androidx.compose.ui.graphics.Color.White,
                    ScreenColors.negativeText,
                    action = "home",
                )
            }
        }
    }
}

@PreviewScreenSizes @Composable private fun LeaderboardPreview() = LeaderboardMockup()

@PreviewScreenSizes @Composable private fun TeacherRankingPreview() = TeacherResultsMockup()

@PreviewScreenSizes
@Composable
private fun TeacherAlphabeticalPreview() = TeacherResultsMockup(alphabetical = true)

@PreviewScreenSizes @Composable private fun MiniProfilePreview() = MiniProfileMockup()
