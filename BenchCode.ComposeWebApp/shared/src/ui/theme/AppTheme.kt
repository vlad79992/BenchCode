package org.codebench.composewebapp.ui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.manrope
import org.jetbrains.compose.resources.Font

private val appColors =
    lightColorScheme(
        primary = Color(0xFF5046C8),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE8E7FF),
        onPrimaryContainer = Color(0xFF56566E),
        background = Color.White,
        onBackground = Color(0xFF22223A),
        surface = Color.White,
        onSurface = Color(0xFF22223A),
        surfaceContainerLow = Color(0xFFF4F3F9),
        outline = Color(0xFF79747E),
        error = Color(0xFFB3261E),
    )

@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    val manrope = FontFamily(Font(Res.font.manrope))
    val defaults = Typography()
    val typography =
        defaults.copy(
            headlineLarge = defaults.headlineLarge.copy(fontFamily = manrope),
            headlineSmall = defaults.headlineSmall.copy(fontFamily = manrope),
            titleMedium = defaults.titleMedium.copy(fontFamily = manrope),
            bodyLarge = defaults.bodyLarge.copy(fontFamily = manrope),
            bodyMedium = defaults.bodyMedium.copy(fontFamily = manrope),
            bodySmall = defaults.bodySmall.copy(fontFamily = manrope),
            labelLarge = defaults.labelLarge.copy(fontFamily = manrope),
            labelMedium = defaults.labelMedium.copy(fontFamily = manrope),
            labelSmall = defaults.labelSmall.copy(fontFamily = manrope),
        )
    MaterialTheme(colorScheme = appColors, typography = typography, content = content)
}

@Preview(name = "Тема BenchCode", widthDp = 420, showBackground = true)
@Composable
private fun AppThemePreview() {
    AppTheme {
        Surface {
            Column(Modifier.padding(24.dp)) {
                Text("BenchCode", style = MaterialTheme.typography.headlineSmall)
                Button(onClick = {}) { Text("Открыть") }
            }
        }
    }
}
