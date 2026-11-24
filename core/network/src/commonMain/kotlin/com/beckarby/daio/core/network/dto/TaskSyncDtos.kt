package com.beckarby.daio.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TaskSyncDto(
    val id: String,
    @SerialName("period_id") val periodId: String,
    @SerialName("subject_id") val subjectId: String? = null,
    val title: String,
    val description: String,
    val modality: String,
    @SerialName("team_size") val teamSize: Int,
    @SerialName("due_date") val dueDate: String,
    @SerialName("due_time") val dueTime: String,
    @SerialName("weight_percent") val weightPercent: Double,
    val priority: String,
    val status: String,
    val grade: Double? = null,
    @SerialName("is_draft") val isDraft: Boolean,
    @SerialName("remind_1d_before") val remind1dBefore: Boolean,
    @SerialName("remind_2h_before") val remind2hBefore: Boolean,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)

@Serializable
data class TaskCriterionSyncDto(
    val id: String,
    @SerialName("task_id") val taskId: String,
    val description: String,
    @SerialName("weight_percent") val weightPercent: Double,
    val position: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)

@Serializable
data class TaskAttachmentSyncDto(
    val id: String,
    @SerialName("task_id") val taskId: String,
    @SerialName("file_name") val fileName: String,
    @SerialName("meta_label") val metaLabel: String,
    val position: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)
