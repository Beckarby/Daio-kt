package com.beckarby.daio.core.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSURL
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UniformTypeIdentifiers.UTType
import platform.UniformTypeIdentifiers.UTTypeImage
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.UniformTypeIdentifiers.UTTypePDF
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
private class IosFilePicker : FilePicker {
    // Retains delegate strongly while the picker is presented (UIKit holds a weak reference).
    private var activeDelegate: NSObject? = null

    override suspend fun pickFile(mimeTypes: List<String>): PickedFile? =
        suspendCancellableCoroutine { cont ->
            dispatch_async(dispatch_get_main_queue()) {
                val presenter = findTopViewController()
                if (presenter == null) {
                    if (cont.isActive) cont.resume(null)
                    return@dispatch_async
                }

                val types = resolveContentTypes(mimeTypes)
                val picker = UIDocumentPickerViewController(
                    forOpeningContentTypes = types,
                    asCopy = true,
                )
                val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                    override fun documentPicker(
                        controller: UIDocumentPickerViewController,
                        didPickDocumentsAtURLs: List<*>,
                    ) {
                        activeDelegate = null
                        val pickedUrl = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                        val picked = pickedUrl?.let(::copyPickedUrlToLocal)
                        if (cont.isActive) cont.resume(picked)
                    }

                    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                        activeDelegate = null
                        if (cont.isActive) cont.resume(null)
                    }
                }
                activeDelegate = delegate
                picker.delegate = delegate
                picker.allowsMultipleSelection = false
                presenter.presentViewController(picker, animated = true, completion = null)
            }
            cont.invokeOnCancellation {
                activeDelegate = null
            }
        }

    private fun resolveContentTypes(mimeTypes: List<String>): List<UTType> {
        val result = mutableListOf<UTType>()
        mimeTypes.forEach { mime ->
            val lower = mime.trim().lowercase()
            when {
                lower == "*/*" || lower.isBlank() -> result += UTTypeItem
                lower.startsWith("image/") -> result += UTTypeImage
                lower == "application/pdf" -> result += UTTypePDF
                else -> result += UTTypeItem
            }
        }
        return result.distinct().ifEmpty { listOf(UTTypeItem) }
    }

    private fun copyPickedUrlToLocal(url: NSURL): PickedFile? {
        val srcPath = url.path ?: return null
        val name = url.lastPathComponent ?: "archivo"
        val dir = ensureDaioDirectory("Imports") ?: return null
        val destPath = "$dir/${sanitizeFileName(name)}"
        val fm = NSFileManager.defaultManager
        if (fm.fileExistsAtPath(destPath)) {
            fm.removeItemAtPath(destPath, error = null)
        }
        val finalPath = if (fm.copyItemAtPath(srcPath, toPath = destPath, error = null)) {
            destPath
        } else {
            srcPath
        }
        val attrs = fm.attributesOfItemAtPath(finalPath, error = null)
        val sizeBytes = (attrs?.get(NSFileSize) as? NSNumber)?.longLongValue ?: 0L
        return PickedFile(
            name = name,
            sizeBytes = sizeBytes,
            uriOrPath = finalPath,
        )
    }
}

actual fun createPlatformFilePicker(): FilePicker = IosFilePicker()
