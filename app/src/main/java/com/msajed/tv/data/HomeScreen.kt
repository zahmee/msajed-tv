package com.msajed.tv.data

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/**
 * The app as the home screen of the device: it then opens by itself after a power cut, and the HOME button
 * returns to it. Off until chosen, so that no device asks which home screen to use after an install.
 * Google TV keeps its own home screen whatever the user chooses, see [isLocked].
 */
object HomeScreen {
    private fun alias(context: Context) = ComponentName(context, "com.msajed.tv.HomeScreenActivity")
    private val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

    /** What the device really does, not what was asked for. */
    fun isOurs(context: Context): Boolean =
        context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == context.packageName

    /** The system's home screen claims a priority that only system apps get: choosing another one would change nothing. */
    fun isLocked(context: Context): Boolean =
        context.packageManager.queryIntentActivities(home, PackageManager.MATCH_DEFAULT_ONLY).any { it.priority > 0 }

    fun offer(context: Context, on: Boolean) = context.packageManager.setComponentEnabledSetting(
        alias(context),
        if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
        PackageManager.DONT_KILL_APP,
    )

    /** The system's own question; after it, ask [isOurs]. */
    fun chooser(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= 29) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles?.isRoleAvailable(RoleManager.ROLE_HOME) == true) return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }
}
