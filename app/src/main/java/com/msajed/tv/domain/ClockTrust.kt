package com.msajed.tv.domain

import kotlin.math.abs

/** Confirmations are valid only during the same device boot and without a wall-clock jump. */
data class ClockAnchor(val wallMillis: Long, val elapsedMillis: Long, val bootCount: Int)

object ClockTrust {
    const val TOLERANCE_MILLIS = 60_000L

    fun trusted(wallMillis: Long, elapsedMillis: Long, bootCount: Int, anchor: ClockAnchor?, networkMillis: Long? = null): Boolean {
        // An independent network reading takes precedence over a manual confirmation.
        if (networkMillis != null) return abs(wallMillis - networkMillis) <= TOLERANCE_MILLIS
        if (anchor == null || bootCount < 0 || anchor.bootCount != bootCount || elapsedMillis < anchor.elapsedMillis) return false
        val expected = anchor.wallMillis + elapsedMillis - anchor.elapsedMillis
        return abs(wallMillis - expected) <= TOLERANCE_MILLIS
    }
}
