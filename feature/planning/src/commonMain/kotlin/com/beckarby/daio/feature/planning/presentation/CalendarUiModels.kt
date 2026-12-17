package com.beckarby.daio.feature.planning.presentation

import androidx.compose.runtime.Immutable
import com.beckarby.daio.core.designsystem.components.PriorityLevel
import com.beckarby.daio.feature.planning.domain.model.AttendanceModality
import com.beckarby.daio.feature.planning.domain.model.CalendarAgendaItem
import com.beckarby.daio.feature.planning.domain.model.CalendarEvent
import com.beckarby.daio.feature.planning.domain.model.EvaluationOption
import com.beckarby.daio.feature.planning.domain.model.EventRequirement
import com.beckarby.daio.feature.planning.domain.model.EventTopic
import com.beckarby.daio.feature.planning.domain.model.EventType
import com.beckarby.daio.feature.planning.domain.model.MonthDayCell
import com.beckarby.daio.feature.planning.domain.model.ScheduleSlot
import com.beckarby.daio.feature.planning.domain.model.SubjectOption

enum class CalendarViewMode(val label: String) {
    Month("Mes"),
    Week("Semana"),
}

@Immutable
data class AgendaCardUi(
    val key: String,
    val badgeLabel: String,
    val subjectCode: String,
    val title: String,
    val timeLabel: String,
    val locationOrStatusLabel: String,
    val priorityLevel: PriorityLevel? = null,
    val priorityLabel: String? = null,
    val clickableEventId: String? = null,
    val clickableTaskId: String? = null,
    val clickableSubjectId: String? = null,
)

@Immutable
data class WeekDayCellUi(
    val isoDate: String,
    val dayShortLabel: String,
    val dayNumber: Int,
)

@Immutable
data class CalendarUiState(
    val viewMode: CalendarViewMode = CalendarViewMode.Month,
    val monthTitle: String = "",
    val selectedDateIso: String = "",
    val selectedDateTitle: String = "",
    val monthCells: List<MonthDayCell> = emptyList(),
    val weekCells: List<WeekDayCellUi> = emptyList(),
    val agendaItems: List<AgendaCardUi> = emptyList(),
)

@Immutable
data class EventDetailUi(
    val id: String,
    val eventTypeLabel: String,
    val modalityLabel: String,
    val title: String,
    val subjectLabel: String,
    val evaluationLabel: String?,
    val dateLabel: String,
    val timeRangeLabel: String,
    val locationLabel: String,
    val teacherName: String?,
    val description: String,
    val topics: List<EventTopic>,
    val requirements: List<EventRequirement>,
    val reminderEnabled: Boolean,
    val reminderLabel: String,
    val syncGoogleCalendar: Boolean,
)

@Immutable
data class EventFormUiState(
    val eventId: String? = null,
    val isEditMode: Boolean = false,
    val eventType: EventType = EventType.PartialExam,
    val title: String = "",
    val availableSubjects: List<SubjectOption> = emptyList(),
    val selectedSubjectId: String? = null,
    val selectedSubjectLabel: String = "Sin materia asociada",
    val availableEvaluations: List<EvaluationOption> = emptyList(),
    val selectedEvaluationId: String? = null,
    val selectedEvaluationLabel: String = "Sin evaluación vinculada",
    val description: String = "",
    val eventDate: String = "",
    val startTime: String = "10:00 AM",
    val endTime: String = "12:00 PM",
    val isAllDay: Boolean = false,
    val repeatWeekly: Boolean = false,
    val attendanceModality: AttendanceModality = AttendanceModality.InPerson,
    val location: String = "",
    val syncGoogleCalendar: Boolean = false,
    val reminderMinutes: Int = 60,
    val topics: List<String> = emptyList(),
    val newTopicDraft: String = "",
    val requirements: List<String> = emptyList(),
    val newRequirementDraft: String = "",
    val titleError: String? = null,
    val isSaving: Boolean = false,
)

@Immutable
data class ScheduleDayGroupUi(
    val dayLabel: String,
    val slots: List<ScheduleSlot>,
)

internal fun CalendarAgendaItem.toCardUi(): AgendaCardUi = when (this) {
    is CalendarAgendaItem.EventItem -> AgendaCardUi(
        key = uniqueKey,
        badgeLabel = event.eventType.label.uppercase(),
        subjectCode = event.subject?.code ?: "EVENTO",
        title = event.title,
        timeLabel = if (event.isAllDay) "Todo el día" else "${event.startTime} - ${event.endTime}",
        locationOrStatusLabel = event.location.ifBlank { event.attendanceModality.label },
        clickableEventId = event.id,
    )

    is CalendarAgendaItem.TaskItem -> AgendaCardUi(
        key = uniqueKey,
        badgeLabel = task.status.label.uppercase(),
        subjectCode = task.subject?.code ?: "TAREA",
        title = task.title,
        timeLabel = "Límite: ${task.dueTime.ifBlank { "23:59" }}",
        locationOrStatusLabel = "",
        priorityLevel = task.priority.toDesignLevel(),
        priorityLabel = "Prioridad ${task.priority.label}",
        clickableTaskId = task.id,
    )

    is CalendarAgendaItem.ClassItem -> AgendaCardUi(
        key = uniqueKey,
        badgeLabel = "CLASE · ${slot.typeLabel.uppercase()}",
        subjectCode = slot.subjectCode,
        title = slot.subjectName,
        timeLabel = "${slot.startTime} - ${slot.endTime}",
        locationOrStatusLabel = slot.classroom.ifBlank { "Sin aula" },
        clickableSubjectId = slot.subjectId,
    )

    is CalendarAgendaItem.EvaluationItem -> AgendaCardUi(
        key = uniqueKey,
        badgeLabel = "EVALUACIÓN (${evaluation.weightPercent.toInt()}%)",
        subjectCode = subjectLabel,
        title = evaluation.name,
        timeLabel = "Fecha programada",
        locationOrStatusLabel = "Sin evento vinculado",
        clickableSubjectId = evaluation.subjectId,
    )
}

internal fun CalendarEvent.toDetailUi(): EventDetailUi {
    val reminderText = when {
        reminderMinutes <= 0 -> "Desactivada"
        reminderMinutes < 60 -> "$reminderMinutes minutos antes"
        reminderMinutes == 60 -> "1 hora antes"
        else -> "${reminderMinutes / 60} horas antes"
    }
    return EventDetailUi(
        id = id,
        eventTypeLabel = eventType.label.uppercase(),
        modalityLabel = attendanceModality.label,
        title = title,
        subjectLabel = subject?.let { "${it.code} · ${it.name}" } ?: "Evento general",
        evaluationLabel = evaluation?.let { "${it.name} (${it.weightPercent.toInt()}%)" },
        dateLabel = eventDate,
        timeRangeLabel = if (isAllDay) "Todo el día" else "$startTime - $endTime",
        locationLabel = location.ifBlank { attendanceModality.label },
        teacherName = teacherName,
        description = description.ifBlank { "Sin descripción adicional." },
        topics = topics,
        requirements = requirements,
        reminderEnabled = reminderMinutes > 0,
        reminderLabel = reminderText,
        syncGoogleCalendar = syncGoogleCalendar,
    )
}
