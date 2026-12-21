package org.codebench.composewebapp.di

import org.codebench.composewebapp.data.auth.AuthRepository
import org.codebench.composewebapp.data.competition.CompetitionRepository
import org.codebench.composewebapp.data.settings.UserPreferencesRepository
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.ui.auth.LoginScreen
import org.codebench.composewebapp.ui.auth.RegistrationPasswordScreen
import org.codebench.composewebapp.ui.auth.RegistrationScreen
import org.codebench.composewebapp.ui.auth.viewmodels.AuthViewModel
import org.codebench.composewebapp.ui.auth.viewmodels.RegistrationDraft
import org.codebench.composewebapp.ui.competition.AllSubmissionsScreen
import org.codebench.composewebapp.ui.competition.CompetitionMainScreen
import org.codebench.composewebapp.ui.competition.CompetitionSelection
import org.codebench.composewebapp.ui.competition.TaskScreen
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionMainScreenViewModel
import org.codebench.composewebapp.ui.competition.viewmodels.CompetitionSelectionViewModel
import org.codebench.composewebapp.ui.competition.viewmodels.TaskViewModel
import org.codebench.composewebapp.ui.settings.Settings
import org.codebench.composewebapp.ui.theme.AppTheme
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

@OptIn(KoinExperimentalAPI::class)
val appModule = module {
    single { createPlatformHttpClient() }
    single { UserPreferencesRepository(dataStore = get()) }
    single { AuthRepository(get(), get()) }
    single { RegistrationDraft() }
    viewModel { AuthViewModel(get(), get()) }
    single { CompetitionRepository(get(), get()) }
    viewModel { CompetitionSelectionViewModel(get()) }
    viewModel { (competitionId: String) -> CompetitionMainScreenViewModel(competitionId, get()) }
    viewModel { (route: AppRoute.TaskDetails) ->
        TaskViewModel(route.competitionId, route.taskId, route.isOwner, get())
    }

    navigation<AppRoute.Login> {
        AppTheme { LoginScreen() }
    }

    navigation<AppRoute.LoginWithEmail> { route ->
        AppTheme { LoginScreen(route.email) }
    }

    navigation<AppRoute.Registration> {
        AppTheme { RegistrationScreen() }
    }

    navigation<AppRoute.RegistrationPassword> { profile ->
        AppTheme { RegistrationPasswordScreen(profile) }
    }

    navigation<AppRoute.TaskDetails> { route ->
        TaskScreen(route)
    }

    navigation<AppRoute.MySolutions> {
        val backstack = LocalNavBackStack.current
        AllSubmissionsScreen {
            backstack.removeAt(backstack.lastIndex)
        }
    }

    navigation<AppRoute.Settings> {
        Settings()
    }

    navigation<AppRoute.CompetitionSelection> {
        AppTheme { CompetitionSelection() }
    }

    navigation<AppRoute.CompetitionMainScreen> { route ->
        CompetitionMainScreen(competitionId = route.competitionId, isOwner = route.isOwner)
    }
}
