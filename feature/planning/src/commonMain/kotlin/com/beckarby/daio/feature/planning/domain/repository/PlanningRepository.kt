package com.beckarby.daio.feature.planning.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.planning.domain.model.SubjectOption
import com.beckarby.daio.feature.planning.domain.model.Task
import com.beckarby.daio.feature.planning.domain.model.TaskModality
import com.beckarby.daio.feature.planning.domain.model.TaskPriority
import com.beckarby.daio.feature.planning.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

data class TaskCriterionInput(
    val id: String? = null,
    val description: String,
    val weightPercent: Double,
)

data class TaskAttachmentInput(
    val id: String? = null,
    val fileName: String,
    val metaLabel: String,
)

data class SaveTaskInput(
    val taskId: String? = null,
    val periodId: String,
    val subjectId: String?,
    val title: String,
    val description: String,
    val modality: TaskModality,
    val teamSize: Int,
    val dueDate: String,
    val dueTime: String,
    val weightPercent: Double,
    val priority: TaskPriority,
    val isDraft: Boolean,
    val remind1dBefore: Boolean,
    val remind2hBefore: Boolean,
    val criteria: List<TaskCriterionInput>,
    val attachments: List<TaskAttachmentInput>,
)

interface PlanningRepository {
    fun observeSubjectOptions(userId: String, periodId: String): Flow<List<SubjectOption>>
    fun observeTasks(userId: String, periodId: String): Flow<List<Task>>
    fun observeTask(userId: String, taskId: String): Flow<Task?>

    suspend fun saveTask(userId: String, input: SaveTaskInput): AppResult<String>
    suspend fun transitionStatus(
        userId: String,
        taskId: String,
        targetStatus: TaskStatus,
        grade: Double? = null,
    ): AppResult<Unit>

    suspend fun deleteTask(userId: String, taskId: String): AppResult<Unit>
}
