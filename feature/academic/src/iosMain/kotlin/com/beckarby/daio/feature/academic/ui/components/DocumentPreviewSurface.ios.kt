package com.beckarby.daio.feature.academic.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image as SkiaImage
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfFile
import platform.posix.memcpy

@Composable
internal actual fun DocumentPreviewSurface(
    localPath: String?,
    fileExtension: String,
    modifier: Modifier,
) {
    val isImage = fileExtension.uppercase() in setOf("PNG", "JPG", "JPEG", "WEBP", "HEIC")
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = localPath, key2 = isImage) {
        value = if (isImage && !localPath.isNullOrBlank()) {
            withContext(Dispatchers.Default) { decodeIosImagePreview(localPath) }
        } else {
            null
        }
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = null,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp, max = 360.dp)
                .clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Fit,
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center,
        ) {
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
                    text = "Vista previa $fileExtension",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Text(
                    text = localPath ?: "Archivo listo en DAIO",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun decodeIosImagePreview(path: String): ImageBitmap? {
    val raw = path.trim()
    if (raw.isEmpty()) return null
    return runCatching {
        val cleanPath = if (raw.startsWith("file://")) {
            NSURL.URLWithString(raw)?.path ?: raw.removePrefix("file://")
        } else {
            raw
        }
        val data = NSData.dataWithContentsOfFile(cleanPath) ?: return null
        val size = data.length.toInt()
        if (size <= 0) return null
        val src = data.bytes ?: return null
        val bytes = ByteArray(size)
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), src, data.length)
        }
        SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()
}
