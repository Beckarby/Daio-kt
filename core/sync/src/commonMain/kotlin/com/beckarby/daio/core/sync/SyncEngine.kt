package com.beckarby.daio.core.sync

import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.database.DaioDatabase
import com.beckarby.daio.core.network.dto.EvaluationSyncDto
import com.beckarby.daio.core.network.dto.ScheduleBlockSyncDto
import com.beckarby.daio.core.network.dto.SubjectSyncDto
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

        val totalPending = pendingTeachers.size + pendingSubjects.size + pendingBlocks.size + pendingEvaluations.size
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

            // 2. Pull parents before children
            val remoteTeachers = teacherGateway.pullTeachers(userId, lastSyncedAtMillis)
            val remoteSubjects = academicGateway.pullSubjects(userId, lastSyncedAtMillis)
            val remoteBlocks = academicGateway.pullScheduleBlocks(userId, lastSyncedAtMillis)
            val remoteEvaluations = academicGateway.pullEvaluations(userId, lastSyncedAtMillis)

            if (remoteTeachers.isNotEmpty() || remoteSubjects.isNotEmpty() ||
                remoteBlocks.isNotEmpty() || remoteEvaluations.isNotEmpty()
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
            database.subjectQueries.selectPendingEvaluations(userId).executeAsList().size
}
