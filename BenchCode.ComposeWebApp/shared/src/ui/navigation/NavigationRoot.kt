package org.codebench.composewebapp.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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

    CompositionLocalProvider(LocalNavBackStack provides backstack) {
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
