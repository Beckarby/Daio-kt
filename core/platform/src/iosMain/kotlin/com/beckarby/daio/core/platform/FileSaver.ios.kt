package com.beckarby.daio.core.platform

actual fun createPlatformFileSaver(): FileSaver = object : FileSaver {
    override suspend fun saveTextFile(suggestedName: String, content: String): String? = null
}
