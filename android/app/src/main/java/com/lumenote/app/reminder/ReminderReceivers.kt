package com.lumenote.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import com.lumenote.app.LumeNoteApplication
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val app = context.applicationContext as LumeNoteApplication
        val pendingResult = goAsync()
        val wakeLock = context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "LumeNote:ReminderAlarm")
            .apply {
                setReferenceCounted(false)
                acquire(30_000L)
            }
        app.applicationScope.launch {
            try {
                app.container.reminderCoordinator.onAlarm(
                    reminderId = reminderId,
                    kind = AlarmKind.fromWireValue(intent.getStringExtra(EXTRA_ALARM_KIND)),
                )
            } catch (error: Throwable) {
                Log.e(LOG_TAG, "Reminder alarm failed for $reminderId", error)
            } finally {
                if (wakeLock.isHeld) wakeLock.release()
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.lumenote.app.action.FIRE_REMINDER"
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_ALARM_KIND = "alarm_kind"
        private const val LOG_TAG = "LumeReminder"
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val app = context.applicationContext as LumeNoteApplication
        val pendingResult = goAsync()
        app.applicationScope.launch {
            try {
                when (intent.action) {
                    AndroidReminderNotificationPublisher.ACTION_COMPLETE ->
                        app.container.reminderCoordinator.complete(reminderId)
                    AndroidReminderNotificationPublisher.ACTION_SNOOZE ->
                        app.container.reminderCoordinator.snooze(reminderId)
                    AndroidReminderNotificationPublisher.ACTION_STOP ->
                        app.container.reminderCoordinator.stop(reminderId)
                }
            } catch (error: Throwable) {
                Log.e(LOG_TAG, "Reminder action failed for $reminderId", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_REMINDER_ID = "reminder_id"
        private const val LOG_TAG = "LumeReminder"
    }
}

class DeviceEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in SUPPORTED_ACTIONS) return
        val app = context.applicationContext as LumeNoteApplication
        val pendingResult = goAsync()
        app.applicationScope.launch {
            try {
                Log.i(TAG, "Restoring reminder alarms after ${intent.action}")
                // Rebuild alarms after reboot, time changes, or an app update without
                // flooding the notification shade with every historical reminder.
                app.container.reminderCoordinator.restoreSchedules(
                    publishExistingNotifications = false,
                )
                Log.i(TAG, "Reminder alarm restore completed after ${intent.action}")
            } catch (error: Throwable) {
                Log.e(TAG, "Reminder alarm restore failed after ${intent.action}", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_USER_UNLOCKED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            ACTION_QUICKBOOT_POWERON,
            ACTION_HTC_QUICKBOOT_POWERON,
            ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
        private const val TAG = "LumeReminder"
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }
}
