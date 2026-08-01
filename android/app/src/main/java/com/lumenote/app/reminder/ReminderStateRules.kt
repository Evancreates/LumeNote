package com.lumenote.app.reminder

import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.data.preferences.AppSettings
import java.time.Duration
import java.time.Instant

/**
 * Shared reminder-state rules used by the scheduler and the Today presentation.
 * A reminder is only "alerting" while it is actually inside its configured
 * notification window. Once that window ends without a user action, it is overdue.
 */
fun Reminder.alertWindowEndsAt(settings: AppSettings): Instant {
    val count = reminderLimit(settings)
    val interval = if (importance == ReminderImportance.IMPORTANT) {
        settings.importantNagIntervalMinutes
    } else {
        settings.normalNagIntervalMinutes
    }
    return triggerTime.plus(
        Duration.ofMinutes(maxOf(count, 1).toLong() * maxOf(interval, 1).toLong()),
    )
}

fun Reminder.reminderLimit(settings: AppSettings): Int =
    if (importance == ReminderImportance.IMPORTANT) {
        settings.importantNagCount
    } else {
        settings.normalNagCount
    }

fun Reminder.reminderIntervalMinutes(settings: AppSettings): Int =
    if (importance == ReminderImportance.IMPORTANT) {
        settings.importantNagIntervalMinutes
    } else {
        settings.normalNagIntervalMinutes
    }

/** Returns the alert ordinal that should be active at [now], including the primary alert. */
fun Reminder.deliveredAlertCountAt(settings: AppSettings, now: Instant): Int {
    if (now.isBefore(triggerTime)) return 0
    val intervalMillis = Duration.ofMinutes(reminderIntervalMinutes(settings).toLong()).toMillis()
    val elapsedIntervals = Duration.between(triggerTime, now).toMillis() / intervalMillis
    return (elapsedIntervals + 1).toInt().coerceIn(1, reminderLimit(settings))
}

/** The next scheduled retry stays anchored to the original reminder time. */
fun Reminder.nextAlertAt(settings: AppSettings, deliveredCount: Int): Instant =
    triggerTime.plus(Duration.ofMinutes(reminderIntervalMinutes(settings).toLong() * deliveredCount))

fun Reminder.dueStatusAt(settings: AppSettings, now: Instant): ReminderStatus =
    if (now.isAfter(alertWindowEndsAt(settings))) {
        ReminderStatus.OVERDUE
    } else {
        ReminderStatus.TRIGGERED
    }

fun Reminder.isAlertingAt(settings: AppSettings, now: Instant): Boolean =
    status == ReminderStatus.TRIGGERED &&
        !triggerTime.isAfter(now) &&
        !now.isAfter(alertWindowEndsAt(settings))

fun Reminder.isPastUnresolvedAt(settings: AppSettings, now: Instant): Boolean =
    status in setOf(ReminderStatus.PENDING, ReminderStatus.READY, ReminderStatus.TRIGGERED) &&
        triggerTime.isBefore(now) &&
        !isAlertingAt(settings, now)
