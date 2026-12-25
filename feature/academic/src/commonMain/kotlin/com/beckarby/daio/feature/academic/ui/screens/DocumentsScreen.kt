package com.beckarby.daio.feature.academic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.beckarby.daio.core.designsystem.components.DaioBanner
import com.beckarby.daio.core.designsystem.components.DaioBannerVariant
import com.beckarby.daio.core.designsystem.components.DaioCard
import com.beckarby.daio.core.designsystem.components.DaioCardVariant
import com.beckarby.daio.core.designsystem.components.DaioFab
import com.beckarby.daio.core.designsystem.components.DaioFilterChip
import com.beckarby.daio.core.designsystem.components.DaioIcons
import com.beckarby.daio.core.designsystem.components.DaioSegmentedControl
import com.beckarby.daio.core.designsystem.components.DaioSelect
import com.beckarby.daio.core.designsystem.components.DaioSnackbarHost
import com.beckarby.daio.core.designsystem.components.DaioStatusBadge
import com.beckarby.daio.core.designsystem.components.DaioStatusLevel
import com.beckarby.daio.core.designsystem.components.DaioTextField
import com.beckarby.daio.core.designsystem.components.DaioTopBar
import com.beckarby.daio.core.designsystem.theme.DaioSpacing
import com.beckarby.daio.core.designsystem.theme.DaioTheme
import com.beckarby.daio.core.platform.PickedFile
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
@OptIn(ExperimentalMaterial3Api::class)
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
    onRetrySingleUpload: (String) -> Unit,
    onRetryQueue: () -> Unit,
    onDeleteDocument: (String) -> Unit,
    onDismissStatusMessage: () -> Unit,
    onUploadDialogUpdate: ((UploadDocumentDialogState) -> UploadDocumentDialogState) -> Unit,
    onUploadDialogConfirm: () -> Unit,
    onUploadDialogDismiss: () -> Unit,
    onLocalFilePicked: (PickedFile, DocumentSourceType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filePicker = remember { createPlatformFilePicker() }
    val scope = rememberCoroutineScope()
    val strings = DaioTheme.strings

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg,
            duration = SnackbarDuration.Short,
        )
        onDismissStatusMessage()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { DaioSnackbarHost(snackbarHostState) },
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
                contentDescription = strings.uploadDocumentButton,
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

                if (state.documents.isNotEmpty()) {
                    items(state.documents, key = { it.id }) { doc ->
                        DocumentCard(
                            document = doc,
                            onOpenViewer = { onOpenViewer(doc.id) },
                            onShareClick = { onShareDocument(doc) },
                            onRetryUploadClick = { onRetrySingleUpload(doc.id) },
                            onDeleteClick = { onDeleteDocument(doc.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }

                // Single upload prompt card ("Subir documentos / apuntes")
                item {
                    DaioCard(variant = DaioCardVariant.Outlined) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = DaioIcons.Upload,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Text(
                                text = strings.digitizeNotesTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = strings.digitizeNotesDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(DaioSpacing.xs))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val picked = filePicker.pickFile(listOf("*/*"))
                                            if (picked != null) {
                                                onLocalFilePicked(picked, DocumentSourceType.LocalFile)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = DaioSpacing.sm, vertical = 10.dp),
                                ) {
                                    Icon(DaioIcons.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.localFilesLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val picked = filePicker.capturePhoto()
                                            if (picked != null) {
                                                onLocalFilePicked(picked, DocumentSourceType.CameraScan)
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = DaioSpacing.sm, vertical = 10.dp),
                                ) {
                                    Icon(DaioIcons.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = strings.scanOrImageLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    scope.launch {
                                        val picked = filePicker.pickFromGoogleDrive()
                                        if (picked != null) {
                                            onLocalFilePicked(picked, DocumentSourceType.GoogleDrive)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(DaioIcons.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.openGoogleDriveLabel)
                            }
                        }
                    }
                }
            }
        }
    }

    if (uploadDialog != null) {
        val selectedSubjectLabel = state.subjectOptions
            .firstOrNull { it.id == uploadDialog.subjectId }
            ?.label
            ?: state.subjectOptions.firstOrNull()?.label
            ?: "Sin materia"

        val applyPickedToDialog: (PickedFile, DocumentSourceType) -> Unit = { picked, source ->
            onUploadDialogUpdate {
                it.copy(
                    title = it.title.ifBlank {
                        picked.name.substringBeforeLast('.', picked.name)
                    },
                    fileName = picked.name,
                    sizeBytes = picked.sizeBytes,
                    localPath = picked.uriOrPath,
                    sourceType = source,
                    category = if (source == DocumentSourceType.CameraScan) {
                        DocumentCategory.ClassNotes
                    } else {
                        it.category
                    },
                    error = null,
                )
            }
        }

        val pickLocalToDialog: () -> Unit = {
            scope.launch {
                val picked = filePicker.pickFile(listOf("*/*"))
                if (picked != null) applyPickedToDialog(picked, DocumentSourceType.LocalFile)
            }
        }

        val capturePhotoToDialog: () -> Unit = {
            scope.launch {
                val picked = filePicker.capturePhoto()
                if (picked != null) applyPickedToDialog(picked, DocumentSourceType.CameraScan)
            }
        }

        val pickDriveToDialog: () -> Unit = {
            scope.launch {
                val picked = filePicker.pickFromGoogleDrive()
                if (picked != null) applyPickedToDialog(picked, DocumentSourceType.GoogleDrive)
            }
        }

        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onUploadDialogDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = DaioSpacing.lg)
                    .padding(bottom = DaioSpacing.lg)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DaioSpacing.md),
            ) {
                Text(
                    text = strings.digitizeNotesTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                // File picker / preview card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    if (uploadDialog.fileName.isBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(DaioSpacing.md),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                        ) {
                            Icon(
                                imageVector = DaioIcons.Upload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = strings.tr("Selecciona un archivo o imagen", "Choose a file or image"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DaioSpacing.xs),
                            ) {
                                OutlinedButton(
                                    onClick = pickLocalToDialog,
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                ) {
                                    Icon(DaioIcons.Folder, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.tr("Archivo", "File"), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = capturePhotoToDialog,
                                    modifier = Modifier.weight(1f),
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                ) {
                                    Icon(DaioIcons.Camera, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.tr("Cámara", "Camera"), maxLines = 1)
                                }
                            }
                            TextButton(onClick = pickDriveToDialog) {
                                Icon(DaioIcons.Upload, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.openGoogleDriveLabel)
                            }
                        }
                    } else {
                        val ext = uploadDialog.fileName
                            .substringAfterLast('.', missingDelimiterValue = "DOC")
                            .uppercase()
                            .take(5)
                        val formattedSize = PickedFile(
                            name = uploadDialog.fileName,
                            sizeBytes = uploadDialog.sizeBytes.coerceAtLeast(1L),
                            uriOrPath = uploadDialog.localPath.orEmpty(),
                        ).formattedSize()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(DaioSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = ext,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.width(DaioSpacing.sm))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uploadDialog.fileName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = formattedSize,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(
                                onClick = pickLocalToDialog,
                            ) {
                                Text("Cambiar")
                            }
                        }
                    }
                }

                DaioTextField(
                    value = uploadDialog.title,
                    onValueChange = { v -> onUploadDialogUpdate { it.copy(title = v, error = null) } },
                    label = strings.tr("Título del documento", "Document title"),
                    placeholder = strings.tr("Ej. Guía de ejercicios Unidad 2", "e.g. Unit 2 Study Guide"),
                )

                if (state.subjectOptions.size > 1) {
                    DaioSelect(
                        selectedLabel = selectedSubjectLabel,
                        options = state.subjectOptions.map { it.id to it.label },
                        onOptionSelected = { sid -> onUploadDialogUpdate { it.copy(subjectId = sid) } },
                        label = strings.subjectLabel,
                    )
                }

                DaioSelect(
                    selectedLabel = uploadDialog.category.label,
                    options = DocumentCategory.entries.map { it to it.label },
                    onOptionSelected = { cat -> onUploadDialogUpdate { it.copy(category = cat) } },
                    label = strings.tr("Categoría", "Category"),
                )

                DaioTextField(
                    value = uploadDialog.unitLabel,
                    onValueChange = { v -> onUploadDialogUpdate { it.copy(unitLabel = v) } },
                    label = if (uploadDialog.category == DocumentCategory.Other) {
                        strings.tr("Especifica la categoría", "Specify category")
                    } else {
                        strings.tr("Unidad o etiqueta (opcional)", "Unit or tag (optional)")
                    },
                    placeholder = if (uploadDialog.category == DocumentCategory.Other) {
                        strings.tr("Ej. Resumen, Libro, Diapositivas...", "e.g. Summary, Book, Slides...")
                    } else {
                        strings.tr("Ej. Unidad 1", "e.g. Unit 1")
                    },
                )

                if (uploadDialog.error != null) {
                    Text(
                        text = uploadDialog.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DaioSpacing.sm),
                ) {
                    OutlinedButton(
                        onClick = onUploadDialogDismiss,
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(strings.cancelLabel)
                    }
                    Button(
                        onClick = onUploadDialogConfirm,
                        enabled = uploadDialog.title.isNotBlank() && uploadDialog.fileName.isNotBlank(),
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Text(strings.uploadConfirmLabel)
                    }
                }
            }
        }
    }
}
