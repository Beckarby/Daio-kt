package com.beckarby.daio.feature.planning.domain.usecase

import com.beckarby.daio.core.common.DaioClock
import com.beckarby.daio.core.common.SystemDaioClock
import com.beckarby.daio.core.platform.ReminderScheduler
import com.beckarby.daio.core.platform.currentLocalDateTime
import com.beckarby.daio.feature.planning.domain.model.CalendarAgendaItem
import com.beckarby.daio.feature.planning.domain.model.CalendarEvent
import com.beckarby.daio.feature.planning.domain.model.EvaluationOption
import com.beckarby.daio.feature.planning.domain.model.MonthDayCell
import com.beckarby.daio.feature.planning.domain.model.ScheduleSlot
import com.beckarby.daio.feature.planning.domain.model.SubjectOption
import com.beckarby.daio.feature.planning.domain.model.Task

/**
 * Pure Kotlin calendar grid, recurrence expansion, and deduplicated agenda builder.
 */
object CalendarEngine {
    private val monthNames = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
    )

    // 1 = Monday .. 7 = Sunday
    private val dayTokens = mapOf(
        1 to "LUN",
        2 to "MAR",
        3 to "MIÉ",
        4 to "JUE",
        5 to "VIE",
        6 to "SÁB",
        7 to "DOM",
    )

    private val shortMonthNames = listOf(
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic",
    )

    fun formatMonthTitle(year: Int, month: Int): String =
        "${monthNames.getOrElse(month - 1) { "" }} $year"

    fun formatReadableDate(isoDate: String): String {
        val parts = isoDate.split('-')
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return isoDate
        val month = parts.getOrNull(1)?.toIntOrNull() ?: return isoDate
        val day = parts.getOrNull(2)?.toIntOrNull() ?: return isoDate
        val monthLabel = shortMonthNames.getOrNull(month - 1) ?: return isoDate
        return "$day $monthLabel $year"
    }

    fun todayEpochDays(clock: DaioClock): Long {
        if (clock is SystemDaioClock) {
            val local = currentLocalDateTime()
            return toEpochDays(local.year, local.month, local.day)
        }
        return clock.nowMillis().floorDiv(86_400_000L)
    }

    fun todayIso(clock: DaioClock): String {
        val (y, m, d) = fromEpochDays(todayEpochDays(clock))
        return formatIso(y, m, d)
    }

    fun buildMonthGrid(
        year: Int,
        month: Int,
        events: List<CalendarEvent>,
        tasks: List<Task>,
        scheduleSlots: List<ScheduleSlot>,
        evaluations: List<EvaluationOption>,
        periodStartEpochDay: Long? = null,
        periodEndEpochDay: Long? = null,
    ): List<MonthDayCell> {
        val firstDayOfMonthEpoch = toEpochDays(year, month, 1)
        val firstWeekday = dayOfWeek(firstDayOfMonthEpoch) // 1..7 (Mon..Sun)
        val gridStartEpoch = firstDayOfMonthEpoch - (firstWeekday - 1)

        return (0 until 42).map { offset ->
            val epoch = gridStartEpoch + offset
            val (y, m, d) = fromEpochDays(epoch)
            val iso = formatIso(y, m, d)
            val agenda = buildAgendaForDate(
                isoDate = iso,
                events = events,
                tasks = tasks,
                scheduleSlots = scheduleSlots,
                evaluations = evaluations,
                subjects = emptyList(),
                periodStartEpochDay = periodStartEpochDay,
                periodEndEpochDay = periodEndEpochDay,
            )
            MonthDayCell(
                isoDate = iso,
                dayOfMonth = d,
                isCurrentMonth = y == year && m == month,
                hasExamOrClass = agenda.any {
                    it is CalendarAgendaItem.EventItem ||
                        it is CalendarAgendaItem.ClassItem ||
                        it is CalendarAgendaItem.EvaluationItem
                },
                hasTask = agenda.any { it is CalendarAgendaItem.TaskItem },
            )
        }
    }

    fun buildWeekDates(selectedIsoDate: String): List<Pair<String, Int>> {
        val epoch = parseIsoToEpochDays(selectedIsoDate) ?: toEpochDays(2026, 11, 23)
        val weekday = dayOfWeek(epoch)
        val monday = epoch - (weekday - 1)
        return (0 until 7).map { offset ->
            val (y, m, d) = fromEpochDays(monday + offset)
            formatIso(y, m, d) to d
        }
    }

    fun buildAgendaForDate(
        isoDate: String,
        events: List<CalendarEvent>,
        tasks: List<Task>,
        scheduleSlots: List<ScheduleSlot>,
        evaluations: List<EvaluationOption>,
        subjects: List<SubjectOption>,
        periodStartEpochDay: Long? = null,
        periodEndEpochDay: Long? = null,
    ): List<CalendarAgendaItem> {
        val targetEpoch = parseIsoToEpochDays(isoDate) ?: return emptyList()
        val targetDayToken = dayTokens[dayOfWeek(targetEpoch)]
        val items = linkedMapOf<String, CalendarAgendaItem>()

        // 1. Direct & weekly-recurring events
        events.forEach { event ->
            val matches = if (event.eventDate == isoDate) {
                true
            } else if (event.repeatWeekly) {
                val baseEpoch = parseIsoToEpochDays(event.eventDate)
                baseEpoch != null && targetEpoch >= baseEpoch && (targetEpoch - baseEpoch) % 7L == 0L
            } else {
                false
            }
            if (matches) {
                val key = "event:${event.id}:$isoDate"
                items[key] = CalendarAgendaItem.EventItem(
                    event = event,
                    uniqueKey = key,
                    sortTime = if (event.isAllDay) "00:00" else event.startTime,
                )
            }
        }

        // 2. Tasks due on this date (exclude drafts)
        tasks.filter { !it.isDraft && it.dueDate == isoDate }.forEach { task ->
            val key = "task:${task.id}"
            items[key] = CalendarAgendaItem.TaskItem(
                task = task,
                uniqueKey = key,
                sortTime = task.dueTime.ifBlank { "23:59" },
            )
        }

        // 3. Schedule classes matching day of week (only within active period weeks)
        val withinPeriod = (periodStartEpochDay == null || targetEpoch >= periodStartEpochDay) &&
            (periodEndEpochDay == null || targetEpoch <= periodEndEpochDay)
        if (targetDayToken != null && withinPeriod) {
            scheduleSlots.filter { slot ->
                slot.days.any { normalizeDayToken(it) == normalizeDayToken(targetDayToken) }
            }.forEach { slot ->
                val key = "class:${slot.id}:$isoDate"
                items[key] = CalendarAgendaItem.ClassItem(
                    slot = slot,
                    uniqueKey = key,
                    sortTime = slot.startTime,
                )
            }
        }

        // 4. Evaluations whose dateLabel is ISO date and NOT already linked to an Event on this date
        val linkedEvalIds = events
            .filter { it.eventDate == isoDate }
            .mapNotNull { it.evaluation?.id }
            .toSet()

        val subjectsById = subjects.associateBy { it.id }
        evaluations
            .filter { it.dateLabel == isoDate && it.id !in linkedEvalIds }
            .forEach { eval ->
                val subj = subjectsById[eval.subjectId]
                val label = subj?.let { "${it.code} · ${it.name}" } ?: "Evaluación"
                val key = "eval:${eval.id}"
                items[key] = CalendarAgendaItem.EvaluationItem(
                    evaluation = eval,
                    subjectLabel = label,
                    uniqueKey = key,
                    sortTime = "08:00",
                )
            }

        return items.values.sortedWith(
            compareBy<CalendarAgendaItem> { ReminderScheduler.parseTimeToMinutes(it.sortTime) ?: Int.MAX_VALUE }
                .thenBy { it.sortTime },
        )
    }

    fun normalizeDayToken(token: String): String = token.trim().uppercase()
        .replace('É', 'E')
        .replace('Á', 'A')

    fun parseIsoToEpochDays(iso: String): Long? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        val d = parts[2].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
        return toEpochDays(y, m, d)
    }

    fun dayOfWeek(epochDays: Long): Int {
        // 1970-01-01 was Thursday (4)
        val mod = ((epochDays + 3L) % 7L + 7L) % 7L
        return mod.toInt() + 1 // 1 = Mon .. 7 = Sun
    }

    fun formatIso(year: Int, month: Int, day: Int): String =
        "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"

    fun toEpochDays(year: Int, month: Int, day: Int): Long {
        val y = year.toLong() - (if (month <= 2) 1L else 0L)
        val era = (if (y >= 0) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month.toLong()
        val doy = (153L * (m + (if (m > 2) -3L else 9L)) + 2L) / 5L + day - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146_097L + doe - 719_468L
    }

    fun fromEpochDays(epochDays: Long): Triple<Int, Int, Int> {
        val z = epochDays + 719_468L
        val era = (if (z >= 0) z else z - 146_096L) / 146_097L
        val doe = z - era * 146_097L
        val yoe = (doe - doe / 1_460L + doe / 36_524L - doe / 146_096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + (if (mp < 10L) 3L else -9L)
        val year = y + (if (m <= 2L) 1L else 0L)
        return Triple(year.toInt(), m.toInt(), d.toInt())
    }
}
