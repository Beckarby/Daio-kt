package com.beckarby.daio.feature.academic.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.database.Evaluation as DbEvaluation
import com.beckarby.daio.core.database.Schedule_block as DbScheduleBlock
import com.beckarby.daio.core.database.Subject as DbSubject
import com.beckarby.daio.core.platform.Notifier
import com.beckarby.daio.core.platform.ReminderScheduler
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.academic.domain.model.Evaluation
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.ScheduleBlock
import com.beckarby.daio.feature.academic.domain.model.ScheduleBlockType
import com.beckarby.daio.feature.academic.domain.model.Subject
import com.beckarby.daio.feature.academic.domain.model.Teacher
import com.beckarby.daio.feature.academic.domain.repository.AcademicRepository
import com.beckarby.daio.feature.academic.domain.repository.SaveEvaluationInput
import com.beckarby.daio.feature.academic.domain.repository.SaveSubjectInput
import com.beckarby.daio.feature.academic.domain.usecase.GradeCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlAcademicRepository(
    private val database: DaioDatabase,
    private val idGenerator: IdGenerator,
    private val clock: DaioClock,
    private val syncEngine: SyncEngine? = null,
    private val notifier: Notifier? = null,
) : AcademicRepository {

    override fun observeTeachers(userId: String): Flow<List<Teacher>> =
        database.teacherQueries.selectActiveByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { Teacher(id = it.id, name = it.name, email = it.email) }
            }

    override fun observeSubjects(userId: String, periodId: String): Flow<List<Subject>> =
        combine(
            database.subjectQueries.selectActiveSubjectsByPeriod(userId, periodId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectAllActiveBlocksByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectAllActiveEvaluationsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { subjects, blocks, evaluations ->
            mapSubjects(subjects, blocks, evaluations)
        }

    override fun observeAllSubjects(userId: String): Flow<List<Subject>> =
        combine(
            database.subjectQueries.selectAllActiveSubjectsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectAllActiveBlocksByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectAllActiveEvaluationsByUser(userId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { subjects, blocks, evaluations ->
            mapSubjects(subjects, blocks, evaluations)
        }

    override fun observeSubject(userId: String, subjectId: String): Flow<Subject?> =
        combine(
            database.subjectQueries.selectSubjectById(subjectId)
                .asFlow().mapToOneOrNull(Dispatchers.Default),
            database.subjectQueries.selectActiveBlocksBySubject(subjectId)
                .asFlow().mapToList(Dispatchers.Default),
            database.subjectQueries.selectActiveEvaluationsBySubject(subjectId)
                .asFlow().mapToList(Dispatchers.Default),
        ) { subject, blocks, evaluations ->
            subject?.let { mapSubject(it, blocks, evaluations) }
        }

    override suspend fun saveSubject(userId: String, input: SaveSubjectInput): AppResult<String> =
        withContext(Dispatchers.Default) {
            saveSubjectInternal(userId, input)
        }

    private suspend fun saveSubjectInternal(userId: String, input: SaveSubjectInput): AppResult<String> {
        val trimmedName = input.name.trim()
        val trimmedCode = input.code.trim()
        val errors = buildMap {
            if (trimmedName.length < 2) put("name", "Ingresa el nombre de la asignatura")
            if (trimmedCode.isBlank()) put("code", "Ingresa el código")
            if (input.scheduleBlocks.any { it.days.isEmpty() }) {
                put("schedule", "Selecciona al menos un día lectivo en cada bloque")
            }
        }
        if (errors.isNotEmpty()) {
            return AppResult.Failure(AppError.Validation(fieldErrors = errors))
        }

        val now = clock.nowMillis()
        val subjectId = input.subjectId ?: idGenerator.nextId()
        val previousBlocks = database.subjectQueries.selectActiveBlocksBySubject(subjectId)
            .executeAsList()
            .map { it.days_csv to it.start_time }

        database.transaction {
            val resolvedTeacherId = resolveTeacherId(
                userId = userId,
                teacherId = input.teacherId,
                teacherName = input.teacherName.trim(),
                teacherEmail = input.teacherEmail?.trim()?.ifBlank { null },
                now = now,
            )

            val existingSubject = database.subjectQueries.selectSubjectById(subjectId).executeAsOneOrNull()
            val activeCurriculum = if (input.linkToCurriculum) {
                database.curriculumQueries.selectActiveByUser(userId).executeAsList().firstOrNull()
            } else {
                null
            }
            val matchedCurriculumCourse = if (activeCurriculum != null) {
                database.pensumQueries.selectCoursesByCurriculum(activeCurriculum.id)
                    .executeAsList()
                    .firstOrNull { it.code.equals(trimmedCode, ignoreCase = true) }
            } else {
                null
            }
            val resolvedCatalogSubjectId = matchedCurriculumCourse?.let {
                it.subject_id?.takeIf(String::isNotBlank) ?: it.id
            } ?: existingSubject?.catalog_subject_id?.takeIf(String::isNotBlank) ?: subjectId

            database.subjectQueries.upsertSubjectLocal(
                id = subjectId,
                user_id = userId,
                period_id = input.periodId,
                teacher_id = resolvedTeacherId,
                catalog_subject_id = resolvedCatalogSubjectId,
                name = trimmedName,
                code = trimmedCode,
                credits = input.credits.toLong(),
                classroom = input.classroom.trim(),
                grading_scale = input.gradingScale.name,
                passing_grade = input.passingGrade,
                link_to_curriculum = if (input.linkToCurriculum) 1L else 0L,
                updated_at = now,
            )

            // Replace active schedule blocks for this subject
            database.subjectQueries.softDeleteBlocksBySubject(
                deleted_at = now,
                updated_at = now,
                subject_id = subjectId,
            )
            input.scheduleBlocks.forEachIndexed { index, block ->
                val blockId = block.id ?: idGenerator.nextId()
                database.subjectQueries.upsertScheduleBlockLocal(
                    id = blockId,
                    user_id = userId,
                    subject_id = subjectId,
                    days_csv = block.days.joinToString(","),
                    start_time = block.startTime.trim(),
                    end_time = block.endTime.trim(),
                    block_type = block.type.name,
                    classroom = block.classroom.trim().ifBlank { input.classroom.trim() },
                    position = index.toLong(),
                    updated_at = now,
                )
            }

            // Sync with active Pensum so "Créd. en curso" updates immediately
            if (input.linkToCurriculum && activeCurriculum != null) {
                if (matchedCurriculumCourse != null) {
                    if (matchedCurriculumCourse.subject_id != resolvedCatalogSubjectId) {
                        database.pensumQueries.updateCourseSubjectId(resolvedCatalogSubjectId, matchedCurriculumCourse.id)
                    }
                    database.pensumQueries.updateCourseStatus(
                        status = "InProgress",
                        final_grade = matchedCurriculumCourse.final_grade,
                        updated_at = now,
                        id = matchedCurriculumCourse.id,
                    )
                } else {
                    val semesters = database.pensumQueries
                        .selectSemestersByCurriculum(activeCurriculum.id)
                        .executeAsList()
                    val targetSemesterId = semesters.firstOrNull()?.id ?: run {
                        val newSemId = idGenerator.nextId()
                        database.pensumQueries.upsertSemesterLocal(
                            id = newSemId,
                            user_id = userId,
                            curriculum_id = activeCurriculum.id,
                            name = "Semestre 1",
                            semester_number = 1L,
                            is_projected = 0L,
                            position = 0L,
                            updated_at = now,
                        )
                        newSemId
                    }
                    database.pensumQueries.upsertCourseLocal(
                        id = idGenerator.nextId(),
                        user_id = userId,
                        curriculum_id = activeCurriculum.id,
                        semester_id = targetSemesterId,
                        subject_id = resolvedCatalogSubjectId,
                        code = trimmedCode,
                        name = trimmedName,
                        credits = input.credits.coerceIn(1, 20).toLong(),
                        is_elective = 0L,
                        status = "InProgress",
                        final_grade = null,
                        teacher_id = resolvedTeacherId,
                        updated_at = now,
                    )
                }
            }
        }

        syncEngine?.refreshPendingStatus(userId)
        val n = notifier
        if (n != null) {
            ReminderScheduler.cancelClassRemindersForBlocks(n, subjectId, previousBlocks)
            ReminderScheduler.scheduleClassReminders(
                notifier = n,
                subjectId = subjectId,
                subjectName = trimmedName,
                classroom = input.classroom.trim().ifBlank { null },
                blocks = input.scheduleBlocks.map { it.days.joinToString(",") to it.startTime.trim() },
                nowMillis = now,
            )
        }
        return AppResult.Success(subjectId)
    }

    override suspend fun deleteSubject(userId: String, subjectId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val now = clock.nowMillis()
            val previousBlocks = database.subjectQueries.selectActiveBlocksBySubject(subjectId)
                .executeAsList()
                .map { it.days_csv to it.start_time }
            database.transaction {
                database.subjectQueries.softDeleteEvaluationsBySubject(
                    deleted_at = now,
                    updated_at = now,
                    subject_id = subjectId,
                )
                database.subjectQueries.softDeleteBlocksBySubject(
                    deleted_at = now,
                    updated_at = now,
                    subject_id = subjectId,
                )
                database.subjectQueries.softDeleteSubject(
                    deleted_at = now,
                    updated_at = now,
                    id = subjectId,
                )
            }
            notifier?.let {
                ReminderScheduler.cancelClassRemindersForBlocks(it, subjectId, previousBlocks)
            }
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
        }

    override suspend fun saveEvaluation(userId: String, input: SaveEvaluationInput): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            saveEvaluationInternal(userId, input)
        }

    private suspend fun saveEvaluationInternal(userId: String, input: SaveEvaluationInput): AppResult<Unit> {
        val trimmedName = input.name.trim()
        if (trimmedName.isBlank()) {
            return AppResult.Failure(
                AppError.Validation(fieldErrors = mapOf("name" to "Ingresa el nombre de la evaluación")),
            )
        }

        val existing = database.subjectQueries.selectActiveEvaluationsBySubject(input.subjectId)
            .executeAsList()
            .map { it.toDomain() }

        if (!GradeCalculator.canAddOrUpdateWeight(existing, input.evaluationId, input.weightPercent)) {
            return AppResult.Failure(
                AppError.Validation(
                    fieldErrors = mapOf("weight" to "La suma de ponderaciones no puede superar 100 %"),
                ),
            )
        }

        val now = clock.nowMillis()
        val evaluationId = input.evaluationId ?: idGenerator.nextId()
        val position = existing.indexOfFirst { it.id == evaluationId }
            .takeIf { it >= 0 } ?: existing.size

        database.subjectQueries.upsertEvaluationLocal(
            id = evaluationId,
            user_id = userId,
            subject_id = input.subjectId,
            name = trimmedName,
            weight_percent = input.weightPercent,
            grade = input.grade,
            date_label = input.dateLabel?.trim()?.ifBlank { null },
            position = position.toLong(),
            updated_at = now,
        )
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(Unit)
    }

    override suspend fun deleteEvaluation(userId: String, evaluationId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val now = clock.nowMillis()
            database.subjectQueries.softDeleteEvaluationById(
                deleted_at = now,
                updated_at = now,
                id = evaluationId,
            )
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
        }

    private fun resolveTeacherId(
        userId: String,
        teacherId: String?,
        teacherName: String,
        teacherEmail: String?,
        now: Long,
    ): String? {
        if (teacherName.isBlank()) return null
        val id = teacherId ?: idGenerator.nextId()
        database.teacherQueries.upsertLocal(
            id = id,
            user_id = userId,
            name = teacherName,
            email = teacherEmail,
            updated_at = now,
        )
        return id
    }

    private fun mapSubjects(
        subjects: List<DbSubject>,
        blocks: List<DbScheduleBlock>,
        evaluations: List<DbEvaluation>,
    ): List<Subject> {
        val blocksBySubject = blocks.groupBy { it.subject_id }
        val evalsBySubject = evaluations.groupBy { it.subject_id }
        return subjects.map { subject ->
            mapSubject(
                subject = subject,
                blocks = blocksBySubject[subject.id].orEmpty(),
                evaluations = evalsBySubject[subject.id].orEmpty(),
            )
        }
    }

    private fun mapSubject(
        subject: DbSubject,
        blocks: List<DbScheduleBlock>,
        evaluations: List<DbEvaluation>,
    ): Subject {
        // Query teacher by ID without filtering deleted_at (spec §16.1)
        val teacherRow = subject.teacher_id?.let { id ->
            database.teacherQueries.selectById(id).executeAsOneOrNull()
        }
        return Subject(
            id = subject.id,
            periodId = subject.period_id,
            teacher = teacherRow?.let { Teacher(it.id, it.name, it.email) },
            name = subject.name,
            code = subject.code,
            credits = subject.credits.toInt(),
            classroom = subject.classroom,
            gradingScale = GradingScale.fromStorage(subject.grading_scale),
            passingGrade = subject.passing_grade,
            linkToCurriculum = subject.link_to_curriculum != 0L,
            scheduleBlocks = blocks.map { it.toDomain() },
            evaluations = evaluations.map { it.toDomain() },
        )
    }

    private fun DbScheduleBlock.toDomain(): ScheduleBlock = ScheduleBlock(
        id = id,
        days = days_csv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        startTime = start_time,
        endTime = end_time,
        type = ScheduleBlockType.fromStorage(block_type),
        classroom = classroom,
        position = position.toInt(),
    )

    private fun DbEvaluation.toDomain(): Evaluation = Evaluation(
        id = id,
        name = name,
        weightPercent = weight_percent,
        grade = grade,
        dateLabel = date_label,
        position = position.toInt(),
    )
}
