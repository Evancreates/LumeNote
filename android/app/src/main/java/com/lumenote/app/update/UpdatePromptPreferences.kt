package com.lumenote.app.update

import android.content.Context

internal data class DismissedUpdatePrompt(
    val versionCode: Int,
    val dismissedAtEpochMillis: Long,
)

internal const val UPDATE_PROMPT_REPEAT_INTERVAL_MILLIS = 24L * 60L * 60L * 1_000L
internal const val AUTOMATIC_UPDATE_CHECK_INTERVAL_MILLIS = 15L * 60L * 1_000L

internal fun shouldShowUpdatePrompt(
    updateVersionCode: Int,
    dismissal: DismissedUpdatePrompt?,
    nowEpochMillis: Long,
    repeatIntervalMillis: Long = UPDATE_PROMPT_REPEAT_INTERVAL_MILLIS,
): Boolean {
    if (dismissal == null || dismissal.versionCode != updateVersionCode) return true
    if (dismissal.dismissedAtEpochMillis <= 0L) return true
    val elapsed = nowEpochMillis - dismissal.dismissedAtEpochMillis
    return elapsed < 0L || elapsed >= repeatIntervalMillis
}

internal fun isAutomaticUpdateCheckDue(
    lastCheckElapsedRealtime: Long?,
    nowElapsedRealtime: Long,
    minimumIntervalMillis: Long = AUTOMATIC_UPDATE_CHECK_INTERVAL_MILLIS,
): Boolean = lastCheckElapsedRealtime == null ||
    nowElapsedRealtime < lastCheckElapsedRealtime ||
    nowElapsedRealtime - lastCheckElapsedRealtime >= minimumIntervalMillis

/** Stores prompt dismissal time so an ignored release can be offered again later. */
class UpdatePromptPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "lumenote_update_prompt",
        Context.MODE_PRIVATE,
    )

    internal fun dismissal(): DismissedUpdatePrompt? {
        val versionCode = preferences.getInt(KEY_DISMISSED_VERSION, 0)
        if (versionCode <= 0) return null
        return DismissedUpdatePrompt(
            versionCode = versionCode,
            dismissedAtEpochMillis = preferences.getLong(KEY_DISMISSED_AT, 0L),
        )
    }

    fun dismiss(versionCode: Int, nowEpochMillis: Long = System.currentTimeMillis()) {
        preferences.edit()
            .putInt(KEY_DISMISSED_VERSION, versionCode)
            .putLong(KEY_DISMISSED_AT, nowEpochMillis)
            .apply()
    }

    private companion object {
        const val KEY_DISMISSED_VERSION = "dismissed_version_code"
        const val KEY_DISMISSED_AT = "dismissed_at_epoch_millis"
    }
}
