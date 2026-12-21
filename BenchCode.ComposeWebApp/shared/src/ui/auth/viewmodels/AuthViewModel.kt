package org.codebench.composewebapp.ui.auth.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.auth.*
import org.codebench.composewebapp.navigation.AppRoute

internal enum class AuthField {
    FirstName,
    LastName,
    Email,
    Password,
    Confirmation,
}

internal data class AuthState(
    val fields: Map<AuthField, String> = emptyMap(),
    val errors: Map<AuthField, String> = emptyMap(),
    val message: String? = null,
    val submitting: Boolean = false,
    val authenticated: Boolean = false,
    val offerLogin: Boolean = false,
) {
    operator fun get(field: AuthField): String = fields[field].orEmpty()
}

internal class RegistrationDraft {
    var fields: Map<AuthField, String> = emptyMap()
}

internal class AuthViewModel(
    private val repository: AuthRepository,
    private val registrationDraft: RegistrationDraft,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AuthState(submitting = true))
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val authenticated = repository.restoreSession()
                mutableState.update {
                    it.copy(authenticated = authenticated, submitting = false)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                println("Auth session restore failed: $failure")
                mutableState.update { it.copy(submitting = false) }
            }
        }
    }

    fun edit(field: AuthField, value: String) {
        mutableState.update {
            it.copy(
                fields = it.fields + (field to value),
                errors = it.errors - field,
                message = null,
                offerLogin = false,
            )
        }
    }

    fun restoreRegistrationDraft() {
        mutableState.update { it.copy(fields = registrationDraft.fields + it.fields) }
    }

    fun editRegistrationProfile(field: AuthField, value: String) {
        when (field) {
            AuthField.FirstName,
            AuthField.LastName,
            AuthField.Email ->
                registrationDraft.fields = registrationDraft.fields + (field to value)
            AuthField.Password,
            AuthField.Confirmation -> Unit
        }
        edit(field, value)
    }

    fun prefillEmail(email: String) {
        mutableState.update { state ->
            if (AuthField.Email in state.fields) state
            else state.copy(fields = state.fields + (AuthField.Email to email))
        }
    }

    fun validateProfile(): Boolean {
        val current = state.value
        val errors = buildMap {
            if (current[AuthField.FirstName].isBlank()) put(AuthField.FirstName, "Введите имя")
            if (current[AuthField.LastName].isBlank()) put(AuthField.LastName, "Введите фамилию")
            emailError(current[AuthField.Email])?.let { put(AuthField.Email, it) }
        }
        mutableState.update { it.copy(errors = errors, message = null) }
        return errors.isEmpty()
    }

    fun login() {
        val current = state.value
        val email = current[AuthField.Email].trim()
        val password = current[AuthField.Password]
        val errors = buildMap {
            emailError(email)?.let { put(AuthField.Email, it) }
            passwordError(password)?.let { put(AuthField.Password, it) }
        }
        submit(errors) { repository.login(email, password) }
    }

    fun register(profile: AppRoute.RegistrationPassword) {
        val current = state.value
        val password = current[AuthField.Password]
        val errors = buildMap {
            registrationPasswordError(password)?.let { put(AuthField.Password, it) }
            val confirmation = current[AuthField.Confirmation]
            if (confirmation.isEmpty()) {
                put(AuthField.Confirmation, "Повторите пароль.")
            } else if (password != confirmation) {
                put(AuthField.Confirmation, "Пароли не совпадают. Введите тот же пароль ещё раз.")
            }
        }
        submit(errors) {
            repository.register(
                RegisterRequest(
                    firstName = profile.firstName,
                    lastName = profile.lastName,
                    email = profile.email,
                    password = password,
                    userName = profile.email,
                )
            )
        }
    }

    private fun submit(errors: Map<AuthField, String>, action: suspend () -> Unit) {
        if (state.value.submitting || state.value.authenticated) return
        mutableState.update {
            it.copy(
                errors = errors,
                message = null,
                offerLogin = false,
                submitting = errors.isEmpty(),
            )
        }
        if (errors.isNotEmpty()) return
        viewModelScope.launch {
            try {
                action()
                registrationDraft.fields = emptyMap()
                mutableState.value = AuthState(authenticated = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: AuthFailure) {
                mutableState.update {
                    it.copy(message = failure.message, offerLogin = failure.offerLogin)
                }
            } catch (failure: Exception) {
                println("Auth operation failed: $failure")
                mutableState.update {
                    it.copy(message = "Не удалось связаться с сервером. Попробуйте ещё раз")
                }
            } finally {
                mutableState.update { it.copy(submitting = false) }
            }
        }
    }
}
