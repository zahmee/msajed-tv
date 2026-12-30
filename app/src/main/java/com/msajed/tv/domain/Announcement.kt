package com.msajed.tv.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** The days an announcement is shown on. */
sealed interface AnnouncementDays {
    data object Daily : AnnouncementDays

    data class Weekly(val day: DayOfWeek) : AnnouncementDays

    /** From [day] of [month] for [length] days, every Hijri year. */
    data class Hijri(val month: Int, val day: Int, val length: Int = 1) : AnnouncementDays

    /** Kept for later without being shown: typing with a remote is slow. */
    data object Off : AnnouncementDays
}

/** One message, in the bar at the bottom of the display or, [fullScreen], taking turns with the home screen. */
data class Announcement(
    val text: String, val days: AnnouncementDays = AnnouncementDays.Daily, val fullScreen: Boolean = false,
) {

    fun isShownOn(date: LocalDate, calendar: HijriCalendar): Boolean = when (days) {
        AnnouncementDays.Daily -> true
        AnnouncementDays.Off -> false
        is AnnouncementDays.Weekly -> date.dayOfWeek == days.day
        is AnnouncementDays.Hijri -> (0L until days.length).any { back ->
            val h = calendar.fromGregorian(date.minusDays(back)) ?: return@any false
            // The 30th of a month that has 29 days this year is its last day.
            h.month == days.month && h.day == minOf(days.day, calendar.lengthOf(h.yearMonth) ?: 30)
        }
    }

    /** One line of text for the settings file. */
    fun encode(): String = when (days) {
        AnnouncementDays.Daily -> "DAILY"
        AnnouncementDays.Off -> "OFF"
        is AnnouncementDays.Weekly -> "WEEKLY:${days.day.name}"
        is AnnouncementDays.Hijri -> "HIJRI:${days.month}:${days.day}:${days.length}"
    } + (if (fullScreen) FULL else "") + "|" + text.replace(lineBreaks, " ")

    companion object {
        const val MAX_COUNT = 10
        const val MAX_LENGTH = 150
        const val MAX_FULL_LENGTH = 400
        private const val FULL = ";FULL"
        private val lineBreaks = Regex("[\\r\\n]+")

        fun decode(line: String): Announcement? {
            val text = line.substringAfter('|', "").trim()
            if (text.isEmpty()) return null
            val head = line.substringBefore('|')
            val parts = head.removeSuffix(FULL).split(':')
            val days = when (parts[0]) {
                "DAILY" -> AnnouncementDays.Daily
                "WEEKLY" -> DayOfWeek.entries.firstOrNull { it.name == parts.getOrNull(1) }?.let { AnnouncementDays.Weekly(it) }
                "HIJRI" -> {
                    val (month, day, length) = List(3) { parts.getOrNull(it + 1)?.toIntOrNull() ?: 0 }
                    if (month in 1..12 && day in 1..30 && length in 1..30) AnnouncementDays.Hijri(month, day, length) else null
                }
                else -> null
            }
            // A schedule this version cannot read must not put a message up on the wrong day.
            return Announcement(text, days ?: AnnouncementDays.Off, head.endsWith(FULL))
        }
    }
}
