package org.codebench.composewebapp.ui.auth

import androidx.compose.runtime.Composable
import org.codebench.composewebapp.ui.auth.viewmodels.AuthField
import org.codebench.composewebapp.ui.auth.viewmodels.AuthState

internal enum class AuthFormMode {
    Login,
    Profile,
    NewPassword,
}

@Composable
internal expect fun BrowserCredentialForm(
    mode: AuthFormMode,
    state: AuthState,
    registrationEmail: String? = null,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onRegister: (() -> Unit)? = null,
    nativeContent: @Composable () -> Unit,
)
