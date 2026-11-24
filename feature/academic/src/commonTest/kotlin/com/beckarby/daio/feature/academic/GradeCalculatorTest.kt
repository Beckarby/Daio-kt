package com.beckarby.daio.feature.academic

import com.beckarby.daio.feature.academic.domain.model.Evaluation
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.usecase.GradeCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GradeCalculatorTest {
    @Test
    fun calculatesWeightedSumAndChecks100PercentLimit() {
        val evals = listOf(
            Evaluation("1", "Parcial I", 30.0, 18.0, null, 0),
            Evaluation("2", "Parcial II", 35.0, 15.2, null, 1),
            Evaluation("3", "Examen Final", 35.0, null, "28 Nov", 2),
        )

        val summary = GradeCalculator.summarize(evals, GradingScale.Scale20)
        // 18 * 0.30 + 15.2 * 0.35 = 5.4 + 5.32 = 10.72
        assertEquals("10.72", GradeCalculator.formatGrade(summary.accumulatedGrade, GradingScale.Scale20))
        assertEquals(65.0, summary.evaluatedWeightPercent)
        assertEquals(100.0, summary.totalWeightPercent)
        assertTrue(summary.isWeightComplete)
        assertFalse(summary.isWeightExceeded)

        assertFalse(GradeCalculator.canAddOrUpdateWeight(evals, targetEvaluationId = null, newWeightPercent = 5.0))
        assertTrue(GradeCalculator.canAddOrUpdateWeight(evals, targetEvaluationId = "3", newWeightPercent = 35.0))
    }
}
