package org.codebench.composewebapp.core.files

internal actual fun coverFilePicker(
    onSelected: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)? = null
