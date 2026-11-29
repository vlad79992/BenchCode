package org.codebench.composewebapp.core.files

internal actual fun codeFilePicker(
    onRead: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)? = null
