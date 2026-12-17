package org.codebench.composewebapp.ui.settings

import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.competition.components.LocalAccountMenu
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.preview.MiniProfileMockup
import org.codebench.composewebapp.ui.preview.ProfileScreen

@Composable
fun Settings() {
    TrackScreenView("/profile")
    val account = LocalAccountMenu.current
    val backstack = LocalNavBackStack.current
    ProfileScreen(
        name = account.name ?: "Аккаунт BenchCode",
        email = account.email,
        onBack = { backstack.removeAt(backstack.lastIndex) },
        onSignOut = account.onSignOut,
        signingOut = account.signingOut,
        error = account.error,
    )
}

@Preview(name = "Профиль — компьютер", widthDp = 1440, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun SettingsPreview() {
    MiniProfileMockup()
}
