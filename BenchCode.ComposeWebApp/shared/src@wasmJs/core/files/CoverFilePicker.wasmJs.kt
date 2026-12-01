package org.codebench.composewebapp.core.files

internal actual fun coverFilePicker(
    onSelected: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)? = { selectCover(onSelected, onError) }

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (onSelected, onError) => {
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = 'image/png,image/jpeg';
        input.hidden = true;
        document.body.appendChild(input);
        input.oncancel = () => input.remove();
        input.onchange = () => {
            const file = input.files[0];
            input.remove();
            if (!file) return;
            if (!['image/png', 'image/jpeg'].includes(file.type)) {
                onError('Выберите файл PNG или JPG.');
            } else {
                onSelected(file.name);
            }
        };
        input.click();
    }
"""
)
private external fun selectCover(onSelected: (String) -> Unit, onError: (String) -> Unit)
