package org.codebench.composewebapp

import androidx.compose.runtime.*
import org.codebench.composewebapp.di.appModule
import org.codebench.composewebapp.di.rememberPlatformModules
import org.codebench.composewebapp.ui.navigation.LocalGoalReached
import org.codebench.composewebapp.ui.navigation.LocalScreenView
import org.codebench.composewebapp.ui.navigation.NavigationRoot
import org.codebench.composewebapp.ui.preview.MockupTheme
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
@DevelopmentEntryPoint
fun App(
    requireLogin: Boolean = false,
    onScreenViewed: (String) -> Unit = {},
    onGoalReached: (String) -> Unit = {},
) {
    val platformModules = rememberPlatformModules()
    KoinApplication(
        configuration =
            koinConfiguration(
                declaration = {
                    modules(platformModules)
                    modules(appModule)
                }
            ),
        content = {
            MockupTheme {
                CompositionLocalProvider(
                    LocalScreenView provides onScreenViewed,
                    LocalGoalReached provides onGoalReached,
                ) {
                    NavigationRoot(requireLogin)
                }
            }
        },
    )
}
