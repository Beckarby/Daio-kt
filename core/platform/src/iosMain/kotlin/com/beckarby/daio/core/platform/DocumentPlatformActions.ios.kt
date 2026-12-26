package com.beckarby.daio.core.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosDocumentPlatformActions : DocumentPlatformActions {

    override suspend fun saveCopyToDownloads(sourcePath: String, fileName: String): String? {
        val cleanSource = normalizeLocalPath(sourcePath)
        val fm = NSFileManager.defaultManager
        if (!fm.fileExistsAtPath(cleanSource)) return null
        val dir = ensureDaioDirectory("Downloads") ?: return null
        val safeName = sanitizeFileName(fileName)
        val destPath = "$dir/$safeName"
        if (fm.fileExistsAtPath(destPath)) {
            fm.removeItemAtPath(destPath, error = null)
        }
        return if (fm.copyItemAtPath(cleanSource, toPath = destPath, error = null)) destPath else null
    }

    override fun openDocument(localPath: String, fileName: String): Boolean {
        val cleanPath = normalizeLocalPath(localPath)
        if (!NSFileManager.defaultManager.fileExistsAtPath(cleanPath)) return false
        val fileUrl = NSURL.fileURLWithPath(cleanPath)
        return presentActivitySheet(listOf(fileUrl))
    }

    override fun shareDocument(
        localPath: String?,
        title: String,
        fileName: String,
        fallbackText: String,
    ): Boolean {
        val items = mutableListOf<Any>()
        val cleanPath = localPath?.let(::normalizeLocalPath)
        if (!cleanPath.isNullOrBlank() && NSFileManager.defaultManager.fileExistsAtPath(cleanPath)) {
            items += NSURL.fileURLWithPath(cleanPath)
        } else {
            val text = fallbackText.ifBlank { title.ifBlank { fileName } }
            if (text.isBlank()) return false
            items += text
        }
        return presentActivitySheet(items)
    }

    override suspend fun readDocumentBytes(localPath: String): ByteArray? {
        val cleanPath = normalizeLocalPath(localPath)
        if (cleanPath.isBlank()) return null
        val data = NSData.dataWithContentsOfFile(cleanPath) ?: return null
        val size = data.length.toInt()
        if (size <= 0) return ByteArray(0)
        val src = data.bytes ?: return null
        val out = ByteArray(size)
        out.usePinned { pinned ->
            memcpy(pinned.addressOf(0), src, data.length)
        }
        return out
    }

    override suspend fun writeDocumentBytes(fileName: String, bytes: ByteArray): String? {
        val dir = ensureDaioDirectory(null) ?: return null
        val safeName = sanitizeFileName(fileName)
        val destPath = "$dir/$safeName"
        val nsData = if (bytes.isEmpty()) {
            NSData()
        } else {
            bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
            }
        }
        return if (nsData.writeToFile(destPath, atomically = true)) destPath else null
    }

    private fun presentActivitySheet(items: List<Any>): Boolean {
        dispatch_async(dispatch_get_main_queue()) {
            val presenter = findTopViewController() ?: return@dispatch_async
            val controller = UIActivityViewController(
                activityItems = items,
                applicationActivities = null,
            )
            controller.popoverPresentationController?.sourceView = presenter.view
            presenter.presentViewController(controller, animated = true, completion = null)
        }
        return true
    }
}

@OptIn(ExperimentalForeignApi::class)
internal fun ensureDaioDirectory(subDir: String?): String? {
    val base = (NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        .firstOrNull() as? String) ?: NSTemporaryDirectory()
    val target = if (subDir.isNullOrBlank()) "$base/Daio" else "$base/Daio/$subDir"
    val fm = NSFileManager.defaultManager
    if (!fm.fileExistsAtPath(target)) {
        fm.createDirectoryAtPath(target, withIntermediateDirectories = true, attributes = null, error = null)
    }
    return target
}

internal fun sanitizeFileName(raw: String): String =
    raw.trim()
        .replace(Regex("[/\\\\:*?\"<>|\\r\\n]"), "_")
        .ifBlank { "archivo" }

internal fun normalizeLocalPath(raw: String): String {
    val trimmed = raw.trim()
    return if (trimmed.startsWith("file://")) {
        NSURL.URLWithString(trimmed)?.path ?: trimmed.removePrefix("file://")
    } else {
        trimmed
    }
}

internal fun findTopViewController(): UIViewController? {
    val scenes = UIApplication.sharedApplication.connectedScenes
    val windowScene = scenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
    val window = windowScene?.keyWindow ?: (windowScene?.windows?.firstOrNull() as? UIWindow)
    var top = window?.rootViewController ?: return null
    while (top.presentedViewController != null) {
        top = top.presentedViewController ?: break
    }
    return top
}

actual fun createPlatformDocumentActions(): DocumentPlatformActions = IosDocumentPlatformActions()
