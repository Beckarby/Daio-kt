package com.beckarby.daio.feature.academic.domain.model

enum class DocumentCategory(val label: String) {
    StudyGuide("Guías de Estudio"),
    SolvedWorkshop("Talleres Resueltos"),
    ClassNotes("Notas de Clase"),
    Syllabus("Programa / Syllabus"),
    Other("Otros");

    companion object {
        fun fromStorage(value: String): DocumentCategory =
            entries.firstOrNull { it.name == value } ?: Other
    }
}

enum class DocumentUploadStatus(val label: String) {
    QueuedOffline("En cola (sin conexión)"),
    Uploading("Subiendo..."),
    Uploaded("Subido"),
    Failed("Error al subir");

    companion object {
        fun fromStorage(value: String): DocumentUploadStatus =
            entries.firstOrNull { it.name == value } ?: QueuedOffline
    }
}

enum class DocumentDownloadStatus(val label: String) {
    Local("Disponible local"),
    NotDownloaded("En la nube"),
    Downloading("Descargando..."),
    Downloaded("Descargado");

    companion object {
        fun fromStorage(value: String): DocumentDownloadStatus =
            entries.firstOrNull { it.name == value } ?: Local
    }
}

enum class DocumentSourceType(val label: String) {
    LocalFile("Archivo local"),
    CameraScan("Cámara"),
    GoogleDrive("Google Drive");

    companion object {
        fun fromStorage(value: String): DocumentSourceType =
            entries.firstOrNull { it.name == value } ?: LocalFile
    }
}

enum class DocumentSortOrder(val label: String) {
    Date("Fecha"),
    Alphabetical("Alfabético"),
}

data class AcademicDocument(
    val id: String,
    val subjectId: String?,
    val title: String,
    val fileName: String,
    val fileExtension: String,
    val sizeBytes: Long,
    val category: DocumentCategory,
    val unitLabel: String,
    val localPath: String?,
    val remoteUrl: String?,
    val uploadStatus: DocumentUploadStatus,
    val downloadStatus: DocumentDownloadStatus,
    val sourceType: DocumentSourceType,
    val updatedAtMillis: Long,
) {
    fun formattedSize(): String = when {
        sizeBytes >= 1_048_576L -> {
            val tenths = (sizeBytes * 10L / 1_048_576L)
            "${tenths / 10}.${tenths % 10} MB"
        }
        sizeBytes >= 1_024L -> "${sizeBytes / 1_024L} KB"
        else -> "$sizeBytes B"
    }
}
