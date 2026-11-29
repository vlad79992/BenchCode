package org.codebench.composewebapp.core.files

internal expect fun codeFilePicker(
    onRead: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)?
