package com.lumenote.app.reminder

import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.core.time.LumeClock
import com.lumenote.app.core.time.RecurrenceCalculator
import com.lumenote.app.data.ReminderRepository
import com.lumenote.app.data.preferences.AppSettings
import com.lumenote.app.data.preferences.AppSettingsRepository
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ReminderCoordinator(
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: AppSettingsRepository,
    private val alarmScheduler: ReminderAlarmScheduler,
    private val notificationPublisher: ReminderNotificationPublisher,
    private val clock: LumeClock,
) {
    private val restoreMutex = Mutex()

    suspend fun save(reminder: Reminder) {
        val now = clock.now()
        val normalized = reminder.copy(
            status = if (reminder.triggerTime.isAfter(now)) {
                ReminderStatus.PENDING
            } else {
                ReminderStatus.OVERDUE
            },
            updatedAt = now,
            acknowledgedAt = null,
            completedAt = null,
        )
        reminderRepository.save(normalized)
        scheduleOrPublish(normalized, settingsRepository.settings.first())
    }

    suspend fun complete(reminderId: String) {
        val reminder = reminderRepository.findById(reminderId) ?: return
        if (!reminder.isOpen) return
        val now = clock.now()
        val completed = reminder.copy(
            status = ReminderStatus.COMPLETED,
            updatedAt = now,
            completedAt = now,
        )
        val next = RecurrenceCalculator.nextOccurrence(reminder, now, clock.zoneId())
        if (next == null) {
            reminderRepository.save(completed)
        } else {
            reminderRepository.replaceOccurrence(completed, next)
        }
        alarmScheduler.cancel(reminderId)
        notificationPublisher.dismiss(reminderId)
        if (next != null) scheduleOrPublish(next, settingsRepository.settings.first())
    }

    suspend fun snooze(reminderId: String) {
        val reminder = reminderRepository.findById(reminderId) ?: return
        if (!reminder.isOpen) return
        val settings = settingsRepository.settings.first()
        val now = clock.now()
        val snoozed = reminder.copy(
            triggerTime = now.plus(Duration.ofMinutes(settings.snoozeMinutes.toLong())),
            status = ReminderStatus.PENDING,
            nagCount = 0,
            updatedAt = now,
            acknowledgedAt = null,
        )
        reminderRepository.save(snoozed)
        notificationPublisher.dismiss(reminderId)
        scheduleOrPublish(snoozed, settings)
    }

    suspend fun stop(reminderId: String) {
        val reminder = reminderRepository.findById(reminderId) ?: return
        if (!reminder.isOpen) return
        val now = clock.now()
        reminderRepository.save(
            reminder.copy(
                status = ReminderStatus.ACKNOWLEDGED,
                updatedAt = now,
                acknowledgedAt = now,
            ),
        )
        alarmScheduler.cancel(reminderId)
        notificationPublisher.dismiss(reminderId)
    }

    suspend fun cancel(reminderId: String) {
        if (reminderRepository.findById(reminderId) == null) return
        reminderRepository.deleteById(reminderId)
        alarmScheduler.cancel(reminderId)
        notificationPublisher.dismiss(reminderId)
    }

    suspend fun deletePermanently(reminderId: String) {
        reminderRepository.deleteById(reminderId)
        alarmScheduler.cancel(reminderId)
        notificationPublisher.dismiss(reminderId)
    }

    suspend fun restore(reminder: Reminder) {
        val restored = reminder.copy(
            status = if (reminder.triggerTime.isAfter(clock.now())) {
                ReminderStatus.PENDING
            } else {
                ReminderStatus.OVERDUE
            },
            updatedAt = clock.now(),
            acknowledgedAt = null,
            completedAt = null,
        )
        reminderRepository.save(restored)
        scheduleOrPublish(restored, settingsRepository.settings.first())
    }

    suspend fun toggleImportance(reminderId: String) {
        val reminder = reminderRepository.findById(reminderId) ?: return
        val updated = reminder.copy(
            importance = if (reminder.importance == ReminderImportance.IMPORTANT) {
                ReminderImportance.NORMAL
            } else {
                ReminderImportance.IMPORTANT
            },
            updatedAt = clock.now(),
        )
        reminderRepository.save(updated)
        if (updated.canNotify) scheduleOrPublish(updated, settingsRepository.settings.first())
    }

    suspend fun onAlarm(reminderId: String, kind: AlarmKind) {
        val reminder = reminderRepository.findById(reminderId) ?: return
        if (!reminder.canNotify) return
        val settings = settingsRepository.settings.first()
        if (!settings.notificationsEnabled) return

        val now = clock.now()
        if (reminder.triggerTime.isAfter(now)) {
            scheduleFutureAlarms(reminder)
            return
        }
        if (reminder.dueStatusAt(settings, now) == ReminderStatus.OVERDUE) {
            reminderRepository.save(
                reminder.copy(
                    status = ReminderStatus.OVERDUE,
                    updatedAt = now,
                ),
            )
            alarmScheduler.cancel(reminderId)
            notificationPublisher.dismiss(reminderId)
            return
        }
        val updated = reminder.copy(
            status = ReminderStatus.TRIGGERED,
            // Reconcile against the original time line. If Android delivers a
            // wake-up late (for example at 02:12), a five-minute cadence has
            // already reached the third alert at 02:10.
            nagCount = when (kind) {
                AlarmKind.PRIMARY,
                AlarmKind.NAG -> maxOf(
                    reminder.nagCount,
                    reminder.deliveredAlertCountAt(settings, now),
                )
                // A deadline is a separate time marker, not another retry.
                AlarmKind.DEADLINE -> reminder.nagCount
            },
            updatedAt = now,
        )
        reminderRepository.save(updated)
        notificationPublisher.publish(
            reminder = updated,
            settings = settings,
            isDeadline = kind == AlarmKind.DEADLINE,
            // The first exact alarm is surfaced by Android as a full system
            // reminder. Follow-up nags stay in the notification shade instead
            // of repeatedly taking over the foreground.
            showFullScreen = kind == AlarmKind.PRIMARY,
        )

        if (kind == AlarmKind.DEADLINE) return

        val maxNagCount = updated.reminderLimit(settings)
        if (updated.nagCount < maxNagCount) {
            alarmScheduler.scheduleNag(
                reminderId,
                updated.nextAlertAt(settings, updated.nagCount),
            )
        }
    }

    suspend fun restoreSchedules(
        publishExistingNotifications: Boolean = true,
    ) = restoreMutex.withLock {
        val settings = settingsRepository.settings.first()
        val now = clock.now()
        val reminders = reminderRepository.getAll()
        // Reboot and package-update restores rebuild the complete schedule from
        // Room, so clear every app-owned alarm first. This also removes stale
        // PendingIntent tokens left by older releases and prevents double alerts.
        alarmScheduler.cancelAll(reminders.map(Reminder::id))
        reminders.forEach { reminder ->
            // Older builds represented deletion as CANCELLED. Migrate those
            // tombstones away so deleted reminders cannot reappear in Review.
            if (reminder.status == ReminderStatus.CANCELLED) {
                deletePermanently(reminder.id)
                return@forEach
            }
            when {
                !settings.notificationsEnabled -> notificationPublisher.dismiss(reminder.id)
                reminder.isScheduled && reminder.triggerTime.isAfter(now) ->
                    scheduleFutureAlarms(reminder)
                reminder.status == ReminderStatus.TRIGGERED && reminder.triggerTime.isAfter(now) -> {
                    val scheduled = reminder.copy(
                        status = ReminderStatus.PENDING,
                        updatedAt = now,
                    )
                    reminderRepository.save(scheduled)
                    scheduleFutureAlarms(scheduled)
                }
                reminder.status in setOf(
                    ReminderStatus.PENDING,
                    ReminderStatus.READY,
                    ReminderStatus.TRIGGERED,
                ) -> {
                    val due = reminder.copy(
                        status = reminder.dueStatusAt(settings, now),
                        nagCount = if (reminder.dueStatusAt(settings, now) == ReminderStatus.TRIGGERED) {
                            maxOf(reminder.nagCount, reminder.deliveredAlertCountAt(settings, now))
                        } else {
                            reminder.nagCount
                        },
                        updatedAt = now,
                    )
                    if (due.status != reminder.status || due.nagCount != reminder.nagCount) {
                        reminderRepository.save(due)
                    }
                    if (due.status == ReminderStatus.TRIGGERED && publishExistingNotifications) {
                        notificationPublisher.publish(due, settings)
                    }
                    if (due.status == ReminderStatus.TRIGGERED) {
                        scheduleNextNagIfNeeded(due, settings, now)
                    } else {
                        notificationPublisher.dismiss(reminder.id)
                    }
                }
                reminder.status == ReminderStatus.OVERDUE -> notificationPublisher.dismiss(reminder.id)
                else -> Unit
            }
        }
    }

    suspend fun refreshDueStates() {
        val settings = settingsRepository.settings.first()
        val now = clock.now()
        reminderRepository.getAll().forEach { reminder ->
            if (
                reminder.status !in setOf(
                    ReminderStatus.PENDING,
                    ReminderStatus.READY,
                    ReminderStatus.TRIGGERED,
                ) || reminder.triggerTime.isAfter(now)
            ) {
                return@forEach
            }
            val status = reminder.dueStatusAt(settings, now)
            val nagCount = if (status == ReminderStatus.TRIGGERED) {
                maxOf(reminder.nagCount, reminder.deliveredAlertCountAt(settings, now))
            } else {
                reminder.nagCount
            }
            if (reminder.status == status && reminder.nagCount == nagCount) return@forEach
            val updated = reminder.copy(status = status, nagCount = nagCount, updatedAt = now)
            reminderRepository.save(updated)
            if (status == ReminderStatus.OVERDUE) {
                alarmScheduler.cancel(reminder.id)
                notificationPublisher.dismiss(reminder.id)
            } else {
                // Foreground watchdog fallback: if an OEM delays or drops the
                // AlarmManager broadcast, publish as soon as this process sees
                // the primary/retry boundary instead of only changing the card.
                notificationPublisher.publish(
                    reminder = updated,
                    settings = settings,
                    showFullScreen = reminder.status != ReminderStatus.TRIGGERED,
                )
                scheduleNextNagIfNeeded(updated, settings, now)
            }
        }
    }

    suspend fun applyNotificationSetting(enabled: Boolean) {
        val reminders = reminderRepository.getAll()
        if (!enabled) {
            reminders.forEach { alarmScheduler.cancel(it.id) }
            notificationPublisher.dismissAll()
        } else {
            restoreSchedules()
        }
    }

    private fun scheduleOrPublish(reminder: Reminder, settings: AppSettings) {
        alarmScheduler.cancel(reminder.id)
        if (!settings.notificationsEnabled || !reminder.canNotify) return
        if (reminder.triggerTime.isAfter(clock.now())) {
            scheduleFutureAlarms(reminder)
        } else {
            notificationPublisher.publish(reminder, settings)
            reminder.deadlineTime
                ?.takeIf { it.isAfter(clock.now()) }
                ?.let { alarmScheduler.scheduleDeadline(reminder.id, it) }
        }
    }

    private fun scheduleFutureAlarms(reminder: Reminder) {
        alarmScheduler.schedulePrimary(reminder.id, reminder.triggerTime)
        reminder.deadlineTime
            ?.takeIf { it.isAfter(clock.now()) && it != reminder.triggerTime }
            ?.let { alarmScheduler.scheduleDeadline(reminder.id, it) }
    }

    private fun scheduleNextNagIfNeeded(
        reminder: Reminder,
        settings: AppSettings,
        now: java.time.Instant,
    ) {
        val maxNagCount = reminder.reminderLimit(settings)
        // Earlier versions stored zero after the primary alert. Treat that as
        // one delivered alert while rebuilding schedules after an upgrade.
        val deliveredCount = maxOf(reminder.nagCount, 1)
        if (deliveredCount < maxNagCount) {
            alarmScheduler.scheduleNag(
                reminder.id,
                reminder.nextAlertAt(settings, deliveredCount),
            )
        }
    }

}
