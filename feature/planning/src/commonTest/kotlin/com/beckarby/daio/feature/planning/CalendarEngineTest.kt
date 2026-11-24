package com.beckarby.daio.feature.planning

import com.beckarby.daio.feature.planning.domain.model.AttendanceModality
import com.beckarby.daio.feature.planning.domain.model.CalendarAgendaItem
import com.beckarby.daio.feature.planning.domain.model.CalendarEvent
import com.beckarby.daio.feature.planning.domain.model.EvaluationOption
import com.beckarby.daio.feature.planning.domain.model.EventType
import com.beckarby.daio.feature.planning.domain.model.ScheduleSlot
import com.beckarby.daio.feature.planning.domain.model.SubjectOption
import com.beckarby.daio.feature.planning.domain.usecase.CalendarEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CalendarEngineTest {
    @Test
    fun expandsWeeklyRecurrenceAndAvoidsDuplicateLinkedEvaluation() {
        val eval = EvaluationOption(
            id = "eval-1",
            subjectId = "subj-1",
            name = "Parcial II",
            weightPercent = 30.0,
            dateLabel = "2026-11-23",
        )
        val event = CalendarEvent(
            id = "evt-1",
            periodId = "p-1",
            subject = SubjectOption("subj-1", "INF-204", "Estructuras"),
            evaluation = eval,
            eventType = EventType.PartialExam,
            title = "Parcial II - Estructuras",
            description = "",
            eventDate = "2026-11-23", // Monday
            startTime = "10:00",
            endTime = "12:00",
            isAllDay = false,
            repeatWeekly = true,
            attendanceModality = AttendanceModality.InPerson,
            location = "Aula 302",
            syncGoogleCalendar = false,
            reminderMinutes = 60,
            teacherName = null,
            topics = emptyList(),
            requirements = emptyList(),
        )
        val slot = ScheduleSlot(
            id = "slot-1",
            subjectId = "subj-1",
            subjectCode = "INF-204",
            subjectName = "Estructuras",
            days = listOf("LUN", "MIÉ"),
            startTime = "08:00",
            endTime = "10:00",
            typeLabel = "Teoría",
            classroom = "Lab 3",
        )

        // Base date 2026-11-23 (Monday): should have ClassItem + EventItem, and NOT duplicate EvaluationItem
        val agendaBase = CalendarEngine.buildAgendaForDate(
            isoDate = "2026-11-23",
            events = listOf(event),
            tasks = emptyList(),
            scheduleSlots = listOf(slot),
            evaluations = listOf(eval),
            subjects = listOf(SubjectOption("subj-1", "INF-204", "Estructuras")),
        )
        assertEquals(2, agendaBase.size)
        assertTrue(agendaBase[0] is CalendarAgendaItem.ClassItem)
        assertTrue(agendaBase[1] is CalendarAgendaItem.EventItem)

        // Next Monday 2026-11-30: weekly recurrence + Monday class
        val agendaNextWeek = CalendarEngine.buildAgendaForDate(
            isoDate = "2026-11-30",
            events = listOf(event),
            tasks = emptyList(),
            scheduleSlots = listOf(slot),
            evaluations = listOf(eval),
            subjects = listOf(SubjectOption("subj-1", "INF-204", "Estructuras")),
        )
        assertEquals(2, agendaNextWeek.size)
        assertEquals(42, CalendarEngine.buildMonthGrid(2026, 11, listOf(event), emptyList(), listOf(slot), listOf(eval)).size)
    }
}
