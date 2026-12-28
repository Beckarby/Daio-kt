package com.beckarby.daio.feature.academic.domain.repository

import com.beckarby.daio.core.common.AppResult
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.domain.model.CurriculumOverview
import com.beckarby.daio.feature.academic.domain.model.CurriculumSummary
import com.beckarby.daio.feature.academic.domain.usecase.PensumSnapshot
import kotlinx.coroutines.flow.Flow

data class SavePensumCourseInput(
    val courseId: String? = null,
    val curriculumId: String,
    val semesterId: String,
    val code: String,
    val name: String,
    val credits: Int,
    val isElective: Boolean,
    val status: CurriculumCourseStatus,
    val finalGrade: Double?,
    val teacherId: String?,
    val prerequisiteCodes: List<String>,
    val activePeriodId: String? = null,
)

interface PensumRepository {
    fun observeCurricula(userId: String): Flow<List<CurriculumSummary>>

    fun observeCurriculum(userId: String, curriculumId: String? = null): Flow<CurriculumOverview?>

    suspend fun createCurriculum(
        userId: String,
        programName: String,
        curriculumName: String,
        institutionName: String = "",
    ): AppResult<String>

    suspend fun addSemester(
        userId: String,
        curriculumId: String,
        name: String,
        semesterNumber: Int,
        isProjected: Boolean,
    ): AppResult<String>

    suspend fun moveProjectedSemester(
        userId: String,
        curriculumId: String,
        semesterId: String,
        moveUp: Boolean,
    ): AppResult<Unit>

    suspend fun saveCourse(userId: String, input: SavePensumCourseInput): AppResult<String>

    suspend fun updateCourseStatus(
        userId: String,
        courseId: String,
        status: CurriculumCourseStatus,
        finalGrade: Double?,
        activePeriodId: String? = null,
    ): AppResult<Unit>

    suspend fun deleteCourse(userId: String, courseId: String): AppResult<Unit>

    suspend fun exportSnapshot(
        userId: String,
        includeTeacherEmails: Boolean,
    ): AppResult<PensumSnapshot>

    suspend fun importSnapshot(
        userId: String,
        snapshot: PensumSnapshot,
    ): AppResult<String>
}
