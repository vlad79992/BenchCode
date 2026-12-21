package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.codebench.composewebapp.data.competition.Submission
import org.codebench.composewebapp.resources.*
import org.codebench.composewebapp.ui.competition.*
import org.codebench.composewebapp.ui.competition.TaskSubmissionsScreen
import org.codebench.composewebapp.ui.competition.components.CompetitionGrid
import org.codebench.composewebapp.ui.competition.components.CompetitionTileCard
import org.codebench.composewebapp.ui.competition.components.JoinCompetitionControls
import org.codebench.composewebapp.ui.competition.languageName
import org.codebench.composewebapp.ui.competition.resultLabel
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal val contestNames = listOf("C++: базовый спринт", "Python Challenge", "Алгоритмы на графах")

private data class CompetitionTile(
    val title: String,
    val start: String,
    val end: String,
    val count: Int,
    val status: String,
    val action: String,
)

@Composable
internal fun HomeMockup(
    organizing: Boolean = false,
    drafts: List<CompetitionDraft> = emptyList(),
    joinable: List<CompetitionDraft> = emptyList(),
) {
    val navigate = LocalMockupAction.current
    val starts = listOf("25 нояб., 09:00", "1 дек., 10:00", "15 нояб., 09:00")
    val ends = listOf("4 дек., 18:00", "3 дек., 18:00", "20 нояб., 18:00")
    val samples = contestNames.mapIndexed { i, name ->
        CompetitionTile(
            name,
            starts[i],
            ends[i],
            if (organizing && i == 1) 0 else listOf(24, 12, 18)[i],
            when {
                i == 2 -> "Завершено"
                organizing && i == 1 -> "Черновик"
                else -> "Активно"
            },
            when {
                organizing && i == 1 -> "edit-sample:$name"
                organizing -> "manage:$name"
                else -> "competition:$name"
            },
        )
    }
    val tiles =
        drafts.map {
            CompetitionTile(
                it.name,
                "—",
                it.deadline.ifBlank { "Без срока" },
                if (organizing) 0 else 1,
                if (it.published) "Активно" else "Черновик",
                when {
                    organizing && !it.published -> "edit-draft:${it.code}"
                    organizing -> "draft:${it.code}"
                    else -> "join-draft:${it.code}"
                },
            )
        } + samples.filter { sample -> drafts.none { it.name == sample.title } }
    HomeScreenContent(
        organizing,
        onCreate = { navigate("Создать соревнование") },
        joinControls = { DemoJoinCompetitionControls(joinable, it) },
    ) { filter ->
        val visible = tiles.filter {
            when (filter) {
                "Активные" -> it.status == "Активно"
                "Черновики" -> it.status == "Черновик"
                "Завершённые" -> it.status == "Завершено"
                else -> true
            }
        }
        if (visible.isEmpty()) MockupCaption("Соревнований с таким статусом пока нет.")
        HomeCompetitionCards(visible, organizing, navigate)
    }
}

@Composable
internal fun HomeScreenContent(
    organizing: Boolean,
    onCreate: () -> Unit,
    joinControls: @Composable (Boolean) -> Unit,
    competitions: @Composable (String) -> Unit,
) {
    var filter by rememberSaveable(organizing) { mutableStateOf("Все") }
    ScreenMockup(homeMode = organizing) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 640.dp
            MockupPanel(
                Modifier.fillMaxWidth(),
                if (organizing) ScreenColors.peach else ScreenColors.hero,
                padding = if (compact) 20 else 32,
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val showArtwork = maxWidth >= 740.dp
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (organizing) {
                                HomeSectionTitle("Проведите соревнование по программированию")
                                MockupCaption(
                                    "Добавьте задачи, поделитесь кодом с участниками и следите за их результатами."
                                )
                                CreateCompetitionButton(
                                    modifier = if (compact) Modifier.fillMaxWidth() else Modifier,
                                    onClick = onCreate,
                                )
                            } else {
                                HomeSectionTitle("Присоединиться к соревнованию")
                                MockupCaption(
                                    "Введите код, который вам выдал преподаватель или организатор."
                                )
                                joinControls(compact)
                            }
                        }
                        if (showArtwork) {
                            if (organizing) OrganizerArtwork(Modifier.size(330.dp, 231.dp))
                            else ContestArtwork(Modifier.size(264.dp, 219.dp))
                            Spacer(Modifier.width(56.dp))
                        }
                    }
                }
            }
        }
        HomeSectionTitle("Мои соревнования")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val options =
                if (organizing) listOf("Все", "Активные", "Черновики", "Завершённые")
                else listOf("Все", "Активные", "Завершённые")
            options.forEach { option ->
                androidx.compose.material3.FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option) },
                )
            }
        }
        competitions(filter)
    }
}

@Composable
private fun HomeCompetitionCards(
    tiles: List<CompetitionTile>,
    organizing: Boolean,
    navigate: (String) -> Unit,
) {
    CompetitionGrid(tiles) { tile, modifier ->
        CompetitionTileCard(
            title = tile.title,
            start = tile.start,
            end = tile.end,
            status = tile.status,
            coverIndex = contestNames.indexOf(tile.title),
            modifier = modifier,
            participants = tile.count,
            organizer = organizing,
        ) {
            navigate(tile.action)
        }
    }
}

@Composable
internal fun CreateCompetitionButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(8.dp),
        colors =
            androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFF8D28),
                contentColor = Color.White,
            ),
        contentPadding = PaddingValues(start = 8.dp, end = 16.dp),
    ) {
        HomeButtonLabel("Создать соревнование", Res.drawable.mockup_join_link)
    }
}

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

@Composable
private fun HomeSectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun DemoJoinCompetitionControls(joinable: List<CompetitionDraft>, compact: Boolean) {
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
                normalized != demoCompetitionCode && joinable.none { it.code == normalized } ->
                    "Соревнование не найдено. Для демо введите $demoCompetitionCode."
                else -> null
            }
        if (error == null) {
            if (normalized == demoCompetitionCode) navigate("competition:${contestNames.first()}")
            else navigate("join-draft:$normalized")
        }
    }
    JoinCompetitionControls(
        compact,
        code,
        error,
        onCodeChange = {
            code = it
            error = null
        },
        onJoin = ::join,
    )
}

private const val demoCompetitionCode = "CPP101"
private val demoCompetitionCodePattern = Regex("[A-Z0-9]{6}")

@Composable
internal fun HomeButtonLabel(text: String, icon: DrawableResource) {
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
        @Composable
        fun LanguageMark(text: String, x: Float, y: Float, fill: Color, ink: Color) {
            Box(
                Modifier.offset(width * x, height * y)
                    .background(fill, RoundedCornerShape(6.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text, color = ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        LanguageMark("C++", .035f, .035f, Color(0xFFFFBE85), Color(0xFF553319))
        LanguageMark("#", .44f, .04f, Color(0xFFF6A8A5), Color(0xFF713A3B))
        LanguageMark("P", .77f, .39f, Color(0xFFD7EAAE), Color(0xFF3B5630))
        LanguageMark("J", .08f, .70f, Color(0xFFD6C6F7), Color(0xFF493481))
        LanguageMark(">>", .70f, .83f, Color(0xFFB9DDF4), Color(0xFF274B73))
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
    onOpen: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card, padding = 20) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < 440.dp
            val actionsWidth = maxWidth * 0.53f
            val details: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    MockupCaption(subtitle)
                    date?.let { MockupCaption(it) }
                }
            }
            val actions: @Composable () -> Unit = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    status?.let {
                        when (it) {
                            "Завершилось",
                            "Не решалась",
                            "Доступна" ->
                                MockupPill(it, ScreenColors.navigation, ScreenColors.muted)
                            "Проверяется" ->
                                MockupPill(it, ScreenColors.peach, ScreenColors.pendingText)
                            "Зачтено" -> VerdictMockup("✓ $it", true)
                            else -> VerdictMockup(it, it != "Неверный ответ" && it != "Ошибка")
                        }
                    }
                    if (onOpen == null) MockupButton(action, action = destination)
                    else MockupPill(action, ScreenColors.purple, Color.White, onClick = onOpen)
                    if (onDelete != null) DeleteContestItemButton("Удалить задачу $title", onDelete)
                }
            }
            if (compact) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (badge != null)
                            ContestBadge(badge, Modifier.size(44.dp), markSize = 32.dp)
                        details(Modifier.weight(1f))
                    }
                    actions()
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (badge != null) ContestBadge(badge)
                    details(Modifier.weight(1f))
                    Box(Modifier.widthIn(max = actionsWidth)) { actions() }
                }
            }
        }
    }
}

@Composable
internal fun ContestBadge(
    badge: String,
    modifier: Modifier = Modifier.size(64.dp),
    markSize: Dp = 42.dp,
    transparent: Boolean = false,
) {
    Box(
        if (transparent) modifier else modifier.background(Color.White, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when (if (transparent) "" else badge) {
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
internal fun MySolutionsMockup(attempts: Map<Pair<String, String>, List<Submission>> = emptyMap()) {
    var selected by remember { mutableStateOf<Pair<String, Submission>?>(null) }
    selected?.let { (task, submission) ->
        TaskSubmissionsScreen(
            task,
            emptyList(),
            submission,
            false,
            null,
            false,
            { selected = null },
            {},
            {},
            {},
        )
        return
    }
    val samples = demoSubmissionExamples.map { submission ->
        SolutionListItem(contestNames.first(), "Сумма диапазона", submission)
    }
    val actual = attempts.flatMap { (key, solutions) ->
        solutions.map { SolutionListItem(key.first, key.second, it) }
    }
    MySolutionsContent(actual + samples, onOpen = { selected = it.task to it.submission })
}

internal data class SolutionListItem(
    val competition: String,
    val task: String,
    val submission: Submission,
)

@Composable
internal fun MySolutionsContent(
    items: List<SolutionListItem>,
    onOpen: (SolutionListItem) -> Unit,
    busy: Boolean = false,
    error: String? = null,
    onRetry: () -> Unit = {},
    onLoadMore: (() -> Unit)? = null,
) {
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
            SolutionFilter(
                "Все соревнования",
                items.map { it.competition }.filter(String::isNotBlank).distinct(),
                competition,
            ) {
                competition = it
            }
            SolutionFilter(
                "Все языки",
                items.mapNotNull { it.submission.language?.let(::languageName) }.distinct(),
                language,
            ) {
                language = it
            }
            SolutionFilter(
                "Все статусы",
                items.map { solutionStatus(it.submission) }.distinct(),
                verdict,
            ) {
                verdict = it
            }
        }
        val visible = items.filter {
            (competition == null || it.competition == competition) &&
                (language == null || it.submission.language?.let(::languageName) == language) &&
                (verdict == null || solutionStatus(it.submission) == verdict)
        }
        if (error != null) CompetitionError(error, onRetry)
        if (busy) androidx.compose.material3.CircularProgressIndicator()
        if (visible.isEmpty() && !busy && error == null) {
            MockupCaption(
                if (items.isEmpty()) "Решений пока нет." else "По выбранным фильтрам решений нет."
            )
        }
        visible.forEach { item ->
            val submission = item.submission
            MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            item.task,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val meta =
                            listOfNotNull(
                                item.competition.takeIf { it.isNotBlank() },
                                submission.language?.let(::languageName),
                            )
                        if (meta.isNotEmpty()) MockupCaption(meta.joinToString(" · "))
                        submission.submittedAt?.let { MockupCaption(it) }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        VerdictMockup(
                            solutionStatus(submission),
                            submission.status == 1 && submission.verdict == 0,
                        )
                        val measurements =
                            listOfNotNull(
                                submission.timeMs?.let { "$it мс" },
                                submission.memoryKb?.let(::formatSolutionMemory),
                            )
                        if (measurements.isNotEmpty()) {
                            Text(
                                measurements.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Button(onClick = { onOpen(item) }, enabled = !busy) { Text("Открыть") }
                    }
                }
            }
        }
        if (onLoadMore != null)
            Button(onClick = onLoadMore, enabled = !busy) { Text("Показать ещё") }
    }
}

private fun solutionStatus(submission: Submission): String =
    if (submission.status == 1 && submission.verdict == 0) "Зачтено" else resultLabel(submission)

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
