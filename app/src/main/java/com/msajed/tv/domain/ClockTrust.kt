package com.msajed.tv.domain

import kotlin.math.abs

/** Confirmations are valid only during the same device boot and without a wall-clock jump. */
data class ClockAnchor(val wallMillis: Long, val elapsedMillis: Long, val bootCount: Int)

object ClockTrust {
    const val TOLERANCE_MILLIS = 60_000L

    /** Longest power cut after which an unverified clock is still accepted. */
    const val MAX_OFFLINE_GAP_MILLIS = 7 * 24 * 3_600_000L

    /**
     * [lastGood] is the last moment the clock was trusted (recorded every few minutes). It lets an
     * offline box with an RTC battery resume by itself after a power cut, while a clock that went
     * back (no battery), stood still, or jumped within the same boot still needs confirmation.
     */
    fun trusted(
        wallMillis: Long,
        elapsedMillis: Long,
        bootCount: Int,
        anchor: ClockAnchor?,
        networkMillis: Long? = null,
        lastGood: ClockAnchor? = null,
    ): Boolean {
        // An independent network reading takes precedence over a manual confirmation.
        if (networkMillis != null) return abs(wallMillis - networkMillis) <= TOLERANCE_MILLIS
        return confirmedThisBoot(wallMillis, elapsedMillis, bootCount, anchor) ||
            continuesFrom(lastGood, wallMillis, elapsedMillis, bootCount)
    }

    private fun confirmedThisBoot(wallMillis: Long, elapsedMillis: Long, bootCount: Int, anchor: ClockAnchor?): Boolean {
        if (anchor == null || bootCount < 0 || anchor.bootCount != bootCount || elapsedMillis < anchor.elapsedMillis) return false
        val expected = anchor.wallMillis + elapsedMillis - anchor.elapsedMillis
        return abs(wallMillis - expected) <= TOLERANCE_MILLIS
    }

    private fun continuesFrom(last: ClockAnchor?, wallMillis: Long, elapsedMillis: Long, bootCount: Int): Boolean {
        if (last == null) return false
        val sameBoot = bootCount >= 0 && bootCount == last.bootCount
        val sinceLast = elapsedMillis - last.elapsedMillis
        // Same run (e.g. the app restarted): the wall clock must have advanced exactly with uptime.
        if ((sameBoot || bootCount < 0) && sinceLast >= 0 &&
            abs(wallMillis - (last.wallMillis + sinceLast)) <= TOLERANCE_MILLIS
        ) return true
        if (sameBoot) return false // the clock was changed during this boot
        // After a reboot: at least this boot's uptime has passed since the last good moment, and
        // the outage is plausible. A reset clock goes back; a restored-at-boot clock lags uptime.
        val gap = wallMillis - last.wallMillis
        return gap >= elapsedMillis - TOLERANCE_MILLIS && gap <= MAX_OFFLINE_GAP_MILLIS
    }
}
