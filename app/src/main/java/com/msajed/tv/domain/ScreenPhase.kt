package com.msajed.tv.domain

import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

/** What the screen should show at a given instant. Pure state machine — no Android types. */
sealed interface ScreenPhase {
    /** Default screen: clock, dates, all prayer times, countdown to next adhan. */
    data class Normal(val next: Prayer, val nextAdhan: ZonedDateTime) : ScreenPhase

    /** A few minutes before adhan: supplications. */
    data class PreAdhan(val prayer: Prayer, val adhanAt: ZonedDateTime) : ScreenPhase

    /** Adhan moment (visual only — the muezzin calls live). */
    data class Adhan(val prayer: Prayer, val iqamaAt: ZonedDateTime) : ScreenPhase

    /** Between adhan and iqama: countdown + rotating verses / supplications. */
    data class IqamaCountdown(val prayer: Prayer, val iqamaAt: ZonedDateTime) : ScreenPhase

    /** Friday: khutbah in progress — ask worshippers to listen. */
    data class Khutbah(val endsAt: ZonedDateTime) : ScreenPhase

    /** Prayer in progress: everything hidden except a large dim clock. */
    data class InPrayer(val prayer: Prayer, val endsAt: ZonedDateTime) : ScreenPhase

    /** Optional post-prayer adhkar. */
    data class AfterPrayer(val prayer: Prayer, val endsAt: ZonedDateTime) : ScreenPhase

    /** Optional morning adhkar (after Fajr) or evening adhkar (after Asr). */
    data class DayAdhkar(val morning: Boolean, val endsAt: ZonedDateTime) : ScreenPhase
}

object PhaseEngine {

    fun phaseAt(
        now: ZonedDateTime,
        today: DayTimes,
        tomorrowFajr: ZonedDateTime,
        cfg: MosqueConfig,
    ): ScreenPhase {
        for ((index, p) in Prayer.entries.withIndex()) {
            // A later prayer takes over permanently, including its pre-adhan interval.
            val nextPrayer = Prayer.entries.getOrNull(index + 1)
            if (nextPrayer != null && !now.isBefore(
                    today.adhanOf(nextPrayer).minusMinutes(cfg.preAdhanMinutes.toLong())
                )) continue
            val adhan = today.adhanOf(p)
            val preStart = adhan.minusMinutes(cfg.preAdhanMinutes.toLong())
            val jumuah = today.isFriday && p == Prayer.DHUHR

            val iqama = cfg.iqamaAt(p, today)
            val prayerEnd = iqama.plusMinutes((if (jumuah) cfg.jumuahPrayerMinutes else cfg.prayerMinutesOf(p)).toLong())
            val adhkarEnd = prayerEnd.plusMinutes(cfg.postPrayerAdhkarMinutes.toLong())

            if (now.inRange(preStart, adhan)) return ScreenPhase.PreAdhan(p, adhan)

            if (jumuah) {
                // Jumuah: adhan is followed directly by the khutbah.
                val adhanEnd = minOf(adhan.plusMinutes(1), iqama)
                if (now.inRange(adhan, adhanEnd)) return ScreenPhase.Adhan(p, iqama)
                if (now.inRange(adhanEnd, iqama)) return ScreenPhase.Khutbah(iqama)
            } else {
                val adhanEnd = minOf(adhan.plusMinutes(cfg.adhanDisplayMinutes.toLong()), iqama)
                if (now.inRange(adhan, adhanEnd)) return ScreenPhase.Adhan(p, iqama)
                if (now.inRange(adhanEnd, iqama)) return ScreenPhase.IqamaCountdown(p, iqama)
            }
            if (now.inRange(iqama, prayerEnd)) return ScreenPhase.InPrayer(p, prayerEnd)
            if (now.inRange(prayerEnd, adhkarEnd)) return ScreenPhase.AfterPrayer(p, adhkarEnd)
            if (p == Prayer.FAJR || p == Prayer.ASR) {
                val dayAdhkarEnd = adhkarEnd.plusMinutes(cfg.dayAdhkarMinutes.toLong())
                if (now.inRange(adhkarEnd, dayAdhkarEnd)) return ScreenPhase.DayAdhkar(p == Prayer.FAJR, dayAdhkarEnd)
            }
        }
        val next = Prayer.entries.firstOrNull { today.adhanOf(it).isAfter(now) }
        return if (next != null) {
            ScreenPhase.Normal(next, today.adhanOf(next))
        } else {
            ScreenPhase.Normal(Prayer.FAJR, tomorrowFajr)
        }
    }

    /** A wall clock earlier than this means the device lost its time (no RTC, no network). */
    fun isClockPlausible(now: ZonedDateTime): Boolean = now.year in 2026..2100

    /**
     * The device zone must match the mosque's: if someone set the wall clock by hand under a wrong
     * zone, the real instant — and every prayer time — is off by the difference.
     */
    fun isDeviceZoneCorrect(now: ZonedDateTime, deviceZone: ZoneId): Boolean =
        deviceZone.rules.getOffset(now.toInstant()) == now.offset

    private fun ZonedDateTime.inRange(start: ZonedDateTime, end: ZonedDateTime) =
        !isBefore(start) && isBefore(end)
}

fun Duration.toHms(): Triple<Long, Int, Int> {
    val s = seconds.coerceAtLeast(0)
    return Triple(s / 3600, ((s % 3600) / 60).toInt(), (s % 60).toInt())
}
