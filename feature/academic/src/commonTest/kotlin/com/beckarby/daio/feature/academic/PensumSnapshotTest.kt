package com.beckarby.daio.feature.academic

import com.beckarby.daio.feature.academic.domain.model.CurriculumCourse
import com.beckarby.daio.feature.academic.domain.model.CurriculumCourseStatus
import com.beckarby.daio.feature.academic.domain.model.CurriculumOverview
import com.beckarby.daio.feature.academic.domain.model.CurriculumSemester
import com.beckarby.daio.feature.academic.domain.model.Teacher
import com.beckarby.daio.feature.academic.domain.usecase.PensumCalculator
import com.beckarby.daio.feature.academic.domain.usecase.PensumSnapshotSerializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PensumSnapshotTest {
    @Test
    fun calculatesProgressPrelationsAndSerializesSnapshotWithoutPrivateGrades() {
        val teacher = Teacher("t-1", "Dr. Ricardo Morales", "r.morales@uni.edu")
        val calc1 = CurriculumCourse(
            id = "c-1",
            semesterId = "s-1",
            code = "MAT-101",
            name = "Cálculo I",
            credits = 4,
            isElective = false,
            status = CurriculumCourseStatus.Approved,
            finalGrade = 18.0,
            teacher = teacher,
            prerequisiteCodes = emptyList(),
        )
        val calc2 = CurriculumCourse(
            id = "c-2",
            semesterId = "s-2",
            code = "MAT-201",
            name = "Cálculo II",
            credits = 4,
            isElective = false,
            status = CurriculumCourseStatus.Pending,
            finalGrade = null,
            teacher = teacher,
            prerequisiteCodes = listOf("MAT-101", "ALG-101"),
        )
        val overview = CurriculumOverview(
            curriculumId = "curr-1",
            curriculumName = "V2024.1",
            programName = "Ingeniería de Sistemas",
            semesters = listOf(
                CurriculumSemester("s-1", "Semestre I", 1, false, 0, listOf(calc1)),
                CurriculumSemester("s-2", "Semestre II (Proyectado)", 2, true, 1, listOf(calc2)),
            ),
        )

        val progress = PensumCalculator.summarizeProgress(overview)
        assertEquals(4, progress.approvedCredits)
        assertEquals(8, progress.totalCredits)
        assertEquals(50.0, progress.progressPercent, 0.01)

        val missing = PensumCalculator.missingPrerequisites(calc2, listOf(calc1, calc2))
        assertEquals(listOf("ALG-101"), missing)

        val snapshot = PensumSnapshotSerializer.export(
            overview = overview,
            shareCode = "DAIO-2026",
            includeTeacherEmails = false,
        )
        assertEquals(1, snapshot.teachers.size)
        assertNull(snapshot.teachers.first().email)

        val encoded = PensumSnapshotSerializer.encode(snapshot)
        val decoded = PensumSnapshotSerializer.decode(encoded).getOrThrow()
        assertEquals("Ingeniería de Sistemas", decoded.programName)
        assertEquals(2, decoded.semesters.size)
        assertTrue(decoded.semesters[1].courses.first().prerequisiteCodes.contains("MAT-101"))
    }
}
