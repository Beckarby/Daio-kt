package com.beckarby.daio.core.platform

/**
 * Platform-backed document actions: export to Downloads, open in native viewer, and share.
 */
interface DocumentPlatformActions {
    suspend fun saveCopyToDownloads(sourcePath: String, fileName: String): String?
    fun openDocument(localPath: String, fileName: String): Boolean
    fun shareDocument(localPath: String?, title: String, fileName: String, fallbackText: String): Boolean
    suspend fun readDocumentBytes(localPath: String): ByteArray? = null
    suspend fun writeDocumentBytes(fileName: String, bytes: ByteArray): String? = null
}

expect fun createPlatformDocumentActions(): DocumentPlatformActions
