package com.lumenote.app.reminder

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.util.Locale

/**
 * OEMs do not expose a stable public intent for auto-start. Their private
 * components frequently change by model and firmware, so the only dependable
 * direct link is this app's own system-details page.
 */
class OemStartupManager(context: Context) {
    private val appContext = context.applicationContext
    private val manufacturer = Build.MANUFACTURER.lowercase(Locale.ROOT)

    fun needsManualStartupSetup(): Boolean = manufacturer in RESTRICTIVE_OEMS

    fun settingsIntent(): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${appContext.packageName}"),
    )

    private companion object {
        val RESTRICTIVE_OEMS = setOf(
            "xiaomi", "redmi", "huawei", "honor", "oppo", "realme", "oneplus", "vivo", "iqoo",
        )
    }
}
