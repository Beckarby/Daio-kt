package com.beckarby.daio.feature.planning.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.planning.domain.model.AttendanceModality
import com.beckarby.daio.feature.planning.domain.model.CalendarEvent
import com.beckarby.daio.feature.planning.domain.model.EvaluationOption
import com.beckarby.daio.feature.planning.domain.model.EventType
import com.beckarby.daio.feature.planning.domain.model.ScheduleSlot
import kotlinx.coroutines.flow.Flow

data class SaveEventInput(
    val eventId: String? = null,
    val periodId: String,
    val subjectId: String?,
    val evaluationId: String?,
    val eventType: EventType,
    val title: String,
    val description: String,
    val eventDate: String,
    val startTime: String,
    val endTime: String,
    val isAllDay: Boolean,
    val repeatWeekly: Boolean,
    val attendanceModality: AttendanceModality,
    val location: String,
    val syncGoogleCalendar: Boolean,
    val reminderMinutes: Int,
    val topics: List<String>,
    val requirements: List<String>,
)

interface CalendarRepository {
    fun observeEvents(userId: String, periodId: String): Flow<List<CalendarEvent>>
    fun observeEvent(userId: String, eventId: String): Flow<CalendarEvent?>
    fun observeScheduleSlots(userId: String, periodId: String): Flow<List<ScheduleSlot>>
    fun observeEvaluationOptions(userId: String, periodId: String): Flow<List<EvaluationOption>>

    suspend fun saveEvent(userId: String, input: SaveEventInput): AppResult<String>
    suspend fun toggleTopicReviewed(userId: String, topicId: String, isReviewed: Boolean): AppResult<Unit>
    suspend fun updateReminder(userId: String, eventId: String, reminderMinutes: Int): AppResult<Unit>
    suspend fun deleteEvent(userId: String, eventId: String): AppResult<Unit>
}
