package org.codebench.composewebapp.ui.auth

import androidx.compose.runtime.Composable
import org.codebench.composewebapp.ui.auth.viewmodels.AuthField
import org.codebench.composewebapp.ui.auth.viewmodels.AuthState

@Composable
internal actual fun BrowserCredentialForm(
    mode: AuthFormMode,
    state: AuthState,
    registrationEmail: String?,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onRegister: (() -> Unit)?,
    nativeContent: @Composable () -> Unit,
) = nativeContent()
