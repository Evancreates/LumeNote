package com.lumenote.app.reminder

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.StringRes
import com.lumenote.app.R
import java.util.Locale

enum class OemFamily {
    HUAWEI,
    HONOR,
    XIAOMI,
    VIVO,
    OPLUS,
    MEIZU,
    SAMSUNG,
    OTHER;

    companion object {
        fun detect(manufacturer: String?, brand: String?): OemFamily {
            val values = listOf(manufacturer, brand)
                .map { it.orEmpty().lowercase(Locale.ROOT) }
            return when {
                values.any { "honor" in it } -> HONOR
                values.any { "huawei" in it } -> HUAWEI
                values.any {
                    listOf("xiaomi", "redmi", "poco", "blackshark").any(it::contains)
                } -> XIAOMI
                values.any { "vivo" in it || "iqoo" in it } -> VIVO
                values.any {
                    listOf("oppo", "oplus", "realme", "oneplus").any(it::contains)
                } -> OPLUS
                values.any { "meizu" in it } -> MEIZU
                values.any { "samsung" in it } -> SAMSUNG
                else -> OTHER
            }
        }
    }
}

/** Opens the closest available vendor page for startup/background protection. */
class OemStartupManager(context: Context) {
    private val appContext = context.applicationContext
    val family: OemFamily = OemFamily.detect(Build.MANUFACTURER, Build.BRAND)

    fun needsManualStartupSetup(): Boolean = family in setOf(
        OemFamily.HUAWEI,
        OemFamily.HONOR,
        OemFamily.XIAOMI,
        OemFamily.VIVO,
        OemFamily.OPLUS,
        OemFamily.MEIZU,
    )

    @get:StringRes
    val setupMessageResource: Int
        get() = when (family) {
            OemFamily.HUAWEI -> R.string.oem_startup_message_huawei
            OemFamily.HONOR -> R.string.oem_startup_message_honor
            OemFamily.XIAOMI -> R.string.oem_startup_message_xiaomi
            OemFamily.VIVO -> R.string.oem_startup_message_vivo
            OemFamily.OPLUS -> R.string.oem_startup_message_oplus
            OemFamily.MEIZU -> R.string.oem_startup_message_meizu
            OemFamily.SAMSUNG -> R.string.oem_startup_message_samsung
            OemFamily.OTHER -> R.string.oem_startup_message
        }

    /**
     * Vendor activities are private and move between firmware releases. Try
     * known per-app/startup pages first, and always retain a public fallback.
     */
    fun settingsIntent(): Intent = candidateIntents()
        .firstOrNull(::isAvailable)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ?: appDetailsIntent()

    internal fun candidateComponents(): List<ComponentName> = when (family) {
        OemFamily.XIAOMI -> listOf(
            component(
                "com.miui.securitycenter",
                "com.miui.appmanager.ApplicationsDetailsActivity",
            ),
            component(
                "com.miui.securitycenter",
                "com.miui.permcenter.permissions.PermissionsEditorActivity",
            ),
            component(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            ),
        )
        OemFamily.HUAWEI -> listOf(
            component(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            ),
            component(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.optimize.process.ProtectActivity",
            ),
        )
        OemFamily.HONOR -> listOf(
            component(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            ),
            component(
                "com.hihonor.systemmanager",
                "com.hihonor.systemmanager.optimize.process.ProtectActivity",
            ),
        )
        OemFamily.VIVO -> listOf(
            component(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity",
            ),
            component(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            ),
            component(
                "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager",
            ),
        )
        OemFamily.OPLUS -> listOf(
            component(
                "com.oplus.safecenter",
                "com.oplus.safecenter.permission.startup.StartupAppListActivity",
            ),
            component(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            ),
            component(
                "com.oppo.safe",
                "com.oppo.safe.permission.startup.StartupAppListActivity",
            ),
        )
        OemFamily.MEIZU -> listOf(
            component("com.meizu.safe", "com.meizu.safe.permission.SmartBGActivity"),
        )
        OemFamily.SAMSUNG -> emptyList()
        OemFamily.OTHER -> emptyList()
    }

    private fun candidateIntents(): List<Intent> = candidateComponents().map { target ->
        Intent().apply {
            component = target
            putExtra("package_name", appContext.packageName)
            putExtra("packageName", appContext.packageName)
            putExtra("packagename", appContext.packageName)
            putExtra("extra_pkgname", appContext.packageName)
            data = Uri.parse("package:${appContext.packageName}")
        }
    } + appDetailsIntent()

    private fun isAvailable(intent: Intent): Boolean = runCatching {
        val target = intent.component
        if (target != null) {
            val info = appContext.packageManager.getActivityInfo(target, 0)
            info.exported && info.enabled && info.applicationInfo.enabled
        } else {
            intent.resolveActivity(appContext.packageManager) != null
        }
    }.getOrDefault(false)

    private fun appDetailsIntent(): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${appContext.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private companion object {
        fun component(packageName: String, className: String) =
            ComponentName(packageName, className)
    }
}
