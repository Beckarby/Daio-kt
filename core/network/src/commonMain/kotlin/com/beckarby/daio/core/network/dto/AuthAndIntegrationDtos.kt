package com.beckarby.daio.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String,
)

@Serializable
data class RegisterRequestDto(
    val username: String,
    val password: String,
    val first_name: String,
    val last_name: String,
)

@Serializable
data class AuthUserDto(
    val users_id: String,
    val users_username: String,
    val users_first_name: String,
    val users_last_name: String,
    val email_verified: Boolean = false,
    val phone: String? = null,
    val photo_path: String? = null,
    val program_name: String? = null,
    val current_semester_label: String? = null,
)

@Serializable
data class UpdateProfileRequestDto(
    val first_name: String? = null,
    val last_name: String? = null,
    val phone: String? = null,
    val photo_path: String? = null,
    val program_name: String? = null,
    val current_semester_label: String? = null,
)

@Serializable
data class ChangePasswordRequestDto(
    val current_password: String,
    val new_password: String,
)

@Serializable
data class UserPreferencesDto(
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
)

@Serializable
data class UpdatePreferencesRequestDto(
    val theme: String? = null,
    val theme_id: String? = null,
    val language: String? = null,
    val font_scale_preset: String? = null,
    val calendar_initial_view: String? = null,
    val notifications_enabled: Boolean? = null,
    val reminder_alerts_enabled: Boolean? = null,
)

@Serializable
data class AuthResponseDto(
    val token: String,
    val user: AuthUserDto,
)

@Serializable
data class GoogleConnectRequestDto(
    val auth_code: String,
    val redirect_uri: String? = null,
)

@Serializable
data class GoogleIntegrationStatusDto(
    val connected: Boolean,
    val provider: String = "google_calendar",
    val scope: String? = null,
    val updated_at: String? = null,
)

@Serializable
data class SearchHitDto(
    val kind: String,
    val id: String,
    val title: String,
)

@Serializable
data class CreateLabelRequestDto(
    val label_name: String,
    val label_color: String,
)

@Serializable
data class LabelDto(
    val label_id: String,
    val fk_users_id: String,
    val label_name: String,
    val label_color: String,
    val updated_at: String,
)

@Serializable
data class SubjectDocumentDto(
    val document_id: String,
    val fk_users_subject_id: String,
    val document_url: String,
    val storage_key: String? = null,
    val document_name: String? = null,
    val content_type: String? = null,
    val size_bytes: Long? = null,
    val updated_at: String? = null,
)

@Serializable
data class CreateReminderRequestDto(
    val reminder_title: String,
    val fk_task_id: String? = null,
    val fk_event_id: String? = null,
    val dates: List<String>,
)

@Serializable
data class ReminderDto(
    val reminder_id: String,
    val reminder_title: String,
    val fk_task_id: String? = null,
    val fk_event_id: String? = null,
    val updated_at: String? = null,
)

@Serializable
data class ReminderDateDto(
    val reminder_date_id: String? = null,
    val fk_reminder_id: String? = null,
    val reminder_date_date: String? = null,
    val reminder_date_at: String? = null,
    val date: String? = null,
    val updated_at: String? = null,
)

@Serializable
data class ReminderWithDatesDto(
    val reminder: ReminderDto,
    val dates: List<ReminderDateDto> = emptyList(),
)

@Serializable
data class CreateTaskLogRequestDto(
    val task_log_date: String,
    val task_log_done: String? = null,
)

@Serializable
data class TaskLogDto(
    val task_log_id: String,
    val fk_task_id: String,
    val task_log_date: String,
    val task_log_done: String? = null,
    val updated_at: String? = null,
)

@Serializable
data class CreateAcademicShareRequestDto(
    val to_username: String,
    val resource_type: String,
    val resource_id: String,
)

@Serializable
data class CreatePlanningShareRequestDto(
    val to_username: String,
    val resource_id: String,
)

@Serializable
data class AcceptShareRequestDto(
    val target_period_id: String? = null,
)

@Serializable
data class ShareOfferSummaryDto(
    val offer_id: String,
    val domain: String,
    val resource_type: String,
    val title: String,
    val from_user_id: String,
    val from_username: String,
    val created_at: String? = null,
)

@Serializable
data class InstitutionDto(
    val institution_id: String,
    val institution_name: String,
)

@Serializable
data class ProgramDto(
    val program_id: String,
    val program_name: String,
)

@Serializable
data class InstitutionProgramDto(
    val institution_program_id: String,
    val fk_institution_id: String,
    val fk_program_id: String,
)

@Serializable
data class CurriculumDto(
    val curriculum_id: String,
    val fk_institution_degree_id: String,
)

@Serializable
data class CurriculumSubjectDto(
    val subject_curriculum_id: String,
    val fk_curriculum_id: String,
    val fk_subject_id: String,
    val subject_name: String,
    val subject_code: String? = null,
    val credits: Int = 0,
    val semester: Int = 1,
    val is_elective: Boolean = false,
)

@Serializable
data class CurriculumPrelationDto(
    val fk_prerequisite_subject: String,
    val fk_subsequent_subject: String,
)
