package com.msajed.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.os.Build
import android.util.Log
import com.msajed.tv.data.HomeScreen

/**
 * Brings the display back after a power cut.
 * NOTE: Android 10+ blocks starting activities from the background unless the app holds
 * SYSTEM_ALERT_WINDOW (granted by install-tv.ps1). Must still be tested on the real hardware.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (HomeScreen.isOurs(context)) return // the system has opened it already; a second one would lie over it
        if (Build.VERSION.SDK_INT >= 29 && !Settings.canDrawOverlays(context)) {
            Log.w("MsajedBoot", "Auto-start permission missing; open the app and complete setup")
            return
        }
        try {
            context.startActivity(
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: RuntimeException) {
            Log.e("MsajedBoot", "Firmware blocked automatic launch", e)
        }
    }
}
