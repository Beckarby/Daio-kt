package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.network.dto.EvaluationSyncDto
import com.beckarby.daio.core.network.dto.EventRequirementSyncDto
import com.beckarby.daio.core.network.dto.EventSyncDto
import com.beckarby.daio.core.network.dto.EventTopicSyncDto
import com.beckarby.daio.core.network.dto.ScheduleBlockSyncDto
import com.beckarby.daio.core.network.dto.SubjectSyncDto
import com.beckarby.daio.core.network.dto.SyncChangesDto
import com.beckarby.daio.core.network.dto.SyncEvaluationDto
import com.beckarby.daio.core.network.dto.SyncEventDto
import com.beckarby.daio.core.network.dto.SyncPayloadDto
import com.beckarby.daio.core.network.dto.SyncScheduleDto
import com.beckarby.daio.core.network.dto.SyncTaskDto
import com.beckarby.daio.core.network.dto.SyncUserSubjectDto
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
    private val remoteSyncGateway: RemoteSyncGateway? = null,
) {
    private val _status = MutableStateFlow<SyncStatus>(SyncStatus.Synced)
    val status: StateFlow<SyncStatus> = _status.asStateFlow()

    private var lastSyncedAtMillis: Long = 0L
    private var lastSyncAtIso: String? = null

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
            if (remoteSyncGateway != null && remoteSyncGateway.isRemoteSessionActive()) {
                val payload = SyncPayloadDto(
                    last_sync_at = lastSyncAtIso,
                    changes = SyncChangesDto(
                        user_subjects = pendingSubjects.map {
                            SyncUserSubjectDto(
                                users_subject_id = it.id,
                                fk_subject_id = it.id,
                                fk_period_id = it.period_id,
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        evaluations = pendingEvaluations.map {
                            SyncEvaluationDto(
                                evaluation_id = it.id,
                                fk_users_subject_id = it.subject_id,
                                evaluation_name = it.name,
                                evaluation_weight = it.weight_percent,
                                evaluation_grade = it.grade,
                                evaluation_date = it.date_label
                                    ?.takeIf { d -> Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(d) }
                                    ?.let { d -> "${d}T00:00:00" },
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        schedules = pendingBlocks.map {
                            SyncScheduleDto(
                                schedule_id = it.id,
                                fk_users_subject_id = it.subject_id,
                                schedule_start_time = normalizeTime(it.start_time),
                                schedule_finish_time = normalizeTime(it.end_time),
                                schedule_day = parseScheduleDay(it.days_csv),
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        events = pendingEvents.map {
                            SyncEventDto(
                                event_id = it.id,
                                event_title = it.title,
                                event_time_start = "${it.event_date}T${normalizeTime(it.start_time)}",
                                event_time_finish = "${it.event_date}T${normalizeTime(it.end_time)}",
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        tasks = pendingTasks.map {
                            SyncTaskDto(
                                task_id = it.id,
                                task_title = it.title,
                                fk_users_subject_id = it.subject_id,
                                task_description = it.description,
                                task_priority = when (it.priority.lowercase()) {
                                    "high" -> 3
                                    "medium" -> 2
                                    else -> 1
                                },
                                task_due_date = it.due_date?.let { d ->
                                    "${d}T${normalizeTime(it.due_time ?: "23:59")}Z"
                                },
                                task_status = it.status.lowercase(),
                                task_is_goal = false,
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                    ),
                )
                when (val remoteResult = remoteSyncGateway.sync(payload)) {
                    is AppResult.Success -> {
                        lastSyncAtIso = remoteResult.value.server_time
                        lastSyncedAtMillis = clock.nowMillis()
                        database.transaction {
                            pendingTeachers.forEach { database.teacherQueries.markSynced(it.id, it.updated_at) }
                            pendingSubjects.forEach { database.subjectQueries.markSubjectSynced(it.id, it.updated_at) }
                            pendingBlocks.forEach { database.subjectQueries.markScheduleBlockSynced(it.id, it.updated_at) }
                            pendingEvaluations.forEach { database.subjectQueries.markEvaluationSynced(it.id, it.updated_at) }
                            pendingTasks.forEach { database.taskQueries.markTaskSynced(it.id, it.updated_at) }
                            pendingCriteria.forEach { database.taskQueries.markTaskCriterionSynced(it.id, it.updated_at) }
                            pendingAttachments.forEach { database.taskQueries.markTaskAttachmentSynced(it.id, it.updated_at) }
                            pendingEvents.forEach { database.eventQueries.markEventSynced(it.id, it.updated_at) }
                            pendingTopics.forEach { database.eventQueries.markEventTopicSynced(it.id, it.updated_at) }
                            pendingRequirements.forEach { database.eventQueries.markEventRequirementSynced(it.id, it.updated_at) }
                        }
                        val remaining = countPending(userId)
                        _status.value = if (remaining > 0) SyncStatus.Pending(remaining) else SyncStatus.Synced
                    }
                    is AppResult.Failure -> {
                        _status.value = when (remoteResult.error) {
                            is AppError.Network ->
                                if (totalPending > 0) SyncStatus.Pending(totalPending) else SyncStatus.Offline
                            else -> SyncStatus.Error("Error de sincronización con el servidor")
                        }
                    }
                }
                return
            }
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

    private fun normalizeTime(raw: String): String {
        val parts = raw.trim().split(':')
        val hh = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23)?.toString()?.padStart(2, '0') ?: "00"
        val mm = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59)?.toString()?.padStart(2, '0') ?: "00"
        val ss = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59)?.toString()?.padStart(2, '0') ?: "00"
        return "$hh:$mm:$ss"
    }

    private fun parseScheduleDay(daysCsv: String): Int {
        val first = daysCsv.split(',').firstOrNull()?.trim()?.lowercase().orEmpty()
        return first.toIntOrNull()?.coerceIn(1, 7) ?: when {
            first.startsWith("lun") || first.startsWith("mon") -> 1
            first.startsWith("mar") || first.startsWith("tue") -> 2
            first.startsWith("mie") || first.startsWith("mié") || first.startsWith("wed") -> 3
            first.startsWith("jue") || first.startsWith("thu") -> 4
            first.startsWith("vie") || first.startsWith("fri") -> 5
            first.startsWith("sab") || first.startsWith("sáb") || first.startsWith("sat") -> 6
            first.startsWith("dom") || first.startsWith("sun") -> 7
            else -> 1
        }
    }

    private fun epochMillisToIsoUtc(millis: Long): String {
        val totalSeconds = millis.floorDiv(1000L)
        val daysSinceEpoch = totalSeconds.floorDiv(86_400L)
        val secsOfDay = totalSeconds.mod(86_400L).toInt()
        val hour = secsOfDay / 3600
        val minute = (secsOfDay % 3600) / 60
        val second = secsOfDay % 60
        val (year, month, day) = civilFromDays(daysSinceEpoch)
        return "${year.toString().padStart(4, '0')}-" +
            "${month.toString().padStart(2, '0')}-" +
            "${day.toString().padStart(2, '0')}T" +
            "${hour.toString().padStart(2, '0')}:" +
            "${minute.toString().padStart(2, '0')}:" +
            "${second.toString().padStart(2, '0')}Z"
    }

    private fun civilFromDays(zIn: Long): Triple<Int, Int, Int> {
        val z = zIn + 719_468L
        val era = (if (z >= 0) z else z - 146_096L) / 146_097L
        val doe = (z - era * 146_097L).toInt()
        val yoe = (doe - doe / 1460 + doe / 36_524 - doe / 146_096) / 365
        val y = (yoe + era * 400L).toInt()
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + (if (mp < 10) 3 else -9)
        return Triple(y + (if (m <= 2) 1 else 0), m, d)
    }
}
