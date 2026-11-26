package com.beckarby.daio.feature.academic.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentCategory
import com.beckarby.daio.feature.academic.domain.model.DocumentSourceType
import kotlinx.coroutines.flow.Flow

data class SaveDocumentInput(
    val subjectId: String?,
    val title: String,
    val fileName: String,
    val sizeBytes: Long,
    val category: DocumentCategory,
    val unitLabel: String,
    val localPath: String?,
    val sourceType: DocumentSourceType,
)

interface DocumentRepository {
    fun observeDocuments(userId: String): Flow<List<AcademicDocument>>

    suspend fun enqueueDocumentUpload(
        userId: String,
        input: SaveDocumentInput,
        isOnline: Boolean,
    ): AppResult<String>

    suspend fun processUploadQueue(
        userId: String,
        isOnline: Boolean,
    ): AppResult<Int>

    suspend fun retryUpload(
        userId: String,
        documentId: String,
        isOnline: Boolean,
    ): AppResult<Unit>

    suspend fun downloadDocument(
        userId: String,
        documentId: String,
        isOnline: Boolean,
    ): AppResult<Unit>

    suspend fun deleteDocument(
        userId: String,
        documentId: String,
    ): AppResult<Unit>
}
