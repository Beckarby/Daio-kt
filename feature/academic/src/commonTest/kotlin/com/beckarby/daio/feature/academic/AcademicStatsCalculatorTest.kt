package com.beckarby.daio.feature.academic

import com.beckarby.daio.feature.academic.domain.model.Evaluation
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.Subject
import com.beckarby.daio.feature.academic.domain.usecase.AcademicStatsCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AcademicStatsCalculatorTest {
    @Test
    fun computesCreditWeightedAverageAndSimulatesGoal() {
        val s1 = Subject(
            id = "s1",
            periodId = "p1",
            teacher = null,
            name = "Cálculo II",
            code = "MAT-201",
            credits = 4,
            classroom = "A-1",
            gradingScale = GradingScale.Scale20,
            passingGrade = 10.0,
            linkToCurriculum = true,
            scheduleBlocks = emptyList(),
            evaluations = listOf(Evaluation("e1", "Parcial", 100.0, 18.0, null, 0)),
        )
        val s2 = Subject(
            id = "s2",
            periodId = "p1",
            teacher = null,
            name = "Física",
            code = "FIS-101",
            credits = 4,
            classroom = "B-2",
            gradingScale = GradingScale.Scale20,
            passingGrade = 10.0,
            linkToCurriculum = true,
            scheduleBlocks = emptyList(),
            evaluations = listOf(Evaluation("e2", "Parcial", 100.0, 14.0, null, 0)),
        )

        val avg = AcademicStatsCalculator.calculateWeightedAverage(listOf(s1, s2))
        assertEquals(16.0, avg, 0.01)

        // With 8 completed credits at 16.0 and 4 remaining credits, targeting 16.5 requires 17.5
        val sim = AcademicStatsCalculator.simulateGoal(
            currentAverage = 16.0,
            completedCredits = 8,
            remainingCredits = 4,
            targetAverage = 16.5,
            maxScale = 20.0,
        )
        assertTrue(sim.isAchievable)
        assertFalse(sim.isAlreadyAchieved)
        assertEquals(17.5, sim.requiredGrade, 0.01)

        val impossible = AcademicStatsCalculator.simulateGoal(
            currentAverage = 12.0,
            completedCredits = 12,
            remainingCredits = 4,
            targetAverage = 18.0,
            maxScale = 20.0,
        )
        assertFalse(impossible.isAchievable)
    }
}
