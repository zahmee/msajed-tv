package com.msajed.tv.domain

import java.time.Duration
import java.time.ZonedDateTime

/** What the screen should show at a given instant. Pure state machine — no Android types. */
sealed interface ScreenPhase {
    /** Default screen: clock, dates, all prayer times, countdown to next adhan. */
    data class Normal(val next: Prayer, val nextAdhan: ZonedDateTime) : ScreenPhase

    /** A few minutes before adhan: supplications. */
    data class PreAdhan(val prayer: Prayer, val adhanAt: ZonedDateTime) : ScreenPhase

    /** Adhan moment (visual only — the muezzin calls live). */
    data class Adhan(val prayer: Prayer, val iqamaAt: ZonedDateTime) : ScreenPhase

    /** Between adhan and iqama: countdown + rotating verses/supplications. */
    data class IqamaCountdown(val prayer: Prayer, val iqamaAt: ZonedDateTime) : ScreenPhase

    /** Prayer in progress: everything hidden except a large clock. */
    data class InPrayer(val prayer: Prayer, val endsAt: ZonedDateTime) : ScreenPhase
}

object PhaseEngine {

    fun phaseAt(
        now: ZonedDateTime,
        today: DayTimes,
        tomorrowFajr: ZonedDateTime,
        cfg: MosqueConfig,
    ): ScreenPhase {
        for (p in Prayer.entries) {
            val adhan = today.adhanOf(p)
            val iqama = adhan.plusMinutes((cfg.iqamaMinutes[p] ?: 20).toLong())
            val prayerEnd = iqama.plusMinutes(cfg.inPrayerMinutes.toLong())
            val adhanEnd = minOf(adhan.plusMinutes(cfg.adhanDisplayMinutes.toLong()), iqama)
            val preStart = adhan.minusMinutes(cfg.preAdhanMinutes.toLong())

            when {
                now.inRange(preStart, adhan) -> return ScreenPhase.PreAdhan(p, adhan)
                now.inRange(adhan, adhanEnd) -> return ScreenPhase.Adhan(p, iqama)
                now.inRange(adhanEnd, iqama) -> return ScreenPhase.IqamaCountdown(p, iqama)
                now.inRange(iqama, prayerEnd) -> return ScreenPhase.InPrayer(p, prayerEnd)
            }
        }
        val next = Prayer.entries.firstOrNull { today.adhanOf(it).isAfter(now) }
        return if (next != null) {
            ScreenPhase.Normal(next, today.adhanOf(next))
        } else {
            ScreenPhase.Normal(Prayer.FAJR, tomorrowFajr)
        }
    }

    private fun ZonedDateTime.inRange(start: ZonedDateTime, end: ZonedDateTime) =
        !isBefore(start) && isBefore(end)
}

fun Duration.toHms(): Triple<Long, Int, Int> {
    val s = seconds.coerceAtLeast(0)
    return Triple(s / 3600, ((s % 3600) / 60).toInt(), (s % 60).toInt())
}
