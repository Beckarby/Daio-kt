package com.beckarby.daio.core.platform

import kotlinx.coroutines.CompletableDeferred

object AndroidFilePickerBridge {
    private var owner: Any? = null
    private var openDocumentLauncher: ((List<String>) -> Unit)? = null
    private var capturePhotoLauncher: (() -> Unit)? = null
    private var googleDriveLauncher: (() -> Unit)? = null
    private var pendingResult: CompletableDeferred<PickedFile?>? = null

    fun register(
        owner: Any,
        openDocumentLauncher: (List<String>) -> Unit,
        capturePhotoLauncher: () -> Unit = {},
        googleDriveLauncher: () -> Unit = { openDocumentLauncher(listOf("*/*")) },
    ) {
        this.owner = owner
        this.openDocumentLauncher = openDocumentLauncher
        this.capturePhotoLauncher = capturePhotoLauncher
        this.googleDriveLauncher = googleDriveLauncher
    }

    fun unregister(owner: Any) {
        if (this.owner === owner) {
            this.owner = null
            this.openDocumentLauncher = null
            this.capturePhotoLauncher = null
            this.googleDriveLauncher = null
        }
    }

    fun deliverResult(file: PickedFile?) {
        pendingResult?.complete(file)
        pendingResult = null
    }

    internal suspend fun requestFile(mimeTypes: List<String>): PickedFile? {
        val open = openDocumentLauncher ?: return null
        return awaitLauncher { open(mimeTypes) }
    }

    internal suspend fun requestCameraPhoto(): PickedFile? {
        val open = capturePhotoLauncher ?: return null
        return awaitLauncher(open)
    }

    internal suspend fun requestGoogleDrive(): PickedFile? {
        val open = googleDriveLauncher ?: return null
        return awaitLauncher(open)
    }

    private suspend fun awaitLauncher(launch: () -> Unit): PickedFile? {
        pendingResult?.cancel()
        val deferred = CompletableDeferred<PickedFile?>()
        pendingResult = deferred
        launch()
        return deferred.await()
    }
}

private class AndroidFilePicker : FilePicker {
    override suspend fun pickFile(mimeTypes: List<String>): PickedFile? =
        AndroidFilePickerBridge.requestFile(mimeTypes)

    override suspend fun capturePhoto(): PickedFile? =
        AndroidFilePickerBridge.requestCameraPhoto()

    override suspend fun pickFromGoogleDrive(): PickedFile? =
        AndroidFilePickerBridge.requestGoogleDrive()
}

actual fun createPlatformFilePicker(): FilePicker = AndroidFilePicker()
