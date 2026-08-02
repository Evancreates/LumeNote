package com.lumenote.app.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lumenote.app.MainActivity
import com.lumenote.app.R
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.data.preferences.AppSettings
import com.lumenote.app.data.preferences.ReminderSound

interface ReminderNotificationPublisher {
    fun createChannels()

    fun publish(
        reminder: Reminder,
        settings: AppSettings,
        isDeadline: Boolean = false,
        showFullScreen: Boolean = false,
    )

    fun dismiss(reminderId: String)

    fun dismissAll()
}

class AndroidReminderNotificationPublisher(
    private val context: Context,
) : ReminderNotificationPublisher {
    private val manager = NotificationManagerCompat.from(context)

    override fun createChannels() {
        val systemManager = context.getSystemService(NotificationManager::class.java)
        ReminderSound.entries.forEach { sound ->
            listOf(false, true).forEach { vibrationEnabled ->
                val channel = NotificationChannel(
                    reminderChannelId(sound, vibrationEnabled),
                    context.getString(R.string.notification_channel_name, soundLabel(sound)),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.notification_channel_description)
                    enableVibration(vibrationEnabled)
                    vibrationPattern = if (vibrationEnabled) {
                        longArrayOf(0L, 240L, 120L, 240L)
                    } else {
                        null
                    }
                    setShowBadge(true)
                    enableLights(true)
                    lightColor = ContextCompat.getColor(
                        context,
                        R.color.lumenote_notification_green,
                    )
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        // Expose the channel to Android's bubbles controls. The
                        // user still owns the final system-level bubbles choice.
                        setAllowBubbles(true)
                    }
                    setSound(soundUri(sound), soundUri(sound)?.let { audioAttributes(sound) })
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                systemManager.createNotificationChannel(channel)
            }
        }
    }

    @SuppressLint("MissingPermission") // canPostNotifications() checks POST_NOTIFICATIONS first.
    override fun publish(
        reminder: Reminder,
        settings: AppSettings,
        isDeadline: Boolean,
        showFullScreen: Boolean,
    ) {
        if (!settings.notificationsEnabled) {
            Log.w(LOG_TAG, "Notification skipped: reminders are disabled")
            return
        }
        if (!canPostNotifications()) {
            Log.w(LOG_TAG, "Notification skipped: POST_NOTIFICATIONS is not granted")
            return
        }

        val effectiveSound = settings.sound

        val contentIntent = PendingIntent.getActivity(
            context,
            reminder.id.hashCode(),
            reminderActivityIntent(reminder),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        runCatching {
            NotificationCompat.Builder(
                context,
                reminderChannelId(effectiveSound, settings.vibrationEnabled),
            )
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.lumenote_notification_green))
                .setContentTitle(
                    if (isDeadline) {
                        context.getString(
                            R.string.notification_deadline_title,
                            reminder.title.ifBlank { reminder.rawText },
                        )
                    } else {
                        reminder.title.ifBlank { reminder.rawText }
                    },
                )
                .setContentText(reminder.title.ifBlank { reminder.rawText })
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        reminder.title.ifBlank { reminder.rawText },
                    ),
                )
                .setContentIntent(contentIntent)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setWhen(reminder.triggerTime.toEpochMilli())
                .setShowWhen(true)
                .setLocalOnly(true)
                .setAutoCancel(false)
                .setOngoing(reminder.status == com.lumenote.app.core.model.ReminderStatus.TRIGGERED)
                .addAction(notificationAction(reminder.id, ACTION_COMPLETE, R.drawable.ic_done, R.string.action_complete))
                .addAction(notificationAction(reminder.id, ACTION_SNOOZE, R.drawable.ic_snooze, R.string.action_snooze))
                .addAction(notificationAction(reminder.id, ACTION_STOP, R.drawable.ic_stop, R.string.action_stop))
                .apply {
                    if (showFullScreen && canUseFullScreenIntent()) {
                        setFullScreenIntent(contentIntent, true)
                    }
                }
                .build()
                .also { notification ->
                    manager.notify(notificationId(reminder.id), notification)
                }
        }.onSuccess {
            Log.i(
                LOG_TAG,
                "Notification posted for ${reminder.id} on " +
                    "${reminderChannelId(effectiveSound, settings.vibrationEnabled)} " +
                    "(fullScreen=$showFullScreen)",
            )
        }.onFailure { error ->
            // Notification construction must never terminate the reminder
            // receiver or the foreground app process.
            Log.e(LOG_TAG, "Notification post failed for ${reminder.id}", error)
        }
    }

    override fun dismiss(reminderId: String) {
        manager.cancel(notificationId(reminderId))
    }

    override fun dismissAll() {
        manager.cancelAll()
    }

    private fun notificationAction(
        reminderId: String,
        action: String,
        icon: Int,
        title: Int,
    ): NotificationCompat.Action {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("lumenote://notification/$action/$reminderId")
            putExtra(ReminderActionReceiver.EXTRA_REMINDER_ID, reminderId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Action.Builder(icon, context.getString(title), pendingIntent).build()
    }

    private fun reminderActivityIntent(reminder: Reminder): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_REMINDER
            data = Uri.parse("lumenote://reminder/${reminder.id}")
            putExtra(MainActivity.EXTRA_REMINDER_ID, reminder.id)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    private fun canPostNotifications(): Boolean =
        manager.areNotificationsEnabled() &&
            (android.os.Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED)

    private fun soundLabel(sound: ReminderSound): String = context.getString(
        when (sound) {
            ReminderSound.SYSTEM_NOTIFICATION -> R.string.sound_system_notification
            ReminderSound.SYSTEM_RINGTONE -> R.string.sound_system_ringtone
            ReminderSound.SYSTEM_ALARM -> R.string.sound_system_alarm
            ReminderSound.SILENT -> R.string.sound_silent
        },
    )

    private fun soundUri(sound: ReminderSound): Uri? = when (sound) {
        ReminderSound.SYSTEM_NOTIFICATION -> android.provider.Settings.System.DEFAULT_NOTIFICATION_URI
        ReminderSound.SYSTEM_RINGTONE -> android.provider.Settings.System.DEFAULT_RINGTONE_URI
        ReminderSound.SYSTEM_ALARM -> android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI
        ReminderSound.SILENT -> null
    }

    private fun canUseFullScreenIntent(): Boolean =
        android.os.Build.VERSION.SDK_INT < 34 ||
            context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    private fun notificationId(reminderId: String): Int = reminderId.hashCode()

    companion object {
        private const val LOG_TAG = "LumeReminder"
        const val ACTION_COMPLETE = "com.lumenote.app.action.COMPLETE"
        const val ACTION_SNOOZE = "com.lumenote.app.action.SNOOZE"
        const val ACTION_STOP = "com.lumenote.app.action.STOP"

    }

    private fun audioAttributes(sound: ReminderSound): AudioAttributes =
        AudioAttributes.Builder()
            // Every non-silent LumeNote alert represents a user-scheduled
            // alarm. USAGE_ALARM keeps it on the OEMs' time-critical audio path
            // instead of treating it as ordinary background messaging.
            .setUsage(
                if (sound == ReminderSound.SILENT) {
                    AudioAttributes.USAGE_UNKNOWN
                } else {
                    AudioAttributes.USAGE_ALARM
                },
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
}

// Sound and vibration are immutable after Android creates a notification
// channel, so each user-selectable combination receives a stable channel. Keep
// this visible to the permission checker so it can open the exact channel that
// will deliver the user's configured reminder.
internal fun reminderChannelId(sound: ReminderSound, vibrationEnabled: Boolean): String =
    "lumenote_reminders_v7_${sound.wireValue}_${if (vibrationEnabled) "vibrate" else "quiet"}"
