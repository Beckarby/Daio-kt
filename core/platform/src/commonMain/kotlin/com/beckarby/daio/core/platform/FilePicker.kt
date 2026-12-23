package com.beckarby.daio.core.platform

data class PickedFile(
    val name: String,
    val sizeBytes: Long,
    val uriOrPath: String,
) {
    fun formattedSize(): String = when {
        sizeBytes >= 1_048_576L -> {
            val tenths = (sizeBytes * 10L / 1_048_576L)
            "${tenths / 10}.${tenths % 10} MB"
        }
        sizeBytes >= 1_024L -> "${sizeBytes / 1_024L} KB"
        else -> "$sizeBytes B"
    }
}

/**
 * Platform-backed file selector interface.
 */
interface FilePicker {
    suspend fun pickFile(mimeTypes: List<String> = listOf("*/*")): PickedFile?
    suspend fun capturePhoto(): PickedFile? = null
    suspend fun pickFromGoogleDrive(): PickedFile? = pickFile()
}

expect fun createPlatformFilePicker(): FilePicker
