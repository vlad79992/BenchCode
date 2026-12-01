package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.codebench.composewebapp.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal val contestNames = listOf("C++: базовый спринт", "Python Challenge", "Алгоритмы на графах")
private val contestDescriptions =
    listOf(
        "Первый контест по основам C++",
        "Практика по строкам и коллекциям",
        "Обходы графов и кратчайшие пути",
    )

@Composable
internal fun HomeMockup(organizing: Boolean = false) {
    ScreenMockup {
        MockupPanel(Modifier.fillMaxWidth(), ScreenColors.hero, padding = 32) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val showArtwork = maxWidth >= 650.dp
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        HomeSectionTitle("Присоединиться к соревнованию")
                        MockupCaption(
                            "Введите код, который вам выдал преподаватель или организатор."
                        )
                        JoinCompetitionControls()
                    }
                    if (showArtwork) ContestArtwork(Modifier.size(230.dp, 190.dp))
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeSectionTitle("Мои соревнования")
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                MockupTabs("Участвую", "Организую", organizing)
                val navigate = LocalMockupAction.current
                Button(onClick = { navigate("create") }) {
                    HomeButtonLabel("Создать соревнование", Res.drawable.mockup_create_star)
                }
            }
        }
        val dates =
            listOf(
                "Начало 15 нояб., 9:00",
                "С 25 нояб., 9:00 до 4 дек., 18:00",
                "До 20 нояб., 18:00",
            )
        HomeCompetitionCards(dates, organizing)
    }
}

@Composable
private fun HomeCompetitionCards(dates: List<String>, organizing: Boolean) {
    val navigate = LocalMockupAction.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 20.dp
        val cardWidth = if (maxWidth >= 760.dp) (maxWidth - gap) / 2 else maxWidth
        FlowRow(
            Modifier.fillMaxWidth(),
            maxItemsInEachRow = 2,
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            contestNames.forEachIndexed { index, name ->
                val destination = if (organizing) "manage:$name" else "competition:$name"
                MockupPanel(Modifier.width(cardWidth), padding = 18) {
                    val badge = listOf("C", "P", "A")[index]
                    val cover =
                        when (badge) {
                            "P" -> ScreenColors.peach
                            "A" -> ScreenColors.mint
                            else -> ScreenColors.navigation
                        }
                    Box(
                        Modifier.fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cover)
                            .clickable(role = Role.Button, onClickLabel = "Открыть $name") {
                                navigate(destination)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ContestBadge(badge, Modifier.size(104.dp), markSize = 70.dp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            name,
                            modifier =
                                Modifier.clickable(role = Role.Button) { navigate(destination) },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        MockupCaption(contestDescriptions[index])
                        MockupCaption(dates[index])
                    }
                    FlowRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (index == 2) {
                            MockupPill("Завершилось", ScreenColors.navigation, ScreenColors.muted)
                        } else {
                            VerdictMockup("Активно", positive = true)
                        }
                        MockupButton(
                            "Открыть",
                            action = destination,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun JoinCompetitionControls() {
    var code by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val navigate = LocalMockupAction.current
    fun join() {
        val normalized = code.trim().uppercase()
        error =
            when {
                normalized.isEmpty() -> "Введите код соревнования."
                !demoCompetitionCodePattern.matches(normalized) ->
                    "Код состоит из шести латинских букв или цифр."
                normalized != demoCompetitionCode ->
                    "Соревнование не найдено. Для демо введите $demoCompetitionCode."
                else -> null
            }
        if (error == null) navigate("competition:${contestNames.first()}")
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = code,
                onValueChange = {
                    code = it
                    error = null
                },
                isError = error != null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { join() }),
                modifier = Modifier.widthIn(max = 340.dp).width(300.dp).height(56.dp),
                placeholder = { Text("Код соревнования") },
                singleLine = true,
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = ScreenColors.purple,
                        unfocusedBorderColor = ScreenColors.border,
                    ),
                shape = RoundedCornerShape(6.dp),
            )
            Button(
                onClick = ::join,
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(8.dp),
            ) {
                HomeButtonLabel("Присоединиться к соревнованию", Res.drawable.mockup_join_link)
            }
        }
        error?.let {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private const val demoCompetitionCode = "CPP101"
private val demoCompetitionCodePattern = Regex("[A-Z0-9]{6}")

@Composable
private fun HomeButtonLabel(text: String, icon: DrawableResource) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(painterResource(icon), null, Modifier.size(18.dp))
        Text(text)
    }
}

@Composable
internal fun ContestArtwork(modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val width = maxWidth
        val height = maxHeight
        @Composable
        fun Part(
            asset: DrawableResource,
            x: Float,
            y: Float,
            w: Float,
            h: Float,
            rotation: Float = 0f,
        ) {
            Image(
                painterResource(asset),
                null,
                Modifier.offset(width * x, height * y).size(width * w, height * h).rotate(rotation),
            )
        }
        Part(Res.drawable.auth_vector, .01f, .19f, .98f, .60f)
        Part(Res.drawable.auth_group, .08f, .12f, .37f, .35f, -12f)
        Part(Res.drawable.auth_group1, .51f, .06f, .36f, .35f, 15f)
        Part(Res.drawable.auth_group2, .25f, .46f, .46f, .40f, 10f)
        Part(Res.drawable.auth_group3, .63f, .51f, .33f, .27f, -18f)
        Part(Res.drawable.auth_vector1, .02f, .50f, .13f, .12f)
        Part(Res.drawable.auth_vector2, .82f, .41f, .10f, .09f)
        Part(Res.drawable.auth_vector3, .10f, .88f, .13f, .09f)
    }
}

@Composable
internal fun MockupTabs(first: String, second: String, secondSelected: Boolean = false) {
    Row(Modifier.background(ScreenColors.card, RoundedCornerShape(50)).padding(4.dp)) {
        MockupPill(
            first,
            if (secondSelected) ScreenColors.card else ScreenColors.selected,
            action = if (first == "Рейтинг") "ranking" else "home",
        )
        MockupPill(
            second,
            if (secondSelected) ScreenColors.selected else ScreenColors.card,
            action = if (second == "По алфавиту") "alphabetical" else "organizing",
        )
    }
}

@Composable
internal fun ContestMockupRow(
    title: String,
    subtitle: String,
    date: String? = null,
    status: String? = null,
    badge: String? = null,
    action: String = "Открыть",
    destination: String = "manage",
) {
    MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card, padding = 20) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (badge != null) ContestBadge(badge)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                MockupCaption(subtitle)
                date?.let { MockupCaption(it) }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                status?.let {
                    when (it) {
                        "Завершилось",
                        "Не решалась" -> MockupPill(it, ScreenColors.navigation, ScreenColors.muted)
                        "Проверяется" ->
                            MockupPill(it, ScreenColors.peach, ScreenColors.pendingText)
                        else -> VerdictMockup(it, it != "Неверный ответ" && it != "Ошибка")
                    }
                }
                MockupButton(action, action = destination)
            }
        }
    }
}

@Composable
internal fun ContestBadge(
    badge: String,
    modifier: Modifier = Modifier.size(64.dp),
    markSize: Dp = 42.dp,
) {
    Box(
        modifier.background(Color.White, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when (badge) {
            "P" ->
                Box(
                    Modifier.size(markSize * 0.93f)
                        .background(
                            ScreenColors.peach,
                            RoundedCornerShape(17.dp, 11.dp, 17.dp, 11.dp),
                        )
                )
            "A" ->
                Box(
                    Modifier.size(markSize * 0.83f)
                        .rotate(12f)
                        .background(ScreenColors.mint, RoundedCornerShape(8.dp))
                )
            else ->
                Image(
                    painterResource(Res.drawable.mockup_contest_shape),
                    null,
                    Modifier.size(markSize),
                )
        }
        Text(badge, color = ScreenColors.purple, fontSize = (markSize.value / 3).sp)
    }
}

@Composable
private fun VerdictMockup(label: String, positive: Boolean) {
    MockupPill(
        label,
        if (positive) ScreenColors.positive else ScreenColors.negative,
        if (positive) ScreenColors.positiveText else ScreenColors.negativeText,
    )
}

@Composable
internal fun MySolutionsMockup() {
    ScreenMockup(solutions = true) {
        MockupTitle("Мои решения")
        MockupCaption("История отправленных решений по всем соревнованиям")
        var competition by rememberSaveable { mutableStateOf<String?>(null) }
        var language by rememberSaveable { mutableStateOf<String?>(null) }
        var verdict by rememberSaveable { mutableStateOf<String?>(null) }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SolutionFilter("Все соревнования", contestNames, competition) { competition = it }
            SolutionFilter("Все языки", listOf("C++ 23", "Python"), language) { language = it }
            SolutionFilter("Все статусы", listOf("Зачтено", "Неверный ответ"), verdict) {
                verdict = it
            }
        }
        val tasks = listOf("Сумма диапазона", "Разворот массива", "Поиск элемента")
        val meta =
            listOf(
                "C++: базовый спринт · C++ 23",
                "C++: базовый спринт · C++ 23",
                "Алгоритмы на графах · Python",
            )
        val dates = listOf("25 нояб., 18:42", "25 нояб., 18:30", "24 нояб., 14:12")
        val measurements = listOf("18 мс · 2,4 МБ", "24 мс · 3,1 МБ", "12 мс · 2,1 МБ")
        val visible =
            tasks.indices.filter { index ->
                (competition == null || meta[index].substringBefore(" · ") == competition) &&
                    (language == null || meta[index].substringAfter(" · ") == language) &&
                    (verdict == null || verdict == if (index == 1) "Неверный ответ" else "Зачтено")
            }
        if (visible.isEmpty()) MockupCaption("По выбранным фильтрам решений нет.")
        visible.forEach { index ->
            val task = tasks[index]
            MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            task,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        MockupCaption(meta[index])
                        MockupCaption(dates[index])
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        VerdictMockup(if (index == 1) "Неверный ответ" else "Зачтено", index != 1)
                        Text(measurements[index], style = MaterialTheme.typography.bodySmall)
                        MockupButton("Открыть", action = "code")
                    }
                }
            }
        }
    }
}

@Composable
private fun SolutionFilter(
    label: String,
    options: List<String>,
    value: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        androidx.compose.material3.TextButton(
            onClick = { expanded = true },
            modifier = Modifier.background(ScreenColors.card, RoundedCornerShape(50)),
        ) {
            Text("${value ?: label} ▾")
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(label) },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
            )
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@PreviewScreenSizes @Composable private fun HomePreview() = HomeMockup()

@PreviewScreenSizes @Composable private fun OrganizingHomePreview() = HomeMockup(organizing = true)

@PreviewScreenSizes @Composable private fun MySolutionsPreview() = MySolutionsMockup()

@Composable
internal fun OrganizerArtwork(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier) {
        val scale = maxWidth / 300.dp
        val podium =
            listOf(
                listOf(9, 144, 90, 54),
                listOf(99, 105, 95, 93),
                listOf(194, 165, 90, 33),
                listOf(9, 192, 275, 9),
            )
        podium.forEachIndexed { index, (x, y, width, height) ->
            Box(
                Modifier.offset(x.dp * scale, y.dp * scale)
                    .size(width.dp * scale, height.dp * scale)
                    .background(ScreenColors.podium[index], RoundedCornerShape(6.dp * scale))
            )
        }
        Image(
            painterResource(Res.drawable.organizer_mascots),
            null,
            Modifier.offset(13.dp * scale, 5.dp * scale).size(273.dp * scale, 160.dp * scale),
        )
    }
}
