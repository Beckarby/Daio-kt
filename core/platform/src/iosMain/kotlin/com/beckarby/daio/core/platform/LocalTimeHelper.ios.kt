package com.beckarby.daio.core.platform

actual fun currentLocalDateTime(): LocalDateTimeParts =
    LocalDateTimeParts(year = 2026, month = 1, day = 1, dayOfWeekIso = 4, hour = 0, minute = 0)

actual fun localDateTimeToEpochMillis(
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
): Long = 0L
