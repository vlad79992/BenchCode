package org.codebench.composewebapp.data.auth

import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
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
import kotlinx.serialization.json.JsonPrimitive
import org.codebench.composewebapp.core.config.getBaseUrl

internal class AuthFailure(message: String, val offerLogin: Boolean = false) : Exception(message)

internal class AuthRepository(private val client: HttpClient) {
    private val json = Json { ignoreUnknownKeys = true }
    var session: AuthSession? = null
        private set

    fun clearSession() {
        session = null
    }

    suspend fun login(email: String, password: String) {
        val response =
            client.submitForm(
                url = "${getBaseUrl()}/auth/authorization/token",
                formParameters =
                    parameters {
                        append("grant_type", "password")
                        append("client_id", "compose-web-app")
                        append("scope", "benchcode-api")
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
        session = json.decodeFromString<AuthSession>(response.bodyAsText())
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
