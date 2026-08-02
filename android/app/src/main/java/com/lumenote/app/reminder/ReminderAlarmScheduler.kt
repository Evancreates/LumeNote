package com.lumenote.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import java.time.Instant

enum class AlarmKind(val wireValue: String) {
    PRIMARY("primary"),
    NAG("nag"),
    DEADLINE("deadline");

    companion object {
        fun fromWireValue(value: String?): AlarmKind =
            entries.firstOrNull { it.wireValue == value } ?: PRIMARY
    }
}

interface ReminderAlarmScheduler {
    fun schedulePrimary(reminderId: String, at: Instant)

    fun scheduleNag(reminderId: String, at: Instant)

    fun scheduleDeadline(reminderId: String, at: Instant)

    fun cancel(reminderId: String)

    fun cancelAll(reminderIds: Iterable<String>) {
        reminderIds.forEach(::cancel)
    }

    fun canScheduleExactAlarms(): Boolean

    fun exactAlarmSettingsIntent(): Intent?
}

class AndroidAlarmScheduler(
    private val context: Context,
) : ReminderAlarmScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override fun schedulePrimary(reminderId: String, at: Instant) {
        schedule(reminderId, at, AlarmKind.PRIMARY)
    }

    override fun scheduleNag(reminderId: String, at: Instant) {
        schedule(reminderId, at, AlarmKind.NAG)
    }

    override fun scheduleDeadline(reminderId: String, at: Instant) {
        schedule(reminderId, at, AlarmKind.DEADLINE)
    }

    override fun cancel(reminderId: String) {
        AlarmKind.entries.forEach { kind ->
            val operation = pendingIntent(reminderId, kind)
            alarmManager.cancel(operation)
            operation.cancel()
        }
    }

    override fun cancelAll(reminderIds: Iterable<String>) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Clears stale/orphaned alarms too, including ones whose PendingIntent
            // token survived an older app update.
            alarmManager.cancelAll()
        } else {
            reminderIds.forEach(::cancel)
        }
    }

    override fun canScheduleExactAlarms(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    override fun exactAlarmSettingsIntent(): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExactAlarms()) {
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            null
        }

    private fun schedule(
        reminderId: String,
        at: Instant,
        kind: AlarmKind,
    ) {
        val triggerAtMillis = at.toEpochMilli().coerceAtLeast(System.currentTimeMillis() + 500L)
        val operation = pendingIntent(reminderId, kind)
        val exactRequested = canScheduleExactAlarms()
        val exactScheduled = if (exactRequested) {
            runCatching {
                if (kind == AlarmKind.PRIMARY || kind == AlarmKind.NAG) {
                    // Alarm-clock alarms are user-visible, wake from Doze, and
                    // survive removing the app process from Recents.
                    alarmManager.setAlarmClock(
                        AlarmManager.AlarmClockInfo(triggerAtMillis, showReminderIntent(reminderId)),
                        operation,
                    )
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        operation,
                    )
                }
            }.onFailure { error ->
                Log.w(LOG_TAG, "Exact alarm rejected; using an idle-safe fallback", error)
            }.isSuccess
        } else {
            false
        }
        if (!exactScheduled) {
            // A permission can change between the capability check and the API
            // call. Never lose the reminder because of that race.
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operation,
            )
        }
        Log.i(
            LOG_TAG,
            "Scheduled ${kind.wireValue} reminder $reminderId at $at " +
                "(exact=$exactScheduled)",
        )
    }

    private fun showReminderIntent(reminderId: String): PendingIntent =
        PendingIntent.getActivity(
            context,
            reminderId.hashCode(),
            Intent(context, com.lumenote.app.MainActivity::class.java).apply {
                action = com.lumenote.app.MainActivity.ACTION_OPEN_REMINDER
                data = Uri.parse("lumenote://reminder/$reminderId")
                putExtra(com.lumenote.app.MainActivity.EXTRA_REMINDER_ID, reminderId)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun pendingIntent(
        reminderId: String,
        kind: AlarmKind,
    ): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_FIRE
            addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
            data = Uri.Builder()
                .scheme("lumenote")
                .authority("alarm")
                .appendPath(reminderId)
                .appendPath(kind.wireValue)
                .build()
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(ReminderAlarmReceiver.EXTRA_ALARM_KIND, kind.wireValue)
        }
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        private const val LOG_TAG = "LumeReminder"
    }
}
