package org.codebench.composewebapp.data.auth

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import org.codebench.composewebapp.core.config.getBaseUrl
import org.codebench.composewebapp.data.settings.UserPreferencesRepository

internal class AuthFailure(message: String, val offerLogin: Boolean = false) : Exception(message)

internal class AuthRepository(
    private val client: HttpClient,
    private val preferences: UserPreferencesRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val refreshMutex = Mutex()
    var session: AuthSession? = null
        private set

    suspend fun restoreSession(): Boolean {
        val accessToken =
            preferences.accessTokenFlow.first()?.takeIf(String::isNotBlank) ?: return false
        val refreshToken = preferences.refreshTokenFlow.first()
        session = AuthSession(accessToken, refreshToken)
        return true
    }

    suspend fun login(email: String, password: String) {
        val response =
            client.submitForm(
                url = "${getBaseUrl()}/auth/authorization/token",
                formParameters =
                    parameters {
                        append("grant_type", "password")
                        append("client_id", "compose-web-app")
                        append("scope", "benchcode-api offline_access")
                        append("username", email)
                        append("login_by_email", "true")
                        append("password", password)
                    },
            )
        if (!response.status.isSuccess()) {
            val message =
                if (response.status.value in 400..401) {
                    "Не удалось войти. Проверьте электронный адрес и пароль."
                } else {
                    "Не удалось войти. Попробуйте ещё раз"
                }
            throw AuthFailure(message)
        }
        saveSession(json.decodeFromString(response.bodyAsText()))
    }

    suspend fun currentUser(): UserProfile {
        val token = session?.accessToken ?: error("Войдите в BenchCode заново")
        suspend fun send(accessToken: String) =
            client.get("${getBaseUrl()}/auth/users/me") { bearerAuth(accessToken) }

        var response = send(token)
        if (response.status.value == 401) {
            refreshAccessToken(token)?.let { response = send(it) }
        }
        if (!response.status.isSuccess()) error("Не удалось загрузить профиль.")
        return json.decodeFromString(response.bodyAsText())
    }

    suspend fun profilesByIds(userIds: List<String>): List<UserProfile> {
        if (userIds.isEmpty()) return emptyList()
        val currentToken = session?.accessToken ?: error("Войдите в BenchCode заново")

        suspend fun send(accessToken: String) =
            client.post("${getBaseUrl()}/auth/users/profiles/by-ids") {
                bearerAuth(accessToken)
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(UserProfilesByIdsRequest(userIds)))
            }

        var response = send(currentToken)
        if (response.status.value == 401) {
            val refreshedToken = refreshAccessToken(currentToken)
                ?: throw AuthFailure("Сессия закончилась. Войдите заново")
            response = send(refreshedToken)
        }

        if (!response.status.isSuccess())
            throw AuthFailure("Не удалось загрузить имена участников.")

        return json.decodeFromString(response.bodyAsText())
    }

    suspend fun refreshAccessToken(expiredAccessToken: String): String? = refreshMutex.withLock {
        val current = session ?: return@withLock null
        if (current.accessToken != expiredAccessToken) return@withLock current.accessToken

        val refreshToken = current.refreshToken ?: preferences.refreshTokenFlow.first()
        if (refreshToken.isNullOrBlank()) {
            clearSession()
            return@withLock null
        }

        val response =
            client.submitForm(
                url = "${getBaseUrl()}/auth/authorization/token",
                formParameters =
                    parameters {
                        append("grant_type", "refresh_token")
                        append("client_id", "compose-web-app")
                        append("refresh_token", refreshToken)
                    },
            )
        if (!response.status.isSuccess()) {
            clearSession()
            return@withLock null
        }

        val refreshed = json.decodeFromString<AuthSession>(response.bodyAsText())
        val session = refreshed.copy(refreshToken = refreshed.refreshToken ?: refreshToken)
        saveSession(session)
        session.accessToken
    }

    private suspend fun saveSession(session: AuthSession) {
        preferences.saveTokens(session.accessToken, session.refreshToken)
        this.session = session
    }

    suspend fun clearSession() {
        session = null
        preferences.clearTokens()
    }

    suspend fun register(request: RegisterRequest) {
        val response =
            client.post("${getBaseUrl()}/auth/users/register") {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(request))
            }
        when (response.status.value) {
            201 ->
                try {
                    login(request.email, request.password)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    throw AuthFailure(
                        "Аккаунт создан, но автоматический вход не удался. Войдите с тем же адресом.",
                        offerLogin = true,
                    )
                }
            409 ->
                throw AuthFailure(
                    "Не удалось завершить регистрацию. Если вы уже регистрировались, попробуйте войти с этим адресом.",
                    offerLogin = true,
                )
            400 -> throw AuthFailure(registrationError(response.bodyAsText()))
            else -> throw AuthFailure("Не удалось зарегистрироваться. Попробуйте ещё раз")
        }
    }
}

@Serializable
private data class UserProfilesByIdsRequest(val userIds: List<String>)

internal fun registrationError(body: String): String {
    val errors = runCatching {
        (Json.parseToJsonElement(body) as? JsonObject)?.get("errors")
    }
        .getOrNull()
    val descriptions =
        when (errors) {
            is JsonObject ->
                errors.entries.flatMap { (key, messages) ->
                    val localized =
                        when (key) {
                            "PasswordTooShort" -> "Пароль должен содержать не менее 8 символов."
                            "PasswordRequiresUpper" -> "Добавьте заглавную латинскую букву."
                            "PasswordRequiresLower" -> "Добавьте строчную латинскую букву."
                            "PasswordRequiresDigit" -> "Добавьте цифру."
                            "PasswordRequiresNonAlphanumeric" -> "Добавьте спецсимвол."
                            else -> null
                        }
                    if (localized != null) listOf(localized)
                    else
                        (messages as? JsonArray).orEmpty().mapNotNull {
                            (it as? JsonPrimitive)?.takeIf { value -> value.isString }?.content
                        }
                }
            is JsonArray ->
                errors.mapNotNull {
                    (it as? JsonPrimitive)?.takeIf { value -> value.isString }?.content
                }
            else -> emptyList()
        }
    return descriptions
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" ")
        .ifBlank {
            "Не удалось зарегистрироваться. Вернитесь к предыдущему шагу и проверьте введённые данные."
        }
}
