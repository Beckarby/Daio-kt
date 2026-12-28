package com.beckarby.daio.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class SyncInstitutionDto(
    val institution_id: String,
    val institution_name: String,
)

@Serializable
data class SyncProgramDto(
    val program_id: String,
    val program_name: String,
)

@Serializable
data class SyncInstitutionProgramDto(
    val institution_program_id: String,
    val fk_institution_id: String,
    val fk_program_id: String,
)

@Serializable
data class SyncCurriculumDto(
    val curriculum_id: String,
    val fk_institution_degree_id: String,
)

@Serializable
data class SyncCurriculumSubjectDto(
    val subject_curriculum_id: String,
    val fk_curriculum_id: String,
    val fk_subject_id: String,
    val subject_name: String,
    val subject_code: String? = null,
    val credits: Int,
    val semester: Int = 1,
    val is_elective: Boolean = false,
)

@Serializable
data class SyncSubjectPrelationDto(
    val fk_prerequisite_subject: String,
    val fk_subsequent_subject: String,
)

@Serializable
data class SyncUserProgramDto(
    val users_program_id: String,
    val fk_institution_program_id: String,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncPeriodDto(
    val period_id: String,
    val period_name: String,
    val period_total_weeks: Int = 16,
    val period_current_week: Int = 1,
    val period_is_active: Boolean = false,
)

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
    val subject_name: String,
    val subject_code: String? = null,
    val users_subject_grade: Double? = null,
    val fk_teacher_id: String? = null,
    val users_subject_classroom: String? = null,
    val users_subject_grading_scale: String? = null,
    val users_subject_passing_grade: Double? = null,
    val users_subject_link_to_curriculum: Boolean = true,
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
    val evaluation_date_label: String? = null,
    val evaluation_position: Int = 0,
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
    val schedule_days_csv: String? = null,
    val schedule_block_type: String? = null,
    val schedule_classroom: String? = null,
    val schedule_position: Int = 0,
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
    val document_title: String? = null,
    val document_category: String? = null,
    val document_unit_label: String? = null,
    val document_file_extension: String? = null,
    val document_source_type: String? = null,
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
    val fk_period_id: String? = null,
    val fk_users_subject_id: String? = null,
    val fk_evaluation_id: String? = null,
    val event_type: String? = null,
    val event_title: String,
    val event_description: String? = null,
    val event_time_start: String,
    val event_time_finish: String,
    val event_is_all_day: Boolean = false,
    val event_repeat_weekly: Boolean = false,
    val event_attendance_modality: String? = null,
    val event_location: String? = null,
    val event_sync_google_calendar: Boolean = false,
    val event_reminder_minutes: Int = 60,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncEventTopicDto(
    val topic_id: String,
    val fk_event_id: String,
    val topic_title: String,
    val topic_is_reviewed: Boolean = false,
    val topic_position: Int = 0,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncEventRequirementDto(
    val requirement_id: String,
    val fk_event_id: String,
    val requirement_title: String,
    val requirement_is_ready: Boolean = true,
    val requirement_position: Int = 0,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncTaskDto(
    val task_id: String,
    val fk_period_id: String? = null,
    val task_title: String,
    val fk_users_subject_id: String? = null,
    val fk_evaluation_id: String? = null,
    val task_description: String? = null,
    val task_modality: String? = null,
    val task_team_size: Int = 1,
    val task_priority: Int? = null,
    val task_due_date: String? = null,
    val task_due_time: String? = null,
    val task_weight_percent: Double = 0.0,
    val task_status: String = "pending",
    val task_grade: Double? = null,
    val task_is_draft: Boolean = false,
    val task_remind_1d_before: Boolean = true,
    val task_remind_2h_before: Boolean = true,
    val fk_task_prelation: String? = null,
    val task_repetition: Int? = null,
    val task_repetition_number: Int? = null,
    val task_is_goal: Boolean = false,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncTaskCriterionDto(
    val criterion_id: String,
    val fk_task_id: String,
    val criterion_description: String,
    val criterion_weight_percent: Double,
    val criterion_position: Int = 0,
    val updated_at: String,
    val deleted_at: String? = null,
)

@Serializable
data class SyncTaskAttachmentDto(
    val attachment_id: String,
    val fk_task_id: String,
    val attachment_file_name: String,
    val attachment_meta_label: String,
    val attachment_position: Int = 0,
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
data class SyncUserPreferencesDto(
    val theme: String = "system",
    val theme_id: String = "Monochrome",
    val language: String = "es",
    val font_scale_preset: String = "Normal",
    val calendar_initial_view: String = "Week",
    val grade_scale: Double = 20.0,
    val min_passing_grade: Double = 10.0,
    val notifications_enabled: Boolean = true,
    val reminder_alerts_enabled: Boolean = true,
    val reminder_lead_minutes: Int = 15,
    val updated_at: String? = null,
    val deleted_at: String? = null,
)

@Serializable
data class SyncChangesDto(
    val preferences: SyncUserPreferencesDto? = null,
    val institutions: List<SyncInstitutionDto> = emptyList(),
    val programs: List<SyncProgramDto> = emptyList(),
    val institution_programs: List<SyncInstitutionProgramDto> = emptyList(),
    val curriculums: List<SyncCurriculumDto> = emptyList(),
    val curriculum_subjects: List<SyncCurriculumSubjectDto> = emptyList(),
    val subject_prelations: List<SyncSubjectPrelationDto> = emptyList(),
    val user_programs: List<SyncUserProgramDto> = emptyList(),
    val periods: List<SyncPeriodDto> = emptyList(),
    val teachers: List<SyncTeacherRemoteDto> = emptyList(),
    val user_subjects: List<SyncUserSubjectDto> = emptyList(),
    val evaluations: List<SyncEvaluationDto> = emptyList(),
    val schedules: List<SyncScheduleDto> = emptyList(),
    val documents: List<SyncDocumentDto> = emptyList(),
    val labels: List<SyncLabelDto> = emptyList(),
    val events: List<SyncEventDto> = emptyList(),
    val event_topics: List<SyncEventTopicDto> = emptyList(),
    val event_requirements: List<SyncEventRequirementDto> = emptyList(),
    val tasks: List<SyncTaskDto> = emptyList(),
    val task_criteria: List<SyncTaskCriterionDto> = emptyList(),
    val task_attachments: List<SyncTaskAttachmentDto> = emptyList(),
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
