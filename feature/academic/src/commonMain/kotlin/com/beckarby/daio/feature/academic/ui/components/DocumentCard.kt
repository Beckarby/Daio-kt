package com.beckarby.daio.feature.academic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentDownloadStatus
import com.beckarby.daio.feature.academic.domain.model.DocumentUploadStatus

@Composable
internal fun DocumentCard(
    document: AcademicDocument,
    isDownloading: Boolean,
    onOpenViewer: () -> Unit,
    onShareClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onRetryUploadClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DaioCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenViewer),
        variant = DaioCardVariant.Filled,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // File type badge (matching 18_Gestion_de_documentos)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = DaioIcons.Document,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = document.fileExtension,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(Modifier.width(DaioSpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val unitPart = if (document.unitLabel.isNotBlank()) " · ${document.unitLabel}" else ""
                Text(
                    text = "${document.formattedSize()} · ${document.category.label}$unitPart",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val uploadLevel = when (document.uploadStatus) {
                        DocumentUploadStatus.Uploaded -> DaioStatusLevel.Success
                        DocumentUploadStatus.QueuedOffline -> DaioStatusLevel.Warning
                        DocumentUploadStatus.Uploading -> DaioStatusLevel.Info
                        DocumentUploadStatus.Failed -> DaioStatusLevel.Error
                    }
                    DaioStatusBadge(level = uploadLevel, label = document.uploadStatus.label)

                    if (document.downloadStatus == DocumentDownloadStatus.Downloaded ||
                        document.downloadStatus == DocumentDownloadStatus.Local
                    ) {
                        DaioStatusBadge(level = DaioStatusLevel.Info, label = "Offline")
                    }
                }
            }
        }

        Spacer(Modifier.height(DaioSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    IconButton(onClick = onShareClick, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = DaioIcons.Share,
                            contentDescription = "Compartir documento",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    if (isDownloading) {
                        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                    } else {
                        IconButton(onClick = onDownloadClick, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = DaioIcons.Download,
                                contentDescription = "Descargar",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (document.uploadStatus == DocumentUploadStatus.QueuedOffline ||
                    document.uploadStatus == DocumentUploadStatus.Failed
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        IconButton(onClick = onRetryUploadClick, modifier = Modifier.size(38.dp)) {
                            Icon(
                                imageVector = DaioIcons.Refresh,
                                contentDescription = "Reintentar subida",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
            ) {
                IconButton(onClick = onDeleteClick, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = DaioIcons.Delete,
                        contentDescription = "Eliminar documento",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
