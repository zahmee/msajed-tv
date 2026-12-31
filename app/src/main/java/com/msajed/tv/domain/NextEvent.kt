package com.msajed.tv.domain

import java.time.Duration
import java.time.ZonedDateTime

/** What the phone counts down to: the iqama while people are waiting for it, otherwise the next adhan. */
sealed interface NextEvent {
    val prayer: Prayer
    val at: ZonedDateTime

    data class Adhan(override val prayer: Prayer, override val at: ZonedDateTime) : NextEvent

    /** On Friday [at] is when the prayer begins, after the khutbah. [passed]: the part of the wait that is over, 0..1. */
    data class Iqama(override val prayer: Prayer, override val at: ZonedDateTime, val passed: Float) : NextEvent

    companion object {
        fun at(now: ZonedDateTime, today: DayTimes, tomorrowFajr: ZonedDateTime, cfg: MosqueConfig): NextEvent {
            val last = Prayer.entries.lastOrNull { !today.adhanOf(it).isAfter(now) }
            if (last != null) {
                val adhan = today.adhanOf(last)
                val iqama = cfg.iqamaAt(last, today)
                if (now.isBefore(iqama)) {
                    val whole = Duration.between(adhan, iqama).seconds.coerceAtLeast(1)
                    return Iqama(last, iqama, (Duration.between(adhan, now).seconds.toFloat() / whole).coerceIn(0f, 1f))
                }
            }
            val next = Prayer.entries.firstOrNull { today.adhanOf(it).isAfter(now) } ?: return Adhan(Prayer.FAJR, tomorrowFajr)
            return Adhan(next, today.adhanOf(next))
        }
    }
}
