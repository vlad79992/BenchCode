package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.data.competition.Submission

@Composable
internal fun TaskSubmissionsScreen(
    title: String?,
    submissions: List<Submission>?,
    selected: Submission?,
    busy: Boolean,
    error: String?,
    hasMore: Boolean,
    onBack: () -> Unit,
    onOpen: (Submission) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val backLabel =
        when {
            selected != null -> "К списку решений"
            title == null -> "К соревнованиям"
            else -> "К задаче"
        }
    CompetitionPage("Соревнования", backLabel, onBack) {
        Text(
            if (selected == null) "Мои решения" else title ?: "Решение №${selected.id}",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        if (error != null) CompetitionError(error, onRetry)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (selected == null) {
            title?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (submissions?.isEmpty() == true) {
                Text(
                    if (title == null) "У вас пока нет отправленных решений."
                    else "По этой задаче пока нет отправленных решений."
                )
            }
            submissions.orEmpty().forEach { submission ->
                SubmissionCard(submission) {
                    Button(onClick = { onOpen(submission) }, enabled = !busy) {
                        Text("Открыть")
                    }
                }
            }
            if (hasMore)
                OutlinedButton(onClick = onLoadMore, enabled = !busy) {
                    Text("Показать ещё")
                }
        } else {
            Text(
                listOfNotNull(
                        "Отправка №${selected.id}",
                        selected.language?.let(::languageName),
                        selected.competitionId,
                    )
                    .joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SolutionReviewContent(selected, "К списку решений", onBack)
        }
    }
}

@Composable
private fun SubmissionCard(submission: Submission, action: @Composable () -> Unit) {
    OutlinedCard(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color(0xFFDFDDED)),
        colors = CardDefaults.outlinedCardColors(containerColor = Color(0xFFF6F5FC)),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(24.dp)) {
            val wide = maxWidth >= 730.dp
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.widthIn(min = 180.dp)
                        .then(if (wide) Modifier.weight(2.6f) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "Отправка №${submission.id}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    submission.displayName?.takeIf(String::isNotBlank)?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                    submission.language?.let {
                        Text(languageName(it), style = MaterialTheme.typography.bodyMedium)
                    }
                    submission.submittedAt?.let {
                        Text(
                            it.replace('T', ' ').take(16),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                SubmissionVerdict(submission)
                Column(
                    if (wide) Modifier.weight(1f) else Modifier,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    testCount(submission)?.let { Text(it) }
                    val details = measurements(submission)
                    if (details.isNotEmpty())
                        Text(
                            details.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                        )
                }
                action()
            }
        }
    }
}

@Composable
internal fun SolutionReviewContent(submission: Submission, backLabel: String, onBack: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 760.dp
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            maxItemsInEachRow = if (wide) 2 else 1,
        ) {
            OutlinedCard(
                if (wide) Modifier.weight(1.6f) else Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        "Исходный код",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    val code = submission.code
                    if (!code.isNullOrBlank()) {
                        SolutionCodeField(
                            code,
                            language = submission.language,
                            onEdit = {},
                            modifier = Modifier.fillMaxWidth().height(460.dp),
                            label = "Исходный код",
                            readOnly = true,
                        )
                    } else Text("Исходный код недоступен.")
                }
            }
            OutlinedCard(
                if (wide) Modifier.weight(1f) else Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        "Результаты проверки",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    SubmissionVerdict(submission)
                    testCount(submission)?.let { Text(it) }
                    val details = measurements(submission)
                    if (details.isNotEmpty()) Text(details.joinToString(" · "))
                    submission.submittedAt?.let {
                        Text("Отправлено: ${it.replace('T', ' ').take(16)}")
                    }
                    submission.compilerOutput?.takeIf(String::isNotBlank)?.let {
                        Text("Сообщение компилятора", fontWeight = FontWeight.SemiBold)
                        Text(it, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    }
                    Button(onClick = onBack) { Text(backLabel) }
                }
            }
        }
    }
}

@Composable
private fun SubmissionVerdict(submission: Submission) {
    val accepted = submission.status == 1 && submission.verdict == 0
    val error =
        submission.status == 2 ||
            (submission.status == 1 && submission.verdict != null && !accepted)
    val color =
        when {
            accepted -> Color(0xFFDDF1E6)
            error -> Color(0xFFFBE7E9)
            else -> Color(0xFFEAE7F8)
        }
    val ink =
        when {
            accepted -> Color(0xFF17623D)
            error -> Color(0xFF8D293A)
            else -> Color(0xFF45347E)
        }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = color, contentColor = ink) {
        Text(
            if (accepted) "Зачтено" else resultLabel(submission),
            Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun testCount(submission: Submission): String? =
    when {
        submission.testResults.isNotEmpty() ->
            "${submission.testResults.count { it.verdict == 0 }} из ${submission.testResults.size} тестов"
        submission.verdict == 2 -> "Тесты не запускались"
        else -> null
    }

private fun measurements(submission: Submission): List<String> =
    listOfNotNull(
        submission.timeMs?.let { "$it мс" },
        submission.memoryKb?.let { kb ->
            val tenths = (kb.toLong() * 10 + 512) / 1024
            if (tenths < 10) "$kb КБ" else "${tenths / 10},${tenths % 10} МБ"
        },
    )

@Preview(name = "Мои решения — десктоп", widthDp = 1280, heightDp = 860)
@PreviewScreenSizes
@Composable
private fun TaskSubmissionsPreview() {
    MaterialTheme {
        TaskSubmissionsScreen(
            "Сумма диапазона",
            listOf(
                Submission("3", 1, verdict = 0, language = 0, timeMs = 18, memoryKb = 2458),
                Submission("2", 1, verdict = 1, language = 0),
            ),
            null,
            false,
            null,
            false,
            {},
            {},
            {},
            {},
        )
    }
}
