package org.codebench.composewebapp

import androidx.compose.runtime.*
import org.codebench.composewebapp.di.appModule
import org.codebench.composewebapp.di.rememberPlatformModules
import org.codebench.composewebapp.ui.navigation.NavigationRoot
import org.codebench.composewebapp.ui.preview.MockupTheme
import org.jetbrains.compose.reload.DevelopmentEntryPoint
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
@DevelopmentEntryPoint
fun App(requireLogin: Boolean = false) {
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
                NavigationRoot(requireLogin)
            }
        },
    )
}
