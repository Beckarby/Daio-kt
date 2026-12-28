package com.beckarby.daio.feature.academic.domain.usecase

import com.beckarby.daio.feature.academic.domain.model.CurriculumOverview
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class PensumTeacherSnapshot(
    val refId: String,
    val name: String,
    val email: String? = null,
)

@Serializable
data class PensumCourseSnapshot(
    val code: String,
    val name: String,
    val credits: Int,
    val isElective: Boolean,
    val teacherRefId: String? = null,
    val prerequisiteCodes: List<String> = emptyList(),
    val remoteSubjectCurriculumId: String? = null,
    val remoteSubjectId: String? = null,
)

@Serializable
data class PensumSemesterSnapshot(
    val name: String,
    val semesterNumber: Int,
    val isProjected: Boolean,
    val courses: List<PensumCourseSnapshot>,
)

/**
 * Versioned, self-contained curriculum snapshot for sharing and importing across accounts.
 * Never exports private grades, course statuses, tasks, events, or documents.
 */
@Serializable
data class PensumSnapshot(
    val schemaVersion: Int = 1,
    val shareCode: String,
    val programName: String,
    val curriculumName: String,
    val semesters: List<PensumSemesterSnapshot>,
    val teachers: List<PensumTeacherSnapshot>,
    val institutionName: String = "",
    val remoteCurriculumId: String? = null,
    val remoteInstitutionId: String? = null,
    val remoteProgramId: String? = null,
    val remoteInstitutionProgramId: String? = null,
)

object PensumSnapshotSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun export(
        overview: CurriculumOverview,
        shareCode: String,
        includeTeacherEmails: Boolean,
    ): PensumSnapshot {
        val teachersMap = linkedMapOf<String, PensumTeacherSnapshot>()
        val semesterSnapshots = overview.semesters.map { sem ->
            PensumSemesterSnapshot(
                name = sem.name,
                semesterNumber = sem.semesterNumber,
                isProjected = sem.isProjected,
                courses = sem.courses.map { course ->
                    val teacher = course.teacher
                    if (teacher != null && !teachersMap.containsKey(teacher.id)) {
                        teachersMap[teacher.id] = PensumTeacherSnapshot(
                            refId = teacher.id,
                            name = teacher.name,
                            email = if (includeTeacherEmails) teacher.email else null,
                        )
                    }
                    PensumCourseSnapshot(
                        code = course.code,
                        name = course.name,
                        credits = course.credits,
                        isElective = course.isElective,
                        teacherRefId = teacher?.id,
                        prerequisiteCodes = course.prerequisiteCodes,
                    )
                },
            )
        }

        return PensumSnapshot(
            schemaVersion = 1,
            shareCode = shareCode,
            programName = overview.programName,
            curriculumName = overview.curriculumName,
            semesters = semesterSnapshots,
            teachers = teachersMap.values.toList(),
            institutionName = overview.institutionName,
        )
    }

    fun encode(snapshot: PensumSnapshot): String = json.encodeToString(snapshot)

    fun decode(rawJson: String): Result<PensumSnapshot> = runCatching {
        json.decodeFromString<PensumSnapshot>(rawJson.trim())
    }
}
