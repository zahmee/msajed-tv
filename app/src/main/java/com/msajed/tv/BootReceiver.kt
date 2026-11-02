package com.msajed.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Brings the display back after a power cut.
 * NOTE: Android 10+ blocks starting activities from the background unless the app holds
 * SYSTEM_ALERT_WINDOW (granted by install-tv.ps1). Must still be tested on the real hardware.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        context.startActivity(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
