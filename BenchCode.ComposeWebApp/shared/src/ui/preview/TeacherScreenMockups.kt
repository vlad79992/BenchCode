package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.core.files.coverFilePicker
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.mockup_copy
import org.codebench.composewebapp.resources.mockup_cover
import org.codebench.composewebapp.resources.mockup_create_star
import org.codebench.composewebapp.ui.competition.SolutionCodeField
import org.codebench.composewebapp.ui.competition.starterCode
import org.jetbrains.compose.resources.painterResource

private const val competitions = "Мои соревнования"
private const val sprint = "C++: базовый спринт"
private val taskNames =
    listOf("Сумма диапазона", "Разворот массива", "Поиск элемента", "Числа Фибоначчи")

@Composable
internal fun TeacherCompetitionsMockup() {
    ScreenMockup {
        MockupTitle("Ваши соревнования", "Преподаватель / $competitions", "Создать соревнование")
        MockupPanel(Modifier.fillMaxWidth(), ScreenColors.selected, padding = 30) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MockupHeading("Организуйте практику по программированию")
                    Text("Создавайте задачи и анализируйте решения.")
                }
                BoxWithConstraints {
                    if (maxWidth >= 200.dp) ContestArtwork(Modifier.size(156.dp, 126.dp))
                }
            }
        }
        val statuses =
            listOf(
                "В процессе · 24 участника",
                "Черновик · 0 участников",
                "Завершено · 18 участников",
            )
        contestNames.forEachIndexed { index, name -> ContestMockupRow(name, statuses[index]) }
    }
}

@Composable
internal fun CreateCompetitionMockup() {
    ScreenMockup {
        MockupTitle("Создать соревнование", "$competitions / Создание")
        MockupColumns(
            left = {
                MockupHeading("Основная информация")
                MockupField("Название соревнования")
                MockupField("Описание")
                MockupField("Дата завершения", modifier = Modifier.fillMaxWidth(0.5f))
                LimitsMockup()
                MockupCaption("Код будет создан автоматически")
                var coverName by rememberSaveable { mutableStateOf<String?>(null) }
                var coverError by rememberSaveable { mutableStateOf<String?>(null) }
                val chooseCover =
                    coverFilePicker(
                        onSelected = {
                            coverName = it
                            coverError = null
                        },
                        onError = { coverError = it },
                    )
                MockupPanel(Modifier.fillMaxWidth(), ScreenColors.card) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painterResource(Res.drawable.mockup_cover),
                            null,
                            Modifier.size(32.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text("Добавить обложку", style = MaterialTheme.typography.titleMedium)
                            MockupCaption(coverError ?: coverName ?: "PNG или JPG · 1200 × 600")
                        }
                        FilledTonalButton(
                            onClick = { chooseCover?.invoke() },
                            enabled = chooseCover != null,
                        ) {
                            Text("Выбрать файл")
                        }
                    }
                }
                MockupButton("Сохранить черновик", tonal = true)
            },
            right = {
                MockupHeading("Задачи")
                MockupCaption("Добавьте задачи и тестовые данные.")
                MockupButton("Добавить задачу", action = "task-form")
                Spacer(Modifier.height(270.dp))
                MockupButton("Опубликовать")
            },
        )
    }
}

@Composable
internal fun TaskFormMockup() {
    ScreenMockup {
        MockupTitle("Добавить задачу", "$competitions / $sprint")
        MockupColumns(
            left = {
                MockupField("Название задачи")
                MockupField(
                    "Условие · Markdown",
                    "Опишите условие и формат входных данных…",
                    tall = true,
                )
                LimitsMockup()
                Text("Проверка: сравнение вывода / custom checker")
                Spacer(Modifier.height(32.dp))
                MockupButton("Сохранить задачу")
            },
            right = {
                MockupHeading("Тесты")
                Text("Публичный пример 01")
                MockupField("Входные данные", fileInput = true)
                MockupField("Ожидаемый вывод", fileInput = true)
                var hiddenTests by rememberSaveable { mutableIntStateOf(0) }
                repeat(hiddenTests) { index ->
                    Text("Скрытый тест ${index + 1}")
                    MockupField("Входные данные", fileInput = true)
                    MockupField("Ожидаемый вывод", fileInput = true)
                }
                androidx.compose.material3.Button(onClick = { hiddenTests++ }) {
                    Text("Добавить скрытый тест")
                }
                MockupCaption("Скрытые тесты недоступны студентам")
            },
        )
    }
}

@Composable
private fun LimitsMockup() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        MockupField("Лимит времени, мс", modifier = Modifier.weight(1f))
        MockupField("Лимит памяти, МБ", modifier = Modifier.weight(1f))
    }
}

@Composable
internal fun TeacherCompetitionMockup(contest: String = sprint) {
    ScreenMockup {
        MockupTitle(contest, "$competitions / Управление")
        val navigate = LocalMockupAction.current
        CopyCompetitionBanner(
            code = "CPP101",
            onLeaderboard = { navigate("management-leaderboard") },
            onEdit = { navigate("create") },
        )
        MockupHeading("Задачи")
        taskNames.forEachIndexed { index, name ->
            ContestMockupRow(
                name,
                "C++ · 1 с · 256 МБ",
                badge = listOf("C", "P", "A", "C")[index],
                action = "Решения",
                destination = "ranking",
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun CopyCompetitionBanner(code: String, onLeaderboard: () -> Unit, onEdit: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    var copied by remember(code) { mutableStateOf(false) }
    MockupPanel(Modifier.fillMaxWidth(), ScreenColors.selected) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Код: $code",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            copied = true
                        }
                    ) {
                        Icon(
                            painterResource(Res.drawable.mockup_copy),
                            if (copied) "Код скопирован" else "Копировать код соревнования",
                            tint = ScreenColors.purple,
                        )
                    }
                }
                MockupCaption(
                    if (copied) "Код скопирован · 24 участника · до 15 декабря, 18:00"
                    else "24 участника · до 15 декабря, 18:00"
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = onLeaderboard) {
                    Icon(
                        painterResource(Res.drawable.mockup_create_star),
                        null,
                        Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Таблица лидеров")
                }
                Button(onClick = onEdit) { Text("Редактировать") }
            }
        }
    }
}

@Composable
internal fun StudentCodeMockup() {
    ScreenMockup {
        MockupTitle("Дмитрий Иванов", "Участники / Сумма диапазона")
        MockupCaption("ИВТ01/246 · C++ · № 1042")
        MockupColumns(
            left = {
                MockupHeading("Исходный код")
                SolutionCodeField(
                    starterCode(0)
                        .replace(
                            "    return 0;",
                            "    long long a, b;\n    std::cin >> a >> b;\n    std::cout << (a + b) * (b - a + 1) / 2;\n    return 0;",
                        ),
                    language = 0,
                    onEdit = {},
                    modifier = Modifier.fillMaxWidth().height(460.dp),
                    label = "Исходный код",
                    readOnly = true,
                )
            },
            right = {
                MockupHeading("Результаты проверки")
                Text(
                    "Решение зачтено",
                    Modifier.fillMaxWidth()
                        .background(ScreenColors.selected, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                )
                listOf(
                        "Время: 18 мс",
                        "Память: 2,4 МБ",
                        "Тесты: 10 / 10",
                        "Отправлено: 25 ноября, 16:42",
                    )
                    .forEach { Text(it) }
                Spacer(Modifier.height(64.dp))
                MockupButton("Другие", action = "solutions")
                MockupButton("К списку студентов", action = "alphabetical")
            },
        )
    }
}

@PreviewScreenSizes
@Composable
private fun TeacherCompetitionsPreview() = TeacherCompetitionsMockup()

@PreviewScreenSizes @Composable private fun CreateCompetitionPreview() = CreateCompetitionMockup()

@PreviewScreenSizes @Composable private fun TaskFormPreview() = TaskFormMockup()

@PreviewScreenSizes @Composable private fun TeacherCompetitionPreview() = TeacherCompetitionMockup()

@PreviewScreenSizes @Composable private fun StudentCodePreview() = StudentCodeMockup()
