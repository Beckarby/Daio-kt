package com.beckarby.daio.feature.planning.domain.model

enum class EventType(val label: String) {
    PartialExam("Examen Parcial"),
    FinalExam("Examen Final"),
    Lab("Laboratorio / Práctica"),
    Presentation("Exposición / Defensa"),
    StudySession("Sesión de Estudio"),
    Other("Otro Evento");

    companion object {
        fun fromStorage(value: String): EventType =
            entries.firstOrNull { it.name == value } ?: PartialExam
    }
}

enum class AttendanceModality(val label: String) {
    InPerson("Presencial"),
    Virtual("Virtual"),
    Hybrid("Híbrida");

    companion object {
        fun fromStorage(value: String): AttendanceModality =
            entries.firstOrNull { it.name == value } ?: InPerson
    }
}

data class EventTopic(
    val id: String,
    val title: String,
    val isReviewed: Boolean,
    val position: Int,
)

data class EventRequirement(
    val id: String,
    val title: String,
    val isReady: Boolean,
    val position: Int,
)

data class EvaluationOption(
    val id: String,
    val subjectId: String,
    val name: String,
    val weightPercent: Double,
    val dateLabel: String?,
)

data class ScheduleSlot(
    val id: String,
    val subjectId: String,
    val subjectCode: String,
    val subjectName: String,
    val days: List<String>,
    val startTime: String,
    val endTime: String,
    val typeLabel: String,
    val classroom: String,
)

data class CalendarEvent(
    val id: String,
    val periodId: String,
    val subject: SubjectOption?,
    val evaluation: EvaluationOption?,
    val eventType: EventType,
    val title: String,
    val description: String,
    val eventDate: String,
    val startTime: String,
    val endTime: String,
    val isAllDay: Boolean,
    val repeatWeekly: Boolean,
    val attendanceModality: AttendanceModality,
    val location: String,
    val syncGoogleCalendar: Boolean,
    val reminderMinutes: Int,
    val teacherName: String?,
    val topics: List<EventTopic>,
    val requirements: List<EventRequirement>,
)

data class MonthDayCell(
    val isoDate: String,
    val dayOfMonth: Int,
    val isCurrentMonth: Boolean,
    val hasExamOrClass: Boolean,
    val hasTask: Boolean,
)

sealed interface CalendarAgendaItem {
    val uniqueKey: String
    val sortTime: String

    data class EventItem(
        val event: CalendarEvent,
        override val uniqueKey: String,
        override val sortTime: String,
    ) : CalendarAgendaItem

    data class TaskItem(
        val task: Task,
        override val uniqueKey: String,
        override val sortTime: String,
    ) : CalendarAgendaItem

    data class ClassItem(
        val slot: ScheduleSlot,
        override val uniqueKey: String,
        override val sortTime: String,
    ) : CalendarAgendaItem

    data class EvaluationItem(
        val evaluation: EvaluationOption,
        val subjectLabel: String,
        override val uniqueKey: String,
        override val sortTime: String,
    ) : CalendarAgendaItem
}
