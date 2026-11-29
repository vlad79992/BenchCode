package org.codebench.composewebapp.ui.competition

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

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
