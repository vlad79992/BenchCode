package org.codebench.composewebapp.ui.settings

import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.auth.AuthRepository
import org.codebench.composewebapp.data.settings.UserPreferencesRepository
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.preview.MiniProfileMockup
import org.codebench.composewebapp.ui.preview.ProfileScreen
import org.koin.compose.koinInject

@Composable
fun Settings() {
    TrackScreenView("/profile")
    val auth = koinInject<AuthRepository>()
    val preferences = koinInject<UserPreferencesRepository>()
    val backstack = LocalNavBackStack.current
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ProfileScreen(
        name = "Аккаунт BenchCode",
        onBack = { backstack.removeAt(backstack.lastIndex) },
        onSignOut = {
            signingOut = true
            error = null
            scope.launch {
                try {
                    preferences.clearTokens()
                    auth.clearSession()
                    backstack.add(AppRoute.Login)
                    while (backstack.size > 1) backstack.removeAt(0)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    error = "Не удалось выйти из аккаунта. Попробуйте ещё раз."
                } finally {
                    signingOut = false
                }
            }
        },
        signingOut = signingOut,
        error = error,
    )
}

@Preview(name = "Профиль — компьютер", widthDp = 1440, heightDp = 900)
@PreviewScreenSizes
@Composable
private fun SettingsPreview() {
    MiniProfileMockup()
}
