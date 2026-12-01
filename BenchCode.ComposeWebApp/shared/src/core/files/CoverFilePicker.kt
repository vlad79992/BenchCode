package org.codebench.composewebapp.core.files

internal expect fun coverFilePicker(
    onSelected: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)?
