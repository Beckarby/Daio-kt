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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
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
    onShareToDaioUserClick: ((String) -> Unit)? = null,
    onRetryUploadClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = DaioTheme.strings
    var showShareDialog by remember { mutableStateOf(false) }
    var shareEmail by remember { mutableStateOf("") }
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = s.tr("Visor de Documento", "Document Viewer"),
                onBackClick = onBackClick,
                backContentDescription = s.backLabel,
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
                    Text(s.tr("Documento no encontrado", "Document not found"), style = MaterialTheme.typography.bodyLarge)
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
                            actionLabel = s.closeLabel,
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
                                text = "${s.subjectLabel}: $subjectName",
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
                            text = s.tr("Estado y detalles", "Status & details"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.height(DaioSpacing.xs))
                        Text("${s.tr("Origen", "Source")}: ${document.sourceType.label}", style = MaterialTheme.typography.bodyMedium)
                        Text("${s.tr("Subida", "Upload")}: ${document.uploadStatus.label}", style = MaterialTheme.typography.bodyMedium)
                        Text("${s.tr("Descarga", "Download")}: ${document.downloadStatus.label}", style = MaterialTheme.typography.bodyMedium)
                        if (document.unitLabel.isNotBlank()) {
                            Text("${s.tr("Unidad", "Unit")}: ${document.unitLabel}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    // Actions
                    if (!document.localPath.isNullOrBlank()) {
                        DaioButton(
                            text = s.tr("Abrir archivo", "Open file"),
                            onClick = onOpenFileClick,
                            variant = DaioButtonVariant.Primary,
                        )
                    }
                    if (document.uploadStatus == DocumentUploadStatus.QueuedOffline ||
                        document.uploadStatus == DocumentUploadStatus.Failed
                    ) {
                        DaioButton(
                            text = s.tr("Reintentar subida ahora", "Retry upload now"),
                            onClick = onRetryUploadClick,
                            variant = DaioButtonVariant.Secondary,
                        )
                    }
                    if (onShareToDaioUserClick != null &&
                        document.uploadStatus == DocumentUploadStatus.Uploaded
                    ) {
                        DaioButton(
                            text = s.tr("Enviar a estudiante en Daio", "Send to Daio student"),
                            onClick = { showShareDialog = true },
                            variant = DaioButtonVariant.Secondary,
                        )
                    }
                    DaioButton(
                        text = s.tr("Compartir documento", "Share document"),
                        onClick = onShareClick,
                        variant = DaioButtonVariant.Secondary,
                    )
                    DaioButton(
                        text = s.tr("Eliminar documento", "Delete document"),
                        onClick = onDeleteClick,
                        variant = DaioButtonVariant.Destructive,
                    )
                }
            }
        }
    }

    if (showShareDialog && onShareToDaioUserClick != null) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text(s.tr("Enviar documento en Daio", "Send document in Daio")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    Text(
                        text = s.tr(
                            "Envía una invitación con este documento a otro estudiante de Daio.",
                            "Send an invitation with this document to another Daio student.",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DaioTextField(
                        value = shareEmail,
                        onValueChange = { shareEmail = it },
                        label = s.tr("Correo electrónico", "Email"),
                        placeholder = s.tr("ej. correo@ejemplo.com", "e.g. student@example.com"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = shareEmail.isNotBlank(),
                    onClick = {
                        val cleaned = shareEmail.trim()
                        if (cleaned.isNotBlank()) {
                            onShareToDaioUserClick(cleaned)
                            shareEmail = ""
                            showShareDialog = false
                        }
                    },
                ) {
                    Text(s.tr("Enviar", "Send"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text(s.cancelLabel) }
            },
        )
    }
}
