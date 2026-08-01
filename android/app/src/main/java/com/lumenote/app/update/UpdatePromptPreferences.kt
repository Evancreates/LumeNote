package com.lumenote.app.update

import android.content.Context

/** Stores the dismissed launch-prompt version only; it never touches user data. */
class UpdatePromptPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "lumenote_update_prompt",
        Context.MODE_PRIVATE,
    )

    fun dismissedVersionCode(): Int = preferences.getInt(KEY_DISMISSED_VERSION, 0)

    fun dismiss(versionCode: Int) {
        preferences.edit().putInt(KEY_DISMISSED_VERSION, versionCode).apply()
    }

    private companion object {
        const val KEY_DISMISSED_VERSION = "dismissed_version_code"
    }
}
