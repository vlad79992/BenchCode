package org.codebench.composewebapp.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.codebench.composewebapp.data.auth.registrationPasswordRequirements
import org.codebench.composewebapp.navigation.AppRoute
import org.codebench.composewebapp.navigation.LocalNavBackStack
import org.codebench.composewebapp.resources.*
import org.codebench.composewebapp.ui.auth.viewmodels.AuthField
import org.codebench.composewebapp.ui.auth.viewmodels.AuthState
import org.codebench.composewebapp.ui.auth.viewmodels.AuthViewModel
import org.codebench.composewebapp.ui.navigation.TrackScreenView
import org.codebench.composewebapp.ui.theme.AppTheme
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun LoginScreen(initialEmail: String? = null) {
    TrackScreenView("/login")
    val viewModel = koinViewModel<AuthViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current
    LaunchedEffect(initialEmail) { initialEmail?.let(viewModel::prefillEmail) }
    NavigateAfterAuth(state.authenticated)
    LoginContent(state, viewModel::edit, viewModel::login) {
        backstack.add(AppRoute.Registration)
    }
}

@Composable
internal fun LoginPreviewContent(onContinue: () -> Unit, onRegister: () -> Unit) {
    DemoAuthForm { state, edit -> LoginContent(state, edit, onContinue, onRegister) }
}

@Composable
internal fun RegistrationPreviewContent(
    onContinue: (String) -> Unit,
    onBack: () -> Unit,
) {
    DemoAuthForm { state, edit ->
        RegistrationContent(state, edit, { onContinue(state[AuthField.Email]) }, onBack)
    }
}

@Composable
internal fun RegistrationPasswordPreviewContent(
    email: String,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    DemoAuthForm { state, edit ->
        RegistrationPasswordContent(email, state, edit, onContinue, onBack, onBack)
    }
}

@Composable
private fun DemoAuthForm(content: @Composable (AuthState, (AuthField, String) -> Unit) -> Unit) {
    var state by remember { mutableStateOf(AuthState()) }
    content(state) { field, value -> state = state.copy(fields = state.fields + (field to value)) }
}

@Composable
private fun LoginContent(
    state: AuthState,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onRegister: () -> Unit,
) {
    AuthLayout("Вход", state) {
        BrowserCredentialForm(
            mode = AuthFormMode.Login,
            state = state,
            onEdit = onEdit,
            onSubmit = onSubmit,
            onRegister = onRegister,
        ) {
            AuthInput(
                "Электронный адрес",
                AuthField.Email,
                state,
                onEdit,
                KeyboardType.Email,
                onSubmit,
            )
            AuthInput(
                "Пароль",
                AuthField.Password,
                state,
                onEdit,
                KeyboardType.Password,
                onSubmit,
            )
            Row {
                TextButton(
                    enabled = !state.submitting,
                    onClick = onRegister,
                ) {
                    Text("Регистрация")
                }
                Button(enabled = !state.submitting, onClick = onSubmit) { Text("Войти") }
            }
        }
    }
}

@Composable
internal fun RegistrationScreen() {
    TrackScreenView("/registration")
    val viewModel = koinViewModel<AuthViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current
    LaunchedEffect(viewModel) { viewModel.restoreRegistrationDraft() }
    fun continueRegistration() {
        if (backstack.lastOrNull() == AppRoute.Registration && viewModel.validateProfile()) {
            val current = viewModel.state.value
            backstack.add(
                AppRoute.RegistrationPassword(
                    current[AuthField.FirstName].trim(),
                    current[AuthField.LastName].trim(),
                    current[AuthField.Email].trim(),
                )
            )
        }
    }
    RegistrationContent(state, viewModel::editRegistrationProfile, ::continueRegistration) {
        backstack.removeAt(backstack.lastIndex)
    }
}

@Composable
private fun RegistrationContent(
    state: AuthState,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    AuthLayout("Регистрация", state) {
        BrowserCredentialForm(
            mode = AuthFormMode.Profile,
            state = state,
            onEdit = onEdit,
            onSubmit = onSubmit,
        ) {
            AuthInput(
                "Фамилия",
                AuthField.LastName,
                state,
                onEdit,
                onSubmit = onSubmit,
            )
            AuthInput("Имя", AuthField.FirstName, state, onEdit, onSubmit = onSubmit)
            AuthInput(
                "Электронный адрес",
                AuthField.Email,
                state,
                onEdit,
                KeyboardType.Email,
                onSubmit,
            )
            Button(onClick = onSubmit) { Text("Далее") }
        }
        TextButton(onClick = onBack) { Text("Назад") }
    }
}

@Composable
internal fun RegistrationPasswordScreen(profile: AppRoute.RegistrationPassword) {
    TrackScreenView("/registration/password")
    val viewModel = koinViewModel<AuthViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backstack = LocalNavBackStack.current
    NavigateAfterAuth(state.authenticated)
    val submit = { if (!viewModel.state.value.offerLogin) viewModel.register(profile) }
    RegistrationPasswordContent(
        profile.email,
        state,
        viewModel::edit,
        submit,
        { backstack.removeAt(backstack.lastIndex) },
    ) {
        backstack.add(AppRoute.LoginWithEmail(profile.email))
        while (backstack.size > 1) backstack.removeAt(0)
    }
}

@Composable
private fun RegistrationPasswordContent(
    email: String,
    state: AuthState,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onLogin: () -> Unit,
) {
    AuthLayout("Создайте пароль", state) {
        BrowserCredentialForm(
            mode = AuthFormMode.NewPassword,
            state = state,
            registrationEmail = email,
            onEdit = onEdit,
            onSubmit = onSubmit,
        ) {
            AuthInput(
                "Пароль",
                AuthField.Password,
                state,
                onEdit,
                KeyboardType.Password,
                onSubmit,
                hint = registrationPasswordRequirements,
            )
            AuthInput(
                "Повторите пароль",
                AuthField.Confirmation,
                state,
                onEdit,
                KeyboardType.Password,
                onSubmit,
            )
            Button(enabled = !state.submitting && !state.offerLogin, onClick = onSubmit) {
                Text("Зарегистрироваться")
            }
        }
        if (state.offerLogin) {
            FilledTonalButton(onClick = onLogin) { Text("Войти с этим адресом") }
        }
        TextButton(
            enabled = !state.submitting,
            onClick = onBack,
        ) {
            Text("Назад")
        }
    }
}

@Composable
private fun NavigateAfterAuth(authenticated: Boolean) {
    val backstack = LocalNavBackStack.current
    LaunchedEffect(authenticated) {
        if (authenticated) {
            backstack.add(AppRoute.CompetitionSelection)
            while (backstack.size > 1) backstack.removeAt(0)
        }
    }
}

@Composable
private fun AuthInput(
    label: String,
    field: AuthField,
    state: AuthState,
    onEdit: (AuthField, String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    onSubmit: () -> Unit,
    hint: String? = null,
) {
    val error = state.errors[field]
    val isPassword = field == AuthField.Password || field == AuthField.Confirmation
    var passwordVisible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = state[field],
        onValueChange = { onEdit(field, it) },
        modifier = Modifier.widthIn(max = 344.dp).fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        enabled = !state.submitting,
        isError = error != null,
        supportingText = (error ?: hint)?.let { message -> { Text(message) } },
        trailingIcon =
            if (isPassword) {
                {
                    IconButton(
                        enabled = !state.submitting,
                        onClick = { passwordVisible = !passwordVisible },
                    ) {
                        Icon(
                            painter =
                                painterResource(
                                    if (passwordVisible) Res.drawable.auth_visibility_off
                                    else Res.drawable.auth_visibility
                                ),
                            contentDescription =
                                if (passwordVisible) "Скрыть: $label" else "Показать: $label",
                        )
                    }
                }
            } else null,
        visualTransformation =
            if (isPassword && !passwordVisible) PasswordVisualTransformation()
            else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSubmit() }),
    )
}

@Composable
private fun AuthLayout(
    title: String,
    state: AuthState,
    content: @Composable ColumnScope.() -> Unit,
) {
    AppTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 900.dp
                val availableHeight = maxHeight
                val panelHeight =
                    if (wide) (availableHeight - 112.dp).coerceIn(480.dp, 720.dp) else 480.dp
                AuthCloudBackground(Modifier.matchParentSize())
                Column(
                    Modifier.fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = if (wide) 48.dp else 20.dp,
                            vertical = 16.dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painterResource(Res.drawable.auth_benchcube),
                            null,
                            Modifier.size(44.dp),
                        )
                        Text(
                            "BenchCode",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth()
                            .heightIn(min = (availableHeight - 120.dp).coerceAtLeast(460.dp)),
                        horizontalArrangement = Arrangement.spacedBy(36.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (wide) {
                            AuthIllustration(
                                maxArtworkHeight =
                                    (availableHeight - 310.dp).coerceIn(180.dp, 520.dp),
                                modifier = Modifier.weight(1.25f).heightIn(min = panelHeight),
                            )
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            ElevatedCard(
                                Modifier.widthIn(max = if (wide) 480.dp else 380.dp),
                                shape = RoundedCornerShape(if (wide) 36.dp else 24.dp),
                                colors =
                                    CardDefaults.elevatedCardColors(
                                        containerColor =
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                            ) {
                                Column(
                                    Modifier.width(if (wide) 480.dp else 380.dp)
                                        .heightIn(min = panelHeight)
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Image(
                                            painterResource(Res.drawable.auth_benchcube),
                                            null,
                                            Modifier.size(26.dp),
                                        )
                                        Text(
                                            "BenchCode",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    content()
                                    state.message?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error)
                                    }
                                    if (state.submitting)
                                        CircularProgressIndicator(Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthIllustration(maxArtworkHeight: Dp, modifier: Modifier = Modifier) {
    Surface(
        modifier,
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.82f),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        ) {
            AuthArtwork(Modifier.widthIn(max = maxArtworkHeight * (486.4f / 520f)).fillMaxWidth())
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Практика программирования",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Решайте задачи, участвуйте в соревнованиях и отслеживайте свои результаты.",
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.widthIn(max = 401.dp),
                )
            }
        }
    }
}

@PreviewScreenSizes
@Composable
private fun LoginPreview() {
    LoginContent(AuthState(), { _, _ -> }, {}, {})
}

@PreviewScreenSizes
@Composable
private fun RegistrationPreview() {
    RegistrationContent(AuthState(), { _, _ -> }, {}, {})
}

@PreviewScreenSizes
@Composable
private fun RegistrationPasswordPreview() {
    RegistrationPasswordContent("student@example.com", AuthState(), { _, _ -> }, {}, {}, {})
}
