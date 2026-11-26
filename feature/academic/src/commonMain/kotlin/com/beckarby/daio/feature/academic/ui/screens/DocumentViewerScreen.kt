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
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentUploadStatus

@Composable
internal fun DocumentViewerScreen(
    document: AcademicDocument?,
    subjectName: String?,
    onBackClick: () -> Unit,
    onDownloadClick: () -> Unit,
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
                        Box(
                            modifier = Modifier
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
                                    text = "Vista previa ${document.fileExtension}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = document.localPath ?: document.remoteUrl ?: "Archivo listo en DAIO",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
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
                    if (document.uploadStatus == DocumentUploadStatus.QueuedOffline ||
                        document.uploadStatus == DocumentUploadStatus.Failed
                    ) {
                        DaioButton(
                            text = "Reintentar subida ahora",
                            onClick = onRetryUploadClick,
                            variant = DaioButtonVariant.Primary,
                        )
                    }
                    DaioButton(
                        text = "Descargar copia local",
                        onClick = onDownloadClick,
                        variant = DaioButtonVariant.Secondary,
                    )
                    DaioButton(
                        text = "Compartir enlace",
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
