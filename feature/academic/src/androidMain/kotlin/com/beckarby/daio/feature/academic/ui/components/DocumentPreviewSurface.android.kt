package com.beckarby.daio.feature.academic.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface PreviewState {
    data object Loading : PreviewState
    data class Ready(val bitmap: ImageBitmap, val subtitle: String? = null) : PreviewState
    data class Unavailable(val message: String) : PreviewState
}

@Composable
internal actual fun DocumentPreviewSurface(
    localPath: String?,
    fileExtension: String,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val normalizedExt = fileExtension.trim().uppercase()

    val previewState by produceState<PreviewState>(
        initialValue = PreviewState.Loading,
        key1 = localPath,
        key2 = normalizedExt,
    ) {
        value = withContext(Dispatchers.IO) {
            loadAndroidPreview(context, localPath, normalizedExt)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center,
    ) {
        when (val state = previewState) {
            PreviewState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }

            is PreviewState.Ready -> {
                Image(
                    bitmap = state.bitmap,
                    contentDescription = "Vista previa $normalizedExt",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
                if (state.subtitle != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(DaioSpacing.sm),
                    ) {
                        DaioStatusBadge(
                            level = DaioStatusLevel.Info,
                            label = state.subtitle,
                        )
                    }
                }
            }

            is PreviewState.Unavailable -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                    modifier = Modifier.padding(DaioSpacing.lg),
                ) {
                    Icon(
                        imageVector = DaioIcons.Document,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = "Vista previa $normalizedExt",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

private fun loadAndroidPreview(
    context: Context,
    localPath: String?,
    ext: String,
): PreviewState {
    if (localPath.isNullOrBlank()) {
        return PreviewState.Unavailable("Este documento no tiene copia local disponible para vista previa.")
    }
    return when (ext) {
        "JPG", "JPEG", "PNG", "WEBP", "BMP", "GIF", "HEIC", "HEIF" -> {
            val bitmap = decodeDownsampledBitmap(context, localPath, maxDimension = 1280)
            if (bitmap != null) {
                PreviewState.Ready(bitmap.asImageBitmap())
            } else {
                PreviewState.Unavailable("No se pudo cargar la imagen. Usa \"Abrir archivo\" para verla.")
            }
        }
        "PDF" -> {
            renderPdfFirstPage(context, localPath)
                ?: PreviewState.Unavailable("No se pudo renderizar el PDF. Usa \"Abrir archivo\" para abrirlo.")
        }
        else -> {
            PreviewState.Unavailable("Usa \"Abrir archivo\" para ver este archivo $ext en una aplicación compatible.")
        }
    }
}

private fun decodeDownsampledBitmap(
    context: Context,
    localPath: String,
    maxDimension: Int,
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openStream(context, localPath)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimension || bounds.outHeight / sampleSize > maxDimension) {
        sampleSize *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    return runCatching {
        openStream(context, localPath)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()
}

private fun renderPdfFirstPage(context: Context, localPath: String): PreviewState.Ready? {
    val pfd = openParcelFileDescriptor(context, localPath) ?: return null
    return runCatching {
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                if (renderer.pageCount <= 0) return null
                renderer.openPage(0).use { page ->
                    val scale = (1080f / page.width.coerceAtLeast(1)).coerceIn(1f, 2f)
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    Canvas(bitmap).drawColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    val subtitle = if (renderer.pageCount > 1) {
                        "Página 1 de ${renderer.pageCount}"
                    } else {
                        "1 página"
                    }
                    PreviewState.Ready(bitmap.asImageBitmap(), subtitle)
                }
            }
        }
    }.getOrNull()
}

private fun openStream(context: Context, localPath: String) = runCatching {
    if (localPath.startsWith("content://") || localPath.startsWith("file://")) {
        context.contentResolver.openInputStream(Uri.parse(localPath))
    } else {
        val file = File(localPath)
        if (file.exists() && file.canRead()) file.inputStream() else null
    }
}.getOrNull()

private fun openParcelFileDescriptor(context: Context, localPath: String): ParcelFileDescriptor? =
    runCatching {
        if (localPath.startsWith("content://") || localPath.startsWith("file://")) {
            context.contentResolver.openFileDescriptor(Uri.parse(localPath), "r")
        } else {
            val file = File(localPath)
            if (file.exists() && file.canRead()) {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            } else {
                null
            }
        }
    }.getOrNull()
