package com.beckarby.daio.feature.academic.domain.model

enum class CurriculumCourseStatus(val label: String) {
    Approved("Aprobada"),
    InProgress("En curso"),
    Pending("Pendiente por cursar");

    companion object {
        fun fromStorage(value: String): CurriculumCourseStatus =
            entries.firstOrNull { it.name == value } ?: Pending
    }
}

data class CurriculumCourse(
    val id: String,
    val semesterId: String,
    val code: String,
    val name: String,
    val credits: Int,
    val isElective: Boolean,
    val status: CurriculumCourseStatus,
    val finalGrade: Double?,
    val teacher: Teacher?,
    val prerequisiteCodes: List<String>,
)

data class CurriculumSemester(
    val id: String,
    val name: String,
    val semesterNumber: Int,
    val isProjected: Boolean,
    val position: Int,
    val courses: List<CurriculumCourse>,
)

data class CurriculumSummary(
    val id: String,
    val name: String,
    val programName: String,
    val institutionName: String = "",
)

data class CurriculumOverview(
    val curriculumId: String,
    val curriculumName: String,
    val programName: String,
    val semesters: List<CurriculumSemester>,
    val institutionName: String = "",
)
