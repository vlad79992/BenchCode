package org.codebench.composewebapp.data.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class RegisterRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
    val userName: String,
)

@Serializable
internal data class AuthSession(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
)

@Serializable
internal data class UserProfile(
    val id: String,
    val firstName: String? = null,
    val lastName: String? = null,
    val email: String? = null,
) {
    fun displayName(): String =
        listOfNotNull(firstName?.trim(), lastName?.trim())
            .filter(String::isNotBlank)
            .joinToString(" ")
}
