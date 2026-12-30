package com.msajed.tv.domain

import java.time.DayOfWeek
import java.time.Duration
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

    data class Duha(val from: ZonedDateTime, val to: ZonedDateTime) : Reminder

    /** The night is counted from Maghrib to Fajr. */
    data class Night(val middle: ZonedDateTime, val lastThird: ZonedDateTime) : Reminder
}

object Reminders {
    /** The sun has risen a spear's length: about a quarter of an hour. */
    private const val DUHA_AFTER_SUNRISE = 15L
    /** Prayer is disliked while the sun is overhead, just before Dhuhr. */
    private const val DUHA_BEFORE_DHUHR = 10L

    fun at(now: ZonedDateTime, today: DayTimes, cfg: MosqueConfig): List<Reminder> = listOfNotNull(
        eidPrayer(now, today.date, cfg),
        // From Asr on, so that whoever comes to the last three prayers sees it.
        if (cfg.fastingReminders && !now.isBefore(today.asr)) fastingOn(today.date.plusDays(1), cfg.hijri)?.let { Reminder.Fasting(it) } else null,
        if (cfg.extraTimes) duha(now, today) ?: night(now, today, cfg) else null,
    )

    private fun duha(now: ZonedDateTime, today: DayTimes): Reminder.Duha? {
        val to = today.dhuhr.minusMinutes(DUHA_BEFORE_DHUHR)
        return if (now.isBefore(today.sunrise) || !now.isBefore(to)) null
        else Reminder.Duha(today.sunrise.plusMinutes(DUHA_AFTER_SUNRISE), to)
    }

    /** From Isha to Fajr, so also after midnight, when the night began the day before. */
    private fun night(now: ZonedDateTime, today: DayTimes, cfg: MosqueConfig): Reminder.Night? {
        val (maghrib, fajr) = when {
            now.isBefore(today.fajr) -> PrayerCalculator.compute(today.date.minusDays(1), cfg).maghrib to today.fajr
            !now.isBefore(today.isha) -> today.maghrib to PrayerCalculator.compute(today.date.plusDays(1), cfg).fajr
            else -> return null
        }
        val length = Duration.between(maghrib, fajr)
        return Reminder.Night(maghrib.plus(length.dividedBy(2)), maghrib.plus(length.multipliedBy(2).dividedBy(3)))
    }

    fun isEid(date: LocalDate, hijri: HijriCalendar): Boolean =
        hijri.fromGregorian(date)?.let { it.month == 10 && it.day == 1 || it.month == 12 && it.day == 10 } ?: false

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
