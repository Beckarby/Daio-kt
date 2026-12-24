package com.beckarby.daio.core.platform

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

private class AndroidDocumentPlatformActions : DocumentPlatformActions {

    override suspend fun saveCopyToDownloads(sourcePath: String, fileName: String): String? =
        withContext(Dispatchers.IO) {
            val ctx = PlatformContextHolder.contextOrNull() ?: return@withContext null
            val safeName = fileName.trim().ifBlank { "documento" }.replace(Regex("[/\\\\]"), "_")
            val mime = guessMimeType(safeName)

            val inputStream = openSourceStream(ctx, sourcePath) ?: return@withContext null
            inputStream.use { input ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                        put(MediaStore.Downloads.MIME_TYPE, mime)
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Daio")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = ctx.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext null
                    try {
                        resolver.openOutputStream(uri)?.use { out ->
                            input.copyTo(out)
                        } ?: return@withContext null
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        "Descargas/Daio/$safeName"
                    } catch (_: Throwable) {
                        runCatching { resolver.delete(uri, null, null) }
                        null
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val downloadsDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "Daio",
                    )
                    downloadsDir.mkdirs()
                    val dest = File(downloadsDir, safeName)
                    runCatching {
                        dest.outputStream().use { out -> input.copyTo(out) }
                        "Descargas/Daio/$safeName"
                    }.getOrNull()
                }
            }
        }

    override fun openDocument(localPath: String, fileName: String): Boolean {
        val ctx = PlatformContextHolder.contextOrNull() ?: return false
        val uri = resolveShareableUri(ctx, localPath) ?: return false
        val mime = guessMimeType(fileName)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            ctx.startActivity(Intent.createChooser(intent, "Abrir con").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }

    override fun shareDocument(
        localPath: String?,
        title: String,
        fileName: String,
        fallbackText: String,
    ): Boolean {
        val ctx = PlatformContextHolder.contextOrNull() ?: return false
        val uri = localPath?.let { resolveShareableUri(ctx, it) }
        val intent = if (uri != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = guessMimeType(fileName)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, fallbackText)
            }
        }
        return runCatching {
            ctx.startActivity(Intent.createChooser(intent, "Compartir documento").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }

    override suspend fun readDocumentBytes(localPath: String): ByteArray? =
        withContext(Dispatchers.IO) {
            val ctx = PlatformContextHolder.contextOrNull() ?: return@withContext null
            val input = openSourceStream(ctx, localPath) ?: return@withContext null
            runCatching { input.use { it.readBytes() } }.getOrNull()
        }

    override suspend fun writeDocumentBytes(fileName: String, bytes: ByteArray): String? =
        withContext(Dispatchers.IO) {
            val ctx = PlatformContextHolder.contextOrNull() ?: return@withContext null
            val safeName = fileName.trim().ifBlank { "documento" }.replace(Regex("[/\\\\]"), "_")
            val docsDir = File(ctx.filesDir, "documents").apply { mkdirs() }
            val dest = File(docsDir, safeName)
            runCatching {
                dest.writeBytes(bytes)
                dest.absolutePath
            }.getOrNull()
        }

    private fun openSourceStream(ctx: Context, sourcePath: String): InputStream? {
        return if (sourcePath.startsWith("content://") || sourcePath.startsWith("file://")) {
            runCatching { ctx.contentResolver.openInputStream(Uri.parse(sourcePath)) }.getOrNull()
        } else {
            val file = File(sourcePath)
            if (file.exists() && file.canRead()) file.inputStream() else null
        }
    }

    private fun resolveShareableUri(ctx: Context, localPath: String): Uri? {
        if (localPath.startsWith("content://")) {
            return Uri.parse(localPath)
        }
        val file = File(localPath)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        }.getOrNull()
    }

    private fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext.isBlank()) return "*/*"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }
}

actual fun createPlatformDocumentActions(): DocumentPlatformActions = AndroidDocumentPlatformActions()
