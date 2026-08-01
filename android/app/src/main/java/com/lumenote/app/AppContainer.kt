package com.lumenote.app

import android.content.Context
import com.lumenote.app.core.time.LumeClock
import com.lumenote.app.core.time.SystemLumeClock
import com.lumenote.app.data.ReminderRepository
import com.lumenote.app.data.RoomReminderRepository
import com.lumenote.app.data.local.LumeNoteDatabase
import com.lumenote.app.data.preferences.AppSettingsRepository
import com.lumenote.app.data.preferences.DataStoreAppSettingsRepository
import com.lumenote.app.reminder.AndroidAlarmScheduler
import com.lumenote.app.reminder.AndroidReminderNotificationPublisher
import com.lumenote.app.reminder.ReminderAlarmScheduler
import com.lumenote.app.reminder.ReminderCoordinator
import com.lumenote.app.reminder.ReminderNotificationPublisher
import com.lumenote.app.update.AppUpdateManager
import com.lumenote.app.update.UpdateCheckScheduler
import com.lumenote.app.update.UpdateNotificationPublisher
import com.lumenote.app.update.UpdatePromptPreferences

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database by lazy { LumeNoteDatabase.create(appContext) }

    val clock: LumeClock = SystemLumeClock

    val reminderRepository: ReminderRepository by lazy {
        RoomReminderRepository(database.reminderDao())
    }

    val settingsRepository: AppSettingsRepository by lazy {
        DataStoreAppSettingsRepository(appContext)
    }

    val alarmScheduler: ReminderAlarmScheduler by lazy {
        AndroidAlarmScheduler(appContext)
    }

    val notificationPublisher: ReminderNotificationPublisher by lazy {
        AndroidReminderNotificationPublisher(appContext)
    }

    val appUpdateManager: AppUpdateManager by lazy {
        AppUpdateManager(
            context = appContext,
            manifestUrl = BuildConfig.UPDATE_MANIFEST_URL,
            currentVersionCode = BuildConfig.VERSION_CODE,
        )
    }

    val updateNotificationPublisher: UpdateNotificationPublisher by lazy {
        UpdateNotificationPublisher(appContext)
    }

    val updatePromptPreferences: UpdatePromptPreferences by lazy {
        UpdatePromptPreferences(appContext)
    }

    val updateCheckScheduler: UpdateCheckScheduler by lazy {
        UpdateCheckScheduler(appContext)
    }

    val reminderCoordinator: ReminderCoordinator by lazy {
        ReminderCoordinator(
            reminderRepository = reminderRepository,
            settingsRepository = settingsRepository,
            alarmScheduler = alarmScheduler,
            notificationPublisher = notificationPublisher,
            clock = clock,
        )
    }

}
