package com.beckarby.daio.core.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.swing.SwingUtilities

private class JvmFilePicker : FilePicker {
    override suspend fun pickFile(mimeTypes: List<String>): PickedFile? = withContext(Dispatchers.IO) {
        var selected: PickedFile? = null
        SwingUtilities.invokeAndWait {
            val dialog = FileDialog(null as Frame?, "Seleccionar archivo", FileDialog.LOAD)
            dialog.isVisible = true
            val dir = dialog.directory
            val file = dialog.file
            if (dir != null && file != null) {
                val target = File(dir, file)
                selected = PickedFile(
                    name = target.name,
                    sizeBytes = target.length(),
                    uriOrPath = target.absolutePath,
                )
            }
        }
        selected
    }
}

actual fun createPlatformFilePicker(): FilePicker = JvmFilePicker()
