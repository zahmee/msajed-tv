package com.msajed.tv.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed interface DetectResult {
    data class Found(val latitude: Double, val longitude: Double) : DetectResult
    data object NoPermission : DetectResult
    data object LocationOff : DetectResult
    /** No fix — TV boxes have no GPS, so this usually means no internet for Wi-Fi location. */
    data object Unavailable : DetectResult
}

/**
 * One-shot coarse location for setup. Works when the device can estimate its position
 * (Wi-Fi location over the internet); offline mosques enter coordinates or pick a city instead.
 */
object LocationDetector {
    private const val RECENT_NANOS = 10 * 60 * 1_000_000_000L

    /** [mayHaveMoved]: a phone travels, so an old position could be of another town. */
    suspend fun detect(context: Context, mayHaveMoved: Boolean = false): DetectResult {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (granted != PackageManager.PERMISSION_GRANTED) return DetectResult.NoPermission
        val lm = context.getSystemService(LocationManager::class.java) ?: return DetectResult.Unavailable
        if (!LocationManagerCompat.isLocationEnabled(lm)) return DetectResult.LocationOff

        return try {
            // A TV doesn't move: a fix the system already holds (e.g. from boot) is as good as a
            // new one, and instant. On the Chromecast fresh requests returned nothing for 20 s.
            val known = lastKnown(lm)?.takeIf { !mayHaveMoved || SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos < RECENT_NANOS }
            val fix = known ?: withTimeoutOrNull(15_000) {
                val provider = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    lm.isProviderEnabled(LocationManager.FUSED_PROVIDER)
                ) LocationManager.FUSED_PROVIDER else LocationManager.NETWORK_PROVIDER
                currentLocation(context, lm, provider)
            } ?: lastKnown(lm) // another app may have obtained one meanwhile
            fix?.let { DetectResult.Found(it.latitude, it.longitude) } ?: DetectResult.Unavailable
        } catch (_: SecurityException) {
            DetectResult.NoPermission // revoked meanwhile
        } catch (_: IllegalArgumentException) {
            DetectResult.Unavailable // provider missing on this device
        }
    }

    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    private fun lastKnown(lm: LocationManager): Location? =
        lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }

    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    private suspend fun currentLocation(context: Context, lm: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                lm, provider, signal, ContextCompat.getMainExecutor(context),
            ) { cont.resume(it) }
        }
}
