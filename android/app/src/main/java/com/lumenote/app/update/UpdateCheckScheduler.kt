package com.lumenote.app.update

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lumenote.app.LumeNoteApplication
import com.lumenote.app.MainActivity
import com.lumenote.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Schedules a lightweight daily HTTPS manifest check for direct-distribution builds. */
class UpdateCheckScheduler(private val context: Context) {
    fun schedule() {
        val jobScheduler = context.getSystemService(JobScheduler::class.java) ?: return
        val job = JobInfo.Builder(
            JOB_ID,
            ComponentName(context, AppUpdateCheckJobService::class.java),
        )
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
            .setPeriodic(CHECK_INTERVAL_MILLIS, CHECK_FLEX_MILLIS)
            .build()
        jobScheduler.schedule(job)
    }

    fun cancel() {
        context.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID)
    }

    private companion object {
        const val JOB_ID = 4_105
        const val CHECK_INTERVAL_MILLIS = 24L * 60L * 60L * 1_000L
        const val CHECK_FLEX_MILLIS = 6L * 60L * 60L * 1_000L
    }
}

class AppUpdateCheckJobService : JobService() {
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        runningJob = CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val application = application as LumeNoteApplication
                application.container.appUpdateManager.checkForUpdate()?.let(
                    application.container.updateNotificationPublisher::notifyIfNew,
                )
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        runningJob?.cancel()
        return true
    }
}

/** Posts one user-visible notification per newly discovered signed release. */
class UpdateNotificationPublisher(private val context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.update_notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.update_notification_channel_description)
            }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    @SuppressLint("MissingPermission") // canPostNotifications() checks POST_NOTIFICATIONS first.
    fun notifyIfNew(update: AppUpdateInfo) {
        if (!canPostNotifications()) return
        if (update.versionCode <= preferences.getInt(LAST_NOTIFIED_VERSION_CODE, 0)) return

        val updateIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_UPDATE
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            updateIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val detail = update.releaseNotes?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.update_notification_text)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(context.getString(R.string.update_notification_title, update.versionName))
            .setContentText(detail)
            .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(
                0,
                context.getString(R.string.update_notification_action),
                pendingIntent,
            )
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        preferences.edit().putInt(LAST_NOTIFIED_VERSION_CODE, update.versionCode).apply()
    }

    private fun canPostNotifications(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val CHANNEL_ID = "lumenote_updates"
        const val NOTIFICATION_ID = 4_106
        const val PREFERENCES_NAME = "lumenote_update_notifications"
        const val LAST_NOTIFIED_VERSION_CODE = "last_notified_version_code"
    }
}
