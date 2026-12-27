package com.beckarby.daio.core.platform

data class LocalDateTimeParts(
    val year: Int,
    val month: Int,
    val day: Int,
    /** 1 = Monday .. 7 = Sunday */
    val dayOfWeekIso: Int,
    val hour: Int,
    val minute: Int,
)

expect fun currentLocalDateTime(): LocalDateTimeParts

expect fun localDateTimeToEpochMillis(
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
): Long

/**
 * Returns the device's current local UTC offset in milliseconds (e.g. -14_400_000 for UTC-4).
 */
fun localUtcOffsetMillis(): Long {
    val local = currentLocalDateTime()
    val utcMillis = localDateTimeToEpochMillis(local.year, local.month, local.day, local.hour, local.minute)
    val localAsUtcMillis = daysFromCivil(local.year, local.month, local.day) * 86_400_000L +
        (local.hour * 60L + local.minute) * 60_000L
    return localAsUtcMillis - utcMillis
}

private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
    val y = if (month <= 2) year - 1 else year
    val era = if (y >= 0) y / 400 else (y - 399) / 400
    val yoe = (y - era * 400).toLong()
    val m = month.toLong()
    val doy = (153L * (if (m > 2) m - 3 else m + 9) + 2L) / 5L + day.toLong() - 1L
    val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
    return era.toLong() * 146097L + doe - 719468L
}

/**
 * Shared local reminder scheduler for tasks and recurring class schedule blocks.
 * Respects device local timezone and avoids exact-alarm permissions.
 */
object ReminderScheduler {
    const val CLASS_LEAD_MINUTES = 15

    fun taskReminderId1d(taskId: String): String = "task-1d:$taskId"
    fun taskReminderId2h(taskId: String): String = "task-2h:$taskId"
    fun eventReminderId(eventId: String, leadMinutes: Int): String = "event-$leadMinutes:$eventId"
    fun classReminderId(subjectId: String, dayOfWeekIso: Int, startTime: String): String =
        "class:$subjectId:$dayOfWeekIso:${formatTime24h(startTime)}"

    fun parseTimeToMinutes(raw: String): Int? {
        val (h, m) = parseTime(raw) ?: return null
        return h * 60 + m
    }

    fun formatTime24h(raw: String): String {
        val (h, m) = parseTime(raw) ?: return raw.trim().take(5)
        return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }

    suspend fun cancelEventReminders(notifier: Notifier, eventId: String) {
        listOf(10, 60, 1440).forEach { lead ->
            notifier.cancelReminder(eventReminderId(eventId, lead))
        }
    }

    suspend fun scheduleEventReminders(
        notifier: Notifier,
        eventId: String,
        title: String,
        eventDate: String,
        startTime: String,
        leadMinutesSet: Set<Int>,
        nowMillis: Long,
    ) {
        val supported = listOf(10, 60, 1440)
        val eventMillis = if (eventDate.isNotBlank()) {
            parseLocalIsoDateTimeToMillis(eventDate, startTime.ifBlank { "08:00" })
        } else {
            null
        }
        supported.forEach { lead ->
            val id = eventReminderId(eventId, lead)
            if (eventMillis != null && lead in leadMinutesSet) {
                val trigger = eventMillis - (lead.toLong() * 60_000L)
                if (trigger > nowMillis + 5_000L) {
                    val prefix = when (lead) {
                        1440 -> "Mañana: "
                        60 -> "En 1 hora: "
                        else -> "En $lead min: "
                    }
                    notifier.scheduleReminder(
                        LocalReminderNotification(
                            id = id,
                            title = "$prefix$title",
                            body = "Evento programado para el $eventDate${if (startTime.isNotBlank()) " a las $startTime" else ""}.",
                            triggerAtMillis = trigger,
                        ),
                    )
                } else {
                    notifier.cancelReminder(id)
                }
            } else {
                notifier.cancelReminder(id)
            }
        }
    }

    suspend fun scheduleTaskReminders(
        notifier: Notifier,
        taskId: String,
        title: String,
        dueDate: String,
        dueTime: String,
        remind1dBefore: Boolean,
        remind2hBefore: Boolean,
        isActive: Boolean,
        nowMillis: Long,
    ) {
        val id1d = taskReminderId1d(taskId)
        val id2h = taskReminderId2h(taskId)
        if (!isActive || dueDate.isBlank()) {
            notifier.cancelReminder(id1d)
            notifier.cancelReminder(id2h)
            return
        }
        val dueMillis = parseLocalIsoDateTimeToMillis(dueDate, dueTime.ifBlank { "23:59" })
        if (dueMillis == null) {
            notifier.cancelReminder(id1d)
            notifier.cancelReminder(id2h)
            return
        }

        if (remind1dBefore) {
            val trigger = dueMillis - 86_400_000L
            if (trigger > nowMillis + 5_000L) {
                val displayTime = dueTime.trim().ifBlank { "23:59" }
                notifier.scheduleReminder(
                    LocalReminderNotification(
                        id = id1d,
                        title = "Mañana vence: $title",
                        body = "Entrega programada para el $dueDate a las $displayTime.",
                        triggerAtMillis = trigger,
                    ),
                )
            } else {
                notifier.cancelReminder(id1d)
            }
        } else {
            notifier.cancelReminder(id1d)
        }

        if (remind2hBefore) {
            val trigger = dueMillis - 7_200_000L
            if (trigger > nowMillis + 5_000L) {
                val displayTime = dueTime.trim().ifBlank { "23:59" }
                notifier.scheduleReminder(
                    LocalReminderNotification(
                        id = id2h,
                        title = "En 2 horas vence: $title",
                        body = "Recuerda entregar antes de las $displayTime.",
                        triggerAtMillis = trigger,
                    ),
                )
            } else {
                notifier.cancelReminder(id2h)
            }
        } else {
            notifier.cancelReminder(id2h)
        }
    }

    suspend fun cancelTaskReminders(notifier: Notifier, taskId: String) {
        notifier.cancelReminder(taskReminderId1d(taskId))
        notifier.cancelReminder(taskReminderId2h(taskId))
    }

    suspend fun scheduleClassReminders(
        notifier: Notifier,
        subjectId: String,
        subjectName: String,
        classroom: String?,
        blocks: List<Pair<String, String>>, // (daysCsv, startTime)
        nowMillis: Long,
        leadMinutes: Int = CLASS_LEAD_MINUTES,
    ) {
        val nowLocal = currentLocalDateTime()
        val roomSuffix = classroom?.trim()?.takeIf { it.isNotBlank() }?.let { " · Aula $it" }.orEmpty()

        blocks.forEach { (daysCsv, startTime) ->
            val (hour, minute) = parseTime(startTime) ?: return@forEach
            val days = parseDayTokens(daysCsv)
            days.forEach { targetDow ->
                val daysAhead = ((targetDow - nowLocal.dayOfWeekIso) + 7) % 7
                var triggerMillis = localDateTimeToEpochMillis(
                    year = nowLocal.year,
                    month = nowLocal.month,
                    day = nowLocal.day + daysAhead,
                    hour = hour,
                    minute = minute,
                ) - leadMinutes * 60_000L

                // If today's class alarm already passed, schedule for next week
                if (triggerMillis <= nowMillis + 5_000L) {
                    triggerMillis += 7L * 86_400_000L
                }

                notifier.scheduleReminder(
                    LocalReminderNotification(
                        id = classReminderId(subjectId, targetDow, startTime),
                        title = "Clase próxima: $subjectName",
                        body = "Inicia a las ${startTime.trim()}$roomSuffix.",
                        triggerAtMillis = triggerMillis,
                    ),
                )
            }
        }
    }

    suspend fun cancelClassRemindersForBlocks(
        notifier: Notifier,
        subjectId: String,
        blocks: List<Pair<String, String>>,
    ) {
        blocks.forEach { (daysCsv, startTime) ->
            parseDayTokens(daysCsv).forEach { targetDow ->
                notifier.cancelReminder(classReminderId(subjectId, targetDow, startTime))
            }
        }
    }

    private fun parseLocalIsoDateTimeToMillis(dateIso: String, timeHm: String): Long? {
        val dParts = dateIso.trim().split('-')
        if (dParts.size != 3) return null
        val y = dParts[0].toIntOrNull() ?: return null
        val m = dParts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
        val d = dParts[2].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
        val (hh, mm) = parseTime(timeHm) ?: (23 to 59)
        return localDateTimeToEpochMillis(y, m, d, hh, mm)
    }

    private fun parseTime(raw: String): Pair<Int, Int>? {
        val upper = raw.trim().uppercase()
        val isPm = upper.contains("PM")
        val isAm = upper.contains("AM")
        val cleaned = upper.replace("AM", "").replace("PM", "").trim()
        val parts = cleaned.split(':')
        if (parts.size < 2) return null
        var h = parts[0].trim().toIntOrNull() ?: return null
        val m = parts[1].trim().take(2).toIntOrNull()?.takeIf { it in 0..59 } ?: return null
        if (isPm && h in 1..11) h += 12
        if (isAm && h == 12) h = 0
        if (h !in 0..23) return null
        return h to m
    }

    private fun parseDayTokens(daysCsv: String): Set<Int> {
        val result = linkedSetOf<Int>()
        daysCsv.split(',').forEach { raw ->
            val token = raw.trim().lowercase()
                .replace('é', 'e')
                .replace('á', 'a')
            val isoDay = token.toIntOrNull()?.takeIf { it in 1..7 } ?: when {
                token.startsWith("lun") || token.startsWith("mon") -> 1
                token.startsWith("mar") || token.startsWith("tue") -> 2
                token.startsWith("mie") || token.startsWith("wed") -> 3
                token.startsWith("jue") || token.startsWith("thu") -> 4
                token.startsWith("vie") || token.startsWith("fri") -> 5
                token.startsWith("sab") || token.startsWith("sat") -> 6
                token.startsWith("dom") || token.startsWith("sun") -> 7
                else -> null
            }
            if (isoDay != null) result.add(isoDay)
        }
        return result
    }
}
