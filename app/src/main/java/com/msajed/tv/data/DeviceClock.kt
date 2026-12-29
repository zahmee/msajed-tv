package com.msajed.tv.data

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import com.msajed.tv.domain.ClockAnchor
import com.msajed.tv.domain.ClockTrust
import java.time.DateTimeException

/** Uses only Android's existing network-time cache; no internet permission or request needed. */
class DeviceClock(context: Context) {
    private val bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    private var sampledAt = -60_000L
    private var networkAtSample: Long? = null
    private var sessionAnchor: ClockAnchor? = null

    fun anchor() = ClockAnchor(System.currentTimeMillis(), SystemClock.elapsedRealtime(), bootCount)
    fun confirmForSession(anchor: ClockAnchor) { sessionAnchor = anchor }

    fun trusted(saved: ClockAnchor?, lastGood: ClockAnchor? = null): Boolean {
        val elapsed = SystemClock.elapsedRealtime()
        if (elapsed - sampledAt >= 60_000) {
            networkAtSample = if (Build.VERSION.SDK_INT >= 33) {
                try { SystemClock.currentNetworkTimeClock().millis() } catch (_: DateTimeException) { null }
            } else null
            sampledAt = elapsed
        }
        val network = networkAtSample?.plus(elapsed - sampledAt)
        // On unusual firmware without BOOT_COUNT, trust only this process's explicit confirmation.
        val anchor = sessionAnchor ?: saved
        return ClockTrust.trusted(System.currentTimeMillis(), elapsed,
            if (bootCount < 0 && sessionAnchor != null) 0 else bootCount,
            if (bootCount < 0 && sessionAnchor != null) anchor?.copy(bootCount = 0) else anchor, network,
            // Same remap as the anchor, so continuity within this boot still holds.
            if (bootCount < 0 && sessionAnchor != null) lastGood?.copy(bootCount = 0) else lastGood)
    }
}
