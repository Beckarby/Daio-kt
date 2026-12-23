package com.beckarby.daio.core.platform

/**
 * Platform-backed document actions: export to Downloads, open in native viewer, and share.
 */
interface DocumentPlatformActions {
    suspend fun saveCopyToDownloads(sourcePath: String, fileName: String): String?
    fun openDocument(localPath: String, fileName: String): Boolean
    fun shareDocument(localPath: String?, title: String, fileName: String, fallbackText: String): Boolean
}

expect fun createPlatformDocumentActions(): DocumentPlatformActions
