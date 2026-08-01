package com.lumenote.app.reminder

import android.content.Intent
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.core.model.RepeatRule
import com.lumenote.app.core.time.LumeClock
import com.lumenote.app.data.ReminderRepository
import com.lumenote.app.data.preferences.AppLanguage
import com.lumenote.app.data.preferences.AppSettings
import com.lumenote.app.data.preferences.AppSettingsRepository
import com.lumenote.app.data.preferences.ReminderSound
import com.lumenote.app.data.preferences.ThemeMode
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ReminderCoordinatorTest {
    private lateinit var repository: FakeReminderRepository
    private lateinit var settings: FakeSettingsRepository
    private lateinit var scheduler: FakeAlarmScheduler
    private lateinit var publisher: FakePublisher
    private lateinit var clock: FakeClock
    private lateinit var coordinator: ReminderCoordinator

    @Before
    fun setUp() {
        repository = FakeReminderRepository()
        settings = FakeSettingsRepository()
        scheduler = FakeAlarmScheduler()
        publisher = FakePublisher()
        clock = FakeClock(Instant.parse("2026-07-19T10:00:00Z"))
        coordinator = ReminderCoordinator(repository, settings, scheduler, publisher, clock)
    }

    @Test
    fun saveFutureReminder_schedulesPrimaryAndDistinctDeadline() = runBlocking {
        val reminder = reminder(
            triggerTime = clock.now().plusSeconds(3_600),
            deadlineTime = clock.now().plusSeconds(7_200),
        )

        coordinator.save(reminder)

        assertEquals(ReminderStatus.PENDING, repository.item(reminder.id)?.status)
        assertTrue(scheduler.scheduled.any { it.kind == AlarmKind.PRIMARY })
        assertTrue(scheduler.scheduled.any { it.kind == AlarmKind.DEADLINE })
    }

    @Test
    fun primaryAlarmCountsAsTheOnlyNormalAlertByDefault() = runBlocking {
        val reminder = reminder(triggerTime = clock.now())
        repository.save(reminder)

        coordinator.onAlarm(reminder.id, AlarmKind.PRIMARY)

        assertEquals(ReminderStatus.TRIGGERED, repository.item(reminder.id)?.status)
        assertEquals(1, repository.item(reminder.id)?.nagCount)
        assertEquals(1, publisher.published.size)
        assertEquals(0, scheduler.scheduled.count { it.kind == AlarmKind.NAG })
    }

    @Test
    fun configuredNormalAlertCountLimitsFollowUpsAndCardProgress() = runBlocking {
        settings.setNormalNagRule(count = 2, intervalMinutes = 5)
        val reminder = reminder(triggerTime = clock.now())
        repository.save(reminder)

        coordinator.onAlarm(reminder.id, AlarmKind.PRIMARY)
        assertEquals(1, repository.item(reminder.id)?.nagCount)
        assertEquals(1, scheduler.scheduled.count { it.kind == AlarmKind.NAG })

        clock.current = clock.now().plusSeconds(300)
        coordinator.onAlarm(reminder.id, AlarmKind.NAG)

        assertEquals(2, repository.item(reminder.id)?.nagCount)
        assertEquals(1, scheduler.scheduled.count { it.kind == AlarmKind.NAG })
    }

    @Test
    fun configuredImportantAlertCountLimitsFollowUpsAndCardProgress() = runBlocking {
        settings.setImportantNagRule(count = 3, intervalMinutes = 5)
        val reminder = reminder(
            triggerTime = clock.now(),
            importance = ReminderImportance.IMPORTANT,
        )
        repository.save(reminder)

        coordinator.onAlarm(reminder.id, AlarmKind.PRIMARY)
        clock.current = clock.now().plus(Duration.ofMinutes(5))
        coordinator.onAlarm(reminder.id, AlarmKind.NAG)
        clock.current = clock.now().plus(Duration.ofMinutes(5))
        coordinator.onAlarm(reminder.id, AlarmKind.NAG)

        assertEquals(3, repository.item(reminder.id)?.nagCount)
        assertEquals(2, scheduler.scheduled.count { it.kind == AlarmKind.NAG })
    }

    @Test
    fun lateFollowUpCatchesUpToTheReminderTimeLine() = runBlocking {
        settings.setImportantNagRule(count = 5, intervalMinutes = 5)
        val reminder = reminder(
            triggerTime = clock.now().minus(Duration.ofMinutes(12)),
            importance = ReminderImportance.IMPORTANT,
        )
        repository.save(reminder)

        coordinator.onAlarm(reminder.id, AlarmKind.NAG)

        assertEquals(3, repository.item(reminder.id)?.nagCount)
        assertEquals(1, publisher.published.size)
        assertEquals(
            reminder.triggerTime.plus(Duration.ofMinutes(15)),
            scheduler.scheduled.single { it.kind == AlarmKind.NAG }.at,
        )
    }

    @Test
    fun completedReminderIgnoresStaleAlarm() = runBlocking {
        val reminder = reminder(
            triggerTime = clock.now(),
            status = ReminderStatus.COMPLETED,
        )
        repository.save(reminder)

        coordinator.onAlarm(reminder.id, AlarmKind.PRIMARY)

        assertTrue(publisher.published.isEmpty())
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun completingRecurringReminderPreservesHistoryAndCreatesNextRow() = runBlocking {
        val reminder = reminder(
            triggerTime = clock.now().minusSeconds(60),
            repeatRule = RepeatRule.DAILY,
        )
        repository.save(reminder)

        coordinator.complete(reminder.id)

        val rows = repository.getAll()
        assertEquals(2, rows.size)
        assertEquals(ReminderStatus.COMPLETED, repository.item(reminder.id)?.status)
        val next = rows.single { it.id != reminder.id }
        assertEquals(ReminderStatus.PENDING, next.status)
        assertTrue(next.triggerTime.isAfter(clock.now()))
        assertTrue(scheduler.cancelled.contains(reminder.id))
        assertTrue(scheduler.scheduled.any { it.reminderId == next.id && it.kind == AlarmKind.PRIMARY })
    }

    @Test
    fun disablingNotificationsCancelsEveryReminderAndDismissesNotifications() = runBlocking {
        repository.save(reminder(id = "one", triggerTime = clock.now().plusSeconds(60)))
        repository.save(reminder(id = "two", triggerTime = clock.now().plusSeconds(120)))

        coordinator.applyNotificationSetting(false)

        assertTrue(scheduler.cancelled.containsAll(listOf("one", "two")))
        assertTrue(publisher.dismissedAll)
    }

    @Test
    fun refreshDueStates_movesExpiredTriggeredReminderToOverdue() = runBlocking {
        val reminder = reminder(
            triggerTime = clock.now().minus(Duration.ofMinutes(6)),
            status = ReminderStatus.TRIGGERED,
        )
        repository.save(reminder)

        coordinator.refreshDueStates()

        assertEquals(ReminderStatus.OVERDUE, repository.item(reminder.id)?.status)
        assertTrue(scheduler.cancelled.contains(reminder.id))
        assertTrue(publisher.dismissed.contains(reminder.id))
    }

    @Test
    fun refreshDueStates_keepsReminderTriggeredInsideItsAlertWindow() = runBlocking {
        val reminder = reminder(
            triggerTime = clock.now().minus(Duration.ofMinutes(4)),
            status = ReminderStatus.TRIGGERED,
        )
        repository.save(reminder)

        coordinator.refreshDueStates()

        assertEquals(ReminderStatus.TRIGGERED, repository.item(reminder.id)?.status)
    }

    @Test
    fun refreshDueStates_publishesWhenPrimaryAlarmWasMissed() = runBlocking {
        val reminder = reminder(
            triggerTime = clock.now().minusSeconds(1),
            status = ReminderStatus.PENDING,
        )
        repository.save(reminder)

        coordinator.refreshDueStates()

        assertEquals(ReminderStatus.TRIGGERED, repository.item(reminder.id)?.status)
        assertEquals(1, publisher.published.size)
        assertTrue(publisher.published.single().showFullScreen)
    }

    @Test
    fun stoppingReminder_marksItStoppedAndDismissesIt() = runBlocking {
        val reminder = reminder(
            triggerTime = clock.now().minus(Duration.ofMinutes(1)),
            status = ReminderStatus.TRIGGERED,
        )
        repository.save(reminder)

        coordinator.stop(reminder.id)

        assertEquals(ReminderStatus.ACKNOWLEDGED, repository.item(reminder.id)?.status)
        assertTrue(scheduler.cancelled.contains(reminder.id))
        assertTrue(publisher.dismissed.contains(reminder.id))
    }

    @Test
    fun cancellingReminder_deletesRecordAndRestoreRecreatesSchedule() = runBlocking {
        val reminder = reminder(triggerTime = clock.now().plus(Duration.ofMinutes(10)))
        repository.save(reminder)

        coordinator.cancel(reminder.id)

        assertEquals(null, repository.item(reminder.id))
        assertTrue(scheduler.cancelled.contains(reminder.id))
        assertTrue(publisher.dismissed.contains(reminder.id))

        coordinator.restore(reminder)

        assertEquals(ReminderStatus.PENDING, repository.item(reminder.id)?.status)
        assertTrue(scheduler.scheduled.any {
            it.reminderId == reminder.id && it.kind == AlarmKind.PRIMARY
        })
    }

    private fun reminder(
        id: String = "reminder-id",
        triggerTime: Instant,
        deadlineTime: Instant? = null,
        status: ReminderStatus = ReminderStatus.PENDING,
        importance: ReminderImportance = ReminderImportance.NORMAL,
        repeatRule: RepeatRule = RepeatRule.NONE,
    ) = Reminder(
        id = id,
        rawText = "Reminder text",
        title = "Reminder",
        triggerTime = triggerTime,
        deadlineTime = deadlineTime,
        importance = importance,
        status = status,
        repeatRule = repeatRule,
    )
}

private class FakeReminderRepository : ReminderRepository {
    private val rows = linkedMapOf<String, Reminder>()
    private val flow = MutableStateFlow<List<Reminder>>(emptyList())

    override fun observeAll(): Flow<List<Reminder>> = flow

    override suspend fun getAll(): List<Reminder> = rows.values.toList()

    override suspend fun findById(id: String): Reminder? = rows[id]

    override suspend fun save(reminder: Reminder) {
        rows[reminder.id] = reminder
        emit()
    }

    override suspend fun deleteAll() {
        rows.clear()
        emit()
    }

    override suspend fun deleteById(id: String) {
        rows.remove(id)
        emit()
    }

    override suspend fun replaceOccurrence(completed: Reminder, next: Reminder) {
        rows[completed.id] = completed
        rows[next.id] = next
        emit()
    }

    override suspend fun changeStatus(id: String, status: ReminderStatus, changedAt: Instant) {
        rows[id]?.let { rows[id] = it.copy(status = status, updatedAt = changedAt) }
        emit()
    }

    fun item(id: String): Reminder? = rows[id]

    private fun emit() {
        flow.value = rows.values.sortedBy { it.triggerTime }
    }
}

private class FakeSettingsRepository : AppSettingsRepository {
    private val mutableSettings = MutableStateFlow(AppSettings())
    override val settings: Flow<AppSettings> = mutableSettings

    override suspend fun setNotificationsEnabled(enabled: Boolean) = update {
        copy(notificationsEnabled = enabled)
    }

    override suspend fun setThemeMode(mode: ThemeMode) = update { copy(themeMode = mode) }
    override suspend fun setLanguage(language: AppLanguage) = update { copy(language = language) }
    override suspend fun setSound(sound: ReminderSound) = update { copy(sound = sound) }
    override suspend fun setVibrationEnabled(enabled: Boolean) = update {
        copy(vibrationEnabled = enabled)
    }
    override suspend fun setSnoozeMinutes(minutes: Int) = update { copy(snoozeMinutes = minutes) }
    override suspend fun setNormalNagRule(count: Int, intervalMinutes: Int) = update {
        copy(normalNagCount = count, normalNagIntervalMinutes = intervalMinutes)
    }

    override suspend fun setImportantNagRule(count: Int, intervalMinutes: Int) = update {
        copy(importantNagCount = count, importantNagIntervalMinutes = intervalMinutes)
    }

    override suspend fun reset() {
        mutableSettings.value = AppSettings()
    }

    private fun update(block: AppSettings.() -> AppSettings) {
        mutableSettings.value = mutableSettings.value.block()
    }
}

private class FakeAlarmScheduler : ReminderAlarmScheduler {
    data class Scheduled(val reminderId: String, val at: Instant, val kind: AlarmKind)

    val scheduled = mutableListOf<Scheduled>()
    val cancelled = mutableListOf<String>()

    override fun schedulePrimary(reminderId: String, at: Instant) {
        scheduled += Scheduled(reminderId, at, AlarmKind.PRIMARY)
    }

    override fun scheduleNag(reminderId: String, at: Instant) {
        scheduled += Scheduled(reminderId, at, AlarmKind.NAG)
    }

    override fun scheduleDeadline(reminderId: String, at: Instant) {
        scheduled += Scheduled(reminderId, at, AlarmKind.DEADLINE)
    }

    override fun cancel(reminderId: String) {
        cancelled += reminderId
    }

    override fun canScheduleExactAlarms(): Boolean = true

    override fun exactAlarmSettingsIntent(): Intent? = null
}

private class FakePublisher : ReminderNotificationPublisher {
    data class Published(val reminder: Reminder, val isDeadline: Boolean, val showFullScreen: Boolean)

    val published = mutableListOf<Published>()
    val dismissed = mutableListOf<String>()
    var dismissedAll = false

    override fun createChannels() = Unit

    override fun publish(
        reminder: Reminder,
        settings: AppSettings,
        isDeadline: Boolean,
        showFullScreen: Boolean,
    ) {
        published += Published(reminder, isDeadline, showFullScreen)
    }

    override fun dismiss(reminderId: String) {
        dismissed += reminderId
    }

    override fun dismissAll() {
        dismissedAll = true
    }
}

private class FakeClock(
    var current: Instant,
) : LumeClock {
    override fun now(): Instant = current

    override fun zoneId(): ZoneId = ZoneId.of("UTC")
}
