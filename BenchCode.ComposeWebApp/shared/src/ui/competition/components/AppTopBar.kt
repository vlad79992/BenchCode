package org.codebench.composewebapp.ui.competition.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.codebench.composewebapp.resources.*
import org.codebench.composewebapp.ui.preview.*
import org.jetbrains.compose.resources.painterResource

@Composable
internal fun AppTopBar(
    solutions: Boolean,
    homeMode: Boolean?,
    onOpenSettings: (() -> Unit)?,
    onBack: (() -> Unit)?,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 640.dp
        var profileExpanded by remember { mutableStateOf(false) }
        Column {
            Row(
                Modifier.fillMaxWidth()
                    .height(if (compact) 60.dp else 76.dp)
                    .padding(horizontal = if (compact) 12.dp else 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
            ) {
                val goHome = LocalMockupAction.current
                if (onBack != null || LocalMockupCanGoBack.current) {
                    IconButton(onClick = onBack ?: { goHome("back") }) {
                        Icon(
                            painterResource(Res.drawable.mockup_back),
                            "Предыдущий экран",
                        )
                    }
                }
                Row(
                    Modifier.clickable(
                        role = Role.Button,
                        onClickLabel = "На главную",
                    ) {
                        onBack?.invoke()
                        goHome("home")
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp),
                ) {
                    Image(
                        painterResource(Res.drawable.auth_benchcube),
                        null,
                        Modifier.size(if (compact) 32.dp else 42.dp),
                    )
                    Text(
                        "BenchCode",
                        style =
                            if (compact) MaterialTheme.typography.titleMedium
                            else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!compact && homeMode != null) {
                    MockupTabs("Участвую", "Организую", homeMode)
                    Spacer(Modifier.weight(1f))
                }
                IconButton(onClick = { goHome("solutions") }) {
                    Box {
                        Icon(
                            painterResource(Res.drawable.mockup_notebook),
                            "Мои решения",
                        )
                        if (LocalMockupHasResults.current && !solutions) {
                            Box(
                                Modifier.align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .background(
                                        ScreenColors.negativeText,
                                        RoundedCornerShape(50),
                                    )
                            )
                        }
                    }
                }
                Row(
                    Modifier.clickable(role = Role.Button, onClickLabel = "Открыть профиль") {
                        profileExpanded = !profileExpanded
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProfileBadge()
                    Image(
                        painterResource(Res.drawable.mockup_account_arrow),
                        null,
                        Modifier.size(20.dp),
                    )
                }
            }
            if (profileExpanded) {
                ProfileMenu(
                    modifier =
                        Modifier.align(Alignment.End)
                            .padding(end = if (compact) 12.dp else 24.dp, bottom = 8.dp),
                    onOpenSettings = onOpenSettings,
                    onClose = { profileExpanded = false },
                )
            }
            if (compact && homeMode != null) {
                Box(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MockupTabs("Участвую", "Организую", homeMode)
                }
            }
        }
    }
}

@Composable
private fun ProfileMenu(
    modifier: Modifier,
    onOpenSettings: (() -> Unit)?,
    onClose: () -> Unit,
) {
    val navigate = LocalMockupAction.current
    Surface(
        modifier = modifier.widthIn(max = 260.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = ScreenColors.card,
        border = androidx.compose.foundation.BorderStroke(1.dp, ScreenColors.border),
    ) {
        Column {
            if (onOpenSettings == null) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Имя Фамилия", fontWeight = FontWeight.Bold)
                    MockupCaption("user@mail.ru")
                }
                HorizontalDivider()
            }
            DropdownMenuItem(
                text = { Text("Мои решения") },
                onClick = {
                    onClose()
                    navigate("solutions")
                },
            )
            DropdownMenuItem(
                text = { Text("Профиль") },
                onClick = {
                    onClose()
                    if (onOpenSettings == null) navigate("profile") else onOpenSettings()
                },
            )
        }
    }
}

@Preview(name = "Шапка BenchCode", widthDp = 960, heightDp = 240, showBackground = true)
@Composable
private fun AppTopBarPreview() {
    MockupTheme { AppTopBar(false, false, null, null) }
}
