package org.codebench.composewebapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.preview.LocalMockupAction
import org.codebench.composewebapp.ui.preview.MockupDemo
import org.koin.compose.navigation3.koinEntryProvider
import org.koin.core.annotation.KoinExperimentalAPI

@OptIn(ExperimentalSerializationApi::class, KoinExperimentalAPI::class)
@Composable
fun NavigationRoot(requireLogin: Boolean) {
    val backstack =
        rememberNavBackStack(
            configuration =
                SavedStateConfiguration {
                    serializersModule = SerializersModule {
                        polymorphic(NavKey::class) {
                            subclassesOfSealed<AppRoute>()
                        }
                    }
                },
            if (requireLogin) AppRoute.Login else AppRoute.CompetitionSelection,
        )

    CompositionLocalProvider(
        LocalNavBackStack provides backstack,
        LocalMockupAction provides
            { action ->
                when (action) {
                    "profile" ->
                        if (backstack.lastOrNull() != AppRoute.Settings)
                            backstack.add(AppRoute.Settings)
                    "solutions" ->
                        if (backstack.lastOrNull() != AppRoute.MySolutions)
                            backstack.add(AppRoute.MySolutions)
                    "back" -> if (backstack.size > 1) backstack.removeAt(backstack.lastIndex)
                    "home" -> {
                        val home = backstack.indexOfLast { it == AppRoute.CompetitionSelection }
                        if (home >= 0)
                            while (backstack.lastIndex > home) backstack.removeAt(
                                backstack.lastIndex
                            )
                    }
                }
            },
    ) {
        NavDisplay(
            backStack = backstack,
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
            entryProvider = koinEntryProvider<NavKey>(),
        )
    }
}

@Preview(name = "Навигация — демонстрационный сценарий", widthDp = 1280, heightDp = 900)
@Composable
private fun NavigationRootPreview() {
    MockupDemo()
}
