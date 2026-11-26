package com.beckarby.daio.feature.academic.domain.usecase

import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.Subject

data class GoalSimulationResult(
    val targetAverage: Double,
    val requiredGrade: Double,
    val isAlreadyAchieved: Boolean,
    val isAchievable: Boolean,
)

/**
 * Pure domain calculations for academic averages, performance labels, and goal simulation.
 */
object AcademicStatsCalculator {

    /**
     * Weighted average on the normalized 0..20 scale (or subject's scale when uniform).
     */
    fun calculateWeightedAverage(subjects: List<Subject>): Double {
        val gradedSubjects = subjects.mapNotNull { subject ->
            val summary = GradeCalculator.summarize(subject.evaluations, subject.gradingScale)
            if (summary.evaluatedWeightPercent <= 0.0 || subject.gradingScale == GradingScale.PassFail) {
                null
            } else {
                // Project current performance to full scale (0..20 normalized)
                val projectedOnScale = (summary.accumulatedGrade / (summary.evaluatedWeightPercent / 100.0))
                val normalizedTo20 = (projectedOnScale / subject.gradingScale.maxGrade) * 20.0
                normalizedTo20 to subject.credits
            }
        }
        val totalCredits = gradedSubjects.sumOf { it.second }
        if (totalCredits <= 0) return 0.0
        val weightedSum = gradedSubjects.sumOf { (grade, credits) -> grade * credits }
        return weightedSum / totalCredits
    }

    fun subjectProjectedGrade(subject: Subject): Double {
        val summary = GradeCalculator.summarize(subject.evaluations, subject.gradingScale)
        return if (summary.evaluatedWeightPercent <= 0.0) {
            0.0
        } else {
            summary.accumulatedGrade / (summary.evaluatedWeightPercent / 100.0)
        }
    }

    fun performanceLabel(grade: Double, scale: GradingScale): String {
        if (scale == GradingScale.PassFail) return if (grade >= 1.0) "Aprobada" else "En curso"
        val ratio = (grade / scale.maxGrade).coerceIn(0.0, 1.0)
        return when {
            ratio >= 0.88 -> "Excelente"
            ratio >= 0.78 -> "Muy bueno"
            ratio >= 0.65 -> "Bueno"
            ratio >= 0.50 -> "Regular"
            else -> "Por mejorar"
        }
    }

    /**
     * Computes the minimum average grade required across remaining/pending credits
     * to reach [targetAverage] on a 0..[maxScale] scale.
     */
    fun simulateGoal(
        currentAverage: Double,
        completedCredits: Int,
        remainingCredits: Int,
        targetAverage: Double,
        maxScale: Double = 20.0,
    ): GoalSimulationResult {
        if (remainingCredits <= 0) {
            val achieved = currentAverage >= targetAverage
            return GoalSimulationResult(
                targetAverage = targetAverage,
                requiredGrade = currentAverage.coerceIn(0.0, maxScale),
                isAlreadyAchieved = achieved,
                isAchievable = achieved,
            )
        }
        val totalCredits = completedCredits + remainingCredits
        val required = ((targetAverage * totalCredits) - (currentAverage * completedCredits)) / remainingCredits
        return GoalSimulationResult(
            targetAverage = targetAverage,
            requiredGrade = required.coerceAtLeast(0.0),
            isAlreadyAchieved = required <= 0.0,
            isAchievable = required <= maxScale,
        )
    }
}
