package com.beckarby.daio.core.platform

import java.io.File

actual fun createPlatformFileSaver(): FileSaver = object : FileSaver {
    override suspend fun saveTextFile(suggestedName: String, content: String): String? {
        val ctx = PlatformContextHolder.contextOrNull() ?: return null
        return try {
            val out = File(ctx.filesDir, suggestedName)
            out.writeText(content)
            out.absolutePath
        } catch (_: Throwable) {
            null
        }
    }
}
