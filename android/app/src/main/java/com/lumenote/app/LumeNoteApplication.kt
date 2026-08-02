package com.lumenote.app

import android.app.Application
import com.lumenote.app.analytics.InstallAnalyticsReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LumeNoteApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationPublisher.createChannels()
        container.updateNotificationPublisher.createChannel()
        if (!BuildConfig.DEBUG) {
            // Keep one lightweight persisted HTTPS check so a newer release can
            // still be discovered after the app is swiped away or the phone
            // reboots. This job never participates in reminder delivery.
            container.updateCheckScheduler.schedule()
            applicationScope.launch {
                // Anonymous install health only: a random app-instance UUID,
                // version, and at-most-daily last-seen heartbeat. Reporting is
                // best-effort and never blocks reminders or application start.
                InstallAnalyticsReporter(this@LumeNoteApplication).reportIfDue()
            }
        }
        applicationScope.launch {
            // AlarmManager already keeps future alarms while the app process is gone.
            // Restore their schedule on launch, but do not re-post every historical
            // active/overdue notification at once. Existing notifications remain in
            // the system tray and future nag alarms continue normally.
            container.reminderCoordinator.restoreSchedules(
                publishExistingNotifications = false,
            )
        }
    }
}
