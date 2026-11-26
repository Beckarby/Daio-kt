package com.beckarby.daio.feature.academic.domain.usecase

import com.beckarby.daio.feature.academic.domain.model.CurriculumCourse
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.domain.model.CurriculumOverview

data class PensumProgress(
    val approvedCredits: Int,
    val inProgressCredits: Int,
    val totalCredits: Int,
    val progressPercent: Double,
    val approvedCount: Int,
    val inProgressCount: Int,
    val totalCoursesCount: Int,
)

object PensumCalculator {
    fun summarizeProgress(overview: CurriculumOverview): PensumProgress {
        val allCourses = overview.semesters.flatMap { it.courses }
        val approvedCourses = allCourses.filter { it.status == CurriculumCourseStatus.Approved }
        val inProgressCourses = allCourses.filter { it.status == CurriculumCourseStatus.InProgress }

        val approvedCredits = approvedCourses.sumOf { it.credits }
        val inProgressCredits = inProgressCourses.sumOf { it.credits }
        val totalCredits = allCourses.sumOf { it.credits }
        val percent = if (totalCredits == 0) 0.0 else (approvedCredits * 100.0) / totalCredits

        return PensumProgress(
            approvedCredits = approvedCredits,
            inProgressCredits = inProgressCredits,
            totalCredits = totalCredits,
            progressPercent = percent,
            approvedCount = approvedCourses.size,
            inProgressCount = inProgressCourses.size,
            totalCoursesCount = allCourses.size,
        )
    }

    fun missingPrerequisites(
        course: CurriculumCourse,
        allCourses: List<CurriculumCourse>,
    ): List<String> {
        val approvedCodes = allCourses
            .filter { it.status == CurriculumCourseStatus.Approved }
            .map { it.code.uppercase() }
            .toSet()
        return course.prerequisiteCodes.filter { it.uppercase() !in approvedCodes }
    }
}
