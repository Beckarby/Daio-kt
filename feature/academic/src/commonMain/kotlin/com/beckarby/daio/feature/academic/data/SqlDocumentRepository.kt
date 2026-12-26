package com.beckarby.daio.feature.academic.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.database.Document
import com.beckarby.daio.core.network.DaioApiClient
import com.beckarby.daio.core.platform.DocumentPlatformActions
import com.beckarby.daio.core.platform.createPlatformDocumentActions
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentCategory
import com.beckarby.daio.feature.academic.domain.model.DocumentDownloadStatus
import com.beckarby.daio.feature.academic.domain.model.DocumentSourceType
import com.beckarby.daio.feature.academic.domain.model.DocumentUploadStatus
import com.beckarby.daio.feature.academic.domain.repository.DocumentRepository
import com.beckarby.daio.feature.academic.domain.repository.SaveDocumentInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDocumentRepository(
    private val database: DaioDatabase,
    private val idGenerator: IdGenerator,
    private val clock: DaioClock,
    private val syncEngine: SyncEngine? = null,
    private val apiClient: DaioApiClient? = null,
    private val documentActions: DocumentPlatformActions = createPlatformDocumentActions(),
) : DocumentRepository {

    override fun observeDocuments(userId: String): Flow<List<AcademicDocument>> =
        database.documentQueries.selectActiveDocumentsByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun enqueueDocumentUpload(
        userId: String,
        input: SaveDocumentInput,
        isOnline: Boolean,
    ): AppResult<String> = withContext(Dispatchers.Default) {
        enqueueDocumentUploadInternal(userId, input, isOnline)
    }

    private suspend fun enqueueDocumentUploadInternal(
        userId: String,
        input: SaveDocumentInput,
        isOnline: Boolean,
    ): AppResult<String> {
        val trimmedTitle = input.title.trim()
        val trimmedFile = input.fileName.trim()
        if (trimmedTitle.isBlank() || trimmedFile.isBlank()) {
            return AppResult.Failure(
                AppError.Validation(message = "Ingresa un título y selecciona un archivo"),
            )
        }

        val id = idGenerator.nextId()
        val now = clock.nowMillis()
        val extension = trimmedFile.substringAfterLast('.', missingDelimiterValue = "PDF")
            .uppercase()
            .take(6)

        val remoteUpload = if (userId != "local-user" && isOnline && input.subjectId != null && input.localPath != null && apiClient != null) {
            val bytes = documentActions.readDocumentBytes(input.localPath)
            if (bytes != null) {
                apiClient.uploadSubjectDocument(
                    userSubjectId = input.subjectId,
                    fileName = trimmedFile,
                    bytes = bytes,
                    mimeType = guessMimeType(trimmedFile),
                )
            } else {
                null
            }
        } else {
            null
        }

        val resolvedId = if (remoteUpload is AppResult.Success) remoteUpload.value.document_id else id
        val uploadStatus = if (remoteUpload is AppResult.Success) {
            DocumentUploadStatus.Uploaded
        } else {
            DocumentUploadStatus.QueuedOffline
        }
        val remoteUrl = if (remoteUpload is AppResult.Success) remoteUpload.value.document_url else null
        val downloadStatus = if (input.localPath != null) {
            DocumentDownloadStatus.Local
        } else {
            DocumentDownloadStatus.Downloaded
        }
        val syncState = if (remoteUpload is AppResult.Success) 0L else 1L

        database.documentQueries.upsertDocumentLocal(
            id = resolvedId,
            user_id = userId,
            subject_id = input.subjectId,
            title = trimmedTitle,
            file_name = trimmedFile,
            file_extension = extension,
            size_bytes = input.sizeBytes.coerceAtLeast(1L),
            category = input.category.name,
            unit_label = input.unitLabel.trim(),
            local_path = input.localPath,
            remote_url = remoteUrl,
            upload_status = uploadStatus.name,
            download_status = downloadStatus.name,
            source_type = input.sourceType.name,
            updated_at = now,
            sync_state = syncState,
        )
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(resolvedId)
    }

    override suspend fun processUploadQueue(userId: String, isOnline: Boolean): AppResult<Int> =
        withContext(Dispatchers.Default) {
            processUploadQueueInternal(userId, isOnline)
        }

    private suspend fun processUploadQueueInternal(userId: String, isOnline: Boolean): AppResult<Int> {
        if (userId == "local-user" || !isOnline || apiClient == null) return AppResult.Success(0)
        val pending = database.documentQueries.selectPendingUploadDocuments(userId).executeAsList()
        if (pending.isEmpty()) return AppResult.Success(0)

        val now = clock.nowMillis()
        var uploadedCount = 0
        pending.forEach { row ->
            val subjectId = row.subject_id ?: return@forEach
            val localPath = row.local_path ?: return@forEach
            val bytes = documentActions.readDocumentBytes(localPath) ?: return@forEach
            when (
                val res = apiClient.uploadSubjectDocument(
                    userSubjectId = subjectId,
                    fileName = row.file_name,
                    bytes = bytes,
                    mimeType = guessMimeType(row.file_name),
                )
            ) {
                is AppResult.Success -> {
                    val serverId = res.value.document_id
                    database.transaction {
                        if (serverId.isNotBlank() && serverId != row.id) {
                            database.documentQueries.hardDeleteDocumentById(row.id)
                            database.documentQueries.upsertDocumentLocal(
                                id = serverId,
                                user_id = row.user_id,
                                subject_id = row.subject_id,
                                title = row.title,
                                file_name = row.file_name,
                                file_extension = row.file_extension,
                                size_bytes = row.size_bytes,
                                category = row.category,
                                unit_label = row.unit_label,
                                local_path = row.local_path,
                                remote_url = res.value.document_url,
                                upload_status = DocumentUploadStatus.Uploaded.name,
                                download_status = row.download_status,
                                source_type = row.source_type,
                                updated_at = now,
                                sync_state = 0L,
                            )
                        } else {
                            database.documentQueries.updateDocumentUploadStatus(
                                upload_status = DocumentUploadStatus.Uploaded.name,
                                remote_url = res.value.document_url,
                                sync_state = 0L,
                                updated_at = now,
                                id = row.id,
                            )
                        }
                    }
                    uploadedCount++
                }
                is AppResult.Failure -> Unit
            }
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(uploadedCount)
    }

    override suspend fun retryUpload(
        userId: String,
        documentId: String,
        isOnline: Boolean,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        retryUploadInternal(userId, documentId, isOnline)
    }

    private suspend fun retryUploadInternal(
        userId: String,
        documentId: String,
        isOnline: Boolean,
    ): AppResult<Unit> {
        val row = database.documentQueries.selectDocumentById(documentId).executeAsOneOrNull()
            ?: return AppResult.Failure(AppError.Unknown("Documento no encontrado"))
        val now = clock.nowMillis()
        if (!isOnline) {
            database.documentQueries.updateDocumentUploadStatus(
                upload_status = DocumentUploadStatus.Failed.name,
                remote_url = row.remote_url,
                sync_state = 1L,
                updated_at = now,
                id = documentId,
            )
            return AppResult.Failure(AppError.Network("Sin conexión. Se reintentará al recuperar la red."))
        }

        val subjectId = row.subject_id
        val localPath = row.local_path
        if (userId != "local-user" && apiClient != null && subjectId != null && localPath != null) {
            val bytes = documentActions.readDocumentBytes(localPath)
            if (bytes != null) {
                when (
                    val res = apiClient.uploadSubjectDocument(
                        userSubjectId = subjectId,
                        fileName = row.file_name,
                        bytes = bytes,
                        mimeType = guessMimeType(row.file_name),
                    )
                ) {
                    is AppResult.Success -> {
                        val serverId = res.value.document_id
                        database.transaction {
                            if (serverId.isNotBlank() && serverId != documentId) {
                                database.documentQueries.hardDeleteDocumentById(documentId)
                                database.documentQueries.upsertDocumentLocal(
                                    id = serverId,
                                    user_id = row.user_id,
                                    subject_id = row.subject_id,
                                    title = row.title,
                                    file_name = row.file_name,
                                    file_extension = row.file_extension,
                                    size_bytes = row.size_bytes,
                                    category = row.category,
                                    unit_label = row.unit_label,
                                    local_path = row.local_path,
                                    remote_url = res.value.document_url,
                                    upload_status = DocumentUploadStatus.Uploaded.name,
                                    download_status = row.download_status,
                                    source_type = row.source_type,
                                    updated_at = now,
                                    sync_state = 0L,
                                )
                            } else {
                                database.documentQueries.updateDocumentUploadStatus(
                                    upload_status = DocumentUploadStatus.Uploaded.name,
                                    remote_url = res.value.document_url,
                                    sync_state = 0L,
                                    updated_at = now,
                                    id = documentId,
                                )
                            }
                        }
                        syncEngine?.refreshPendingStatus(userId)
                        return AppResult.Success(Unit)
                    }
                    is AppResult.Failure -> {
                        database.documentQueries.updateDocumentUploadStatus(
                            upload_status = DocumentUploadStatus.Failed.name,
                            remote_url = row.remote_url,
                            sync_state = 1L,
                            updated_at = now,
                            id = documentId,
                        )
                        return res
                    }
                }
            }
        }

        database.documentQueries.updateDocumentUploadStatus(
            upload_status = DocumentUploadStatus.QueuedOffline.name,
            remote_url = row.remote_url,
            sync_state = 1L,
            updated_at = now,
            id = documentId,
        )
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Failure(
            AppError.Validation(message = "El documento quedó en cola local (falta archivo o materia vinculada)."),
        )
    }

    override suspend fun downloadDocument(
        userId: String,
        documentId: String,
        isOnline: Boolean,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        downloadDocumentInternal(userId, documentId, isOnline)
    }

    private suspend fun downloadDocumentInternal(
        userId: String,
        documentId: String,
        isOnline: Boolean,
    ): AppResult<Unit> {
        val row = database.documentQueries.selectDocumentById(documentId).executeAsOneOrNull()
            ?: return AppResult.Failure(AppError.Unknown("Documento no encontrado"))
        if (row.local_path == null) {
            if (!isOnline) {
                return AppResult.Failure(AppError.Network("Sin conexión para descargar este archivo"))
            }
            if (userId != "local-user" && apiClient != null) {
                return when (val download = apiClient.downloadDocument(documentId)) {
                    is AppResult.Success -> {
                        val savedPath = documentActions.writeDocumentBytes(row.file_name, download.value)
                        if (savedPath != null) {
                            database.documentQueries.updateDocumentLocalPathAndDownload(
                                local_path = savedPath,
                                download_status = DocumentDownloadStatus.Downloaded.name,
                                updated_at = clock.nowMillis(),
                                id = documentId,
                            )
                            AppResult.Success(Unit)
                        } else {
                            AppResult.Failure(AppError.Unknown("No se pudo guardar el archivo en el dispositivo."))
                        }
                    }
                    is AppResult.Failure -> download
                }
            }
            return AppResult.Failure(AppError.Validation(message = "Este archivo aún no tiene copia local disponible."))
        }
        database.documentQueries.updateDocumentDownloadStatus(
            download_status = DocumentDownloadStatus.Downloaded.name,
            updated_at = clock.nowMillis(),
            id = documentId,
        )
        return AppResult.Success(Unit)
    }

    override suspend fun deleteDocument(userId: String, documentId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            if (userId != "local-user") {
                apiClient?.deleteDocument(documentId)
            }
            val now = clock.nowMillis()
            database.documentQueries.softDeleteDocument(
                deleted_at = now,
                updated_at = now,
                id = documentId,
            )
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
        }

    private fun guessMimeType(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "txt" -> "text/plain"
        "csv" -> "text/csv"
        "doc" -> "application/msword"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "xls" -> "application/vnd.ms-excel"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "ppt" -> "application/vnd.ms-powerpoint"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        else -> "application/octet-stream"
    }
}

private fun Document.toDomain(): AcademicDocument = AcademicDocument(
    id = id,
    subjectId = subject_id,
    title = title,
    fileName = file_name,
    fileExtension = file_extension,
    sizeBytes = size_bytes,
    category = DocumentCategory.fromStorage(category),
    unitLabel = unit_label,
    localPath = local_path,
    remoteUrl = remote_url,
    uploadStatus = DocumentUploadStatus.fromStorage(upload_status),
    downloadStatus = DocumentDownloadStatus.fromStorage(download_status),
    sourceType = DocumentSourceType.fromStorage(source_type),
    updatedAtMillis = updated_at,
)
