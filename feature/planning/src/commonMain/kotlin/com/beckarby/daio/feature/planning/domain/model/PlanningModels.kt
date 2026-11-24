package com.beckarby.daio.feature.planning.domain.model

enum class TaskStatus(val label: String) {
    Draft("Borrador"),
    Pending("Pendiente"),
    InProgress("En curso"),
    Delivered("Entregada"),
    Graded("Calificada");

    val isCompleted: Boolean
        get() = this == Delivered || this == Graded

    companion object {
        fun fromStorage(value: String): TaskStatus =
            entries.firstOrNull { it.name == value } ?: Pending
    }
}

enum class TaskModality(val label: String, val subtitle: String) {
    Individual("Individual", "1 persona"),
    Pair("En Pareja", "2 personas"),
    Team("En Equipo", "3+ personas");

    companion object {
        fun fromStorage(value: String): TaskModality =
            entries.firstOrNull { it.name == value } ?: Individual
    }
}

enum class TaskPriority(val label: String) {
    Low("Baja"),
    Medium("Media"),
    High("Alta"),
    Urgent("Urgente");

    companion object {
        fun fromStorage(value: String): TaskPriority =
            entries.firstOrNull { it.name == value } ?: Medium
    }
}

data class SubjectOption(
    val id: String,
    val code: String,
    val name: String,
)

data class TaskCriterion(
    val id: String,
    val description: String,
    val weightPercent: Double,
    val position: Int,
)

data class TaskAttachment(
    val id: String,
    val fileName: String,
    val metaLabel: String,
    val position: Int,
)

data class Task(
    val id: String,
    val periodId: String,
    val subject: SubjectOption?,
    val title: String,
    val description: String,
    val modality: TaskModality,
    val teamSize: Int,
    val dueDate: String,
    val dueTime: String,
    val weightPercent: Double,
    val priority: TaskPriority,
    val status: TaskStatus,
    val grade: Double?,
    val isDraft: Boolean,
    val remind1dBefore: Boolean,
    val remind2hBefore: Boolean,
    val criteria: List<TaskCriterion>,
    val attachments: List<TaskAttachment>,
)
