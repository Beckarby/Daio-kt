package com.beckarby.daio.feature.planning.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.database.Evaluation as DbEvaluation
import com.beckarby.daio.core.database.Event as DbEvent
import com.beckarby.daio.core.database.Event_requirement as DbRequirement
import com.beckarby.daio.core.database.Event_topic as DbTopic
import com.beckarby.daio.core.database.Subject as DbSubject
import com.beckarby.daio.core.platform.Notifier
import com.beckarby.daio.core.platform.ReminderScheduler
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.planning.domain.model.AttendanceModality
import com.beckarby.daio.feature.planning.domain.model.CalendarEvent
import com.beckarby.daio.feature.planning.domain.model.EvaluationOption
import com.beckarby.daio.feature.planning.domain.model.EventRequirement
import com.beckarby.daio.feature.planning.domain.model.EventTopic
import com.beckarby.daio.feature.planning.domain.model.EventType
import com.beckarby.daio.feature.planning.domain.model.ScheduleSlot
import com.beckarby.daio.feature.planning.domain.model.SubjectOption
import com.beckarby.daio.feature.planning.domain.repository.CalendarRepository
import com.beckarby.daio.feature.planning.domain.repository.SaveEventInput
import com.beckarby.daio.feature.planning.presentation.EventAlarmPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

class SqlCalendarRepository(
    private val database: DaioDatabase,
    private val idGenerator: IdGenerator,
    private val clock: DaioClock,
    private val syncEngine: SyncEngine? = null,
    private val notifier: Notifier? = null,
) : CalendarRepository {

    override fun observeEvents(userId: String, periodId: String): Flow<List<CalendarEvent>> =
        combine(
            database.eventQueries.selectActiveEventsByPeriod(userId, periodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectActiveSubjectsByPeriod(userId, periodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectAllActiveEvaluationsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
            database.eventQueries.selectAllActiveTopicsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
            database.eventQueries.selectAllActiveRequirementsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { events, subjects, evaluations, topics, requirements ->
            val subjectsById = subjects.associateBy { it.id }
            val evalsById = evaluations.associateBy { it.id }
            val topicsByEvent = topics.groupBy { it.event_id }
            val reqsByEvent = requirements.groupBy { it.event_id }

            events.map { event ->
                mapEvent(
                    event = event,
                    subject = event.subject_id?.let { subjectsById[it] },
                    evaluation = event.evaluation_id?.let { evalsById[it] },
                    topics = topicsByEvent[event.id].orEmpty(),
                    requirements = reqsByEvent[event.id].orEmpty(),
                )
            }
        }

    override fun observeEvent(userId: String, eventId: String): Flow<CalendarEvent?> =
        combine(
            database.eventQueries.selectEventById(eventId)
                .asFlow().mapToOneOrNull(Dispatchers.Default),
            database.eventQueries.selectActiveTopicsByEvent(eventId)
                .asFlow().mapToList(Dispatchers.Default),
            database.eventQueries.selectActiveRequirementsByEvent(eventId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { event, topics, requirements ->
            event?.let {
                val subject = it.subject_id?.let { sid ->
                    database.subjectQueries.selectSubjectById(sid).executeAsOneOrNull()
                }
                val eval = it.evaluation_id?.let { eid ->
                    database.subjectQueries.selectAllActiveEvaluationsByUser(userId)
                        .executeAsList().firstOrNull { row -> row.id == eid }
                }
                mapEvent(it, subject, eval, topics, requirements)
            }
        }.flowOn(Dispatchers.Default)

    override fun observeScheduleSlots(userId: String, periodId: String): Flow<List<ScheduleSlot>> =
        combine(
            database.subjectQueries.selectActiveSubjectsByPeriod(userId, periodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectAllActiveBlocksByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { subjects, blocks ->
            val subjectsById = subjects.associateBy { it.id }
            blocks.mapNotNull { block ->
                val subj = subjectsById[block.subject_id] ?: return@mapNotNull null
                ScheduleSlot(
                    id = block.id,
                    subjectId = subj.id,
                    subjectCode = subj.code,
                    subjectName = subj.name,
                    days = block.days_csv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                    startTime = block.start_time,
                    endTime = block.end_time,
                    typeLabel = if (block.block_type == "Practice") "Práctica" else "Teoría",
                    classroom = block.classroom.ifBlank { subj.classroom },
                )
            }
        }

    override fun observeEvaluationOptions(userId: String, periodId: String): Flow<List<EvaluationOption>> =
        combine(
            database.subjectQueries.selectActiveSubjectsByPeriod(userId, periodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectAllActiveEvaluationsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { subjects, evaluations ->
            val periodSubjectIds = subjects.map { it.id }.toSet()
            evaluations
                .filter { it.subject_id in periodSubjectIds }
                .map {
                    EvaluationOption(
                        id = it.id,
                        subjectId = it.subject_id,
                        name = it.name,
                        weightPercent = it.weight_percent,
                        dateLabel = it.date_label,
                    )
                }
        }

    override suspend fun saveEvent(userId: String, input: SaveEventInput): AppResult<String> =
        withContext(Dispatchers.Default) {
            saveEventInternal(userId, input)
        }

    private suspend fun saveEventInternal(userId: String, input: SaveEventInput): AppResult<String> {
        val trimmedTitle = input.title.trim()
        if (trimmedTitle.length < 2) {
            return AppResult.Failure(
                AppError.Validation(fieldErrors = mapOf("title" to "Ingresa el título del evento")),
            )
        }

        val now = clock.nowMillis()
        val eventId = input.eventId ?: idGenerator.nextId()

        database.transaction {
            database.eventQueries.upsertEventLocal(
                id = eventId,
                user_id = userId,
                period_id = input.periodId,
                subject_id = input.subjectId,
                evaluation_id = input.evaluationId,
                event_type = input.eventType.name,
                title = trimmedTitle,
                description = input.description.trim(),
                event_date = input.eventDate.trim(),
                start_time = input.startTime.trim(),
                end_time = input.endTime.trim(),
                is_all_day = if (input.isAllDay) 1L else 0L,
                repeat_weekly = if (input.repeatWeekly) 1L else 0L,
                attendance_modality = input.attendanceModality.name,
                location = input.location.trim(),
                sync_google_calendar = if (input.syncGoogleCalendar) 1L else 0L,
                reminder_minutes = input.reminderMinutes.toLong(),
                updated_at = now,
            )

            val existingTopicsReviewed = database.eventQueries
                .selectActiveTopicsByEvent(eventId)
                .executeAsList()
                .associate { it.title.trim().lowercase() to it.is_reviewed }

            database.eventQueries.softDeleteTopicsByEvent(
                deleted_at = now,
                updated_at = now,
                event_id = eventId,
            )
            input.topics.filter { it.isNotBlank() }.forEachIndexed { index, topicTitle ->
                val trimmed = topicTitle.trim()
                database.eventQueries.upsertEventTopicLocal(
                    id = idGenerator.nextId(),
                    user_id = userId,
                    event_id = eventId,
                    title = trimmed,
                    is_reviewed = existingTopicsReviewed[trimmed.lowercase()] ?: 0L,
                    position = index.toLong(),
                    updated_at = now,
                )
            }

            database.eventQueries.softDeleteRequirementsByEvent(
                deleted_at = now,
                updated_at = now,
                event_id = eventId,
            )
            input.requirements.filter { it.isNotBlank() }.forEachIndexed { index, reqTitle ->
                database.eventQueries.upsertEventRequirementLocal(
                    id = idGenerator.nextId(),
                    user_id = userId,
                    event_id = eventId,
                    title = reqTitle.trim(),
                    is_ready = 1L,
                    position = index.toLong(),
                    updated_at = now,
                )
            }
        }

        notifier?.let { activeNotifier ->
            ReminderScheduler.scheduleEventReminders(
                notifier = activeNotifier,
                eventId = eventId,
                title = trimmedTitle,
                eventDate = input.eventDate.trim(),
                startTime = if (input.isAllDay) "08:00" else input.startTime.trim(),
                leadMinutesSet = EventAlarmPrefs.decode(input.reminderMinutes),
                nowMillis = now,
            )
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(eventId)
    }

    override suspend fun toggleTopicReviewed(
        userId: String,
        topicId: String,
        isReviewed: Boolean,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        database.eventQueries.toggleTopicReviewed(
            is_reviewed = if (isReviewed) 1L else 0L,
            updated_at = clock.nowMillis(),
            id = topicId,
        )
        syncEngine?.refreshPendingStatus(userId)
        AppResult.Success(Unit)
    }

    override suspend fun updateReminder(
        userId: String,
        eventId: String,
        reminderMinutes: Int,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        val current = database.eventQueries.selectEventById(eventId).executeAsOneOrNull()
            ?: return@withContext AppResult.Failure(AppError.Unknown("Evento no encontrado"))
        database.eventQueries.upsertEventLocal(
            id = current.id,
            user_id = current.user_id,
            period_id = current.period_id,
            subject_id = current.subject_id,
            evaluation_id = current.evaluation_id,
            event_type = current.event_type,
            title = current.title,
            description = current.description,
            event_date = current.event_date,
            start_time = current.start_time,
            end_time = current.end_time,
            is_all_day = current.is_all_day,
            repeat_weekly = current.repeat_weekly,
            attendance_modality = current.attendance_modality,
            location = current.location,
            sync_google_calendar = current.sync_google_calendar,
            reminder_minutes = reminderMinutes.toLong(),
            updated_at = clock.nowMillis(),
        )
        notifier?.let { activeNotifier ->
            ReminderScheduler.scheduleEventReminders(
                notifier = activeNotifier,
                eventId = current.id,
                title = current.title,
                eventDate = current.event_date,
                startTime = if (current.is_all_day != 0L) "08:00" else current.start_time,
                leadMinutesSet = EventAlarmPrefs.decode(reminderMinutes),
                nowMillis = clock.nowMillis(),
            )
        }
        syncEngine?.refreshPendingStatus(userId)
        AppResult.Success(Unit)
    }

    override suspend fun deleteEvent(userId: String, eventId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            deleteEventInternal(userId, eventId)
        }

    private suspend fun deleteEventInternal(userId: String, eventId: String): AppResult<Unit> {
        val now = clock.nowMillis()
        database.transaction {
            database.eventQueries.softDeleteTopicsByEvent(
                deleted_at = now,
                updated_at = now,
                event_id = eventId,
            )
            database.eventQueries.softDeleteRequirementsByEvent(
                deleted_at = now,
                updated_at = now,
                event_id = eventId,
            )
            database.eventQueries.softDeleteEvent(
                deleted_at = now,
                updated_at = now,
                id = eventId,
            )
        }
        notifier?.let { ReminderScheduler.cancelEventReminders(it, eventId) }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(Unit)
    }

    private fun mapEvent(
        event: DbEvent,
        subject: DbSubject?,
        evaluation: DbEvaluation?,
        topics: List<DbTopic>,
        requirements: List<DbRequirement>,
    ): CalendarEvent {
        val teacherName = subject?.teacher_id?.let { tid ->
            database.teacherQueries.selectById(tid).executeAsOneOrNull()?.name
        }
        return CalendarEvent(
            id = event.id,
            periodId = event.period_id,
            subject = subject?.let { SubjectOption(it.id, it.code, it.name) },
            evaluation = evaluation?.let {
                EvaluationOption(it.id, it.subject_id, it.name, it.weight_percent, it.date_label)
            },
            eventType = EventType.fromStorage(event.event_type),
            title = event.title,
            description = event.description,
            eventDate = event.event_date,
            startTime = event.start_time,
            endTime = event.end_time,
            isAllDay = event.is_all_day != 0L,
            repeatWeekly = event.repeat_weekly != 0L,
            attendanceModality = AttendanceModality.fromStorage(event.attendance_modality),
            location = event.location,
            syncGoogleCalendar = event.sync_google_calendar != 0L,
            reminderMinutes = event.reminder_minutes.toInt(),
            teacherName = teacherName,
            topics = topics.map {
                EventTopic(it.id, it.title, it.is_reviewed != 0L, it.position.toInt())
            },
            requirements = requirements.map {
                EventRequirement(it.id, it.title, it.is_ready != 0L, it.position.toInt())
            },
        )
    }
}
