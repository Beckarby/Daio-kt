package com.beckarby.daio.core.platform

import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarUnitDay
import platform.Foundation.NSCalendarUnitHour
import platform.Foundation.NSCalendarUnitMinute
import platform.Foundation.NSCalendarUnitMonth
import platform.Foundation.NSCalendarUnitWeekday
import platform.Foundation.NSCalendarUnitYear
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

actual fun currentLocalDateTime(): LocalDateTimeParts {
    val calendar = NSCalendar.currentCalendar
    val units = NSCalendarUnitYear or
        NSCalendarUnitMonth or
        NSCalendarUnitDay or
        NSCalendarUnitWeekday or
        NSCalendarUnitHour or
        NSCalendarUnitMinute
    val comps = calendar.components(units, fromDate = NSDate())
    val weekday = comps.weekday
    val dayOfWeekIso = if (weekday == 1L) 7 else (weekday - 1L).toInt().coerceIn(1, 7)
    return LocalDateTimeParts(
        year = comps.year.toInt(),
        month = comps.month.toInt(),
        day = comps.day.toInt(),
        dayOfWeekIso = dayOfWeekIso,
        hour = comps.hour.toInt(),
        minute = comps.minute.toInt(),
    )
}

actual fun localDateTimeToEpochMillis(
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
): Long {
    val calendar = NSCalendar.currentCalendar
    val comps = NSDateComponents().apply {
        this.timeZone = NSTimeZone.localTimeZone
        this.year = year.toLong()
        this.month = month.toLong()
        this.day = day.toLong()
        this.hour = hour.toLong()
        this.minute = minute.toLong()
        this.second = 0L
    }
    val date = calendar.dateFromComponents(comps) ?: return 0L
    return (date.timeIntervalSince1970 * 1000.0).toLong()
}
