package com.beckarby.daio.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class SyncTeacherRemoteDto(
    val teacher_id: String,
    val teacher_name: String,
    val teacher_email: String? = null,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncUserSubjectDto(
    val users_subject_id: String,
    val fk_subject_id: String,
    val fk_period_id: String,
    val users_subject_grade: Double? = null,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncEvaluationDto(
    val evaluation_id: String,
    val fk_users_subject_id: String,
    val evaluation_name: String,
    val evaluation_weight: Double,
    val evaluation_grade: Double? = null,
    val evaluation_date: String? = null,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncScheduleDto(
    val schedule_id: String,
    val fk_users_subject_id: String,
    val schedule_start_time: String,
    val schedule_finish_time: String,
    val schedule_day: Int,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncDocumentDto(
    val document_id: String,
    val fk_users_subject_id: String,
    val document_url: String,
    val storage_key: String? = null,
    val document_name: String? = null,
    val content_type: String? = null,
    val size_bytes: Long? = null,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncLabelDto(
    val label_id: String,
    val label_name: String,
    val label_color: String,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncEventDto(
    val event_id: String,
    val event_title: String,
    val event_time_start: String,
    val event_time_finish: String,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncTaskDto(
    val task_id: String,
    val task_title: String,
    val fk_users_subject_id: String? = null,
    val fk_evaluation_id: String? = null,
    val task_description: String? = null,
    val task_priority: Int? = null,
    val task_due_date: String? = null,
    val task_status: String = "pending",
    val fk_task_prelation: String? = null,
    val task_repetition: Int? = null,
    val task_repetition_number: Int? = null,
    val task_is_goal: Boolean = false,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncTaskLabelDto(
    val fk_label_id: String,
    val fk_task_id: String,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncTaskLogDto(
    val task_log_id: String,
    val fk_task_id: String,
    val task_log_date: String,
    val task_log_done: String? = null,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncReminderDto(
    val reminder_id: String,
    val reminder_title: String,
    val fk_task_id: String? = null,
    val fk_event_id: String? = null,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncReminderDateDto(
    val reminder_date_id: String,
    val fk_reminder_id: String,
    val reminder_date_date: String,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncChangesDto(
    val teachers: List<SyncTeacherRemoteDto> = emptyList(),
    val user_subjects: List<SyncUserSubjectDto> = emptyList(),
    val evaluations: List<SyncEvaluationDto> = emptyList(),
    val schedules: List<SyncScheduleDto> = emptyList(),
    val documents: List<SyncDocumentDto> = emptyList(),
    val labels: List<SyncLabelDto> = emptyList(),
    val events: List<SyncEventDto> = emptyList(),
    val tasks: List<SyncTaskDto> = emptyList(),
    val task_labels: List<SyncTaskLabelDto> = emptyList(),
    val task_logs: List<SyncTaskLogDto> = emptyList(),
    val reminders: List<SyncReminderDto> = emptyList(),
    val reminder_dates: List<SyncReminderDateDto> = emptyList(),
)

@Serializable
data class SyncPayloadDto(
    val last_sync_at: String? = null,
    val changes: SyncChangesDto = SyncChangesDto(),
)

@Serializable
data class SyncResponseDto(
    val server_time: String,
    val changes: SyncChangesDto = SyncChangesDto(),
)
