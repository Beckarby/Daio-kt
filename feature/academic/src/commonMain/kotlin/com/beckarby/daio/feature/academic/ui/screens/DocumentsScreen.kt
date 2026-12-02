package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioButton
import com.beckarby.daio.core.designsystem.components.DaioButtonVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioEmptyState
import com.beckarby.daio.core.designsystem.components.DaioFab
import com.beckarby.daio.core.designsystem.components.DaioFilterChip
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.platform.PickedFile
import com.beckarby.daio.core.platform.createPlatformExternalBrowser
import com.beckarby.daio.core.platform.createPlatformFilePicker
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentCategory
import com.beckarby.daio.feature.academic.domain.model.DocumentSortOrder
import com.beckarby.daio.feature.academic.domain.model.DocumentSourceType
import com.beckarby.daio.feature.academic.presentation.DocumentsUiState
import com.beckarby.daio.feature.academic.presentation.UploadDocumentDialogState
import com.beckarby.daio.feature.academic.ui.components.DocumentCard
import kotlinx.coroutines.launch

/**
 * 18_Gestion_de_documentos
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DocumentsScreen(
    state: DocumentsUiState,
    uploadDialog: UploadDocumentDialogState?,
    onBackClick: () -> Unit,
    onSubjectSelected: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (DocumentCategory?) -> Unit,
    onSortOrderSelected: (DocumentSortOrder) -> Unit,
    onOpenUploadDialog: (DocumentSourceType) -> Unit,
    onOpenViewer: (String) -> Unit,
    onShareDocument: (AcademicDocument) -> Unit,
    onDownloadDocument: (String) -> Unit,
    onRetrySingleUpload: (String) -> Unit,
    onRetryQueue: () -> Unit,
    onDeleteDocument: (String) -> Unit,
    onDismissStatusMessage: () -> Unit,
    onUploadDialogUpdate: ((UploadDocumentDialogState) -> UploadDocumentDialogState) -> Unit,
    onUploadDialogConfirm: () -> Unit,
    onUploadDialogDismiss: () -> Unit,
    onLocalFilePicked: (PickedFile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filePicker = remember { createPlatformFilePicker() }
    val externalBrowser = remember { createPlatformExternalBrowser() }
    val scope = rememberCoroutineScope()
    val strings = DaioTheme.strings

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            DaioTopBar(
                title = strings.documentsTitle,
                onBackClick = onBackClick,
                backContentDescription = strings.backLabel,
            )
        },
        floatingActionButton = {
            DaioFab(
                onClick = { onOpenUploadDialog(DocumentSourceType.LocalFile) },
                contentDescription = "Subir documento",
            )
        },
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = DaioSpacing.lg,
                    end = DaioSpacing.lg,
                    top = DaioSpacing.md,
                    bottom = DaioSpacing.xxl * 2,
                ),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                if (state.statusMessage != null) {
                    item {
                        DaioBanner(
                            message = state.statusMessage,
                            variant = DaioBannerVariant.Info,
                            actionLabel = "Cerrar",
                            onActionClick = onDismissStatusMessage,
                        )
                    }
                }

                if (state.queuedUploadCount > 0) {
                    item {
                        DaioBanner(
                            message = "${state.queuedUploadCount} archivo(s) en cola de subida",
                            variant = if (state.isOnline) DaioBannerVariant.Info else DaioBannerVariant.Warning,
                            actionLabel = "Reintentar",
                            onActionClick = onRetryQueue,
                        )
                    }
                }

                // Subject selector + attachment count badge
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs)) {
                        DaioSelect(
                            selectedLabel = state.selectedSubjectLabel,
                            options = state.subjectOptions.map { it.id to it.label },
                            onOptionSelected = onSubjectSelected,
                            label = strings.subjectLabel,
                        )
                        DaioStatusBadge(
                            level = DaioStatusLevel.Success,
                            label = "${state.totalMatchingSubjectCount} ${strings.attachmentsSuffix}",
                        )
                    }
                }

                // Search bar
                item {
                    DaioTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = strings.searchDocumentsPlaceholder,
                        leadingIcon = { Icon(DaioIcons.Search, contentDescription = null) },
                    )
                }

                // Category filter chips
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                    ) {
                        item {
                            DaioFilterChip(
                                label = "Todos (${state.totalMatchingSubjectCount})",
                                selected = state.selectedCategory == null,
                                onClick = { onCategorySelected(null) },
                            )
                        }
                        items(DocumentCategory.entries) { category ->
                            val count = state.categoryCounts[category] ?: 0
                            DaioFilterChip(
                                label = if (count > 0) "${category.label} ($count)" else category.label,
                                selected = state.selectedCategory == category,
                                onClick = { onCategorySelected(category) },
                            )
                        }
                    }
                }

                // Header "Archivos" + Sort toggle (Fecha / Alfabético)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Archivos",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        DaioSegmentedControl(
                            options = DocumentSortOrder.entries.map { it.label },
                            selectedIndex = DocumentSortOrder.entries.indexOf(state.sortOrder),
                            onOptionSelected = { index ->
                                onSortOrderSelected(DocumentSortOrder.entries[index])
                            },
                            modifier = Modifier.width(190.dp),
                        )
                    }
                }

                if (state.documents.isEmpty()) {
                    item {
                        DaioEmptyState(
                            title = "Sin documentos",
                            description = "Sube guías de estudio, talleres o digitaliza apuntes con el botón +.",
                            actionLabel = "Subir documento",
                            onActionClick = { onOpenUploadDialog(DocumentSourceType.LocalFile) },
                        )
                    }
                } else {
                    items(state.documents, key = { it.id }) { doc ->
                        DocumentCard(
                            document = doc,
                            isDownloading = doc.id in state.downloadingIds,
                            onOpenViewer = { onOpenViewer(doc.id) },
                            onShareClick = { onShareDocument(doc) },
                            onDownloadClick = { onDownloadDocument(doc.id) },
                            onRetryUploadClick = { onRetrySingleUpload(doc.id) },
                            onDeleteClick = { onDeleteDocument(doc.id) },
                        )
                    }
                }

                // "Digitalizar Apuntes" card matching mockup 18
                item {
                    DaioCard(variant = DaioCardVariant.Outlined) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                        ) {
                            Icon(
                                imageVector = DaioIcons.Camera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = strings.digitizeNotesTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = strings.digitizeNotesDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                            ) {
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            val picked = filePicker.pickFile()
                                            if (picked != null) {
                                                onLocalFilePicked(picked)
                                            }
                                        }
                                    },
                                ) {
                                    Icon(DaioIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.scanOrImageLabel)
                                }
                                TextButton(
                                    onClick = {
                                        externalBrowser.openUrl("https://drive.google.com")
                                    },
                                ) {
                                    Icon(DaioIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.openGoogleDriveLabel)
                                }
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            val picked = filePicker.pickFile()
                                            if (picked != null) {
                                                onLocalFilePicked(picked)
                                            }
                                        }
                                    },
                                ) {
                                    Icon(DaioIcons.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.localFilesLabel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uploadDialog != null) {
        AlertDialog(
            onDismissRequest = onUploadDialogDismiss,
            title = { Text("Subir Documento") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm)) {
                    DaioTextField(
                        value = uploadDialog.title,
                        onValueChange = { v -> onUploadDialogUpdate { it.copy(title = v, error = null) } },
                        label = "Título del documento",
                    )
                    DaioTextField(
                        value = uploadDialog.fileName,
                        onValueChange = { v -> onUploadDialogUpdate { it.copy(fileName = v, error = null) } },
                        label = "Nombre de archivo",
                    )
                    DaioButton(
                        text = "Seleccionar archivo local",
                        onClick = {
                            scope.launch {
                                val picked = filePicker.pickFile()
                                if (picked != null) {
                                    onUploadDialogUpdate {
                                        it.copy(
                                            title = it.title.ifBlank {
                                                picked.name.substringBeforeLast('.', picked.name)
                                            },
                                            fileName = picked.name,
                                            sizeBytes = picked.sizeBytes,
                                            localPath = picked.uriOrPath,
                                            sourceType = DocumentSourceType.LocalFile,
                                            error = null,
                                        )
                                    }
                                }
                            }
                        },
                        variant = DaioButtonVariant.Secondary,
                    )
                    DaioSelect(
                        selectedLabel = uploadDialog.category.label,
                        options = DocumentCategory.entries.map { it to it.label },
                        onOptionSelected = { cat -> onUploadDialogUpdate { it.copy(category = cat) } },
                        label = "Categoría",
                    )
                    DaioTextField(
                        value = uploadDialog.unitLabel,
                        onValueChange = { v -> onUploadDialogUpdate { it.copy(unitLabel = v) } },
                        label = if (uploadDialog.category == DocumentCategory.Other) {
                            "Especifica la categoría"
                        } else {
                            "Unidad o etiqueta (opcional)"
                        },
                        placeholder = if (uploadDialog.category == DocumentCategory.Other) {
                            "Ej. Resumen, Libro, Diapositivas..."
                        } else {
                            "Ej. Unidad 1"
                        },
                    )
                    if (uploadDialog.error != null) {
                        Text(
                            text = uploadDialog.error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onUploadDialogConfirm) { Text("Subir") }
            },
            dismissButton = {
                TextButton(onClick = onUploadDialogDismiss) { Text("Cancelar") }
            },
        )
    }
}
