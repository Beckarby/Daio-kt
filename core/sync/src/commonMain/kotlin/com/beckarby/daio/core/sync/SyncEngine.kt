package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.network.dto.EvaluationSyncDto
import com.beckarby.daio.core.network.dto.EventRequirementSyncDto
import com.beckarby.daio.core.network.dto.EventSyncDto
import com.beckarby.daio.core.network.dto.EventTopicSyncDto
import com.beckarby.daio.core.network.dto.ScheduleBlockSyncDto
import com.beckarby.daio.core.network.dto.SubjectSyncDto
import com.beckarby.daio.core.network.dto.TaskAttachmentSyncDto
import com.beckarby.daio.core.network.dto.TaskCriterionSyncDto
import com.beckarby.daio.core.network.dto.TaskSyncDto
import com.beckarby.daio.core.network.dto.TeacherSyncDto
import com.beckarby.daio.core.platform.ConnectivityMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline-first sync engine coordinating local SQLite changes with remote gateways.
 * Pushes and pulls parents (teachers -> subjects) before children (schedule blocks -> evaluations).
 */
class SyncEngine(
    private val database: DaioDatabase,
    private val teacherGateway: TeacherSyncGateway,
    private val connectivityMonitor: ConnectivityMonitor,
    private val clock: DaioClock,
    private val academicGateway: AcademicSyncGateway = InMemoryAcademicSyncGateway(),
    private val planningGateway: PlanningSyncGateway = InMemoryPlanningSyncGateway(),
    private val eventGateway: EventSyncGateway = InMemoryEventSyncGateway(),
) {
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Synced)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private var lastSyncedAtMillis: Long = 0L

    fun refreshPendingStatus(userId: String) {
        val pendingCount = countPending(userId)
        _status.value = when {
            !connectivityMonitor.isOnline.value -> SyncStatus.Offline
            pendingCount > 0 -> SyncStatus.Pending(pendingCount)
            else -> SyncStatus.Synced
        }
    }

    suspend fun syncNow(userId: String) {
        val pendingTeachers = database.teacherQueries.selectPendingSync(userId).executeAsList()
        val pendingSubjects = database.subjectQueries.selectPendingSubjects(userId).executeAsList()
        val pendingBlocks = database.subjectQueries.selectPendingScheduleBlocks(userId).executeAsList()
        val pendingEvaluations = database.subjectQueries.selectPendingEvaluations(userId).executeAsList()
        val pendingTasks = database.taskQueries.selectPendingTasks(userId).executeAsList()
        val pendingCriteria = database.taskQueries.selectPendingTaskCriteria(userId).executeAsList()
        val pendingAttachments = database.taskQueries.selectPendingTaskAttachments(userId).executeAsList()
        val pendingEvents = database.eventQueries.selectPendingEvents(userId).executeAsList()
        val pendingTopics = database.eventQueries.selectPendingEventTopics(userId).executeAsList()
        val pendingRequirements = database.eventQueries.selectPendingEventRequirements(userId).executeAsList()

        val totalPending = pendingTeachers.size + pendingSubjects.size + pendingBlocks.size +
            pendingEvaluations.size + pendingTasks.size + pendingCriteria.size + pendingAttachments.size +
            pendingEvents.size + pendingTopics.size + pendingRequirements.size
        if (!connectivityMonitor.isOnline.value) {
            _status.value = if (totalPending > 0) SyncStatus.Pending(totalPending) else SyncStatus.Offline
            return
        }

        _status.value = SyncStatus.Syncing
        try {
            // 1. Push parents first: teachers -> subjects -> schedule blocks & evaluations
            if (pendingTeachers.isNotEmpty()) {
                val payload = pendingTeachers.map {
                    TeacherSyncDto(it.id, it.name, it.email, it.updated_at, it.deleted_at)
                }
                teacherGateway.pushTeachers(userId, payload)
                database.transaction {
                    payload.forEach { database.teacherQueries.markSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingSubjects.isNotEmpty()) {
                val payload = pendingSubjects.map {
                    SubjectSyncDto(
                        id = it.id,
                        periodId = it.period_id,
                        teacherId = it.teacher_id,
                        name = it.name,
                        code = it.code,
                        credits = it.credits.toInt(),
                        classroom = it.classroom,
                        gradingScale = it.grading_scale,
                        passingGrade = it.passing_grade,
                        linkToCurriculum = it.link_to_curriculum != 0L,
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                academicGateway.pushSubjects(userId, payload)
                database.transaction {
                    payload.forEach { database.subjectQueries.markSubjectSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingBlocks.isNotEmpty()) {
                val payload = pendingBlocks.map {
                    ScheduleBlockSyncDto(
                        id = it.id,
                        subjectId = it.subject_id,
                        daysCsv = it.days_csv,
                        startTime = it.start_time,
                        endTime = it.end_time,
                        blockType = it.block_type,
                        classroom = it.classroom,
                        position = it.position.toInt(),
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                academicGateway.pushScheduleBlocks(userId, payload)
                database.transaction {
                    payload.forEach { database.subjectQueries.markScheduleBlockSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingEvaluations.isNotEmpty()) {
                val payload = pendingEvaluations.map {
                    EvaluationSyncDto(
                        id = it.id,
                        subjectId = it.subject_id,
                        name = it.name,
                        weightPercent = it.weight_percent,
                        grade = it.grade,
                        dateLabel = it.date_label,
                        position = it.position.toInt(),
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                academicGateway.pushEvaluations(userId, payload)
                database.transaction {
                    payload.forEach { database.subjectQueries.markEvaluationSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingTasks.isNotEmpty()) {
                val payload = pendingTasks.map {
                    TaskSyncDto(
                        id = it.id,
                        periodId = it.period_id,
                        subjectId = it.subject_id,
                        title = it.title,
                        description = it.description,
                        modality = it.modality,
                        teamSize = it.team_size.toInt(),
                        dueDate = it.due_date,
                        dueTime = it.due_time,
                        weightPercent = it.weight_percent,
                        priority = it.priority,
                        status = it.status,
                        grade = it.grade,
                        isDraft = it.is_draft != 0L,
                        remind1dBefore = it.remind_1d_before != 0L,
                        remind2hBefore = it.remind_2h_before != 0L,
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                planningGateway.pushTasks(userId, payload)
                database.transaction {
                    payload.forEach { database.taskQueries.markTaskSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingCriteria.isNotEmpty()) {
                val payload = pendingCriteria.map {
                    TaskCriterionSyncDto(
                        id = it.id,
                        taskId = it.task_id,
                        description = it.description,
                        weightPercent = it.weight_percent,
                        position = it.position.toInt(),
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                planningGateway.pushCriteria(userId, payload)
                database.transaction {
                    payload.forEach { database.taskQueries.markTaskCriterionSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingAttachments.isNotEmpty()) {
                val payload = pendingAttachments.map {
                    TaskAttachmentSyncDto(
                        id = it.id,
                        taskId = it.task_id,
                        fileName = it.file_name,
                        metaLabel = it.meta_label,
                        position = it.position.toInt(),
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                planningGateway.pushAttachments(userId, payload)
                database.transaction {
                    payload.forEach { database.taskQueries.markTaskAttachmentSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingEvents.isNotEmpty()) {
                val payload = pendingEvents.map {
                    EventSyncDto(
                        id = it.id,
                        periodId = it.period_id,
                        subjectId = it.subject_id,
                        evaluationId = it.evaluation_id,
                        eventType = it.event_type,
                        title = it.title,
                        description = it.description,
                        eventDate = it.event_date,
                        startTime = it.start_time,
                        endTime = it.end_time,
                        isAllDay = it.is_all_day != 0L,
                        repeatWeekly = it.repeat_weekly != 0L,
                        attendanceModality = it.attendance_modality,
                        location = it.location,
                        syncGoogleCalendar = it.sync_google_calendar != 0L,
                        reminderMinutes = it.reminder_minutes.toInt(),
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                eventGateway.pushEvents(userId, payload)
                database.transaction {
                    payload.forEach { database.eventQueries.markEventSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingTopics.isNotEmpty()) {
                val payload = pendingTopics.map {
                    EventTopicSyncDto(
                        id = it.id,
                        eventId = it.event_id,
                        title = it.title,
                        isReviewed = it.is_reviewed != 0L,
                        position = it.position.toInt(),
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                eventGateway.pushTopics(userId, payload)
                database.transaction {
                    payload.forEach { database.eventQueries.markEventTopicSynced(it.id, it.updatedAt) }
                }
            }

            if (pendingRequirements.isNotEmpty()) {
                val payload = pendingRequirements.map {
                    EventRequirementSyncDto(
                        id = it.id,
                        eventId = it.event_id,
                        title = it.title,
                        isReady = it.is_ready != 0L,
                        position = it.position.toInt(),
                        updatedAt = it.updated_at,
                        deletedAt = it.deleted_at,
                    )
                }
                eventGateway.pushRequirements(userId, payload)
                database.transaction {
                    payload.forEach { database.eventQueries.markEventRequirementSynced(it.id, it.updatedAt) }
                }
            }

            // 2. Pull parents before children
            val remoteTeachers = teacherGateway.pullTeachers(userId, lastSyncedAtMillis)
            val remoteSubjects = academicGateway.pullSubjects(userId, lastSyncedAtMillis)
            val remoteBlocks = academicGateway.pullScheduleBlocks(userId, lastSyncedAtMillis)
            val remoteEvaluations = academicGateway.pullEvaluations(userId, lastSyncedAtMillis)
            val remoteTasks = planningGateway.pullTasks(userId, lastSyncedAtMillis)
            val remoteCriteria = planningGateway.pullCriteria(userId, lastSyncedAtMillis)
            val remoteAttachments = planningGateway.pullAttachments(userId, lastSyncedAtMillis)
            val remoteEvents = eventGateway.pullEvents(userId, lastSyncedAtMillis)
            val remoteTopics = eventGateway.pullTopics(userId, lastSyncedAtMillis)
            val remoteRequirements = eventGateway.pullRequirements(userId, lastSyncedAtMillis)

            if (remoteTeachers.isNotEmpty() || remoteSubjects.isNotEmpty() ||
                remoteBlocks.isNotEmpty() || remoteEvaluations.isNotEmpty() ||
                remoteTasks.isNotEmpty() || remoteCriteria.isNotEmpty() || remoteAttachments.isNotEmpty() ||
                remoteEvents.isNotEmpty() || remoteTopics.isNotEmpty() || remoteRequirements.isNotEmpty()
            ) {
                database.transaction {
                    remoteTeachers.forEach {
                        database.teacherQueries.upsertFromServer(
                            id = it.id,
                            user_id = userId,
                            name = it.name,
                            email = it.email,
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteSubjects.forEach {
                        database.subjectQueries.upsertSubjectFromServer(
                            id = it.id,
                            user_id = userId,
                            period_id = it.periodId,
                            teacher_id = it.teacherId,
                            name = it.name,
                            code = it.code,
                            credits = it.credits.toLong(),
                            classroom = it.classroom,
                            grading_scale = it.gradingScale,
                            passing_grade = it.passingGrade,
                            link_to_curriculum = if (it.linkToCurriculum) 1L else 0L,
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteBlocks.forEach {
                        database.subjectQueries.upsertScheduleBlockFromServer(
                            id = it.id,
                            user_id = userId,
                            subject_id = it.subjectId,
                            days_csv = it.daysCsv,
                            start_time = it.startTime,
                            end_time = it.endTime,
                            block_type = it.blockType,
                            classroom = it.classroom,
                            position = it.position.toLong(),
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteEvaluations.forEach {
                        database.subjectQueries.upsertEvaluationFromServer(
                            id = it.id,
                            user_id = userId,
                            subject_id = it.subjectId,
                            name = it.name,
                            weight_percent = it.weightPercent,
                            grade = it.grade,
                            date_label = it.dateLabel,
                            position = it.position.toLong(),
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteTasks.forEach {
                        database.taskQueries.upsertTaskFromServer(
                            id = it.id,
                            user_id = userId,
                            period_id = it.periodId,
                            subject_id = it.subjectId,
                            title = it.title,
                            description = it.description,
                            modality = it.modality,
                            team_size = it.teamSize.toLong(),
                            due_date = it.dueDate,
                            due_time = it.dueTime,
                            weight_percent = it.weightPercent,
                            priority = it.priority,
                            status = it.status,
                            grade = it.grade,
                            is_draft = if (it.isDraft) 1L else 0L,
                            remind_1d_before = if (it.remind1dBefore) 1L else 0L,
                            remind_2h_before = if (it.remind2hBefore) 1L else 0L,
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteCriteria.forEach {
                        database.taskQueries.upsertTaskCriterionFromServer(
                            id = it.id,
                            user_id = userId,
                            task_id = it.taskId,
                            description = it.description,
                            weight_percent = it.weightPercent,
                            position = it.position.toLong(),
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteAttachments.forEach {
                        database.taskQueries.upsertTaskAttachmentFromServer(
                            id = it.id,
                            user_id = userId,
                            task_id = it.taskId,
                            file_name = it.fileName,
                            meta_label = it.metaLabel,
                            position = it.position.toLong(),
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteEvents.forEach {
                        database.eventQueries.upsertEventFromServer(
                            id = it.id,
                            user_id = userId,
                            period_id = it.periodId,
                            subject_id = it.subjectId,
                            evaluation_id = it.evaluationId,
                            event_type = it.eventType,
                            title = it.title,
                            description = it.description,
                            event_date = it.eventDate,
                            start_time = it.startTime,
                            end_time = it.endTime,
                            is_all_day = if (it.isAllDay) 1L else 0L,
                            repeat_weekly = if (it.repeatWeekly) 1L else 0L,
                            attendance_modality = it.attendanceModality,
                            location = it.location,
                            sync_google_calendar = if (it.syncGoogleCalendar) 1L else 0L,
                            reminder_minutes = it.reminderMinutes.toLong(),
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteTopics.forEach {
                        database.eventQueries.upsertEventTopicFromServer(
                            id = it.id,
                            user_id = userId,
                            event_id = it.eventId,
                            title = it.title,
                            is_reviewed = if (it.isReviewed) 1L else 0L,
                            position = it.position.toLong(),
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                    remoteRequirements.forEach {
                        database.eventQueries.upsertEventRequirementFromServer(
                            id = it.id,
                            user_id = userId,
                            event_id = it.eventId,
                            title = it.title,
                            is_ready = if (it.isReady) 1L else 0L,
                            position = it.position.toLong(),
                            updated_at = it.updatedAt,
                            deleted_at = it.deletedAt,
                        )
                    }
                }
            }

            lastSyncedAtMillis = clock.nowMillis()
            val remaining = countPending(userId)
            _status.value = if (remaining > 0) SyncStatus.Pending(remaining) else SyncStatus.Synced
        } catch (t: Throwable) {
            _status.value = SyncStatus.Error(t.message ?: "Error de sincronización")
        }
    }

    private fun countPending(userId: String): Int =
        database.teacherQueries.selectPendingSync(userId).executeAsList().size +
            database.subjectQueries.selectPendingSubjects(userId).executeAsList().size +
            database.subjectQueries.selectPendingScheduleBlocks(userId).executeAsList().size +
            database.subjectQueries.selectPendingEvaluations(userId).executeAsList().size +
            database.taskQueries.selectPendingTasks(userId).executeAsList().size +
            database.taskQueries.selectPendingTaskCriteria(userId).executeAsList().size +
            database.taskQueries.selectPendingTaskAttachments(userId).executeAsList().size +
            database.eventQueries.selectPendingEvents(userId).executeAsList().size +
            database.eventQueries.selectPendingEventTopics(userId).executeAsList().size +
            database.eventQueries.selectPendingEventRequirements(userId).executeAsList().size
}
