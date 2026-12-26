package com.beckarby.daio.feature.academic.presentation

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beckarby.daio.core.common.ActivePeriodStore
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.platform.ConnectivityMonitor
import com.beckarby.daio.core.platform.DocumentPlatformActions
import com.beckarby.daio.core.platform.PickedFile
import com.beckarby.daio.core.platform.createPlatformDocumentActions
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentCategory
import com.beckarby.daio.feature.academic.domain.model.DocumentDownloadStatus
import com.beckarby.daio.feature.academic.domain.model.DocumentSortOrder
import com.beckarby.daio.feature.academic.domain.model.DocumentSourceType
import com.beckarby.daio.feature.academic.domain.model.DocumentUploadStatus
import com.beckarby.daio.feature.academic.domain.model.Subject
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.DocumentRepository
import com.beckarby.daio.feature.academic.domain.repository.SaveDocumentInput
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class DocumentSubjectOption(
    val id: String?,
    val label: String,
)

@Immutable
data class UploadDocumentDialogState(
    val title: String = "",
    val fileName: String = "",
    val sizeBytes: Long = 0L,
    val localPath: String? = null,
    val subjectId: String? = null,
    val category: DocumentCategory = DocumentCategory.StudyGuide,
    val unitLabel: String = "",
    val sourceType: DocumentSourceType = DocumentSourceType.LocalFile,
    val error: String? = null,
)

@Immutable
data class DocumentsUiState(
    val isOnline: Boolean = true,
    val subjectOptions: List<DocumentSubjectOption> = listOf(DocumentSubjectOption(null, "Todas las materias")),
    val selectedSubjectId: String? = null,
    val selectedSubjectLabel: String = "Todas las materias",
    val searchQuery: String = "",
    val selectedCategory: DocumentCategory? = null,
    val sortOrder: DocumentSortOrder = DocumentSortOrder.Date,
    val totalMatchingSubjectCount: Int = 0,
    val categoryCounts: Map<DocumentCategory, Int> = emptyMap(),
    val documents: List<AcademicDocument> = emptyList(),
    val queuedUploadCount: Int = 0,
    val downloadingIds: Set<String> = emptySet(),
    val statusMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentsViewModel(
    private val userId: String,
    private val documentRepository: DocumentRepository,
    private val academicRepository: AcademicRepository,
    private val activePeriodStore: ActivePeriodStore,
    private val connectivityMonitor: ConnectivityMonitor,
    initialSubjectId: String? = null,
    private val documentActions: DocumentPlatformActions = createPlatformDocumentActions(),
) : ViewModel() {

    private val selectedSubjectId = MutableStateFlow(initialSubjectId)
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<DocumentCategory?>(null)
    private val sortOrder = MutableStateFlow(DocumentSortOrder.Date)
    private val downloadingIds = MutableStateFlow<Set<String>>(emptySet())
    private val statusMessage = MutableStateFlow<String?>(null)

    private val _uploadDialog = MutableStateFlow<UploadDocumentDialogState?>(null)
    val uploadDialog: StateFlow<UploadDocumentDialogState?> = _uploadDialog.asStateFlow()

    private val subjectsFlow = activePeriodStore.activePeriod.flatMapLatest { period ->
        if (period == null) flowOf(emptyList())
        else academicRepository.observeSubjects(userId, period.id)
    }

    init {
        viewModelScope.launch {
            connectivityMonitor.isOnline
                .collect { online ->
                    if (online) {
                        val res = documentRepository.processUploadQueue(userId, isOnline = true)
                        if (res is AppResult.Success && res.value > 0) {
                            statusMessage.value = "Se subieron ${res.value} documento(s) pendientes al recuperar la red."
                        }
                    }
                }
        }
    }

    private data class FilterParams(
        val subjectId: String?,
        val query: String,
        val category: DocumentCategory?,
        val sortOrder: DocumentSortOrder,
    )

    private val filterParamsFlow = combine(
        selectedSubjectId,
        searchQuery,
        selectedCategory,
        sortOrder,
    ) { subId, query, cat, sort ->
        FilterParams(subId, query, cat, sort)
    }

    val uiState: StateFlow<DocumentsUiState> = combine(
        documentRepository.observeDocuments(userId),
        subjectsFlow,
        connectivityMonitor.isOnline,
        filterParamsFlow,
        downloadingIds,
        statusMessage,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allDocs = values[0] as List<AcademicDocument>
        @Suppress("UNCHECKED_CAST")
        val subjects = values[1] as List<Subject>
        val online = values[2] as Boolean
        val filters = values[3] as FilterParams
        @Suppress("UNCHECKED_CAST")
        val downloading = values[4] as Set<String>
        val message = values[5] as String?

        val subjectOptions = listOf(DocumentSubjectOption(null, "Todas las materias")) +
            subjects.map { DocumentSubjectOption(it.id, it.name) }
        val selectedSubjectLabel = subjectOptions.firstOrNull { it.id == filters.subjectId }?.label
            ?: "Todas las materias"

        val docsBySubject = if (filters.subjectId == null) {
            allDocs
        } else {
            allDocs.filter { it.subjectId == filters.subjectId }
        }

        val categoryCounts = DocumentCategory.entries.associateWith { cat ->
            docsBySubject.count { it.category == cat }
        }

        val normalizedQuery = filters.query.trim().lowercase()
        val filteredDocs = docsBySubject
            .filter { doc ->
                val matchesCat = filters.category == null || doc.category == filters.category
                val matchesQuery = normalizedQuery.isBlank() ||
                    doc.title.lowercase().contains(normalizedQuery) ||
                    doc.fileName.lowercase().contains(normalizedQuery) ||
                    doc.unitLabel.lowercase().contains(normalizedQuery)
                matchesCat && matchesQuery
            }
            .let { list ->
                when (filters.sortOrder) {
                    DocumentSortOrder.Date -> list.sortedByDescending { it.updatedAtMillis }
                    DocumentSortOrder.Alphabetical -> list.sortedBy { it.title.lowercase() }
                }
            }

        val queuedCount = allDocs.count {
            it.uploadStatus == DocumentUploadStatus.QueuedOffline ||
                it.uploadStatus == DocumentUploadStatus.Failed
        }

        DocumentsUiState(
            isOnline = online,
            subjectOptions = subjectOptions,
            selectedSubjectId = filters.subjectId,
            selectedSubjectLabel = selectedSubjectLabel,
            searchQuery = filters.query,
            selectedCategory = filters.category,
            sortOrder = filters.sortOrder,
            totalMatchingSubjectCount = docsBySubject.size,
            categoryCounts = categoryCounts,
            documents = filteredDocs,
            queuedUploadCount = queuedCount,
            downloadingIds = downloading,
            statusMessage = message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DocumentsUiState(),
    )

    fun selectSubject(subjectId: String?) {
        selectedSubjectId.value = subjectId
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun selectCategory(category: DocumentCategory?) {
        selectedCategory.value = category
    }

    fun selectSortOrder(order: DocumentSortOrder) {
        sortOrder.value = order
    }

    fun dismissStatusMessage() {
        statusMessage.value = null
    }

    fun openUploadDialog(
        sourceType: DocumentSourceType = DocumentSourceType.LocalFile,
        pickedFile: PickedFile? = null,
    ) {
        val defaultName = when {
            pickedFile != null -> pickedFile.name
            sourceType == DocumentSourceType.CameraScan -> "Apuntes_Escaneados.pdf"
            sourceType == DocumentSourceType.GoogleDrive -> "Guia_Google_Drive.pdf"
            else -> ""
        }
        val defaultSize = when {
            pickedFile != null -> pickedFile.sizeBytes
            sourceType == DocumentSourceType.CameraScan -> 1_250_000L
            sourceType == DocumentSourceType.GoogleDrive -> 2_100_000L
            else -> 0L
        }
        val defaultTitle = defaultName.substringBeforeLast('.', missingDelimiterValue = "")
        _uploadDialog.value = UploadDocumentDialogState(
            title = defaultTitle,
            fileName = defaultName,
            sizeBytes = defaultSize,
            localPath = pickedFile?.uriOrPath,
            subjectId = selectedSubjectId.value,
            category = if (sourceType == DocumentSourceType.CameraScan) {
                DocumentCategory.ClassNotes
            } else {
                DocumentCategory.StudyGuide
            },
            sourceType = sourceType,
        )
    }

    fun updateUploadDialog(transform: (UploadDocumentDialogState) -> UploadDocumentDialogState) {
        _uploadDialog.update { current -> current?.let(transform) }
    }

    fun applyPickedFile(
        pickedFile: PickedFile,
        sourceType: DocumentSourceType = DocumentSourceType.LocalFile,
    ) {
        _uploadDialog.update { current ->
            val base = current ?: UploadDocumentDialogState(
                subjectId = selectedSubjectId.value,
                category = if (sourceType == DocumentSourceType.CameraScan) {
                    DocumentCategory.ClassNotes
                } else {
                    DocumentCategory.StudyGuide
                },
            )
            val suggestedTitle = base.title.ifBlank {
                pickedFile.name.substringBeforeLast('.', missingDelimiterValue = pickedFile.name)
            }
            base.copy(
                title = suggestedTitle,
                fileName = pickedFile.name,
                sizeBytes = pickedFile.sizeBytes,
                localPath = pickedFile.uriOrPath,
                sourceType = sourceType,
                error = null,
            )
        }
    }

    fun dismissUploadDialog() {
        _uploadDialog.value = null
    }

    fun confirmUpload() {
        val dialog = _uploadDialog.value ?: return
        if (dialog.title.isBlank() || dialog.fileName.isBlank()) {
            _uploadDialog.value = dialog.copy(error = "Completa el título y selecciona un archivo")
            return
        }
        viewModelScope.launch {
            val isOnline = connectivityMonitor.isOnline.value
            val result = documentRepository.enqueueDocumentUpload(
                userId = userId,
                input = SaveDocumentInput(
                    subjectId = dialog.subjectId,
                    title = dialog.title,
                    fileName = dialog.fileName,
                    sizeBytes = dialog.sizeBytes.coerceAtLeast(1_024L),
                    category = dialog.category,
                    unitLabel = dialog.unitLabel,
                    localPath = dialog.localPath,
                    sourceType = dialog.sourceType,
                ),
                isOnline = isOnline,
            )
            when (result) {
                is AppResult.Success -> {
                    _uploadDialog.value = null
                    statusMessage.value = if (isOnline) {
                        "Documento subido correctamente."
                    } else {
                        "Guardado en cola sin conexión. Se subirá al volver la red."
                    }
                }
                is AppResult.Failure -> {
                    _uploadDialog.value = dialog.copy(error = result.error.readableMessage())
                }
            }
        }
    }

    fun retryQueue() {
        viewModelScope.launch {
            val online = connectivityMonitor.isOnline.value
            when (val res = documentRepository.processUploadQueue(userId, online)) {
                is AppResult.Success -> {
                    statusMessage.value = if (!online) {
                        "Sigues sin conexión. La cola se procesará al volver la red."
                    } else if (res.value > 0) {
                        "Se completó la subida de ${res.value} archivo(s)."
                    } else {
                        "No hay archivos pendientes en cola."
                    }
                }
                is AppResult.Failure -> {
                    statusMessage.value = res.error.readableMessage()
                }
            }
        }
    }

    fun retrySingleUpload(documentId: String) {
        viewModelScope.launch {
            when (val res = documentRepository.retryUpload(userId, documentId, connectivityMonitor.isOnline.value)) {
                is AppResult.Success -> statusMessage.value = "Subida completada."
                is AppResult.Failure -> statusMessage.value = res.error.readableMessage()
            }
        }
    }

    fun downloadDocument(documentId: String) {
        viewModelScope.launch {
            downloadingIds.update { it + documentId }
            val res = documentRepository.downloadDocument(userId, documentId, connectivityMonitor.isOnline.value)
            when (res) {
                is AppResult.Success -> {
                    val refreshed = documentRepository.observeDocuments(userId)
                        .first()
                        .firstOrNull { it.id == documentId }
                        ?: uiState.value.documents.firstOrNull { it.id == documentId }
                    val localPath = refreshed?.localPath
                    val savedPath = if (localPath != null) {
                        documentActions.saveCopyToDownloads(localPath, refreshed.fileName)
                    } else {
                        null
                    }
                    downloadingIds.update { it - documentId }
                    statusMessage.value = when {
                        savedPath != null -> "Copia guardada en $savedPath"
                        localPath != null -> "Archivo descargado y listo en la app."
                        else -> "No se pudo guardar la copia en Descargas."
                    }
                }
                is AppResult.Failure -> {
                    downloadingIds.update { it - documentId }
                    statusMessage.value = res.error.readableMessage()
                }
            }
        }
    }

    fun openDocument(doc: AcademicDocument) {
        val path = doc.localPath
        if (path.isNullOrBlank()) {
            statusMessage.value = "Este documento no tiene copia local para abrir."
            return
        }
        val opened = documentActions.openDocument(path, doc.fileName)
        if (!opened) {
            statusMessage.value = "No se encontró una aplicación compatible para abrir ${doc.fileName}."
        }
    }

    fun deleteDocument(documentId: String) {
        viewModelScope.launch {
            documentRepository.deleteDocument(userId, documentId)
        }
    }

    fun shareDocument(doc: AcademicDocument) {
        val fallback = doc.remoteUrl ?: doc.localPath ?: doc.fileName
        val shared = documentActions.shareDocument(
            localPath = doc.localPath,
            title = doc.title,
            fileName = doc.fileName,
            fallbackText = fallback,
        )
        if (!shared) {
            statusMessage.value = "Enlace listo para compartir: $fallback"
        }
    }
}

private fun AppError.readableMessage(): String = when (this) {
    is AppError.Network -> message ?: "Sin conexión a la red"
    is AppError.Validation -> message ?: fieldErrors.values.firstOrNull() ?: "Datos inválidos"
    is AppError.Unknown -> message ?: "Error inesperado"
    AppError.Unauthorized -> "Sesión expirada"
}
