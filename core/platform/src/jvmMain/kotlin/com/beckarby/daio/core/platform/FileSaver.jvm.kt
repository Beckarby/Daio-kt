package com.beckarby.daio.core.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

actual fun createPlatformFileSaver(): FileSaver = object : FileSaver {
    override suspend fun saveTextFile(suggestedName: String, content: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val dialog = FileDialog(null as Frame?, "Guardar respaldo JSON", FileDialog.SAVE)
                dialog.file = suggestedName
                dialog.isVisible = true
                val dir = dialog.directory
                val fileName = dialog.file
                if (dir != null && fileName != null) {
                    val out = File(dir, fileName)
                    out.writeText(content)
                    out.absolutePath
                } else {
                    null
                }
            } catch (_: Throwable) {
                val fallback = File(System.getProperty("user.home"), suggestedName)
                fallback.writeText(content)
                fallback.absolutePath
            }
        }
}
