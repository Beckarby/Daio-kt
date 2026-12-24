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
import com.beckarby.daio.core.network.dto.SyncTaskLogDto
import com.beckarby.daio.core.network.dto.SyncTeacherRemoteDto
import com.beckarby.daio.core.network.dto.SyncUserSubjectDto
import com.beckarby.daio.core.network.dto.TaskAttachmentSyncDto
import com.beckarby.daio.core.network.dto.TaskCriterionSyncDto
import com.beckarby.daio.core.network.dto.TaskSyncDto
import com.beckarby.daio.core.network.dto.TeacherSyncDto
import com.beckarby.daio.core.platform.ConnectivityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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

    private val syncMutex = Mutex()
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
        syncMutex.withLock {
            withContext(Dispatchers.Default) {
                syncNowInternal(userId)
            }
        }
    }

    private suspend fun syncNowInternal(userId: String) {
        val pendingTeachers = database.teacherQueries.selectPendingSync(userId).executeAsList()
        val pendingSubjects = database.subjectQueries.selectPendingSubjects(userId).executeAsList()
        val pendingBlocks = database.subjectQueries.selectPendingScheduleBlocks(userId).executeAsList()
        val pendingEvaluations = database.subjectQueries.selectPendingEvaluations(userId).executeAsList()
        val pendingTasks = database.taskQueries.selectPendingTasks(userId).executeAsList()
        val pendingTaskLogs = database.taskQueries.selectPendingTaskLogs(userId).executeAsList()
        val pendingCriteria = database.taskQueries.selectPendingTaskCriteria(userId).executeAsList()
        val pendingAttachments = database.taskQueries.selectPendingTaskAttachments(userId).executeAsList()
        val pendingEvents = database.eventQueries.selectPendingEvents(userId).executeAsList()
        val pendingTopics = database.eventQueries.selectPendingEventTopics(userId).executeAsList()
        val pendingRequirements = database.eventQueries.selectPendingEventRequirements(userId).executeAsList()

        val totalPending = pendingTeachers.size + pendingSubjects.size + pendingBlocks.size +
            pendingEvaluations.size + pendingTasks.size + pendingTaskLogs.size + pendingCriteria.size + pendingAttachments.size +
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
                        teachers = pendingTeachers.map {
                            SyncTeacherRemoteDto(
                                teacher_id = it.id,
                                teacher_name = it.name,
                                teacher_email = it.email,
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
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
                        task_logs = pendingTaskLogs.map {
                            SyncTaskLogDto(
                                task_log_id = it.id,
                                fk_task_id = it.task_id,
                                task_log_date = it.log_date,
                                task_log_done = it.done_at,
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
                        val serverChanges = remoteResult.value.changes
                        database.transaction {
                            pendingTeachers.forEach { database.teacherQueries.markSynced(it.id, it.updated_at) }
                            pendingSubjects.forEach { database.subjectQueries.markSubjectSynced(it.id, it.updated_at) }
                            pendingBlocks.forEach { database.subjectQueries.markScheduleBlockSynced(it.id, it.updated_at) }
                            pendingEvaluations.forEach { database.subjectQueries.markEvaluationSynced(it.id, it.updated_at) }
                            pendingTasks.forEach { database.taskQueries.markTaskSynced(it.id, it.updated_at) }
                            pendingTaskLogs.forEach { database.taskQueries.markTaskLogSynced(it.id, it.updated_at) }
                            pendingCriteria.forEach { database.taskQueries.markTaskCriterionSynced(it.id, it.updated_at) }
                            pendingAttachments.forEach { database.taskQueries.markTaskAttachmentSynced(it.id, it.updated_at) }
                            pendingEvents.forEach { database.eventQueries.markEventSynced(it.id, it.updated_at) }
                            pendingTopics.forEach { database.eventQueries.markEventTopicSynced(it.id, it.updated_at) }
                            pendingRequirements.forEach { database.eventQueries.markEventRequirementSynced(it.id, it.updated_at) }

                            val pullNow = lastSyncedAtMillis
                            serverChanges.teachers.forEach { t ->
                                if (t.deleted_at == null) {
                                    database.teacherQueries.upsertFromServer(
                                        id = t.teacher_id,
                                        user_id = userId,
                                        name = t.teacher_name,
                                        email = t.teacher_email,
                                        updated_at = pullNow,
                                        deleted_at = null,
                                    )
                                } else {
                                    database.teacherQueries.softDelete(pullNow, pullNow, t.teacher_id)
                                }
                            }
                            serverChanges.labels.forEach { l ->
                                if (l.deleted_at == null) {
                                    database.integrationsQueries.upsertLabelLocal(
                                        id = l.label_id,
                                        user_id = userId,
                                        label_name = l.label_name,
                                        label_color = l.label_color,
                                        updated_at = pullNow,
                                    )
                                } else {
                                    database.integrationsQueries.softDeleteLabel(pullNow, pullNow, l.label_id)
                                }
                            }
                            serverChanges.schedules.forEachIndexed { idx, s ->
                                if (s.deleted_at == null) {
                                    database.subjectQueries.upsertScheduleBlockFromServer(
                                        id = s.schedule_id,
                                        user_id = userId,
                                        subject_id = s.fk_users_subject_id,
                                        days_csv = formatScheduleDay(s.schedule_day),
                                        start_time = s.schedule_start_time.take(5),
                                        end_time = s.schedule_finish_time.take(5),
                                        block_type = "Lecture",
                                        classroom = "",
                                        position = idx.toLong(),
                                        updated_at = pullNow,
                                        deleted_at = null,
                                    )
                                } else {
                                    database.subjectQueries.softDeleteBlockById(pullNow, pullNow, s.schedule_id)
                                }
                            }
                            serverChanges.evaluations.forEachIndexed { idx, e ->
                                if (e.deleted_at == null) {
                                    database.subjectQueries.upsertEvaluationFromServer(
                                        id = e.evaluation_id,
                                        user_id = userId,
                                        subject_id = e.fk_users_subject_id,
                                        name = e.evaluation_name,
                                        weight_percent = e.evaluation_weight,
                                        grade = e.evaluation_grade,
                                        date_label = e.evaluation_date?.take(10),
                                        position = idx.toLong(),
                                        updated_at = pullNow,
                                        deleted_at = null,
                                    )
                                } else {
                                    database.subjectQueries.softDeleteEvaluationById(pullNow, pullNow, e.evaluation_id)
                                }
                            }
                            serverChanges.documents.forEach { d ->
                                if (d.deleted_at == null) {
                                    val existing = database.documentQueries.selectDocumentById(d.document_id).executeAsOneOrNull()
                                    val fileName = d.document_name?.takeIf { it.isNotBlank() }
                                        ?: d.document_url.substringAfterLast('/').ifBlank { "documento.pdf" }
                                    val ext = fileName.substringAfterLast('.', "PDF").uppercase().take(6)
                                    database.documentQueries.upsertDocumentLocal(
                                        id = d.document_id,
                                        user_id = userId,
                                        subject_id = d.fk_users_subject_id,
                                        title = existing?.title ?: fileName.substringBeforeLast('.').ifBlank { fileName },
                                        file_name = fileName,
                                        file_extension = ext,
                                        size_bytes = (d.size_bytes ?: existing?.size_bytes ?: 1L).coerceAtLeast(1L),
                                        category = existing?.category ?: "Notes",
                                        unit_label = existing?.unit_label ?: "",
                                        local_path = existing?.local_path,
                                        remote_url = d.document_url,
                                        upload_status = "Uploaded",
                                        download_status = if (existing?.local_path != null) "Downloaded" else "RemoteOnly",
                                        source_type = existing?.source_type ?: "LocalFile",
                                        updated_at = pullNow,
                                        sync_state = 0L,
                                    )
                                } else {
                                    database.documentQueries.softDeleteDocument(pullNow, pullNow, d.document_id)
                                }
                            }
                            serverChanges.events.forEach { ev ->
                                if (ev.deleted_at == null) {
                                    val existing = database.eventQueries.selectEventById(ev.event_id).executeAsOneOrNull()
                                    val eventDate = ev.event_time_start.take(10)
                                    val startTime = ev.event_time_start.substringAfter('T', "08:00").take(5)
                                    val endTime = ev.event_time_finish.substringAfter('T', "09:00").take(5)
                                    database.eventQueries.upsertEventFromServer(
                                        id = ev.event_id,
                                        user_id = userId,
                                        period_id = existing?.period_id ?: "",
                                        subject_id = existing?.subject_id,
                                        evaluation_id = existing?.evaluation_id,
                                        event_type = existing?.event_type ?: "Academic",
                                        title = ev.event_title,
                                        description = existing?.description ?: "",
                                        event_date = eventDate,
                                        start_time = startTime,
                                        end_time = endTime,
                                        is_all_day = existing?.is_all_day ?: 0L,
                                        repeat_weekly = existing?.repeat_weekly ?: 0L,
                                        attendance_modality = existing?.attendance_modality ?: "InPerson",
                                        location = existing?.location ?: "",
                                        sync_google_calendar = existing?.sync_google_calendar ?: 1L,
                                        reminder_minutes = existing?.reminder_minutes ?: 60L,
                                        updated_at = pullNow,
                                        deleted_at = null,
                                    )
                                } else {
                                    database.eventQueries.softDeleteEvent(pullNow, pullNow, ev.event_id)
                                }
                            }
                            serverChanges.tasks.forEach { tk ->
                                if (tk.deleted_at == null) {
                                    val existing = database.taskQueries.selectTaskById(tk.task_id).executeAsOneOrNull()
                                    val dueDate = tk.task_due_date?.take(10)
                                    val dueTime = tk.task_due_date?.substringAfter('T', "")?.take(5)?.takeIf { it.isNotBlank() }
                                    val priority = when (tk.task_priority) {
                                        3 -> "High"
                                        2 -> "Medium"
                                        1 -> "Low"
                                        else -> existing?.priority ?: "Medium"
                                    }
                                    val status = when (tk.task_status.lowercase()) {
                                        "done", "completed" -> "Completed"
                                        "in_progress", "inprogress" -> "InProgress"
                                        else -> "Pending"
                                    }
                                    database.taskQueries.upsertTaskFromServer(
                                        id = tk.task_id,
                                        user_id = userId,
                                        period_id = existing?.period_id ?: "",
                                        subject_id = tk.fk_users_subject_id ?: existing?.subject_id,
                                        title = tk.task_title,
                                        description = tk.task_description ?: existing?.description ?: "",
                                        modality = existing?.modality ?: "Individual",
                                        team_size = existing?.team_size ?: 1L,
                                        due_date = dueDate ?: existing?.due_date ?: "",
                                        due_time = dueTime ?: existing?.due_time ?: "23:59",
                                        weight_percent = existing?.weight_percent ?: 0.0,
                                        priority = priority,
                                        status = status,
                                        grade = existing?.grade,
                                        is_draft = existing?.is_draft ?: 0L,
                                        remind_1d_before = existing?.remind_1d_before ?: 0L,
                                        remind_2h_before = existing?.remind_2h_before ?: 0L,
                                        updated_at = pullNow,
                                        deleted_at = null,
                                    )
                                } else {
                                    database.taskQueries.softDeleteTask(pullNow, pullNow, tk.task_id)
                                }
                            }
                            serverChanges.task_logs.forEach { log ->
                                if (log.deleted_at == null) {
                                    database.taskQueries.upsertTaskLogFromServer(
                                        id = log.task_log_id,
                                        user_id = userId,
                                        task_id = log.fk_task_id,
                                        log_date = log.task_log_date,
                                        done_at = log.task_log_done,
                                        updated_at = pullNow,
                                        deleted_at = null,
                                    )
                                } else {
                                    database.taskQueries.softDeleteTaskLog(pullNow, pullNow, log.task_log_id)
                                }
                            }
                            serverChanges.reminders.forEach { r ->
                                if (r.deleted_at == null) {
                                    database.integrationsQueries.upsertNotification(
                                        id = r.reminder_id,
                                        user_id = userId,
                                        title = r.reminder_title,
                                        body = "Recordatorio sincronizado",
                                        kind = "Reminder",
                                        related_id = r.fk_task_id ?: r.fk_event_id,
                                        is_read = 0L,
                                        scheduled_at = pullNow,
                                        created_at = pullNow,
                                    )
                                }
                            }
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
        database.pendingQueries.countAllPending(userId).executeAsOne().toInt()

    private fun normalizeTime(raw: String): String {
        val parts = raw.trim().split(':')
        val hh = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23)?.toString()?.padStart(2, '0') ?: "00"
        val mm = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59)?.toString()?.padStart(2, '0') ?: "00"
        val ss = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59)?.toString()?.padStart(2, '0') ?: "00"
        return "$hh:$mm:$ss"
    }

    private fun formatScheduleDay(day: Int): String = when (day.coerceIn(1, 7)) {
        1 -> "Lun"
        2 -> "Mar"
        3 -> "Mie"
        4 -> "Jue"
        5 -> "Vie"
        6 -> "Sab"
        else -> "Dom"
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
