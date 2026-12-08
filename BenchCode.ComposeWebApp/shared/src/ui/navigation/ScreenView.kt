package org.codebench.composewebapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalGoalReached = staticCompositionLocalOf<(String) -> Unit> { {} }

internal val LocalScreenView = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable
internal fun TrackScreenView(path: String, screenKey: Any = path) {
    val report = LocalScreenView.current
    LaunchedEffect(path, screenKey, report) { report(path) }
}
