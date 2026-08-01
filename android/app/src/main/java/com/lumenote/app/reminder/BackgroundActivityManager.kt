package com.lumenote.app.reminder

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/** Requests the system exemption that keeps reminder delivery reliable in Doze. */
class BackgroundActivityManager(context: Context) {
    private val appContext = context.applicationContext

    fun isAllowed(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            appContext.getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(appContext.packageName)

    /** Always returns a usable page while the onboarding dialog is visible. */
    fun requestIntent(): Intent {
        val request = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${appContext.packageName}"),
        )
        return if (request.resolveActivity(appContext.packageManager) != null) {
            request
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${appContext.packageName}"),
            )
        }
    }
}
