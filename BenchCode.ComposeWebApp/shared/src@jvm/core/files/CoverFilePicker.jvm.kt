package org.codebench.composewebapp.core.files

import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

internal actual fun coverFilePicker(
    onSelected: (String) -> Unit,
    onError: (String) -> Unit,
): (() -> Unit)? = {
    val picker = JFileChooser()
    picker.fileFilter = FileNameExtensionFilter("PNG и JPG", "png", "jpg", "jpeg")
    if (picker.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
        val file = picker.selectedFile
        if (file.extension.lowercase() in setOf("png", "jpg", "jpeg")) onSelected(file.name)
        else onError("Выберите файл PNG или JPG.")
    }
}
