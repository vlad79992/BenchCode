package org.codebench.composewebapp

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlin.js.ExperimentalWasmJsInterop
import kotlinx.browser.window
import org.codebench.composewebapp.ui.preview.MockupDemo

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val query = window.location.search.removePrefix("?").split('&')
    val demoRequested =
        window.location.hostname in setOf("localhost", "127.0.0.1", "[::1]") && "demo" in query
    ComposeViewport {
        if (demoRequested) {
            val screen = query.firstOrNull { it.startsWith("screen=") }?.substringAfter('=')
            val previewScreens = setOf("competition", "task", "demo-password", "task-form")
            MockupDemo(startScreen = screen?.takeIf { it in previewScreens } ?: "home")
        } else
            App(
                requireLogin = true,
                onScreenViewed = ::trackScreenView,
                onGoalReached = ::reachGoal,
            )
    }
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun trackScreenView(path: String): Unit = js("{ window.benchCodeTrackPage?.(path); }")

@OptIn(ExperimentalWasmJsInterop::class)
private fun reachGoal(goal: String): Unit = js("{ window.benchCodeReachGoal?.(goal); }")
