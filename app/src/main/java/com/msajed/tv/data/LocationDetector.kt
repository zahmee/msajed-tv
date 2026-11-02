package com.msajed.tv.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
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

    suspend fun detect(context: Context): DetectResult {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (granted != PackageManager.PERMISSION_GRANTED) return DetectResult.NoPermission
        val lm = context.getSystemService(LocationManager::class.java) ?: return DetectResult.Unavailable
        if (!LocationManagerCompat.isLocationEnabled(lm)) return DetectResult.LocationOff

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.filter { lm.isProviderEnabled(it) }
        for (provider in providers) {
            val fix = withTimeoutOrNull(20_000) { currentLocation(context, lm, provider) }
            if (fix != null) return DetectResult.Found(fix.latitude, fix.longitude)
        }
        // Last resort: a recent fix obtained by any app.
        val last = lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
        return last?.let { DetectResult.Found(it.latitude, it.longitude) } ?: DetectResult.Unavailable
    }

    @RequiresPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
    private suspend fun currentLocation(context: Context, lm: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                LocationManagerCompat.getCurrentLocation(
                    lm, provider, signal, ContextCompat.getMainExecutor(context),
                ) { cont.resume(it) }
            } catch (_: SecurityException) {
                cont.resume(null) // permission revoked meanwhile
            }
        }
}
