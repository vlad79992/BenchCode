package org.codebench.composewebapp.data.auth

private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

internal fun emailError(email: String): String? =
    when {
        email.isBlank() -> "Введите электронный адрес."
        !emailPattern.matches(email.trim()) ->
            "Введите электронный адрес в формате name@example.com."
        else -> null
    }

internal fun passwordError(password: String): String? =
    if (password.isEmpty()) "Введите пароль." else null

internal const val registrationPasswordRequirements =
    "Не менее 8 символов, заглавная и строчная латинские буквы, цифра и спецсимвол."

internal fun registrationPasswordError(password: String): String? {
    if (password.isEmpty()) return "Придумайте пароль. $registrationPasswordRequirements"
    val missing = buildList {
        if (password.length < 8) add("Введите не менее 8 символов.")
        if (password.none { it in 'A'..'Z' }) add("Добавьте заглавную латинскую букву.")
        if (password.none { it in 'a'..'z' }) add("Добавьте строчную латинскую букву.")
        if (password.none { it in '0'..'9' }) add("Добавьте цифру.")
        if (password.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' })
            add("Добавьте спецсимвол.")
    }
    return missing.joinToString(" ").ifEmpty { null }
}
