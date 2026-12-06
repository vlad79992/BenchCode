package org.codebench.composewebapp.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable data object Login : AppRoute

    @Serializable data class LoginWithEmail(val email: String) : AppRoute

    @Serializable data object Registration : AppRoute

    @Serializable
    data class RegistrationPassword(
        val firstName: String,
        val lastName: String,
        val email: String,
    ) : AppRoute

    @Serializable data object Settings : AppRoute

    @Serializable data object MySolutions : AppRoute

    @Serializable data object CompetitionSelection : AppRoute

    @Serializable
    data class CompetitionMainScreen(val competitionId: String, val isOwner: Boolean = false) : AppRoute

    @Serializable
    data class TaskDetails(
        val competitionId: String,
        val taskId: String,
        val isOwner: Boolean = false,
    ) : AppRoute
}
