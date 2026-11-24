package com.beckarby.daio.feature.academic.presentation

import androidx.compose.runtime.Immutable
import com.beckarby.daio.feature.academic.domain.model.Evaluation
import com.beckarby.daio.feature.academic.domain.model.GradingScale
import com.beckarby.daio.feature.academic.domain.model.ScheduleBlock
import com.beckarby.daio.feature.academic.domain.model.ScheduleBlockType
import com.beckarby.daio.feature.academic.domain.model.Subject
import com.beckarby.daio.feature.academic.domain.model.Teacher
import com.beckarby.daio.feature.academic.domain.usecase.GradeCalculator

@Immutable
data class SubjectItemUi(
    val id: String,
    val name: String,
    val code: String,
    val creditsLabel: String,
    val teacherLabel: String,
    val classroomLabel: String,
    val scheduleLabel: String,
    val currentGradeLabel: String,
)

@Immutable
data class ScheduleBlockUi(
    val id: String,
    val daysLabel: String,
    val timeRangeLabel: String,
    val typeLabel: String,
    val classroomLabel: String,
)

@Immutable
data class EvaluationItemUi(
    val id: String,
    val name: String,
    val weightPercent: Double,
    val weightLabel: String,
    val grade: Double?,
    val gradeLabel: String,
    val statusLabel: String,
    val isGraded: Boolean,
    val dateLabel: String?,
)

@Immutable
data class SubjectDetailUi(
    val id: String,
    val name: String,
    val code: String,
    val periodLabel: String,
    val creditsLabel: String,
    val classroomLabel: String,
    val teacherName: String?,
    val teacherEmail: String?,
    val scheduleBlocks: List<ScheduleBlockUi>,
    val gradingScale: GradingScale,
    val scaleDescription: String,
    val accumulatedGradeLabel: String,
    val maxGradeLabel: String,
    val totalWeightPercent: Double,
    val isWeightComplete: Boolean,
    val evaluations: List<EvaluationItemUi>,
)

@Immutable
data class SubjectsUiState(
    val searchQuery: String = "",
    val selectedTabIndex: Int = 0,
    val subjects: List<SubjectItemUi> = emptyList(),
    val totalCredits: Int = 0,
)

@Immutable
data class ScheduleBlockDraft(
    val id: String? = null,
    val selectedDays: Set<String> = setOf("LUN", "MIÉ"),
    val startTime: String = "08:00 AM",
    val endTime: String = "10:00 AM",
    val type: ScheduleBlockType = ScheduleBlockType.Theory,
    val classroom: String = "",
)

@Immutable
data class SubjectFormUiState(
    val subjectId: String? = null,
    val isEditMode: Boolean = false,
    val name: String = "",
    val code: String = "",
    val credits: Int = 3,
    val classroom: String = "",
    val selectedTeacherId: String? = null,
    val teacherQuery: String = "",
    val teacherEmail: String = "",
    val availableTeachers: List<Teacher> = emptyList(),
    val scheduleBlocks: List<ScheduleBlockDraft> = listOf(ScheduleBlockDraft()),
    val gradingScale: GradingScale = GradingScale.Scale20,
    val passingGradeText: String = "10.0",
    val linkToCurriculum: Boolean = true,
    val nameError: String? = null,
    val codeError: String? = null,
    val scheduleError: String? = null,
    val isSaving: Boolean = false,
)

@Immutable
data class EvaluationDialogState(
    val evaluationId: String? = null,
    val name: String = "",
    val weightText: String = "",
    val gradeText: String = "",
    val dateLabel: String = "",
    val error: String? = null,
)

internal fun Subject.toListItemUi(): SubjectItemUi {
    val summary = GradeCalculator.summarize(evaluations, gradingScale)
    val gradeText = GradeCalculator.formatGrade(summary.accumulatedGrade, gradingScale)
    val maxSuffix = if (gradingScale == GradingScale.PassFail) "" else " / ${gradingScale.maxGrade.toInt()}"

    val firstBlock = scheduleBlocks.firstOrNull()
    val scheduleText = firstBlock?.let {
        "${it.days.joinToString(", ")} · ${it.startTime} - ${it.endTime}"
    } ?: "Sin horario"

    return SubjectItemUi(
        id = id,
        name = name,
        code = code,
        creditsLabel = "$code · $credits Créditos",
        teacherLabel = teacher?.name ?: "Sin docente asignado",
        classroomLabel = classroom.ifBlank { "Sin aula" },
        scheduleLabel = scheduleText,
        currentGradeLabel = "En curso · Nota actual: $gradeText$maxSuffix",
    )
}

internal fun Subject.toDetailUi(periodName: String): SubjectDetailUi {
    val summary = GradeCalculator.summarize(evaluations, gradingScale)
    val maxLabel = when (gradingScale) {
        GradingScale.PassFail -> ""
        GradingScale.Percentage -> "/ 100%"
        else -> "/ ${GradeCalculator.formatGrade(gradingScale.maxGrade, gradingScale)}"
    }
    val scaleText = when (gradingScale) {
        GradingScale.Scale20 -> "Escala de 0.0 a 20.0"
        GradingScale.Scale5 -> "Escala de 0.0 a 5.0"
        GradingScale.Percentage -> "Escala de 0% a 100%"
        GradingScale.PassFail -> "Aprobado / Reprobado"
    }

    return SubjectDetailUi(
        id = id,
        name = name,
        code = code,
        periodLabel = periodName,
        creditsLabel = "$credits Créditos",
        classroomLabel = classroom.ifBlank { "Sin aula" },
        teacherName = teacher?.name,
        teacherEmail = teacher?.email,
        scheduleBlocks = scheduleBlocks.map { it.toUi() },
        gradingScale = gradingScale,
        scaleDescription = scaleText,
        accumulatedGradeLabel = GradeCalculator.formatGrade(summary.accumulatedGrade, gradingScale),
        maxGradeLabel = maxLabel,
        totalWeightPercent = summary.totalWeightPercent,
        isWeightComplete = summary.isWeightComplete,
        evaluations = evaluations.map { it.toUi(gradingScale) },
    )
}

private fun ScheduleBlock.toUi(): ScheduleBlockUi = ScheduleBlockUi(
    id = id,
    daysLabel = days.joinToString(" y "),
    timeRangeLabel = "$startTime - $endTime",
    typeLabel = type.label,
    classroomLabel = classroom.ifBlank { "Sin aula" },
)

private fun Evaluation.toUi(scale: GradingScale): EvaluationItemUi {
    val graded = grade != null
    val gradeFormatted = if (graded) GradeCalculator.formatGrade(grade!!, scale) else "--"
    val status = if (graded) "Completado" else "Por calificar"
    return EvaluationItemUi(
        id = id,
        name = name,
        weightPercent = weightPercent,
        weightLabel = "${weightPercent.toInt()}%",
        grade = grade,
        gradeLabel = gradeFormatted,
        statusLabel = status,
        isGraded = graded,
        dateLabel = dateLabel,
    )
}
