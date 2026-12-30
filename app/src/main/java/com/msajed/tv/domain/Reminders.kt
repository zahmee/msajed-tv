package com.msajed.tv.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime

/** Days whose fasting is recommended, by the order that decides when two of them fall together. */
enum class FastingDay { ARAFAH, ASHURA, TASUA, SIX_OF_SHAWWAL, WHITE_DAYS, MONDAY, THURSDAY }

/** What the bar says by itself on some days, without anyone typing it. */
sealed interface Reminder {
    /** Shown the evening before [day]; for WHITE_DAYS and SIX_OF_SHAWWAL, before the first of them. */
    data class Fasting(val day: FastingDay) : Reminder

    /** [daysLeft] is null while the day is not known: on the 29th of Ramadan the moon decides. */
    data class EidPrayer(val adha: Boolean, val at: ZonedDateTime, val daysLeft: Int?) : Reminder
}

object Reminders {

    fun at(now: ZonedDateTime, today: DayTimes, cfg: MosqueConfig): List<Reminder> = listOfNotNull(
        eidPrayer(now, today.date, cfg),
        // From Asr on, so that whoever comes to the last three prayers sees it.
        if (cfg.fastingReminders && !now.isBefore(today.asr)) fastingOn(today.date.plusDays(1), cfg.hijri)?.let { Reminder.Fasting(it) } else null,
    )

    fun fastingOn(date: LocalDate, hijri: HijriCalendar): FastingDay? {
        val h = hijri.fromGregorian(date) ?: return null
        val eidDay = h.month == 10 && h.day == 1 || h.month == 12 && h.day in 10..13
        // The last days of Sha'ban are left out: Ramadan is not to be met with a day or two of fasting.
        if (h.month == 9 || eidDay || h.month == 8 && h.day >= 28) return null
        return when {
            h.month == 12 && h.day == 9 -> FastingDay.ARAFAH
            h.month == 1 && h.day == 10 -> FastingDay.ASHURA
            h.month == 1 && h.day == 9 -> FastingDay.TASUA
            h.month == 10 && h.day == 2 -> FastingDay.SIX_OF_SHAWWAL
            h.day == 13 -> FastingDay.WHITE_DAYS
            date.dayOfWeek == DayOfWeek.MONDAY -> FastingDay.MONDAY
            date.dayOfWeek == DayOfWeek.THURSDAY -> FastingDay.THURSDAY
            else -> null
        }
    }

    /** On the last two days of Ramadan and on Arafah, then on the Eid itself until the prayer. */
    private fun eidPrayer(now: ZonedDateTime, date: LocalDate, cfg: MosqueConfig): Reminder.EidPrayer? {
        if (cfg.eidPrayerMinutes == 0) return null
        val h = cfg.hijri.fromGregorian(date) ?: return null
        val (adha, daysLeft) = when {
            h.month == 9 && h.day == 29 -> false to null
            h.month == 9 && h.day == 30 -> false to 1
            h.month == 10 && h.day == 1 -> false to 0
            h.month == 12 && h.day == 9 -> true to 1
            h.month == 12 && h.day == 10 -> true to 0
            else -> return null
        }
        val sunrise = PrayerCalculator.compute(date.plusDays((daysLeft ?: 1).toLong()), cfg).sunrise
        val at = sunrise.plusMinutes(cfg.eidPrayerMinutes.toLong())
        return if (now.isBefore(at)) Reminder.EidPrayer(adha, at, daysLeft) else null
    }
}
