package com.beckarby.daio.feature.planning.presentation

import androidx.compose.runtime.Immutable
import com.beckarby.daio.core.designsystem.components.PriorityLevel
import com.beckarby.daio.feature.planning.domain.model.SubjectOption
import com.beckarby.daio.feature.planning.domain.model.Task
import com.beckarby.daio.feature.planning.domain.model.TaskAttachment
import com.beckarby.daio.feature.planning.domain.model.TaskCriterion
import com.beckarby.daio.feature.planning.domain.model.TaskModality
import com.beckarby.daio.feature.planning.domain.model.TaskPriority
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import com.beckarby.daio.feature.planning.domain.usecase.CalendarEngine

enum class TaskFilter(val label: String) {
    All("Todas"),
    Pending("Pendientes"),
    Completed("Completadas"),
}

@Immutable
data class TaskItemUi(
    val id: String,
    val title: String,
    val subjectUpperLabel: String,
    val dueLabel: String,
    val daysUntilDue: Int? = null,
    val status: TaskStatus,
    val statusLabel: String,
    val priority: PriorityLevel,
    val priorityLabel: String,
    val isDone: Boolean,
    val gradeLabel: String?,
)

@Immutable
data class TasksUiState(
    val filter: TaskFilter = TaskFilter.All,
    val pendingCount: Int = 0,
    val completionPercent: Int = 0,
    val tasks: List<TaskItemUi> = emptyList(),
)

@Immutable
data class TaskDetailUi(
    val id: String,
    val title: String,
    val subjectBadgeLabel: String,
    val priority: PriorityLevel,
    val priorityLabel: String,
    val status: TaskStatus,
    val statusLabel: String,
    val weightLabel: String,
    val dueDateTimeLabel: String,
    val modalityLabel: String,
    val description: String,
    val criteria: List<TaskCriterion>,
    val attachments: List<TaskAttachment>,
    val gradeLabel: String?,
)

@Immutable
data class TaskCriterionDraft(
    val id: String? = null,
    val description: String = "",
    val weightText: String = "",
)

@Immutable
data class TaskAttachmentDraft(
    val id: String? = null,
    val fileName: String = "",
    val metaLabel: String = "",
)

@Immutable
data class TaskFormUiState(
    val taskId: String? = null,
    val isEditMode: Boolean = false,
    val title: String = "",
    val availableSubjects: List<SubjectOption> = emptyList(),
    val selectedSubjectId: String? = null,
    val selectedSubjectLabel: String = "Sin materia asignada",
    val description: String = "",
    val modality: TaskModality = TaskModality.Individual,
    val teamSize: Int = 3,
    val dueDate: String = "",
    val dueTime: String = "11:59 PM",
    val weightText: String = "20",
    val priority: TaskPriority = TaskPriority.Medium,
    val criteria: List<TaskCriterionDraft> = emptyList(),
    val attachments: List<TaskAttachmentDraft> = emptyList(),
    val remind1dBefore: Boolean = true,
    val remind2hBefore: Boolean = true,
    val titleError: String? = null,
    val criteriaError: String? = null,
    val isSaving: Boolean = false,
)

@Immutable
data class GradeDialogState(
    val gradeText: String = "",
    val error: String? = null,
)

internal fun TaskPriority.toDesignLevel(): PriorityLevel = when (this) {
    TaskPriority.Low -> PriorityLevel.Low
    TaskPriority.Medium -> PriorityLevel.Medium
    TaskPriority.High -> PriorityLevel.High
    TaskPriority.Urgent -> PriorityLevel.Urgent
}

internal fun Task.toItemUi(todayEpochDays: Long? = null): TaskItemUi {
    val subjectName = subject?.name?.uppercase() ?: "GENERAL"
    val dueText = listOf(dueDate, dueTime).filter { it.isNotBlank() }.joinToString(" · ")
        .ifBlank { "Sin fecha límite" }
    val dueEpoch = CalendarEngine.parseIsoToEpochDays(dueDate)
    val daysUntilDue = if (dueEpoch != null && todayEpochDays != null) {
        (dueEpoch - todayEpochDays).toInt()
    } else {
        null
    }
    val statusText = when {
        status == TaskStatus.Graded && grade != null -> "Calificada: $grade"
        else -> status.label
    }
    return TaskItemUi(
        id = id,
        title = title,
        subjectUpperLabel = subjectName,
        dueLabel = dueText,
        daysUntilDue = daysUntilDue,
        status = status,
        statusLabel = statusText,
        priority = priority.toDesignLevel(),
        priorityLabel = "Prioridad ${priority.label}",
        isDone = status.isCompleted,
        gradeLabel = grade?.toString(),
    )
}

internal fun Task.toDetailUi(): TaskDetailUi {
    val subjectBadge = subject?.let { "${it.code} · ${it.name}" } ?: "Tarea general"
    val modalityText = when (modality) {
        TaskModality.Individual -> "Entrega Individual"
        TaskModality.Pair -> "Entrega en Pareja (2 personas)"
        TaskModality.Team -> "Entrega en Equipo ($teamSize integrantes)"
    }
    val dueText = listOf(dueDate, dueTime).filter { it.isNotBlank() }.joinToString(" · ")
        .ifBlank { "Sin fecha límite" }

    return TaskDetailUi(
        id = id,
        title = title,
        subjectBadgeLabel = subjectBadge,
        priority = priority.toDesignLevel(),
        priorityLabel = "Prioridad ${priority.label}",
        status = status,
        statusLabel = status.label,
        weightLabel = "${weightPercent.toInt()}% de la nota final",
        dueDateTimeLabel = dueText,
        modalityLabel = modalityText,
        description = description.ifBlank { "Sin descripción adicional." },
        criteria = criteria,
        attachments = attachments,
        gradeLabel = grade?.toString(),
    )
}
