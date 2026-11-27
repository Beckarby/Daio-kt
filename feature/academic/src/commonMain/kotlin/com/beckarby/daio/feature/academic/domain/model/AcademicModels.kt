package com.beckarby.daio.feature.academic.domain.model

enum class GradingScale(
    val displayName: String,
    val maxGrade: Double,
    val defaultPassingGrade: Double,
) {
    Scale20("Escala Numérica (0 - 20)", 20.0, 10.0),
    Scale5("Escala Numérica (0 - 5)", 5.0, 3.0),
    Percentage("Porcentual (0 - 100%)", 100.0, 60.0),
    PassFail("Aprobado / Reprobado", 1.0, 1.0);

    companion object {
        fun fromStorage(value: String): GradingScale =
            entries.firstOrNull { it.name == value } ?: Scale20
    }
}

enum class ScheduleBlockType(val label: String) {
    Theory("Teoría"),
    Practice("Práctica"),
    Laboratory("Laboratorio"),
    Workshop("Taller");

    companion object {
        fun fromStorage(value: String): ScheduleBlockType =
            entries.firstOrNull { it.name == value } ?: Theory
    }
}

data class Teacher(
    val id: String,
    val name: String,
    val email: String?,
)

data class ScheduleBlock(
    val id: String,
    val days: List<String>,
    val startTime: String,
    val endTime: String,
    val type: ScheduleBlockType,
    val classroom: String,
    val position: Int,
)

data class Evaluation(
    val id: String,
    val name: String,
    val weightPercent: Double,
    val grade: Double?,
    val dateLabel: String?,
    val position: Int,
)

data class Subject(
    val id: String,
    val periodId: String,
    val teacher: Teacher?,
    val name: String,
    val code: String,
    val credits: Int,
    val classroom: String,
    val gradingScale: GradingScale,
    val passingGrade: Double,
    val linkToCurriculum: Boolean,
    val scheduleBlocks: List<ScheduleBlock>,
    val evaluations: List<Evaluation>,
)
