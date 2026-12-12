package org.codebench.composewebapp.ui.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.HtmlElementView
import org.codebench.composewebapp.data.auth.registrationPasswordRequirements
import org.codebench.composewebapp.ui.auth.viewmodels.AuthField
import org.codebench.composewebapp.ui.auth.viewmodels.AuthState
import org.w3c.dom.HTMLElement

@OptIn(ExperimentalComposeUiApi::class, ExperimentalWasmJsInterop::class)
@Composable
internal actual fun BrowserCredentialForm(
    mode: AuthFormMode,
    state: AuthState,
    registrationEmail: String?,
    onEdit: (AuthField, String) -> Unit,
    onSubmit: () -> Unit,
    onRegister: (() -> Unit)?,
    nativeContent: @Composable () -> Unit,
) {
    val fields =
        when (mode) {
            AuthFormMode.Login -> listOf(AuthField.Email, AuthField.Password)
            AuthFormMode.Profile -> listOf(AuthField.LastName, AuthField.FirstName, AuthField.Email)
            AuthFormMode.NewPassword ->
                listOf(AuthField.Email, AuthField.Password, AuthField.Confirmation)
        }
    val currentEdit by rememberUpdatedState(onEdit)
    val currentSubmit by rememberUpdatedState(onSubmit)
    val currentRegister by rememberUpdatedState(onRegister)
    val colors = MaterialTheme.colorScheme
    var height by remember { mutableIntStateOf(if (mode == AuthFormMode.Login) 210 else 275) }
    HtmlElementView(
        modifier = Modifier.widthIn(max = 344.dp).fillMaxWidth().height(height.dp),
        factory = {
            createCredentialForm(
                mode.name,
                { name, value -> currentEdit(AuthField.valueOf(name), value) },
                { currentSubmit() },
                { currentRegister?.invoke() },
                { height = it },
            )
        },
        update = { element ->
            if (!state.authenticated) {
                fields.forEach { field ->
                    val registerEmail = registrationEmail.takeIf { field == AuthField.Email }
                    updateCredentialField(
                        element,
                        field.name,
                        registerEmail ?: state[field],
                        state.errors[field],
                        registrationPasswordRequirements.takeIf {
                            mode == AuthFormMode.NewPassword && field == AuthField.Password
                        },
                    )
                }
            }
            updateCredentialForm(
                element,
                state.submitting || state.authenticated,
                state.offerLogin,
                colors.primary.cssHex(),
                colors.onPrimary.cssHex(),
                colors.onSurface.cssHex(),
                colors.onSurfaceVariant.cssHex(),
                colors.outline.cssHex(),
                colors.error.cssHex(),
            )
        },
        onRelease = ::releaseCredentialForm,
    )
}

private fun Color.cssHex(): String = "#" + (toArgb() and 0xffffff).toString(16).padStart(6, '0')

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (mode, onEdit, onSubmit, onRegister, onResize) => {
        const newPassword = mode === 'NewPassword';
        const profile = mode === 'Profile';
        const container = document.createElement('div');
        const style = document.createElement('style');
        style.textContent = `
            .benchcode-credentials {
                display: grid;
                gap: 12px;
                margin: 0;
                text-align: left;
                font: 400 16px/1.5 system-ui, sans-serif;
                color: var(--auth-text);
            }
            .benchcode-credentials .field { position: relative; }
            .benchcode-credentials label {
                display: block;
                margin-bottom: 4px;
                color: var(--auth-muted);
                font-size: 13px;
            }
            .benchcode-credentials input {
                box-sizing: border-box;
                width: 100%;
                height: 48px;
                padding: 0 12px;
                color: var(--auth-text);
                font: inherit;
                border: 1px solid var(--auth-outline);
                border-radius: 6px;
                background: transparent;
            }
            .benchcode-credentials .password-input { padding-right: 50px; }
            .benchcode-credentials input::-ms-reveal { display: none; }
            .benchcode-credentials input[aria-invalid="true"] { border-color: var(--auth-error); }
            .benchcode-credentials :focus-visible { outline: 2px solid var(--auth-primary); }
            .benchcode-credentials .help {
                margin: 4px 12px 0;
                color: var(--auth-muted);
                font-size: 12px;
            }
            .benchcode-credentials [data-error="true"] { color: var(--auth-error); }
            .benchcode-credentials .actions {
                display: flex;
                flex-wrap: wrap;
                gap: 8px;
                justify-content: center;
            }
            .benchcode-credentials button {
                border: none;
                border-radius: 24px;
                min-height: 40px;
                padding: 0 16px;
                background: transparent;
                color: var(--auth-primary);
                font: 500 14px system-ui, sans-serif;
                cursor: pointer;
            }
            .benchcode-credentials button[type="submit"] {
                color: var(--auth-on-primary);
                background: var(--auth-primary);
            }
            .benchcode-credentials button:disabled { opacity: .48; cursor: default; }
            .benchcode-credentials .visibility {
                position: absolute;
                top: 24px;
                right: 4px;
                width: 40px;
                padding: 0;
                color: var(--auth-muted);
            }
            .benchcode-credentials .visibility svg { vertical-align: middle; }
            .benchcode-credentials .visibility [hidden] { display: none; }
        `;

        const form = document.createElement('form');
        form.className = 'benchcode-credentials ym-hide-content ym-disable-keys';
        form.noValidate = true;
        form.autocomplete = 'on';
        form.method = 'post';

        function field(name, label, type, autocomplete, hidden = false) {
            const row = document.createElement('div');
            row.className = 'field';
            row.hidden = hidden;
            const input = document.createElement('input');
            input.id = 'auth-' + mode.toLowerCase() + '-' + name.toLowerCase();
            input.name = name;
            input.type = type;
            input.autocomplete = autocomplete;
            input.spellcheck = false;
            const caption = document.createElement('label');
            caption.htmlFor = input.id;
            caption.textContent = label;
            const help = document.createElement('p');
            help.id = input.id + '-help';
            help.className = 'help';
            help.hidden = true;
            help.setAttribute('aria-live', 'polite');
            input.setAttribute('aria-describedby', help.id);
            row.append(caption, input, help);
            if (type === 'password') {
                input.classList.add('password-input');
                const visibility = document.createElement('button');
                visibility.type = 'button';
                visibility.className = 'visibility';
                visibility.setAttribute('aria-label', 'Показать: ' + label);
                visibility.setAttribute('aria-pressed', 'false');
                visibility.innerHTML = '<svg aria-hidden="true" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"><path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6S2 12 2 12Z"/><circle cx="12" cy="12" r="2.5"/><path d="m3 3 18 18" hidden/></svg>';
                visibility.onclick = () => {
                    const visible = input.type === 'password';
                    input.type = visible ? 'text' : 'password';
                    visibility.setAttribute('aria-pressed', String(visible));
                    visibility.setAttribute('aria-label', (visible ? 'Скрыть: ' : 'Показать: ') + label);
                    visibility.querySelector('path:last-child').toggleAttribute('hidden', !visible);
                };
                row.append(visibility);
            }
            if (!hidden) {
                const report = () => {
                    if (input.dataset.reportedValue === input.value) return;
                    input.dataset.reportedValue = input.value;
                    onEdit(name, input.value);
                };
                input.addEventListener('input', report);
                input.addEventListener('change', report);
                form.addEventListener('submit', report);
            }
            form.append(row);
        }

        if (profile) {
            field('LastName', 'Фамилия', 'text', 'family-name');
            field('FirstName', 'Имя', 'text', 'given-name');
        }
        field('Email', 'Электронный адрес', 'email', profile ? 'email' : 'username', newPassword);
        if (!profile) {
            field('Password', 'Пароль', 'password', newPassword ? 'new-password' : 'current-password');
        }
        if (newPassword) {
            field('Confirmation', 'Повторите пароль', 'password', 'new-password');
            const password = form.elements.namedItem('Password');
            password.minLength = 8;
            password.setAttribute('passwordrules', 'required: upper; required: lower; required: digit; required: special; minlength: 8;');
        }

        const actions = document.createElement('div');
        actions.className = 'actions';
        if (mode === 'Login') {
            const register = document.createElement('button');
            register.type = 'button';
            register.textContent = 'Регистрация';
            register.onclick = onRegister;
            actions.append(register);
        }
        const submit = document.createElement('button');
        submit.type = 'submit';
        submit.textContent = newPassword ? 'Зарегистрироваться' : profile ? 'Далее' : 'Войти';
        actions.append(submit);
        form.append(actions);
        form.addEventListener('submit', event => {
            event.preventDefault();
            if (!submit.disabled) onSubmit();
        });

        container.append(style, form);
        const observer = new ResizeObserver(() => onResize(Math.ceil(form.getBoundingClientRect().height)));
        observer.observe(form);
        container.credentialResizeObserver = observer;
        return container;
    }
    """
)
private external fun createCredentialForm(
    mode: String,
    onEdit: (String, String) -> Unit,
    onSubmit: () -> Unit,
    onRegister: () -> Unit,
    onResize: (Int) -> Unit,
): HTMLElement

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (element, name, value, error, hint) => {
        const input = element.querySelector('input[name="' + name + '"]');
        if (input.dataset.modelValue !== value) {
            input.dataset.modelValue = value;
            if (input.value !== value) input.value = value;
            input.dataset.reportedValue = value;
        }
        input.setAttribute('aria-invalid', String(error != null));
        const help = input.parentElement.querySelector('.help');
        help.textContent = error ?? hint ?? '';
        help.hidden = !help.textContent;
        help.dataset.error = String(error != null);
    }
    """
)
private external fun updateCredentialField(
    element: HTMLElement,
    name: String,
    value: String,
    error: String?,
    hint: String?,
)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (element, busy, offerLogin, primary, onPrimary, text, muted, outline, error) => {
        element.style.setProperty('--auth-primary', primary);
        element.style.setProperty('--auth-on-primary', onPrimary);
        element.style.setProperty('--auth-text', text);
        element.style.setProperty('--auth-muted', muted);
        element.style.setProperty('--auth-outline', outline);
        element.style.setProperty('--auth-error', error);
        element.querySelectorAll('input, button').forEach(control => {
            control.disabled = busy || (control.type === 'submit' && offerLogin);
        });
    }
    """
)
private external fun updateCredentialForm(
    element: HTMLElement,
    busy: Boolean,
    offerLogin: Boolean,
    primary: String,
    onPrimary: String,
    text: String,
    muted: String,
    outline: String,
    error: String,
)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(element) => { element.credentialResizeObserver.disconnect(); }")
private external fun releaseCredentialForm(element: HTMLElement)
