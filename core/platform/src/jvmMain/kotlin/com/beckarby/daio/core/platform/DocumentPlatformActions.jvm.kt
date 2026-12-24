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

    override suspend fun readDocumentBytes(localPath: String): ByteArray? =
        withContext(Dispatchers.IO) {
            val file = File(localPath)
            if (!file.exists() || !file.canRead()) return@withContext null
            runCatching { file.readBytes() }.getOrNull()
        }

    override suspend fun writeDocumentBytes(fileName: String, bytes: ByteArray): String? =
        withContext(Dispatchers.IO) {
            val safeName = fileName.trim().ifBlank { "documento" }.replace(Regex("[/\\\\]"), "_")
            val docsDir = File(System.getProperty("user.home"), ".daio/documents").apply { mkdirs() }
            val dest = File(docsDir, safeName)
            runCatching {
                dest.writeBytes(bytes)
                dest.absolutePath
            }.getOrNull()
        }
}

actual fun createPlatformDocumentActions(): DocumentPlatformActions = JvmDocumentPlatformActions()
