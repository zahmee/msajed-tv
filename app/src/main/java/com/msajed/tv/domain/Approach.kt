package com.msajed.tv.domain

import java.time.Duration
import java.time.ZonedDateTime

/**
 * How near the next adhan is, for the bar at the bottom of the screen.
 * [passed]: the part of the time since the last adhan that is over, 0..1.
 * [heat]: 0 until an hour is left, 1 from ten minutes on. It follows the minutes and not the length of the bar,
 * so a colour means the same before every prayer, whether the last one was an hour ago or ten.
 */
data class Approach(val passed: Float, val heat: Float) {
    companion object {
        private const val COLD_MINUTES = 60f
        private const val HOT_MINUTES = 10f

        fun at(now: ZonedDateTime, today: DayTimes, next: Prayer, nextAdhan: ZonedDateTime): Approach {
            val last = when {
                next != Prayer.FAJR -> today.adhanOf(Prayer.entries[next.ordinal - 1])
                // After midnight the night began with yesterday's Isha, at nearly the same hour as today's.
                nextAdhan.toLocalDate() == today.date -> today.isha.minusDays(1)
                else -> today.isha
            }
            val whole = Duration.between(last, nextAdhan).seconds.coerceAtLeast(1)
            val left = Duration.between(now, nextAdhan).seconds
            return Approach(
                passed = (1 - left.toFloat() / whole).coerceIn(0f, 1f),
                heat = ((COLD_MINUTES - left / 60f) / (COLD_MINUTES - HOT_MINUTES)).coerceIn(0f, 1f),
            )
        }
    }
}
