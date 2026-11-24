package com.beckarby.daio.core.platform

private class IosFilePicker : FilePicker {
    override suspend fun pickFile(): PickedFile? = null
}

actual fun createPlatformFilePicker(): FilePicker = IosFilePicker()
