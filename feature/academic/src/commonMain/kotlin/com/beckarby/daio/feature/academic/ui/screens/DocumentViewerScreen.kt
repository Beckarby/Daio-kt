package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentUploadStatus
import com.beckarby.daio.feature.academic.ui.components.DocumentPreviewSurface

@Composable
internal fun DocumentViewerScreen(
    document: AcademicDocument?,
    subjectName: String?,
    statusMessage: String? = null,
    onDismissStatusMessage: () -> Unit = {},
    onBackClick: () -> Unit,
    onOpenFileClick: () -> Unit = {},
    onShareClick: () -> Unit,
    onRetryUploadClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = "Visor de Documento",
                onBackClick = onBackClick,
                backContentDescription = "Volver",
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (document == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Documento no encontrado", style = MaterialTheme.typography.bodyLarge)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(DaioSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
                ) {
                    if (statusMessage != null) {
                        DaioBanner(
                            message = statusMessage,
                            variant = DaioBannerVariant.Info,
                            actionLabel = "Cerrar",
                            onActionClick = onDismissStatusMessage,
                        )
                    }

                    DaioCard(variant = DaioCardVariant.Filled) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DaioStatusBadge(DaioStatusLevel.Info, document.fileExtension)
                            DaioStatusBadge(DaioStatusLevel.Success, document.category.label)
                        }
                        Spacer(Modifier.height(DaioSpacing.sm))
                        Text(
                            text = document.title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${document.fileName} · ${document.formattedSize()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (subjectName != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Materia: $subjectName",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // Preview area
                    DaioCard(variant = DaioCardVariant.Outlined) {
                        DocumentPreviewSurface(
                            localPath = document.localPath,
                            fileExtension = document.fileExtension,
                        )
                    }

                    // Metadata & Sync status
                    DaioCard(variant = DaioCardVariant.Filled) {
                        Text(
                            text = "Estado y detalles",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(DaioSpacing.xs))
                        Text("Origen: ${document.sourceType.label}", style = MaterialTheme.typography.bodyMedium)
                        Text("Subida: ${document.uploadStatus.label}", style = MaterialTheme.typography.bodyMedium)
                        Text("Descarga: ${document.downloadStatus.label}", style = MaterialTheme.typography.bodyMedium)
                        if (document.unitLabel.isNotBlank()) {
                            Text("Unidad: ${document.unitLabel}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    // Actions
                    if (!document.localPath.isNullOrBlank()) {
                        DaioButton(
                            text = "Abrir archivo",
                            onClick = onOpenFileClick,
                            variant = DaioButtonVariant.Primary,
                        )
                    }
                    if (document.uploadStatus == DocumentUploadStatus.QueuedOffline ||
                        document.uploadStatus == DocumentUploadStatus.Failed
                    ) {
                        DaioButton(
                            text = "Reintentar subida ahora",
                            onClick = onRetryUploadClick,
                            variant = DaioButtonVariant.Secondary,
                        )
                    }
                    DaioButton(
                        text = "Compartir documento",
                        onClick = onShareClick,
                        variant = DaioButtonVariant.Secondary,
                    )
                    DaioButton(
                        text = "Eliminar documento",
                        onClick = onDeleteClick,
                        variant = DaioButtonVariant.Destructive,
                    )
                }
            }
        }
    }
}
