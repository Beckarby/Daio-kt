package com.beckarby.daio.feature.academic

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.academic.domain.model.AcademicDocument
import com.beckarby.daio.feature.academic.domain.model.DocumentCategory
import com.beckarby.daio.feature.academic.domain.model.DocumentDownloadStatus
import com.beckarby.daio.feature.academic.domain.model.DocumentSourceType
import com.beckarby.daio.feature.academic.domain.model.DocumentUploadStatus
import com.beckarby.daio.feature.academic.domain.repository.DocumentRepository
import com.beckarby.daio.feature.academic.domain.repository.SaveDocumentInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DocumentQueueTest {
    @Test
    fun formatsFileSizesAndCompletesOfflineUploadWhenNetworkReturns() {
        runBlocking {
        val repo = InMemoryDocumentRepository()

        val offlineResult = repo.enqueueDocumentUpload(
            userId = "u-1",
            input = SaveDocumentInput(
                subjectId = "sub-1",
                title = "Guía Unidad 1",
                fileName = "Guia_Calculo.pdf",
                sizeBytes = 1_572_864L,
                category = DocumentCategory.StudyGuide,
                unitLabel = "Unidad 1",
                localPath = "/tmp/Guia_Calculo.pdf",
                sourceType = DocumentSourceType.LocalFile,
            ),
            isOnline = false,
        )
        assertEquals(true, offlineResult is AppResult.Success)

        val queuedDocs = repo.observeDocuments("u-1").first()
        assertEquals(1, queuedDocs.size)
        val doc = queuedDocs.first()
        assertEquals(DocumentUploadStatus.QueuedOffline, doc.uploadStatus)
        assertEquals("1.5 MB", doc.formattedSize())
        assertNull(doc.remoteUrl)

        val processed = repo.processUploadQueue("u-1", isOnline = true)
        assertEquals(AppResult.Success(1), processed)

        val uploadedDoc = repo.observeDocuments("u-1").first().first()
        assertEquals(DocumentUploadStatus.Uploaded, uploadedDoc.uploadStatus)
        assertNotNull(uploadedDoc.remoteUrl)
        }
    }
}

private class InMemoryDocumentRepository : DocumentRepository {
    private val docs = MutableStateFlow<List<AcademicDocument>>(emptyList())
    private var counter = 0

    override fun observeDocuments(userId: String): Flow<List<AcademicDocument>> = docs

    override suspend fun enqueueDocumentUpload(
        userId: String,
        input: SaveDocumentInput,
        isOnline: Boolean,
    ): AppResult<String> {
        val id = "doc-${++counter}"
        val newDoc = AcademicDocument(
            id = id,
            subjectId = input.subjectId,
            title = input.title,
            fileName = input.fileName,
            fileExtension = input.fileName.substringAfterLast('.', "PDF").uppercase(),
            sizeBytes = input.sizeBytes,
            category = input.category,
            unitLabel = input.unitLabel,
            localPath = input.localPath,
            remoteUrl = if (isOnline) "https://cdn.daio.app/docs/$id/${input.fileName}" else null,
            uploadStatus = if (isOnline) DocumentUploadStatus.Uploaded else DocumentUploadStatus.QueuedOffline,
            downloadStatus = DocumentDownloadStatus.Local,
            sourceType = input.sourceType,
            updatedAtMillis = 1000L,
        )
        docs.value = docs.value + newDoc
        return AppResult.Success(id)
    }

    override suspend fun processUploadQueue(userId: String, isOnline: Boolean): AppResult<Int> {
        if (!isOnline) return AppResult.Success(0)
        var count = 0
        docs.value = docs.value.map { doc ->
            if (doc.uploadStatus == DocumentUploadStatus.QueuedOffline || doc.uploadStatus == DocumentUploadStatus.Failed) {
                count++
                doc.copy(
                    uploadStatus = DocumentUploadStatus.Uploaded,
                    remoteUrl = "https://cdn.daio.app/docs/${doc.id}/${doc.fileName}",
                )
            } else {
                doc
            }
        }
        return AppResult.Success(count)
    }

    override suspend fun retryUpload(userId: String, documentId: String, isOnline: Boolean): AppResult<Unit> =
        AppResult.Success(Unit)

    override suspend fun downloadDocument(userId: String, documentId: String, isOnline: Boolean): AppResult<Unit> =
        AppResult.Success(Unit)

    override suspend fun deleteDocument(userId: String, documentId: String): AppResult<Unit> {
        docs.value = docs.value.filterNot { it.id == documentId }
        return AppResult.Success(Unit)
    }
}
