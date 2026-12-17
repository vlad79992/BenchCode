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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    onBack: (() -> Unit)?,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 640.dp
        var profileExpanded by remember { mutableStateOf(false) }
        val profile = LocalAccountMenu.current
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
                Box {
                    Row(
                        Modifier.semantics { contentDescription = "Меню аккаунта" }
                            .clickable(role = Role.Button, onClickLabel = "Открыть меню аккаунта") {
                                profileExpanded = true
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProfileBadge(profile.name)
                        Image(
                            painterResource(Res.drawable.mockup_account_arrow),
                            null,
                            Modifier.size(20.dp),
                        )
                    }
                    ProfileMenu(profileExpanded, onClose = { profileExpanded = false })
                }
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
private fun ProfileMenu(expanded: Boolean, onClose: () -> Unit) {
    val profile = LocalAccountMenu.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onClose,
        modifier = Modifier.widthIn(min = 220.dp, max = 272.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(profile.name ?: "Аккаунт BenchCode", fontWeight = FontWeight.Bold)
            profile.email?.let { MockupCaption(it) }
            profile.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        profile.onSignOut?.let { signOut ->
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Выйти из аккаунта", color = ScreenColors.negativeText) },
                enabled = !profile.signingOut,
                onClick = signOut,
            )
        }
    }
}

internal data class AccountMenuState(
    val name: String? = null,
    val email: String? = null,
    val onSignOut: (() -> Unit)? = null,
    val signingOut: Boolean = false,
    val error: String? = null,
)

internal val LocalAccountMenu = staticCompositionLocalOf { AccountMenuState() }

@Preview(name = "Шапка BenchCode", widthDp = 960, heightDp = 240, showBackground = true)
@Composable
private fun AppTopBarPreview() {
    MockupTheme { AppTopBar(false, false, null) }
}
