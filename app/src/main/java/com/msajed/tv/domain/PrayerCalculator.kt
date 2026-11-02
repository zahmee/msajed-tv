package com.msajed.tv.domain

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Offline prayer-time calculation using the Umm al-Qura method.
 * java.time's HijrahChronology is Umm al-Qura based, so Ramadan detection needs no extra data.
 */
object PrayerCalculator {

    fun compute(date: LocalDate, cfg: MosqueConfig): DayTimes {
        val params = CalculationMethod.UMM_AL_QURA.parameters
        val pt = PrayerTimes(
            Coordinates(cfg.latitude, cfg.longitude),
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            params,
        )
        fun z(epochMs: Long, p: Prayer?): ZonedDateTime {
            val base = Instant.ofEpochMilli(epochMs).atZone(cfg.zoneId)
            val adj = p?.let { cfg.adjustments[it] } ?: 0
            return base.plusMinutes(adj.toLong())
        }

        val ramadanExtra = if (isRamadan(date, cfg.hijriOffsetDays)) cfg.ramadanIshaExtraMinutes.toLong() else 0L

        return DayTimes(
            date = date,
            fajr = z(pt.fajr.toEpochMilliseconds(), Prayer.FAJR),
            sunrise = z(pt.sunrise.toEpochMilliseconds(), null),
            dhuhr = z(pt.dhuhr.toEpochMilliseconds(), Prayer.DHUHR),
            asr = z(pt.asr.toEpochMilliseconds(), Prayer.ASR),
            maghrib = z(pt.maghrib.toEpochMilliseconds(), Prayer.MAGHRIB),
            isha = z(pt.isha.toEpochMilliseconds(), Prayer.ISHA).plusMinutes(ramadanExtra),
        )
    }

    /** Follows the displayed Hijri date, so a moon-sighting offset also moves Ramadan. */
    fun isRamadan(date: LocalDate, hijriOffsetDays: Int = 0): Boolean =
        HijrahDate.from(date.plusDays(hijriOffsetDays.toLong())).get(ChronoField.MONTH_OF_YEAR) == 9
}
