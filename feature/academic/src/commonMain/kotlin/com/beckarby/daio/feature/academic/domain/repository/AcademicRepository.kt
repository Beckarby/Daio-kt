package com.beckarby.daio.feature.academic.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.ScheduleBlockType
import com.beckarby.daio.feature.academic.domain.model.Subject
import com.beckarby.daio.feature.academic.domain.model.Teacher
import kotlinx.coroutines.flow.Flow

data class ScheduleBlockInput(
    val id: String? = null,
    val days: List<String>,
    val startTime: String,
    val endTime: String,
    val type: ScheduleBlockType,
    val classroom: String,
)

data class SaveSubjectInput(
    val subjectId: String? = null,
    val periodId: String,
    val name: String,
    val code: String,
    val credits: Int,
    val classroom: String,
    val teacherId: String?,
    val teacherName: String,
    val teacherEmail: String?,
    val gradingScale: GradingScale,
    val passingGrade: Double,
    val linkToCurriculum: Boolean,
    val scheduleBlocks: List<ScheduleBlockInput>,
)

data class SaveEvaluationInput(
    val evaluationId: String? = null,
    val subjectId: String,
    val name: String,
    val weightPercent: Double,
    val grade: Double?,
    val dateLabel: String?,
)

interface AcademicRepository {
    fun observeTeachers(userId: String): Flow<List<Teacher>>
    fun observeSubjects(userId: String, periodId: String): Flow<List<Subject>>
    fun observeAllSubjects(userId: String): Flow<List<Subject>>
    fun observeSubject(userId: String, subjectId: String): Flow<Subject?>

    suspend fun saveSubject(userId: String, input: SaveSubjectInput): AppResult<String>
    suspend fun deleteSubject(userId: String, subjectId: String): AppResult<Unit>

    suspend fun saveEvaluation(userId: String, input: SaveEvaluationInput): AppResult<Unit>
    suspend fun deleteEvaluation(userId: String, evaluationId: String): AppResult<Unit>
}
