package com.beckarby.daio.feature.academic.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.beckarby.daio.core.common.AppError
import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.IdGenerator
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.sync.SyncEngine
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourse
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.domain.model.CurriculumOverview
import com.beckarby.daio.feature.academic.domain.model.CurriculumSemester
import com.beckarby.daio.feature.academic.domain.model.CurriculumSummary
import com.beckarby.daio.feature.academic.domain.model.Teacher
import com.beckarby.daio.feature.academic.domain.repository.PensumRepository
import com.beckarby.daio.feature.academic.domain.repository.SavePensumCourseInput
import com.beckarby.daio.feature.academic.domain.usecase.PensumSnapshot
import com.beckarby.daio.feature.academic.domain.usecase.PensumSnapshotSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class SqlPensumRepository(
    private val database: DaioDatabase,
    private val idGenerator: IdGenerator,
    private val clock: DaioClock,
    private val syncEngine: SyncEngine? = null,
) : PensumRepository {

    override fun observeCurricula(userId: String): Flow<List<CurriculumSummary>> =
        database.curriculumQueries.selectActiveByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map {
                    CurriculumSummary(
                        id = it.id,
                        name = it.name,
                        programName = it.program,
                        institutionName = it.institution_name,
                    )
                }
            }

    override fun observeCurriculum(userId: String, curriculumId: String?): Flow<CurriculumOverview?> =
        database.curriculumQueries.selectActiveByUser(userId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .flatMapLatest { curricula ->
                val active = if (curriculumId != null) {
                    curricula.firstOrNull { it.id == curriculumId } ?: curricula.firstOrNull()
                } else {
                    curricula.firstOrNull()
                }
                if (active == null) {
                    flowOf(null)
                } else {
                    combine(
                        database.pensumQueries.selectSemestersByCurriculum(active.id)
                            .asFlow().mapToList(Dispatchers.Default),
                        database.pensumQueries.selectCoursesByCurriculum(active.id)
                            .asFlow().mapToList(Dispatchers.Default),
                        database.pensumQueries.selectPrelationsByUser(userId)
                            .asFlow().mapToList(Dispatchers.Default),
                        database.teacherQueries.selectActiveByUser(userId)
                            .asFlow().mapToList(Dispatchers.Default),
                    ) { semesters, courses, prelations, teachers ->
                        val teachersById = teachers.associate {
                            it.id to Teacher(it.id, it.name, it.email)
                        }
                        val prelsByCourse = prelations.groupBy { it.course_id }
                        val coursesBySem = courses.groupBy { it.semester_id }

                        val domainSemesters = semesters.map { sem ->
                            val semCourses = coursesBySem[sem.id].orEmpty().map { course ->
                                val teacher = course.teacher_id?.let { tid ->
                                    teachersById[tid] ?: database.teacherQueries.selectById(tid)
                                        .executeAsOneOrNull()
                                        ?.let { Teacher(it.id, it.name, it.email) }
                                }
                                CurriculumCourse(
                                    id = course.id,
                                    semesterId = course.semester_id,
                                    code = course.code,
                                    name = course.name,
                                    credits = course.credits.toInt(),
                                    isElective = course.is_elective != 0L,
                                    status = CurriculumCourseStatus.fromStorage(course.status),
                                    finalGrade = course.final_grade,
                                    teacher = teacher,
                                    prerequisiteCodes = prelsByCourse[course.id].orEmpty()
                                        .map { it.prerequisite_code },
                                )
                            }
                            CurriculumSemester(
                                id = sem.id,
                                name = sem.name,
                                semesterNumber = sem.semester_number.toInt(),
                                isProjected = sem.is_projected != 0L,
                                position = sem.position.toInt(),
                                courses = semCourses,
                            )
                        }

                        CurriculumOverview(
                            curriculumId = active.id,
                            curriculumName = active.name,
                            programName = active.program,
                            semesters = domainSemesters,
                            institutionName = active.institution_name,
                        )
                    }.flowOn(Dispatchers.Default)
                }
            }

    override suspend fun createCurriculum(
        userId: String,
        programName: String,
        curriculumName: String,
        institutionName: String,
    ): AppResult<String> = withContext(Dispatchers.Default) {
        createCurriculumInternal(userId, programName, curriculumName, institutionName)
    }

    private suspend fun createCurriculumInternal(
        userId: String,
        programName: String,
        curriculumName: String,
        institutionName: String,
    ): AppResult<String> {
        val trimmedProgram = programName.trim()
        val trimmedName = curriculumName.trim()
        val trimmedInstitution = institutionName.trim()
        if (trimmedProgram.isBlank() || trimmedName.isBlank()) {
            return AppResult.Failure(AppError.Validation(message = "Ingresa programa y nombre del pensum"))
        }
        val now = clock.nowMillis()
        val id = idGenerator.nextId()
        val instId = idGenerator.nextId()
        val progId = idGenerator.nextId()
        val ipId = idGenerator.nextId()
        val upId = idGenerator.nextId()
        database.transaction {
            database.curriculumQueries.upsertLocal(
                id = id,
                user_id = userId,
                name = trimmedName,
                program = trimmedProgram,
                institution_name = trimmedInstitution,
                institution_id = instId,
                program_id = progId,
                institution_program_id = ipId,
                user_program_id = upId,
                updated_at = now,
            )
            database.pensumQueries.upsertSemesterLocal(
                id = idGenerator.nextId(),
                user_id = userId,
                curriculum_id = id,
                name = "Semestre 1",
                semester_number = 1L,
                is_projected = 0L,
                position = 0L,
                updated_at = now,
            )
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(id)
    }

    override suspend fun addSemester(
        userId: String,
        curriculumId: String,
        name: String,
        semesterNumber: Int,
        isProjected: Boolean,
    ): AppResult<String> = withContext(Dispatchers.Default) {
        addSemesterInternal(userId, curriculumId, name, semesterNumber, isProjected)
    }

    private suspend fun addSemesterInternal(
        userId: String,
        curriculumId: String,
        name: String,
        semesterNumber: Int,
        isProjected: Boolean,
    ): AppResult<String> {
        val trimmed = name.trim()
        if (trimmed.isBlank()) {
            return AppResult.Failure(AppError.Validation(fieldErrors = mapOf("name" to "Ingresa el nombre del semestre")))
        }
        val existing = database.pensumQueries.selectSemestersByCurriculum(curriculumId).executeAsList()
        val id = idGenerator.nextId()
        database.pensumQueries.upsertSemesterLocal(
            id = id,
            user_id = userId,
            curriculum_id = curriculumId,
            name = trimmed,
            semester_number = semesterNumber.toLong(),
            is_projected = if (isProjected) 1L else 0L,
            position = existing.size.toLong(),
            updated_at = clock.nowMillis(),
        )
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(id)
    }

    override suspend fun moveProjectedSemester(
        userId: String,
        curriculumId: String,
        semesterId: String,
        moveUp: Boolean,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        moveProjectedSemesterInternal(userId, curriculumId, semesterId, moveUp)
    }

    private suspend fun moveProjectedSemesterInternal(
        userId: String,
        curriculumId: String,
        semesterId: String,
        moveUp: Boolean,
    ): AppResult<Unit> {
        val semesters = database.pensumQueries.selectSemestersByCurriculum(curriculumId)
            .executeAsList()
            .toMutableList()
        val idx = semesters.indexOfFirst { it.id == semesterId }
        if (idx < 0) return AppResult.Success(Unit)
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in semesters.indices) return AppResult.Success(Unit)

        val current = semesters[idx]
        val swap = semesters[targetIdx]
        if (current.is_projected == 0L || swap.is_projected == 0L) return AppResult.Success(Unit)

        val now = clock.nowMillis()
        database.transaction {
            database.pensumQueries.updateSemesterPosition(swap.position, now, current.id)
            database.pensumQueries.updateSemesterPosition(current.position, now, swap.id)
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(Unit)
    }

    override suspend fun saveCourse(userId: String, input: SavePensumCourseInput): AppResult<String> =
        withContext(Dispatchers.Default) {
            saveCourseInternal(userId, input)
        }

    private suspend fun saveCourseInternal(userId: String, input: SavePensumCourseInput): AppResult<String> {
        val trimmedCode = input.code.trim().uppercase()
        val trimmedName = input.name.trim()
        if (trimmedCode.isBlank() || trimmedName.length < 2) {
            return AppResult.Failure(
                AppError.Validation(message = "Ingresa código y nombre de la materia"),
            )
        }

        val now = clock.nowMillis()
        val existingCourse = input.courseId?.let {
            database.pensumQueries.selectCourseById(it).executeAsOneOrNull()
        }
        val courseId = input.courseId ?: idGenerator.nextId()
        val catalogSubjectId = existingCourse?.subject_id?.takeIf(String::isNotBlank) ?: idGenerator.nextId()
        database.transaction {
            database.pensumQueries.upsertCourseLocal(
                id = courseId,
                user_id = userId,
                curriculum_id = input.curriculumId,
                semester_id = input.semesterId,
                subject_id = catalogSubjectId,
                code = trimmedCode,
                name = trimmedName,
                credits = input.credits.coerceIn(1, 20).toLong(),
                is_elective = if (input.isElective) 1L else 0L,
                status = input.status.name,
                final_grade = input.finalGrade,
                teacher_id = input.teacherId,
                updated_at = now,
            )
            database.pensumQueries.softDeletePrelationsByCourse(now, now, courseId)
            input.prerequisiteCodes
                .map { it.trim().uppercase() }
                .filter { it.isNotBlank() && it != trimmedCode }
                .distinct()
                .forEach { prereqCode ->
                    database.pensumQueries.upsertPrelationLocal(
                        id = idGenerator.nextId(),
                        user_id = userId,
                        course_id = courseId,
                        prerequisite_code = prereqCode,
                        updated_at = now,
                    )
                }
            if (input.status == CurriculumCourseStatus.InProgress) {
                ensureEnrolledInCurrentPeriod(
                    userId = userId,
                    activePeriodId = input.activePeriodId,
                    catalogSubjectId = catalogSubjectId,
                    code = trimmedCode,
                    name = trimmedName,
                    credits = input.credits.coerceIn(1, 20),
                    teacherId = input.teacherId,
                    now = now,
                )
            } else if (input.status == CurriculumCourseStatus.Approved) {
                linkApprovedSubjectForSync(
                    userId = userId,
                    activePeriodId = input.activePeriodId,
                    catalogSubjectId = catalogSubjectId,
                    code = trimmedCode,
                    now = now,
                )
            }
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(courseId)
    }

    override suspend fun updateCourseStatus(
        userId: String,
        courseId: String,
        status: CurriculumCourseStatus,
        finalGrade: Double?,
        activePeriodId: String?,
    ): AppResult<Unit> = withContext(Dispatchers.Default) {
        updateCourseStatusInternal(userId, courseId, status, finalGrade, activePeriodId)
    }

    private suspend fun updateCourseStatusInternal(
        userId: String,
        courseId: String,
        status: CurriculumCourseStatus,
        finalGrade: Double?,
        activePeriodId: String?,
    ): AppResult<Unit> {
        val now = clock.nowMillis()
        database.transaction {
            database.pensumQueries.updateCourseStatus(
                status = status.name,
                final_grade = finalGrade,
                updated_at = now,
                id = courseId,
            )
            val course = database.pensumQueries.selectCourseById(courseId).executeAsOneOrNull()
            if (course != null) {
                val catalogSubjectId = course.subject_id?.takeIf(String::isNotBlank) ?: course.id
                if (course.subject_id != catalogSubjectId) {
                    database.pensumQueries.updateCourseSubjectId(catalogSubjectId, course.id)
                }
                if (status == CurriculumCourseStatus.InProgress) {
                    ensureEnrolledInCurrentPeriod(
                        userId = userId,
                        activePeriodId = activePeriodId,
                        catalogSubjectId = catalogSubjectId,
                        code = course.code,
                        name = course.name,
                        credits = course.credits.toInt().coerceIn(1, 20),
                        teacherId = course.teacher_id,
                        now = now,
                    )
                } else if (status == CurriculumCourseStatus.Approved) {
                    linkApprovedSubjectForSync(
                        userId = userId,
                        activePeriodId = activePeriodId,
                        catalogSubjectId = catalogSubjectId,
                        code = course.code,
                        now = now,
                    )
                }
            }
        }
        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(Unit)
    }

    private fun linkApprovedSubjectForSync(
        userId: String,
        activePeriodId: String?,
        catalogSubjectId: String,
        code: String,
        now: Long,
    ) {
        val allUserSubjects = database.subjectQueries.selectAllActiveSubjectsByUser(userId).executeAsList()
        val matched = allUserSubjects
            .sortedByDescending { it.period_id == activePeriodId }
            .firstOrNull {
                it.catalog_subject_id == catalogSubjectId ||
                    (code.isNotBlank() && it.code.equals(code, ignoreCase = true))
            }
        if (matched != null) {
            database.subjectQueries.updateSubjectCatalogId(
                catalog_subject_id = catalogSubjectId,
                updated_at = now,
                id = matched.id,
            )
        }
    }

    private fun ensureEnrolledInCurrentPeriod(
        userId: String,
        activePeriodId: String?,
        catalogSubjectId: String,
        code: String,
        name: String,
        credits: Int,
        teacherId: String?,
        now: Long,
    ) {
        if (activePeriodId.isNullOrBlank()) return
        val existingSubjects = database.subjectQueries
            .selectActiveSubjectsByPeriod(userId, activePeriodId)
            .executeAsList()
        val matched = existingSubjects.firstOrNull {
            it.catalog_subject_id == catalogSubjectId || it.code.equals(code, ignoreCase = true)
        }
        if (matched != null) {
            if (matched.catalog_subject_id != catalogSubjectId) {
                database.subjectQueries.updateSubjectCatalogId(
                    catalog_subject_id = catalogSubjectId,
                    updated_at = now,
                    id = matched.id,
                )
            }
            return
        }

        database.subjectQueries.upsertSubjectLocal(
            id = idGenerator.nextId(),
            user_id = userId,
            period_id = activePeriodId,
            teacher_id = teacherId,
            catalog_subject_id = catalogSubjectId,
            name = name,
            code = code,
            credits = credits.toLong(),
            classroom = "",
            grading_scale = "Scale20",
            passing_grade = 10.0,
            link_to_curriculum = 1L,
            updated_at = now,
        )
    }

    override suspend fun deleteCourse(userId: String, courseId: String): AppResult<Unit> =
        withContext(Dispatchers.Default) {
            val now = clock.nowMillis()
            database.transaction {
                database.pensumQueries.softDeletePrelationsByCourse(now, now, courseId)
                database.pensumQueries.softDeleteCourse(now, now, courseId)
            }
            syncEngine?.refreshPendingStatus(userId)
            AppResult.Success(Unit)
        }

    override suspend fun exportSnapshot(
        userId: String,
        includeTeacherEmails: Boolean,
    ): AppResult<PensumSnapshot> = withContext(Dispatchers.Default) {
        val overview = observeCurriculum(userId).first()
            ?: return@withContext AppResult.Failure(AppError.Unknown("No hay pensum activo"))
        val code = "DAIO-${idGenerator.nextId().take(6).uppercase()}"
        val snapshot = PensumSnapshotSerializer.export(
            overview = overview,
            shareCode = code,
            includeTeacherEmails = includeTeacherEmails,
        )
        AppResult.Success(snapshot)
    }

    override suspend fun importSnapshot(
        userId: String,
        snapshot: PensumSnapshot,
    ): AppResult<String> = withContext(Dispatchers.Default) {
        importSnapshotInternal(userId, snapshot)
    }

    private suspend fun importSnapshotInternal(
        userId: String,
        snapshot: PensumSnapshot,
    ): AppResult<String> {
        val now = clock.nowMillis()
        val newCurriculumId = snapshot.remoteCurriculumId?.takeIf(String::isNotBlank) ?: idGenerator.nextId()
        val institutionId = snapshot.remoteInstitutionId?.takeIf(String::isNotBlank) ?: idGenerator.nextId()
        val programId = snapshot.remoteProgramId?.takeIf(String::isNotBlank) ?: idGenerator.nextId()
        val institutionProgramId = snapshot.remoteInstitutionProgramId?.takeIf(String::isNotBlank) ?: idGenerator.nextId()
        val userProgramId = idGenerator.nextId()
        val existingTeachers = database.teacherQueries.selectActiveByUser(userId).executeAsList()
        val teacherIdMap = mutableMapOf<String, String>()

        database.transaction {
            database.curriculumQueries.upsertLocal(
                id = newCurriculumId,
                user_id = userId,
                name = snapshot.curriculumName,
                program = snapshot.programName,
                institution_name = snapshot.institutionName.trim(),
                institution_id = institutionId,
                program_id = programId,
                institution_program_id = institutionProgramId,
                user_program_id = userProgramId,
                updated_at = now,
            )

            // Match or create teachers independently in receiver's account
            snapshot.teachers.forEach { tSnap ->
                val matched = existingTeachers.firstOrNull {
                    it.name.equals(tSnap.name, ignoreCase = true)
                }
                if (matched != null) {
                    teacherIdMap[tSnap.refId] = matched.id
                } else {
                    val newTeacherId = idGenerator.nextId()
                    database.teacherQueries.upsertLocal(
                        id = newTeacherId,
                        user_id = userId,
                        name = tSnap.name,
                        email = tSnap.email,
                        updated_at = now,
                    )
                    teacherIdMap[tSnap.refId] = newTeacherId
                }
            }

            snapshot.semesters.forEachIndexed { semIndex, semSnap ->
                val newSemId = idGenerator.nextId()
                database.pensumQueries.upsertSemesterLocal(
                    id = newSemId,
                    user_id = userId,
                    curriculum_id = newCurriculumId,
                    name = semSnap.name,
                    semester_number = semSnap.semesterNumber.toLong(),
                    is_projected = if (semSnap.isProjected) 1L else 0L,
                    position = semIndex.toLong(),
                    updated_at = now,
                )

                semSnap.courses.forEach { courseSnap ->
                    val newCourseId = courseSnap.remoteSubjectCurriculumId?.takeIf(String::isNotBlank)
                        ?: idGenerator.nextId()
                    val catalogSubjectId = courseSnap.remoteSubjectId?.takeIf(String::isNotBlank)
                        ?: idGenerator.nextId()
                    database.pensumQueries.upsertCourseLocal(
                        id = newCourseId,
                        user_id = userId,
                        curriculum_id = newCurriculumId,
                        semester_id = newSemId,
                        subject_id = catalogSubjectId,
                        code = courseSnap.code.uppercase(),
                        name = courseSnap.name,
                        credits = courseSnap.credits.toLong(),
                        is_elective = if (courseSnap.isElective) 1L else 0L,
                        status = CurriculumCourseStatus.Pending.name,
                        final_grade = null,
                        teacher_id = courseSnap.teacherRefId?.let { teacherIdMap[it] },
                        updated_at = now,
                    )

                    courseSnap.prerequisiteCodes.forEach { prereq ->
                        database.pensumQueries.upsertPrelationLocal(
                            id = idGenerator.nextId(),
                            user_id = userId,
                            course_id = newCourseId,
                            prerequisite_code = prereq.uppercase(),
                            updated_at = now,
                        )
                    }
                }
            }
        }

        syncEngine?.refreshPendingStatus(userId)
        return AppResult.Success(newCurriculumId)
    }
}
