package com.beckarby.daio.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class EventSyncDto(
    val id: String,
    @SerialName("period_id") val periodId: String,
    @SerialName("subject_id") val subjectId: String? = null,
    @SerialName("evaluation_id") val evaluationId: String? = null,
    @SerialName("event_type") val eventType: String,
    val title: String,
    val description: String,
    @SerialName("event_date") val eventDate: String,
    @SerialName("start_time") val startTime: String,
    @SerialName("end_time") val endTime: String,
    @SerialName("is_all_day") val isAllDay: Boolean,
    @SerialName("repeat_weekly") val repeatWeekly: Boolean,
    @SerialName("attendance_modality") val attendanceModality: String,
    val location: String,
    @SerialName("sync_google_calendar") val syncGoogleCalendar: Boolean,
    @SerialName("reminder_minutes") val reminderMinutes: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)

@Serializable
data class EventTopicSyncDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    val title: String,
    @SerialName("is_reviewed") val isReviewed: Boolean,
    val position: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)

@Serializable
data class EventRequirementSyncDto(
    val id: String,
    @SerialName("event_id") val eventId: String,
    val title: String,
    @SerialName("is_ready") val isReady: Boolean,
    val position: Int,
    @SerialName("updated_at") val updatedAt: Long,
    @SerialName("deleted_at") val deletedAt: Long? = null,
)
