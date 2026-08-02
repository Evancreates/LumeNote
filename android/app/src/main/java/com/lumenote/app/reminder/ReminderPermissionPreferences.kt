package com.lumenote.app.reminder

import android.content.Context
import androidx.core.content.edit

/** Small, non-sensitive flags used to avoid repeating system permission education. */
class ReminderPermissionPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    var notificationPermissionRequested: Boolean
        get() = preferences.getBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, false)
        set(value) {
            preferences.edit { putBoolean(KEY_NOTIFICATION_PERMISSION_REQUESTED, value) }
        }

    var backgroundProtectionConfirmed: Boolean
        get() = preferences.getBoolean(KEY_BACKGROUND_PROTECTION_CONFIRMED, false)
        set(value) {
            preferences.edit { putBoolean(KEY_BACKGROUND_PROTECTION_CONFIRMED, value) }
        }

    var initialPermissionGuideCompleted: Boolean
        get() = preferences.getBoolean(KEY_INITIAL_PERMISSION_GUIDE_COMPLETED, false)
        set(value) {
            preferences.edit { putBoolean(KEY_INITIAL_PERMISSION_GUIDE_COMPLETED, value) }
        }

    private companion object {
        // Keep the 1.0.27 keys so an upgrade never repeats a step the user already completed.
        const val PREFERENCES_NAME = "lumenote_reminder_setup"
        const val KEY_NOTIFICATION_PERMISSION_REQUESTED = "notification_permission_requested"
        const val KEY_BACKGROUND_PROTECTION_CONFIRMED = "oem_startup_protection_confirmed"
        const val KEY_INITIAL_PERMISSION_GUIDE_COMPLETED = "initial_permission_guide_completed"
    }
}
