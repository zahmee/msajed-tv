package com.msajed.tv.data

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration

/** Whether this device gets the phone screens or the display of the mosque. */
object DeviceKind {
    fun isHandheld(context: Context): Boolean {
        val config = context.resources.configuration
        val features = context.packageManager
        return isHandheld(
            television = config.uiMode and Configuration.UI_MODE_TYPE_MASK == Configuration.UI_MODE_TYPE_TELEVISION ||
                features.hasSystemFeature(PackageManager.FEATURE_LEANBACK),
            // From the panels that are really there. Many TV boxes claim the touchscreen feature without having one.
            touch = config.touchscreen == Configuration.TOUCHSCREEN_FINGER,
            computer = features.hasSystemFeature(PackageManager.FEATURE_PC),
        )
    }

    /** A box without the TV software and without touch is still a display: that is how the cheap ones are. */
    fun isHandheld(television: Boolean, touch: Boolean, computer: Boolean): Boolean = !television && (touch || computer)
}
