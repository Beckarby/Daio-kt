package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.UuidIdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.network.dto.EvaluationSyncDto
import com.beckarby.daio.core.network.dto.EventRequirementSyncDto
import com.beckarby.daio.core.network.dto.EventSyncDto
import com.beckarby.daio.core.network.dto.EventTopicSyncDto
import com.beckarby.daio.core.network.dto.ScheduleBlockSyncDto
import com.beckarby.daio.core.network.dto.SubjectSyncDto
import com.beckarby.daio.core.network.dto.SyncChangesDto
import com.beckarby.daio.core.network.dto.SyncCurriculumDto
import com.beckarby.daio.core.network.dto.SyncCurriculumSubjectDto
import com.beckarby.daio.core.network.dto.SyncEvaluationDto
import com.beckarby.daio.core.network.dto.SyncEventDto
import com.beckarby.daio.core.network.dto.SyncEventRequirementDto
import com.beckarby.daio.core.network.dto.SyncEventTopicDto
import com.beckarby.daio.core.network.dto.SyncInstitutionDto
import com.beckarby.daio.core.network.dto.SyncInstitutionProgramDto
import com.beckarby.daio.core.network.dto.SyncLabelDto
import com.beckarby.daio.core.network.dto.SyncPayloadDto
import com.beckarby.daio.core.network.dto.SyncPeriodDto
import com.beckarby.daio.core.network.dto.SyncProgramDto
import com.beckarby.daio.core.network.dto.SyncScheduleDto
import com.beckarby.daio.core.network.dto.SyncSubjectPrelationDto
import com.beckarby.daio.core.network.dto.SyncTaskAttachmentDto
import com.beckarby.daio.core.network.dto.SyncTaskCriterionDto
import com.beckarby.daio.core.network.dto.SyncTaskDto
import com.beckarby.daio.core.network.dto.SyncTaskLogDto
import com.beckarby.daio.core.network.dto.SyncTeacherRemoteDto
import com.beckarby.daio.core.network.dto.SyncUserProgramDto
import com.beckarby.daio.core.network.dto.SyncUserSubjectDto
import com.beckarby.daio.core.network.dto.TaskAttachmentSyncDto
import com.beckarby.daio.core.network.dto.TaskCriterionSyncDto
import com.beckarby.daio.core.network.dto.TaskSyncDto
import com.beckarby.daio.core.network.dto.TeacherSyncDto
import com.beckarby.daio.core.platform.ConnectivityMonitor
import kotlinx.coroutines.CancellationException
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
    private val uuidGenerator = UuidIdGenerator()
    private var lastSyncedUserId: String? = null
    private var lastSyncedAtMillis: Long = 0L
    private var lastSyncAtIso: String? = null

    fun resetSession() {
        lastSyncedUserId = null
        lastSyncedAtMillis = 0L
        lastSyncAtIso = null
        _status.value = SyncStatus.Synced
    }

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
        if (lastSyncedUserId != null && lastSyncedUserId != userId) {
            lastSyncedAtMillis = 0L
            lastSyncAtIso = null
        }
        lastSyncedUserId = userId

        val pendingCurricula = database.curriculumQueries.selectPendingCurricula(userId).executeAsList()
        val pendingSemesters = database.pensumQueries.selectPendingSemesters(userId).executeAsList()
        val pendingCourses = database.pensumQueries.selectPendingCourses(userId).executeAsList()
        val pendingPrelations = database.pensumQueries.selectPendingPrelations(userId).executeAsList()
        val pendingPeriods = database.academicPeriodQueries.selectPendingPeriods(userId).executeAsList()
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
        val pendingLabels = database.integrationsQueries.selectPendingLabels(userId).executeAsList()

        val totalPending = pendingCurricula.size + pendingSemesters.size + pendingCourses.size + pendingPrelations.size +
            pendingPeriods.size + pendingTeachers.size + pendingSubjects.size + pendingBlocks.size +
            pendingEvaluations.size + pendingTasks.size + pendingTaskLogs.size + pendingCriteria.size + pendingAttachments.size +
            pendingEvents.size + pendingTopics.size + pendingRequirements.size + pendingLabels.size
        if (!connectivityMonitor.isOnline.value) {
            _status.value = if (totalPending > 0) SyncStatus.Pending(totalPending) else SyncStatus.Offline
            return
        }

        _status.value = SyncStatus.Syncing
        try {
            if (remoteSyncGateway != null && remoteSyncGateway.isRemoteSessionActive()) {
                // Build self-contained catalog & pensum payload
                val curriculaById = linkedMapOf<String, com.beckarby.daio.core.database.Curriculum>()
                pendingCurricula.forEach { curriculaById[it.id] = it }
                buildSet {
                    pendingSemesters.forEach { if (it.curriculum_id.isNotBlank()) add(it.curriculum_id) }
                    pendingCourses.forEach { if (it.curriculum_id.isNotBlank()) add(it.curriculum_id) }
                    pendingPrelations.forEach { prel ->
                        database.pensumQueries.selectCourseByIdIncludingDeleted(prel.course_id)
                            .executeAsOneOrNull()
                            ?.curriculum_id
                            ?.takeIf(String::isNotBlank)
                            ?.let(::add)
                    }
                }.forEach { cid ->
                    if (cid !in curriculaById) {
                        database.curriculumQueries.selectById(cid).executeAsOneOrNull()?.let {
                            curriculaById[it.id] = it
                        }
                    }
                }

                val institutionsToPush = linkedMapOf<String, SyncInstitutionDto>()
                val programsToPush = linkedMapOf<String, SyncProgramDto>()
                val institutionProgramsToPush = linkedMapOf<String, SyncInstitutionProgramDto>()
                val curriculumsToPush = linkedMapOf<String, SyncCurriculumDto>()
                val curriculumSubjectsToPush = linkedMapOf<String, SyncCurriculumSubjectDto>()
                val subjectPrelationsToPush = linkedSetOf<SyncSubjectPrelationDto>()
                val userProgramsToPush = linkedMapOf<String, SyncUserProgramDto>()

                curriculaById.values.forEach { curr ->
                    val instId = curr.institution_id?.takeIf(String::isNotBlank) ?: uuidGenerator.nextId()
                    val progId = curr.program_id?.takeIf(String::isNotBlank) ?: uuidGenerator.nextId()
                    val ipId = curr.institution_program_id?.takeIf(String::isNotBlank) ?: uuidGenerator.nextId()
                    val upId = curr.user_program_id?.takeIf(String::isNotBlank) ?: uuidGenerator.nextId()
                    if (curr.institution_id != instId ||
                        curr.program_id != progId ||
                        curr.institution_program_id != ipId ||
                        curr.user_program_id != upId
                    ) {
                        database.curriculumQueries.updateCatalogIds(
                            institution_id = instId,
                            program_id = progId,
                            institution_program_id = ipId,
                            user_program_id = upId,
                            id = curr.id,
                        )
                    }

                    val instName = curr.institution_name.trim().ifBlank { "Mi Institución" }
                    val progName = curr.program.trim().ifBlank { curr.name.trim() }.ifBlank { "Mi Carrera" }
                    institutionsToPush[instId] = SyncInstitutionDto(
                        institution_id = instId,
                        institution_name = instName,
                    )
                    programsToPush[progId] = SyncProgramDto(
                        program_id = progId,
                        program_name = progName,
                    )
                    institutionProgramsToPush[ipId] = SyncInstitutionProgramDto(
                        institution_program_id = ipId,
                        fk_institution_id = instId,
                        fk_program_id = progId,
                    )
                    curriculumsToPush[curr.id] = SyncCurriculumDto(
                        curriculum_id = curr.id,
                        fk_institution_degree_id = ipId,
                    )
                    userProgramsToPush[upId] = SyncUserProgramDto(
                        users_program_id = upId,
                        fk_institution_program_id = ipId,
                        updated_at = epochMillisToIsoUtc(curr.updated_at),
                        deleted_at = curr.deleted_at?.let(::epochMillisToIsoUtc),
                    )

                    if (curr.deleted_at == null) {
                        val semNumById = database.pensumQueries.selectSemestersByCurriculum(curr.id)
                            .executeAsList()
                            .associate { it.id to it.semester_number.toInt().coerceAtLeast(1) }
                        val allActiveCourses = database.pensumQueries.selectCoursesByCurriculum(curr.id)
                            .executeAsList()
                        val subjectIdByCourseId = mutableMapOf<String, String>()
                        val subjectIdByCode = mutableMapOf<String, String>()
                        allActiveCourses.forEach { course ->
                            val sid = course.subject_id?.takeIf(String::isNotBlank) ?: course.id
                            if (course.subject_id != sid) {
                                database.pensumQueries.updateCourseSubjectId(subject_id = sid, id = course.id)
                            }
                            subjectIdByCourseId[course.id] = sid
                            course.code.trim().uppercase().takeIf(String::isNotBlank)?.let { codeKey ->
                                subjectIdByCode[codeKey] = sid
                            }
                            curriculumSubjectsToPush[course.id] = SyncCurriculumSubjectDto(
                                subject_curriculum_id = course.id,
                                fk_curriculum_id = curr.id,
                                fk_subject_id = sid,
                                subject_name = course.name.trim().ifBlank { course.code.trim().ifBlank { "Materia" } },
                                subject_code = course.code.trim().ifBlank { null },
                                credits = course.credits.toInt().coerceAtLeast(0),
                                semester = semNumById[course.semester_id] ?: 1,
                                is_elective = course.is_elective != 0L,
                            )
                        }
                        val activePrelations = database.pensumQueries.selectPrelationsByUser(userId).executeAsList()
                        activePrelations.forEach { prel ->
                            val subseqSubjectId = subjectIdByCourseId[prel.course_id] ?: return@forEach
                            val prereqSubjectId = subjectIdByCode[prel.prerequisite_code.trim().uppercase()] ?: return@forEach
                            if (prereqSubjectId != subseqSubjectId) {
                                subjectPrelationsToPush.add(
                                    SyncSubjectPrelationDto(
                                        fk_prerequisite_subject = prereqSubjectId,
                                        fk_subsequent_subject = subseqSubjectId,
                                    ),
                                )
                            }
                        }
                    }
                }

                val subjectsById = linkedMapOf<String, com.beckarby.daio.core.database.Subject>()
                pendingSubjects.forEach { subjectsById[it.id] = it }
                buildSet {
                    pendingEvaluations.forEach { if (it.subject_id.isNotBlank()) add(it.subject_id) }
                    pendingBlocks.forEach { if (it.subject_id.isNotBlank()) add(it.subject_id) }
                    pendingTasks.forEach { it.subject_id?.takeIf(String::isNotBlank)?.let(::add) }
                    pendingEvents.forEach { it.subject_id?.takeIf(String::isNotBlank)?.let(::add) }
                }.forEach { sid ->
                    if (sid !in subjectsById) {
                        database.subjectQueries.selectSubjectById(sid).executeAsOneOrNull()?.let {
                            subjectsById[it.id] = it
                        }
                    }
                }

                val teachersById = linkedMapOf<String, com.beckarby.daio.core.database.Teacher>()
                pendingTeachers.forEach { teachersById[it.id] = it }
                subjectsById.values.mapNotNull { it.teacher_id?.takeIf(String::isNotBlank) }.forEach { tid ->
                    if (tid !in teachersById) {
                        database.teacherQueries.selectById(tid).executeAsOneOrNull()?.let {
                            teachersById[it.id] = it
                        }
                    }
                }

                val periodsById = linkedMapOf<String, com.beckarby.daio.core.database.Academic_period>()
                pendingPeriods.forEach { periodsById[it.id] = it }
                buildSet {
                    subjectsById.values.forEach { if (it.period_id.isNotBlank()) add(it.period_id) }
                    pendingEvents.forEach { if (it.period_id.isNotBlank()) add(it.period_id) }
                    pendingTasks.forEach { if (it.period_id.isNotBlank()) add(it.period_id) }
                }.forEach { pid ->
                    if (pid !in periodsById) {
                        database.academicPeriodQueries.selectPeriodById(pid).executeAsOneOrNull()?.let {
                            periodsById[it.id] = it
                        }
                    }
                }
                val periodsToPush = periodsById.values.map { p ->
                    val totalWeeks = p.total_weeks.toInt().coerceAtLeast(1)
                    SyncPeriodDto(
                        period_id = p.id,
                        period_name = p.name.trim().ifBlank { "Período" },
                        period_total_weeks = totalWeeks,
                        period_current_week = p.current_week.toInt().coerceIn(1, totalWeeks),
                        period_is_active = p.is_active != 0L,
                    )
                }

                val allActiveCoursesForGrades = database.pensumQueries.selectAllActiveCoursesByUser(userId).executeAsList()
                val approvedGradeBySubjectId = allActiveCoursesForGrades
                    .filter { it.status == "Approved" && it.final_grade != null }
                    .associate { (it.subject_id?.takeIf(String::isNotBlank) ?: it.id) to it.final_grade }

                val payload = SyncPayloadDto(
                    last_sync_at = lastSyncAtIso,
                    changes = SyncChangesDto(
                        institutions = institutionsToPush.values.toList(),
                        programs = programsToPush.values.toList(),
                        institution_programs = institutionProgramsToPush.values.toList(),
                        curriculums = curriculumsToPush.values.toList(),
                        curriculum_subjects = curriculumSubjectsToPush.values.toList(),
                        subject_prelations = subjectPrelationsToPush.toList(),
                        user_programs = userProgramsToPush.values.toList(),
                        periods = periodsToPush,
                        teachers = teachersById.values.map {
                            SyncTeacherRemoteDto(
                                teacher_id = it.id,
                                teacher_name = it.name,
                                teacher_email = it.email,
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        user_subjects = subjectsById.values.map {
                            val fkSubjectId = it.catalog_subject_id?.takeIf(String::isNotBlank) ?: it.id
                            val evals = database.subjectQueries.selectActiveEvaluationsBySubject(it.id).executeAsList()
                            val gradedEvals = evals.filter { e -> e.grade != null }
                            val computedGrade = if (gradedEvals.isNotEmpty()) {
                                gradedEvals.sumOf { e -> (e.grade ?: 0.0) * (e.weight_percent / 100.0) }
                            } else {
                                approvedGradeBySubjectId[fkSubjectId]
                            }
                            SyncUserSubjectDto(
                                users_subject_id = it.id,
                                fk_subject_id = fkSubjectId,
                                fk_period_id = it.period_id,
                                subject_name = it.name.trim().ifBlank { "Materia" },
                                subject_code = it.code.trim().ifBlank { null },
                                users_subject_grade = computedGrade,
                                fk_teacher_id = it.teacher_id?.takeIf { tid -> tid.isNotBlank() },
                                users_subject_classroom = it.classroom.trim().ifBlank { null },
                                users_subject_grading_scale = it.grading_scale.trim().ifBlank { null },
                                users_subject_passing_grade = it.passing_grade,
                                users_subject_link_to_curriculum = it.link_to_curriculum != 0L,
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
                                    ?.trim()
                                    ?.takeIf { d -> ISO_DATE_REGEX.matches(d) }
                                    ?.let { d -> "${d}T00:00:00" },
                                evaluation_date_label = it.date_label?.trim()?.ifBlank { null },
                                evaluation_position = it.position.toInt(),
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
                                schedule_days_csv = it.days_csv.trim().ifBlank { null },
                                schedule_block_type = it.block_type.trim().ifBlank { null },
                                schedule_classroom = it.classroom.trim().ifBlank { null },
                                schedule_position = it.position.toInt(),
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        labels = pendingLabels.map {
                            SyncLabelDto(
                                label_id = it.id,
                                label_name = it.label_name,
                                label_color = it.label_color,
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        events = pendingEvents.map {
                            val safeEventDate = it.event_date.trim()
                                .takeIf { d -> ISO_DATE_REGEX.matches(d) }
                                ?: epochMillisToIsoUtc(it.updated_at).take(10)
                            SyncEventDto(
                                event_id = it.id,
                                fk_period_id = it.period_id.trim().ifBlank { null },
                                fk_users_subject_id = it.subject_id?.trim()?.ifBlank { null },
                                fk_evaluation_id = it.evaluation_id?.trim()?.ifBlank { null },
                                event_type = it.event_type.trim().ifBlank { null },
                                event_title = it.title,
                                event_description = it.description.trim().ifBlank { null },
                                event_time_start = "${safeEventDate}T${normalizeTime(it.start_time)}",
                                event_time_finish = "${safeEventDate}T${normalizeTime(it.end_time)}",
                                event_is_all_day = it.is_all_day != 0L,
                                event_repeat_weekly = it.repeat_weekly != 0L,
                                event_attendance_modality = it.attendance_modality.trim().ifBlank { null },
                                event_location = it.location.trim().ifBlank { null },
                                event_sync_google_calendar = it.sync_google_calendar != 0L,
                                event_reminder_minutes = it.reminder_minutes.toInt(),
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        event_topics = pendingTopics.map {
                            SyncEventTopicDto(
                                topic_id = it.id,
                                fk_event_id = it.event_id,
                                topic_title = it.title,
                                topic_is_reviewed = it.is_reviewed != 0L,
                                topic_position = it.position.toInt(),
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        event_requirements = pendingRequirements.map {
                            SyncEventRequirementDto(
                                requirement_id = it.id,
                                fk_event_id = it.event_id,
                                requirement_title = it.title,
                                requirement_is_ready = it.is_ready != 0L,
                                requirement_position = it.position.toInt(),
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        tasks = pendingTasks.map {
                            val normalizedDueDate = it.due_date.trim()
                                .takeIf { d -> ISO_DATE_REGEX.matches(d) }
                                ?.let { d -> "${d}T${normalizeTime(it.due_time.ifBlank { "23:59" })}Z" }
                            SyncTaskDto(
                                task_id = it.id,
                                fk_period_id = it.period_id.trim().ifBlank { null },
                                task_title = it.title,
                                fk_users_subject_id = it.subject_id?.trim()?.ifBlank { null },
                                task_description = it.description.trim().ifBlank { null },
                                task_modality = it.modality.trim().ifBlank { null },
                                task_team_size = it.team_size.toInt().coerceAtLeast(1),
                                task_priority = when (it.priority.trim().lowercase()) {
                                    "urgent" -> 4
                                    "high" -> 3
                                    "medium" -> 2
                                    "low" -> 1
                                    else -> 2
                                },
                                task_due_date = normalizedDueDate,
                                task_due_time = it.due_time.trim().ifBlank { null },
                                task_weight_percent = it.weight_percent,
                                task_status = toRemoteTaskStatus(it.status),
                                task_grade = it.grade,
                                task_is_draft = it.is_draft != 0L,
                                task_remind_1d_before = it.remind_1d_before != 0L,
                                task_remind_2h_before = it.remind_2h_before != 0L,
                                task_is_goal = false,
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        task_criteria = pendingCriteria.map {
                            SyncTaskCriterionDto(
                                criterion_id = it.id,
                                fk_task_id = it.task_id,
                                criterion_description = it.description,
                                criterion_weight_percent = it.weight_percent,
                                criterion_position = it.position.toInt(),
                                updated_at = epochMillisToIsoUtc(it.updated_at),
                                deleted_at = it.deleted_at?.let(::epochMillisToIsoUtc),
                            )
                        },
                        task_attachments = pendingAttachments.map {
                            SyncTaskAttachmentDto(
                                attachment_id = it.id,
                                fk_task_id = it.task_id,
                                attachment_file_name = it.file_name,
                                attachment_meta_label = it.meta_label,
                                attachment_position = it.position.toInt(),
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
                            pendingCurricula.forEach { database.curriculumQueries.markCurriculumSynced(it.id, it.updated_at) }
                            pendingSemesters.forEach { database.pensumQueries.markSemesterSynced(it.id, it.updated_at) }
                            pendingCourses.forEach { database.pensumQueries.markCourseSynced(it.id, it.updated_at) }
                            pendingPrelations.forEach { database.pensumQueries.markPrelationSynced(it.id, it.updated_at) }
                            pendingPeriods.forEach { database.academicPeriodQueries.markPeriodSynced(it.id, it.updated_at) }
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
                            pendingLabels.forEach { database.integrationsQueries.markLabelSynced(it.id, it.updated_at) }

                            val pullNow = lastSyncedAtMillis
                            serverChanges.preferences?.takeIf { it.deleted_at == null }?.let { p ->
                                val mappedThemeMode = when (p.theme.trim().lowercase()) {
                                    "dark" -> "Dark"
                                    "light" -> "Light"
                                    else -> "Auto"
                                }
                                database.userSettingsQueries.upsertPreferences(
                                    user_id = userId,
                                    language_code = if (p.language.trim().lowercase() == "en") "en" else "es",
                                    push_notifications_enabled = if (p.notifications_enabled) 1L else 0L,
                                    reminder_alerts_enabled = if (p.reminder_alerts_enabled) 1L else 0L,
                                    theme_id = p.theme_id.trim().ifBlank { "Monochrome" },
                                    theme_mode = mappedThemeMode,
                                    font_scale_preset = p.font_scale_preset.trim().ifBlank { "Normal" },
                                    calendar_initial_view = p.calendar_initial_view.trim().ifBlank { "Week" },
                                    updated_at = pullNow,
                                )
                            }
                            // Pull catalog & pensum structures
                            val instById = serverChanges.institutions.associateBy { it.institution_id }
                            val progById = serverChanges.programs.associateBy { it.program_id }
                            val ipById = serverChanges.institution_programs.associateBy { it.institution_program_id }
                            val activeUserProgByIpId = serverChanges.user_programs
                                .filter { it.deleted_at == null }
                                .associateBy { it.fk_institution_program_id }
                            val deletedUserProgIpIds = serverChanges.user_programs
                                .filter { it.deleted_at != null }
                                .map { it.fk_institution_program_id }
                                .toSet()

                            serverChanges.curriculums.forEach { c ->
                                val ip = ipById[c.fk_institution_degree_id]
                                val instName = ip?.fk_institution_id?.let { instById[it]?.institution_name }?.trim().orEmpty()
                                val progName = ip?.fk_program_id?.let { progById[it]?.program_name }?.trim().orEmpty()
                                val userProg = activeUserProgByIpId[c.fk_institution_degree_id]
                                val isDeleted = c.fk_institution_degree_id in deletedUserProgIpIds && userProg == null
                                val existing = database.curriculumQueries.selectById(c.curriculum_id).executeAsOneOrNull()
                                val resolvedProg = progName.ifBlank { existing?.program ?: "Mi Carrera" }
                                val resolvedName = existing?.name?.takeIf(String::isNotBlank) ?: "Pensum $resolvedProg"
                                val resolvedInst = instName.ifBlank { existing?.institution_name ?: "" }
                                val resolvedInstId = ip?.fk_institution_id ?: existing?.institution_id
                                val resolvedProgId = ip?.fk_program_id ?: existing?.program_id
                                val resolvedUpId = userProg?.users_program_id ?: existing?.user_program_id
                                val unchanged = existing != null &&
                                    existing.sync_state == 0L &&
                                    (existing.deleted_at != null) == isDeleted &&
                                    existing.name == resolvedName &&
                                    existing.program == resolvedProg &&
                                    existing.institution_name == resolvedInst &&
                                    existing.institution_id == resolvedInstId &&
                                    existing.program_id == resolvedProgId &&
                                    existing.institution_program_id == c.fk_institution_degree_id &&
                                    existing.user_program_id == resolvedUpId
                                if (!unchanged) {
                                    database.curriculumQueries.upsertCurriculumFromServer(
                                        id = c.curriculum_id,
                                        user_id = userId,
                                        name = resolvedName,
                                        program = resolvedProg,
                                        institution_name = resolvedInst,
                                        institution_id = resolvedInstId,
                                        program_id = resolvedProgId,
                                        institution_program_id = c.fk_institution_degree_id,
                                        user_program_id = resolvedUpId,
                                        updated_at = pullNow,
                                        deleted_at = if (isDeleted) pullNow else null,
                                    )
                                }
                            }

                            serverChanges.curriculum_subjects
                                .groupBy { it.fk_curriculum_id }
                                .forEach { (currId, csList) ->
                                    val existingSems = database.pensumQueries.selectSemestersByCurriculum(currId).executeAsList()
                                    val semIdByNumber = existingSems.associate { it.semester_number.toInt() to it.id }.toMutableMap()
                                    val neededNumbers = csList.map { it.semester.coerceAtLeast(1) }.distinct().sorted()
                                    neededNumbers.forEach { semNum ->
                                        if (semNum !in semIdByNumber) {
                                            val newSemId = "sem-$currId-$semNum"
                                            database.pensumQueries.upsertSemesterFromServer(
                                                id = newSemId,
                                                user_id = userId,
                                                curriculum_id = currId,
                                                name = "Semestre $semNum",
                                                semester_number = semNum.toLong(),
                                                is_projected = 0L,
                                                position = (semNum - 1).toLong(),
                                                updated_at = pullNow,
                                                deleted_at = null,
                                            )
                                            semIdByNumber[semNum] = newSemId
                                        }
                                    }
                                    csList.forEach { cs ->
                                        val semNum = cs.semester.coerceAtLeast(1)
                                        val semId = semIdByNumber[semNum] ?: return@forEach
                                        val existing = database.pensumQueries
                                            .selectCourseByIdIncludingDeleted(cs.subject_curriculum_id)
                                            .executeAsOneOrNull()
                                        val code = cs.subject_code?.trim()?.takeIf(String::isNotBlank)?.uppercase()
                                            ?: existing?.code?.takeIf(String::isNotBlank)
                                            ?: "MAT-${cs.fk_subject_id.take(4).uppercase()}"
                                        val name = cs.subject_name.trim().ifBlank { existing?.name ?: code }
                                        val credits = cs.credits.coerceAtLeast(0).toLong()
                                        val isElective = if (cs.is_elective) 1L else 0L
                                        val status = existing?.status ?: "Pending"
                                        val unchanged = existing != null &&
                                            existing.deleted_at == null &&
                                            existing.sync_state == 0L &&
                                            existing.semester_id == semId &&
                                            existing.subject_id == cs.fk_subject_id &&
                                            existing.code == code &&
                                            existing.name == name &&
                                            existing.credits == credits &&
                                            existing.is_elective == isElective
                                        if (!unchanged) {
                                            database.pensumQueries.upsertCourseFromServer(
                                                id = cs.subject_curriculum_id,
                                                user_id = userId,
                                                curriculum_id = currId,
                                                semester_id = semId,
                                                subject_id = cs.fk_subject_id,
                                                code = code,
                                                name = name,
                                                credits = credits,
                                                is_elective = isElective,
                                                status = status,
                                                final_grade = existing?.final_grade,
                                                teacher_id = existing?.teacher_id,
                                                updated_at = pullNow,
                                                deleted_at = null,
                                            )
                                        }
                                    }
                                }

                            if (serverChanges.subject_prelations.isNotEmpty()) {
                                val allUserCourses = database.pensumQueries.selectAllActiveCoursesByUser(userId).executeAsList()
                                val courseBySubjectId = allUserCourses.associateBy { it.subject_id?.takeIf(String::isNotBlank) ?: it.id }
                                val existingPrelKeys = database.pensumQueries.selectPrelationsByUser(userId)
                                    .executeAsList()
                                    .map { it.course_id to it.prerequisite_code.trim().uppercase() }
                                    .toMutableSet()
                                serverChanges.subject_prelations.forEach { rel ->
                                    val prereq = courseBySubjectId[rel.fk_prerequisite_subject] ?: return@forEach
                                    val subseq = courseBySubjectId[rel.fk_subsequent_subject] ?: return@forEach
                                    val prereqCode = prereq.code.trim().uppercase()
                                    if (prereqCode.isNotBlank() && existingPrelKeys.add(subseq.id to prereqCode)) {
                                        database.pensumQueries.upsertPrelationFromServer(
                                            id = "prel-${subseq.id}-$prereqCode",
                                            user_id = userId,
                                            course_id = subseq.id,
                                            prerequisite_code = prereqCode,
                                            updated_at = pullNow,
                                            deleted_at = null,
                                        )
                                    }
                                }
                            }

                            serverChanges.periods.forEach { p ->
                                val totalWeeks = p.period_total_weeks.coerceAtLeast(1)
                                val currentWeek = p.period_current_week.coerceIn(1, totalWeeks)
                                val normalizedName = p.period_name.trim().ifBlank { "Período" }
                                val activeFlag = if (p.period_is_active) 1L else 0L
                                val existing = database.academicPeriodQueries.selectPeriodById(p.period_id).executeAsOneOrNull()
                                val unchanged = existing != null &&
                                    existing.deleted_at == null &&
                                    existing.sync_state == 0L &&
                                    existing.name == normalizedName &&
                                    existing.total_weeks == totalWeeks.toLong() &&
                                    existing.current_week == currentWeek.toLong() &&
                                    existing.is_active == activeFlag
                                if (!unchanged) {
                                    database.academicPeriodQueries.upsertPeriodFromServer(
                                        id = p.period_id,
                                        user_id = userId,
                                        name = normalizedName,
                                        total_weeks = totalWeeks.toLong(),
                                        current_week = currentWeek.toLong(),
                                        is_active = activeFlag,
                                        updated_at = pullNow,
                                        deleted_at = null,
                                    )
                                }
                            }
                            serverChanges.teachers.forEach { t ->
                                database.teacherQueries.upsertFromServer(
                                    id = t.teacher_id,
                                    user_id = userId,
                                    name = t.teacher_name,
                                    email = t.teacher_email,
                                    updated_at = pullNow,
                                    deleted_at = if (t.deleted_at != null) pullNow else null,
                                )
                            }
                            val pulledCoursesBySubjectId = database.pensumQueries
                                .selectAllActiveCoursesByUser(userId)
                                .executeAsList()
                                .associateBy { it.subject_id?.takeIf(String::isNotBlank) ?: it.id }
                            serverChanges.user_subjects.forEach { us ->
                                val existing = database.subjectQueries.selectSubjectById(us.users_subject_id).executeAsOneOrNull()
                                val linkedCourse = pulledCoursesBySubjectId[us.fk_subject_id]
                                val passingGrade = us.users_subject_passing_grade ?: existing?.passing_grade ?: 10.0
                                database.subjectQueries.upsertSubjectFromServer(
                                    id = us.users_subject_id,
                                    user_id = userId,
                                    period_id = us.fk_period_id,
                                    teacher_id = us.fk_teacher_id,
                                    catalog_subject_id = us.fk_subject_id,
                                    name = us.subject_name.trim().ifBlank { existing?.name ?: "Materia" },
                                    code = us.subject_code?.trim()?.ifBlank { null } ?: existing?.code ?: linkedCourse?.code ?: "",
                                    credits = existing?.credits ?: linkedCourse?.credits ?: 3L,
                                    classroom = us.users_subject_classroom ?: existing?.classroom ?: "",
                                    grading_scale = us.users_subject_grading_scale?.takeIf { it.isNotBlank() }
                                        ?: existing?.grading_scale ?: "Scale20",
                                    passing_grade = passingGrade,
                                    link_to_curriculum = if (us.users_subject_link_to_curriculum) 1L else 0L,
                                    updated_at = pullNow,
                                    deleted_at = if (us.deleted_at != null) pullNow else null,
                                )
                                if (us.deleted_at == null && linkedCourse != null) {
                                    val grade = us.users_subject_grade
                                    val inferredStatus = when {
                                        grade != null && grade >= passingGrade -> "Approved"
                                        linkedCourse.status == "Pending" -> "InProgress"
                                        else -> linkedCourse.status
                                    }
                                    val inferredGrade = grade ?: linkedCourse.final_grade
                                    if (inferredStatus != linkedCourse.status || inferredGrade != linkedCourse.final_grade) {
                                        database.pensumQueries.upsertCourseFromServer(
                                            id = linkedCourse.id,
                                            user_id = userId,
                                            curriculum_id = linkedCourse.curriculum_id,
                                            semester_id = linkedCourse.semester_id,
                                            subject_id = linkedCourse.subject_id ?: us.fk_subject_id,
                                            code = linkedCourse.code,
                                            name = linkedCourse.name,
                                            credits = linkedCourse.credits,
                                            is_elective = linkedCourse.is_elective,
                                            status = inferredStatus,
                                            final_grade = inferredGrade,
                                            teacher_id = us.fk_teacher_id ?: linkedCourse.teacher_id,
                                            updated_at = pullNow,
                                            deleted_at = null,
                                        )
                                    }
                                }
                            }
                            serverChanges.labels.forEach { l ->
                                database.integrationsQueries.upsertLabelFromServer(
                                    id = l.label_id,
                                    user_id = userId,
                                    label_name = l.label_name,
                                    label_color = l.label_color,
                                    updated_at = pullNow,
                                    deleted_at = if (l.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.schedules.forEachIndexed { idx, s ->
                                database.subjectQueries.upsertScheduleBlockFromServer(
                                    id = s.schedule_id,
                                    user_id = userId,
                                    subject_id = s.fk_users_subject_id,
                                    days_csv = s.schedule_days_csv?.takeIf { it.isNotBlank() } ?: formatScheduleDay(s.schedule_day),
                                    start_time = s.schedule_start_time.take(5),
                                    end_time = s.schedule_finish_time.take(5),
                                    block_type = s.schedule_block_type?.takeIf { it.isNotBlank() } ?: "Theory",
                                    classroom = s.schedule_classroom ?: "",
                                    position = if (s.schedule_position > 0) s.schedule_position.toLong() else idx.toLong(),
                                    updated_at = pullNow,
                                    deleted_at = if (s.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.evaluations.forEachIndexed { idx, e ->
                                database.subjectQueries.upsertEvaluationFromServer(
                                    id = e.evaluation_id,
                                    user_id = userId,
                                    subject_id = e.fk_users_subject_id,
                                    name = e.evaluation_name,
                                    weight_percent = e.evaluation_weight,
                                    grade = e.evaluation_grade,
                                    date_label = e.evaluation_date_label?.takeIf { it.isNotBlank() } ?: e.evaluation_date?.take(10),
                                    position = if (e.evaluation_position > 0) e.evaluation_position.toLong() else idx.toLong(),
                                    updated_at = pullNow,
                                    deleted_at = if (e.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.documents.forEach { d ->
                                if (d.deleted_at == null) {
                                    val existing = database.documentQueries.selectDocumentById(d.document_id).executeAsOneOrNull()
                                    val fileName = d.document_name?.takeIf { it.isNotBlank() }
                                        ?: d.document_url.substringAfterLast('/').ifBlank { "documento.pdf" }
                                    val ext = d.document_file_extension?.takeIf { it.isNotBlank() }?.uppercase()?.take(6)
                                        ?: fileName.substringAfterLast('.', "PDF").uppercase().take(6)
                                    database.documentQueries.upsertDocumentLocal(
                                        id = d.document_id,
                                        user_id = userId,
                                        subject_id = d.fk_users_subject_id,
                                        title = d.document_title?.takeIf { it.isNotBlank() }
                                            ?: existing?.title
                                            ?: fileName.substringBeforeLast('.').ifBlank { fileName },
                                        file_name = fileName,
                                        file_extension = ext,
                                        size_bytes = (d.size_bytes ?: existing?.size_bytes ?: 1L).coerceAtLeast(1L),
                                        category = d.document_category?.takeIf { it.isNotBlank() } ?: existing?.category ?: "Notes",
                                        unit_label = d.document_unit_label?.takeIf { it.isNotBlank() } ?: existing?.unit_label ?: "",
                                        local_path = existing?.local_path,
                                        remote_url = d.document_url,
                                        upload_status = "Uploaded",
                                        download_status = if (existing?.local_path != null) "Downloaded" else "RemoteOnly",
                                        source_type = d.document_source_type?.takeIf { it.isNotBlank() } ?: existing?.source_type ?: "LocalFile",
                                        updated_at = pullNow,
                                        sync_state = 0L,
                                    )
                                } else {
                                    database.documentQueries.softDeleteDocument(pullNow, pullNow, d.document_id)
                                }
                            }
                            serverChanges.events.forEach { ev ->
                                val existing = database.eventQueries.selectEventById(ev.event_id).executeAsOneOrNull()
                                val eventDate = ev.event_time_start.take(10)
                                val startTime = ev.event_time_start.substringAfter('T', "08:00").take(5)
                                val endTime = ev.event_time_finish.substringAfter('T', "09:00").take(5)
                                database.eventQueries.upsertEventFromServer(
                                    id = ev.event_id,
                                    user_id = userId,
                                    period_id = ev.fk_period_id ?: existing?.period_id ?: "",
                                    subject_id = ev.fk_users_subject_id ?: existing?.subject_id,
                                    evaluation_id = ev.fk_evaluation_id ?: existing?.evaluation_id,
                                    event_type = ev.event_type?.takeIf { it.isNotBlank() } ?: existing?.event_type ?: "Other",
                                    title = ev.event_title,
                                    description = ev.event_description ?: existing?.description ?: "",
                                    event_date = eventDate,
                                    start_time = startTime,
                                    end_time = endTime,
                                    is_all_day = if (ev.event_is_all_day) 1L else 0L,
                                    repeat_weekly = if (ev.event_repeat_weekly) 1L else 0L,
                                    attendance_modality = ev.event_attendance_modality?.takeIf { it.isNotBlank() }
                                        ?: existing?.attendance_modality ?: "InPerson",
                                    location = ev.event_location ?: existing?.location ?: "",
                                    sync_google_calendar = if (ev.event_sync_google_calendar) 1L else 0L,
                                    reminder_minutes = ev.event_reminder_minutes.toLong(),
                                    updated_at = pullNow,
                                    deleted_at = if (ev.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.event_topics.forEach { topic ->
                                database.eventQueries.upsertEventTopicFromServer(
                                    id = topic.topic_id,
                                    user_id = userId,
                                    event_id = topic.fk_event_id,
                                    title = topic.topic_title,
                                    is_reviewed = if (topic.topic_is_reviewed) 1L else 0L,
                                    position = topic.topic_position.toLong(),
                                    updated_at = pullNow,
                                    deleted_at = if (topic.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.event_requirements.forEach { req ->
                                database.eventQueries.upsertEventRequirementFromServer(
                                    id = req.requirement_id,
                                    user_id = userId,
                                    event_id = req.fk_event_id,
                                    title = req.requirement_title,
                                    is_ready = if (req.requirement_is_ready) 1L else 0L,
                                    position = req.requirement_position.toLong(),
                                    updated_at = pullNow,
                                    deleted_at = if (req.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.tasks.forEach { tk ->
                                val existing = database.taskQueries.selectTaskById(tk.task_id).executeAsOneOrNull()
                                val dueDate = tk.task_due_date?.take(10)
                                val dueTime = tk.task_due_time?.takeIf { it.isNotBlank() }
                                    ?: tk.task_due_date?.substringAfter('T', "")?.take(5)?.takeIf { it.isNotBlank() }
                                val priority = when (tk.task_priority) {
                                    4 -> "Urgent"
                                    3 -> "High"
                                    2 -> "Medium"
                                    1 -> "Low"
                                    else -> existing?.priority ?: "Medium"
                                }
                                val status = fromRemoteTaskStatus(
                                    remoteStatus = tk.task_status,
                                    isDraft = tk.task_is_draft,
                                    grade = tk.task_grade ?: existing?.grade,
                                    existingStatus = existing?.status,
                                )
                                database.taskQueries.upsertTaskFromServer(
                                    id = tk.task_id,
                                    user_id = userId,
                                    period_id = tk.fk_period_id ?: existing?.period_id ?: "",
                                    subject_id = tk.fk_users_subject_id ?: existing?.subject_id,
                                    title = tk.task_title,
                                    description = tk.task_description ?: existing?.description ?: "",
                                    modality = tk.task_modality?.takeIf { it.isNotBlank() } ?: existing?.modality ?: "Individual",
                                    team_size = tk.task_team_size.coerceAtLeast(1).toLong(),
                                    due_date = dueDate ?: existing?.due_date ?: "",
                                    due_time = dueTime ?: existing?.due_time ?: "23:59",
                                    weight_percent = tk.task_weight_percent,
                                    priority = priority,
                                    status = status,
                                    grade = tk.task_grade ?: existing?.grade,
                                    is_draft = if (tk.task_is_draft) 1L else 0L,
                                    remind_1d_before = if (tk.task_remind_1d_before) 1L else 0L,
                                    remind_2h_before = if (tk.task_remind_2h_before) 1L else 0L,
                                    updated_at = pullNow,
                                    deleted_at = if (tk.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.task_criteria.forEach { crit ->
                                database.taskQueries.upsertTaskCriterionFromServer(
                                    id = crit.criterion_id,
                                    user_id = userId,
                                    task_id = crit.fk_task_id,
                                    description = crit.criterion_description,
                                    weight_percent = crit.criterion_weight_percent,
                                    position = crit.criterion_position.toLong(),
                                    updated_at = pullNow,
                                    deleted_at = if (crit.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.task_attachments.forEach { att ->
                                database.taskQueries.upsertTaskAttachmentFromServer(
                                    id = att.attachment_id,
                                    user_id = userId,
                                    task_id = att.fk_task_id,
                                    file_name = att.attachment_file_name,
                                    meta_label = att.attachment_meta_label,
                                    position = att.attachment_position.toLong(),
                                    updated_at = pullNow,
                                    deleted_at = if (att.deleted_at != null) pullNow else null,
                                )
                            }
                            serverChanges.task_logs.forEach { log ->
                                database.taskQueries.upsertTaskLogFromServer(
                                    id = log.task_log_id,
                                    user_id = userId,
                                    task_id = log.fk_task_id,
                                    log_date = log.task_log_date,
                                    done_at = log.task_log_done,
                                    updated_at = pullNow,
                                    deleted_at = if (log.deleted_at != null) pullNow else null,
                                )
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
                        _status.value = when (val err = remoteResult.error) {
                            is AppError.Network ->
                                if (totalPending > 0) SyncStatus.Pending(totalPending) else SyncStatus.Offline
                            is AppError.Unauthorized -> SyncStatus.Error("Sesión expirada")
                            is AppError.Validation -> SyncStatus.Error(err.message ?: "Error de validación al sincronizar")
                            is AppError.Unknown -> SyncStatus.Error(err.message ?: "Error de sincronización con el servidor")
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
                            catalog_subject_id = it.id,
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
        } catch (c: CancellationException) {
            refreshPendingStatus(userId)
            throw c
        } catch (t: Throwable) {
            _status.value = SyncStatus.Error(t.message ?: "Error de sincronización")
        }
    }

    private fun countPending(userId: String): Int =
        database.pendingQueries.countAllPending(userId).executeAsOne().toInt()

    private fun toRemoteTaskStatus(localStatus: String): String = when (localStatus.trim().lowercase()) {
        "inprogress", "in_progress" -> "in_progress"
        "delivered", "graded", "completed", "done" -> "completed"
        else -> "pending"
    }

    private fun fromRemoteTaskStatus(
        remoteStatus: String,
        isDraft: Boolean,
        grade: Double?,
        existingStatus: String?,
    ): String = when {
        isDraft -> "Draft"
        remoteStatus.trim().lowercase() in setOf("done", "completed") ->
            if (grade != null || existingStatus == "Graded") "Graded" else "Delivered"
        remoteStatus.trim().lowercase() in setOf("in_progress", "inprogress") -> "InProgress"
        else -> "Pending"
    }

    private fun normalizeTime(raw: String): String {
        val cleaned = raw.trim().uppercase()
        val isPm = cleaned.endsWith("PM")
        val isAm = cleaned.endsWith("AM")
        val numeric = cleaned.removeSuffix("AM").removeSuffix("PM").trim()
        val parts = numeric.split(':')
        var h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val s = parts.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        if (isPm && h in 1..11) h += 12
        if (isAm && h == 12) h = 0
        val hh = h.coerceIn(0, 23).toString().padStart(2, '0')
        val mm = m.toString().padStart(2, '0')
        val ss = s.toString().padStart(2, '0')
        return "$hh:$mm:$ss"
    }

    private companion object {
        val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    }

    private fun formatScheduleDay(day: Int): String = when (day.coerceIn(1, 7)) {
        1 -> "LUN"
        2 -> "MAR"
        3 -> "MIÉ"
        4 -> "JUE"
        5 -> "VIE"
        6 -> "SÁB"
        else -> "DOM"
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
