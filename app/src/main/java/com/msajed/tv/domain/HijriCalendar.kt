package com.msajed.tv.domain

import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/** A day in the Hijri calendar. [month] runs from 1 (Muharram) to 12 (Dhu al-Hijjah). */
data class HijriDate(val year: Int, val month: Int, val day: Int) {
    val yearMonth: HijriMonth get() = HijriMonth(year, month)
}

/** One Hijri month. Stored by [key], which stays readable in the saved settings. */
data class HijriMonth(val year: Int, val month: Int) {
    init {
        require(month in 1..12) { "Hijri month out of range: $month" }
    }

    val key: String get() = "$year-$month"
    val arabic: String get() = NAMES[month - 1]

    fun next(): HijriMonth = if (month == 12) HijriMonth(year + 1, 1) else HijriMonth(year, month + 1)
    fun previous(): HijriMonth = if (month == 1) HijriMonth(year - 1, 12) else HijriMonth(year, month - 1)

    companion object {
        private val NAMES = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )

        fun fromKey(key: String): HijriMonth? {
            val parts = key.split('-')
            val year = parts.getOrNull(0)?.toIntOrNull() ?: return null
            val month = parts.getOrNull(1)?.toIntOrNull()?.takeIf { it in 1..12 } ?: return null
            return HijriMonth(year, month)
        }
    }
}

/**
 * The Umm al-Qura calendar of java.time, moved to match announced moon sightings (same rules as
 * Ahmed's phone app, except [withMonthStart]). [offsetDays] moves every day (+1 shows tomorrow's date today). [corrections]
 * moves the first day of one month, +1 meaning it began a day later than computed.
 */
class HijriCalendar(
    private val offsetDays: Int = 0,
    private val corrections: Map<HijriMonth, Int> = emptyMap(),
) {
    fun fromGregorian(date: LocalDate): HijriDate? {
        val epochDay = date.toEpochDay()
        val computed = try {
            HijrahDate.from(LocalDate.ofEpochDay(epochDay + offsetDays))
        } catch (_: DateTimeException) {
            return null
        }
        var month = HijriMonth(computed.get(ChronoField.YEAR), computed.get(ChronoField.MONTH_OF_YEAR))
        // A correction moves a boundary by a day, so the answer is at most a month away.
        repeat(3) {
            val start = startEpochDay(month) ?: return null
            val nextStart = startEpochDay(month.next()) ?: return null
            when {
                epochDay < start -> month = month.previous()
                epochDay >= nextStart -> month = month.next()
                else -> return HijriDate(month.year, month.month, (epochDay - start + 1).toInt())
            }
        }
        return null
    }

    fun monthStart(month: HijriMonth): LocalDate? = startEpochDay(month)?.let(LocalDate::ofEpochDay)

    fun lengthOf(month: HijriMonth): Int? {
        val start = startEpochDay(month) ?: return null
        val nextStart = startEpochDay(month.next()) ?: return null
        return (nextStart - start).toInt()
    }

    fun correctionOf(month: HijriMonth): Int = corrections[month] ?: 0

    /**
     * The corrections after [month] is announced to begin [days] later than computed (-1, 0 or 1),
     * or null when the month before it would not have 29 or 30 days. If the month itself would get
     * 28 or 31 days, the next one moves with it, and so on; later months otherwise return to the
     * computed calendar, which also undoes such moves when [days] goes back to 0.
     */
    fun withMonthStart(month: HijriMonth, days: Int): Map<HijriMonth, Int>? {
        if (days !in -1..1) return null
        val result = corrections.filterKeys { it.year * 12 + it.month < month.year * 12 + month.month }.toMutableMap()
        if (days != 0) result[month] = days
        if (HijriCalendar(offsetDays, result).lengthOf(month.previous()) !in 29..30) return null
        var m = month
        repeat(12) {
            if (HijriCalendar(offsetDays, result).lengthOf(m) in 29..30) return result
            m = m.next()
            result[m] = days
        }
        return null
    }

    private fun startEpochDay(month: HijriMonth): Long? = try {
        HijrahChronology.INSTANCE.date(month.year, month.month, 1).toEpochDay() - offsetDays + correctionOf(month)
    } catch (_: DateTimeException) {
        null
    }
}
