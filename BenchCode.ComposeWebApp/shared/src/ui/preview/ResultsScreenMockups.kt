package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.mockup_logout
import org.codebench.composewebapp.ui.competition.components.RankingTable
import org.jetbrains.compose.resources.painterResource

private val participants =
    listOf(
        "Платон Гаврилов",
        "Таисия Чегодаева",
        "Анна Иванова",
        "Дмитрий Петров",
        "Мария Соколова",
    )

@Composable
internal fun LeaderboardMockup(fromManagement: Boolean = false) {
    val navigate = LocalMockupAction.current
    LeaderboardContent(
        title = contestNames.first(),
        fromManagement = fromManagement,
        onBack = { navigate(if (fromManagement) "manage" else "competition") },
    ) {
        MockupCaption("Результаты участников · 5 студентов")
        ParticipantsTable(teacher = false, alphabetical = false)
    }
}

@Composable
internal fun LeaderboardContent(
    title: String,
    fromManagement: Boolean = false,
    taskRanking: Boolean = false,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenMockup(onBack = onBack) {
        MockupTitle("Таблица лидеров", "Мои соревнования / $title")
        androidx.compose.material3.TextButton(onClick = onBack) {
            Text(if (taskRanking) "К задаче" else if (fromManagement) "К управлению" else "К задачам")
        }
        content()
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
        if (alphabetical) listOf("Студент", "Группа", "Тесты", "Статус", "Язык")
        else
            listOf("№", "Участник", "Группа", if (teacher) "Тесты" else "Решено", "Время", "Память")
    val weights =
        if (alphabetical) listOf(3.2f, 1.7f, 1f, 1.4f, 1f)
        else listOf(0.7f, 3.4f, 1.9f, 1.4f, 1.3f, 1.4f)
    val order =
        if (alphabetical)
            participants.indices.sortedWith(
                compareBy<Int> {
                        participants[it].substringAfterLast(' ').lowercase().replace('ё', 'е')
                    }
                    .thenBy {
                        participants[it].substringBeforeLast(' ').lowercase().replace('ё', 'е')
                    }
            )
        else participants.indices.toList()
    val rows = order.map { index ->
        if (alphabetical)
            listOf(
                participants[index],
                "ИВТ01/246",
                if (index == 4) "2 / 4" else "4 / 4",
                if (index == 4) "Не решена" else "Решена",
                "C++",
            )
        else
            listOf(
                (index + 1).toString(),
                participants[index],
                "ИВТ01/246",
                if (index < 2) "4 / 4" else "3 / 4",
                "${18 + index * 9} мс",
                "${2 + index},4 МБ",
            )
    }
    val navigate = LocalMockupAction.current
    RankingTable(
        headers,
        weights,
        rows,
        rankColumn = !alphabetical,
        onOpen = if (teacher) ({ navigate("code:${participants[order[it]]}") }) else null,
    )
}

@Composable
internal fun ProfileScreen(
    name: String,
    email: String? = null,
    onBack: (() -> Unit)? = null,
    onSignOut: (() -> Unit)?,
    signingOut: Boolean = false,
    error: String? = null,
) {
    ScreenMockup(onBack = onBack) {
        MockupTitle("Профиль")
        MockupPanel(Modifier.widthIn(max = 360.dp).fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ProfileBadge()
                Column {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    email?.let { MockupCaption(it) }
                }
            }
            HorizontalDivider(color = ScreenColors.border)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (onSignOut != null)
                androidx.compose.material3.TextButton(onClick = onSignOut, enabled = !signingOut) {
                    Image(painterResource(Res.drawable.mockup_logout), null, Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Выйти из аккаунта", color = ScreenColors.negativeText)
                }
        }
    }
}

@Composable
internal fun MiniProfileMockup() {
    val navigate = LocalMockupAction.current
    ProfileScreen("Александра Смирнова", "alexandra@example.test", onSignOut = { navigate("home") })
}

@PreviewScreenSizes @Composable private fun LeaderboardPreview() = LeaderboardMockup()

@PreviewScreenSizes @Composable private fun TeacherRankingPreview() = TeacherResultsMockup()

@PreviewScreenSizes
@Composable
private fun TeacherAlphabeticalPreview() = TeacherResultsMockup(alphabetical = true)

@PreviewScreenSizes @Composable private fun MiniProfilePreview() = MiniProfileMockup()
