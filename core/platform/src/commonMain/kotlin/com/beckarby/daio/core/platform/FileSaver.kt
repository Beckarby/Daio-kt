package com.beckarby.daio.core.platform

/**
 * Platform-backed file saver for exporting JSON backups or files to disk.
 */
interface FileSaver {
    suspend fun saveTextFile(suggestedName: String, content: String): String?
}

expect fun createPlatformFileSaver(): FileSaver
