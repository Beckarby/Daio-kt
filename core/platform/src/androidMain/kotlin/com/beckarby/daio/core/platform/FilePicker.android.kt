package com.beckarby.daio.core.platform

import kotlinx.coroutines.CompletableDeferred

object AndroidFilePickerBridge {
    private var launcher: (() -> Unit)? = null
    private var pendingResult: CompletableDeferred<PickedFile?>? = null

    fun register(openDocumentLauncher: () -> Unit) {
        launcher = openDocumentLauncher
    }

    fun deliverResult(file: PickedFile?) {
        pendingResult?.complete(file)
        pendingResult = null
    }

    internal suspend fun requestFile(): PickedFile? {
        val open = launcher ?: return null
        val deferred = CompletableDeferred<PickedFile?>()
        pendingResult = deferred
        open()
        return deferred.await()
    }
}

private class AndroidFilePicker : FilePicker {
    override suspend fun pickFile(): PickedFile? = AndroidFilePickerBridge.requestFile()
}

actual fun createPlatformFilePicker(): FilePicker = AndroidFilePicker()
