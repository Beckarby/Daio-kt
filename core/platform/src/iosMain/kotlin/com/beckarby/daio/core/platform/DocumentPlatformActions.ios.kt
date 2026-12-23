package com.beckarby.daio.core.platform

private class IosDocumentPlatformActions : DocumentPlatformActions {
    override suspend fun saveCopyToDownloads(sourcePath: String, fileName: String): String? = null
    override fun openDocument(localPath: String, fileName: String): Boolean = false
    override fun shareDocument(
        localPath: String?,
        title: String,
        fileName: String,
        fallbackText: String,
    ): Boolean = false
}

actual fun createPlatformDocumentActions(): DocumentPlatformActions = IosDocumentPlatformActions()
