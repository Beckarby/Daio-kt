package com.beckarby.daio.feature.academic.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.database.Document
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

        val uploadStatus = if (isOnline) DocumentUploadStatus.Uploaded else DocumentUploadStatus.QueuedOffline
        val remoteUrl = if (isOnline) "https://cdn.daio.app/docs/$id/$trimmedFile" else null
        val downloadStatus = if (input.localPath != null) {
            DocumentDownloadStatus.Local
        } else {
            DocumentDownloadStatus.Downloaded
        }
        val syncState = if (isOnline) 0L else 1L

        database.documentQueries.upsertDocumentLocal(
            id = id,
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
        return AppResult.Success(id)
    }

    override suspend fun processUploadQueue(userId: String, isOnline: Boolean): AppResult<Int> =
        withContext(Dispatchers.Default) {
            processUploadQueueInternal(userId, isOnline)
        }

    private suspend fun processUploadQueueInternal(userId: String, isOnline: Boolean): AppResult<Int> {
        if (!isOnline) return AppResult.Success(0)
        val pending = database.documentQueries.selectPendingUploadDocuments(userId).executeAsList()
        if (pending.isEmpty()) return AppResult.Success(0)

        val now = clock.nowMillis()
        database.transaction {
            pending.forEach { row ->
                database.documentQueries.updateDocumentUploadStatus(
                    upload_status = DocumentUploadStatus.Uploaded.name,
                    remote_url = "https://cdn.daio.app/docs/${row.id}/${row.file_name}",
                    sync_state = 0L,
                    updated_at = now,
                    id = row.id,
                )
            }
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(pending.size)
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

        database.documentQueries.updateDocumentUploadStatus(
            upload_status = DocumentUploadStatus.Uploaded.name,
            remote_url = "https://cdn.daio.app/docs/${row.id}/${row.file_name}",
            sync_state = 0L,
            updated_at = now,
            id = documentId,
        )
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(Unit)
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
        if (row.local_path == null && !isOnline) {
            return AppResult.Failure(AppError.Network("Sin conexión para descargar este archivo"))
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
            val now = clock.nowMillis()
            database.documentQueries.softDeleteDocument(
                deleted_at = now,
                updated_at = now,
                id = documentId,
            )
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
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
