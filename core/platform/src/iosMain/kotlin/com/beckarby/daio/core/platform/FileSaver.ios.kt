package com.beckarby.daio.core.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.writeToFile

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
actual fun createPlatformFileSaver(): FileSaver = object : FileSaver {
    override suspend fun saveTextFile(suggestedName: String, content: String): String? {
        val dir = ensureDaioDirectory("Exports") ?: return null
        val destPath = "$dir/${sanitizeFileName(suggestedName)}"
        val data = NSString.create(string = content).dataUsingEncoding(NSUTF8StringEncoding) ?: return null
        return if (data.writeToFile(destPath, atomically = true)) destPath else null
    }
}
