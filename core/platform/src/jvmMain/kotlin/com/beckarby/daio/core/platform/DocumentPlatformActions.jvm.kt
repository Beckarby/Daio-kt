package com.beckarby.daio.core.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Desktop
import java.io.File

private class JvmDocumentPlatformActions : DocumentPlatformActions {
    override suspend fun saveCopyToDownloads(sourcePath: String, fileName: String): String? =
        withContext(Dispatchers.IO) {
            val src = File(sourcePath)
            if (!src.exists()) return@withContext null
            val downloads = File(System.getProperty("user.home"), "Downloads/Daio")
            downloads.mkdirs()
            val dest = File(downloads, fileName.ifBlank { src.name })
            runCatching {
                src.copyTo(dest, overwrite = true)
                dest.absolutePath
            }.getOrNull()
        }

    override fun openDocument(localPath: String, fileName: String): Boolean = runCatching {
        val file = File(localPath)
        if (!file.exists() || !Desktop.isDesktopSupported()) return false
        Desktop.getDesktop().open(file)
        true
    }.getOrDefault(false)

    override fun shareDocument(
        localPath: String?,
        title: String,
        fileName: String,
        fallbackText: String,
    ): Boolean = false
}

actual fun createPlatformDocumentActions(): DocumentPlatformActions = JvmDocumentPlatformActions()
