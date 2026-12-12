package org.codebench.composewebapp.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.core.files.codeFilePicker
import org.codebench.composewebapp.resources.Res
import org.codebench.composewebapp.resources.manrope
import org.codebench.composewebapp.resources.mockup_attach
import org.codebench.composewebapp.ui.competition.components.AppTopBar
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource

internal val LocalMockupCanGoBack = staticCompositionLocalOf { false }
internal val LocalMockupHasResults = staticCompositionLocalOf { false }
internal val LocalMockupAction = staticCompositionLocalOf<(String) -> Unit> { {} }

internal object ScreenColors {
    val ink = Color(0xFF22223A)
    val muted = Color(0xFF626276)
    val purple = Color(0xFF5046C8)
    val selected = Color(0xFFD8D5FC)
    val navigation = Color(0xFFE8E7FF)
    val hero = Color(0xFFECEBFF)
    val card = Color(0xFFF4F3FB)
    val border = Color(0xFFDFDDED)
    val positive = Color(0xFFD9F1E2)
    val positiveText = Color(0xFF226548)
    val negative = Color(0xFFFBE3E3)
    val negativeText = Color(0xFF9C2626)
    val tableDivider = Color(0xFFD5D0E5)
    val medalGold = Color(0xFF93600B)
    val medalSilver = Color(0xFF636D82)
    val medalBronze = Color(0xFF96552E)
    val pendingText = Color(0xFF794D12)
    val peach = Color(0xFFFFE0C4)
    val mint = Color(0xFFD9F1DC)
    val profile = Color(0xFFFFBE85)
    val podium = listOf(Color(0xFFF4AD77), Color(0xFFF7BE8F), Color(0xFFED9B66), Color(0xFFDB8757))
}

@Composable
internal fun MockupTheme(content: @Composable () -> Unit) {
    val font = FontFamily(Font(Res.font.manrope))
    val typography = Typography()
    MaterialTheme(
        colorScheme =
            lightColorScheme(
                primary = ScreenColors.purple,
                primaryContainer = ScreenColors.navigation,
                onPrimaryContainer = ScreenColors.purple,
                surface = Color.White,
                onSurface = ScreenColors.ink,
                onSurfaceVariant = ScreenColors.muted,
                outline = ScreenColors.border,
            ),
        typography =
            typography.copy(
                headlineLarge = typography.headlineLarge.copy(fontFamily = font),
                titleLarge = typography.titleLarge.copy(fontFamily = font),
                titleMedium = typography.titleMedium.copy(fontFamily = font),
                bodyLarge = typography.bodyLarge.copy(fontFamily = font),
                bodyMedium = typography.bodyMedium.copy(fontFamily = font),
                bodySmall = typography.bodySmall.copy(fontFamily = font),
                labelLarge = typography.labelLarge.copy(fontFamily = font),
            ),
        content = content,
    )
}

@Composable
internal fun ScreenMockup(
    solutions: Boolean = false,
    homeMode: Boolean? = null,
    onBack: (() -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit,
) {
    MockupTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                AppTopBar(solutions, homeMode, onBack)
                HorizontalDivider(color = ScreenColors.border)
                BoxWithConstraints(
                    Modifier.fillMaxWidth()
                        .weight(1f)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .padding(
                                horizontal = if (maxWidth >= 900.dp) 64.dp else 20.dp,
                                vertical = if (maxWidth < 640.dp) 16.dp else 28.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        content = body,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ProfileBadge(name: String? = null) {
    val initials =
        name.orEmpty().split(' ').filter(String::isNotBlank).take(2).joinToString("") {
            it.take(1).uppercase()
        }
    Box(
        Modifier.size(44.dp).background(ScreenColors.profile, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(initials.ifBlank { "БК" }, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun MockupTitle(
    title: String,
    breadcrumb: String? = null,
    action: String? = null,
    destination: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        breadcrumb?.let { MockupCaption(it) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            action?.let { MockupButton(it, action = destination ?: it) }
        }
    }
}

@Composable
internal fun MockupCaption(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = ScreenColors.muted)
}

@Composable
internal fun MockupButton(text: String, tonal: Boolean = false, action: String = text) {
    MockupPill(
        text,
        if (tonal) ScreenColors.navigation else ScreenColors.purple,
        if (tonal) ScreenColors.purple else Color.White,
        action,
    )
}

@Composable
internal fun MockupPill(
    text: String,
    fill: Color,
    textColor: Color = ScreenColors.ink,
    action: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val navigate = LocalMockupAction.current
    val callback = onClick ?: action?.let { { navigate(it) } }
    val click =
        if (callback == null) Modifier
        else Modifier.clickable(role = Role.Button, onClick = callback)
    Box(
        Modifier.clip(CircleShape)
            .background(fill)
            .then(click)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(text, color = textColor, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun MockupPanel(
    modifier: Modifier = Modifier,
    fill: Color = Color.White,
    padding: Int = 24,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .background(fill, shape)
            .border(1.dp, ScreenColors.border, shape)
            .padding(padding.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

@Composable
internal fun MockupColumns(
    left: @Composable ColumnScope.() -> Unit,
    right: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 760.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                MockupPanel(Modifier.weight(1.6f), content = left)
                MockupPanel(Modifier.weight(1f), content = right)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MockupPanel(Modifier.fillMaxWidth(), content = left)
                MockupPanel(Modifier.fillMaxWidth(), content = right)
            }
        }
    }
}

@Composable
internal fun MockupField(
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    tall: Boolean = false,
    fileInput: Boolean = false,
) {
    var value by rememberSaveable { mutableStateOf("") }
    var fileError by remember { mutableStateOf<String?>(null) }
    val chooseFile =
        if (fileInput) {
            codeFilePicker(
                onRead = {
                    value = it
                    fileError = null
                },
                onError = { fileError = it },
            )
        } else null
    OutlinedTextField(
        value,
        onValueChange = { value = it },
        modifier =
            modifier
                .then(if (modifier == Modifier) Modifier.fillMaxWidth() else Modifier)
                .height(if (tall) 220.dp else 60.dp),
        label = { Text(label) },
        placeholder =
            if (placeholder.isBlank()) null
            else {
                { Text(placeholder) }
            },
        singleLine = !tall,
        trailingIcon =
            chooseFile?.let { open ->
                {
                    IconButton(onClick = open) {
                        Icon(painterResource(Res.drawable.mockup_attach), "Прикрепить файл")
                    }
                }
            },
        supportingText =
            fileError?.let { error -> { Text(error, color = MaterialTheme.colorScheme.error) } },
    )
}

@Composable
internal fun MockupHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Preview(name = "Компоненты демо", widthDp = 1000, heightDp = 500)
@Composable
private fun ScreenMockupComponentsPreview() {
    ScreenMockup(homeMode = false) {
        MockupTitle("Мои соревнования")
        MockupPanel(Modifier.fillMaxWidth()) {
            MockupCaption("Управление соревнованием")
            MockupButton("Открыть")
        }
    }
}
