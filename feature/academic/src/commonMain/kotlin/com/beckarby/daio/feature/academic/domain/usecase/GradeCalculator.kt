package com.beckarby.daio.feature.academic.domain.usecase

import com.beckarby.daio.feature.academic.domain.model.Evaluation
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import kotlin.math.roundToInt

data class GradeSummary(
    val accumulatedGrade: Double,
    val evaluatedWeightPercent: Double,
    val totalWeightPercent: Double,
    val isWeightComplete: Boolean,
    val isWeightExceeded: Boolean,
)

/**
 * Pure domain calculator for weighted grades across grading scales.
 */
object GradeCalculator {
    fun summarize(
        evaluations: List<Evaluation>,
        scale: GradingScale,
    ): GradeSummary {
        val totalWeight = evaluations.sumOf { it.weightPercent }
        val graded = evaluations.filter { it.grade != null }
        val evaluatedWeight = graded.sumOf { it.weightPercent }

        val accumulated = if (scale == GradingScale.PassFail) {
            if (graded.isNotEmpty() && graded.all { (it.grade ?: 0.0) >= 1.0 }) 1.0 else 0.0
        } else {
            graded.sumOf { eval ->
                val clamped = (eval.grade ?: 0.0).coerceIn(0.0, scale.maxGrade)
                clamped * (eval.weightPercent / 100.0)
            }
        }

        return GradeSummary(
            accumulatedGrade = accumulated,
            evaluatedWeightPercent = evaluatedWeight,
            totalWeightPercent = totalWeight,
            isWeightComplete = kotlin.math.abs(totalWeight - 100.0) <= 0.01,
            isWeightExceeded = totalWeight > 100.01,
        )
    }

    fun canAddOrUpdateWeight(
        existingEvaluations: List<Evaluation>,
        targetEvaluationId: String?,
        newWeightPercent: Double,
    ): Boolean {
        if (newWeightPercent <= 0.0) return false
        val othersWeight = existingEvaluations
            .filter { it.id != targetEvaluationId }
            .sumOf { it.weightPercent }
        return othersWeight + newWeightPercent <= 100.01
    }

    fun formatGrade(value: Double, scale: GradingScale): String = when (scale) {
        GradingScale.PassFail -> if (value >= 1.0) "Aprobada" else "Pendiente"
        else -> {
            val rounded = (value * 100.0).roundToInt() / 100.0
            val whole = rounded.toInt()
            val decimals = ((rounded - whole) * 100.0).roundToInt().toString().padStart(2, '0')
            "$whole.$decimals"
        }
    }
}
