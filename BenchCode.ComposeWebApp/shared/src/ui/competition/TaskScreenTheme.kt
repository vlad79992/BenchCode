package org.codebench.composewebapp.ui.competition

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val taskLavender = Color(0xFFF4F3FB)
internal val acceptedResultBackground = Color(0xFFEAF7EE)
internal val acceptedResultTitle = Color(0xFF226548)

@Composable
internal fun TaskScreenTheme(content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val colors =
        remember(base) {
            base.copy(
                background = Color.White,
                surface = Color.White,
                surfaceContainerLow = taskLavender,
            )
        }
    MaterialTheme(colorScheme = colors, content = content)
}

@Preview(name = "Тема экрана задачи", widthDp = 360, showBackground = true)
@Composable
private fun TaskScreenThemePreview() {
    TaskScreenTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Text(
                "Редактор кода",
                Modifier.padding(24.dp),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}
