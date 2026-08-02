package com.lumenote.app.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.lumenote.app.AppContainer
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.core.parser.ReminderParser
import com.lumenote.app.data.preferences.AppLanguage
import com.lumenote.app.data.preferences.ReminderSound
import com.lumenote.app.data.preferences.ThemeMode
import com.lumenote.app.update.AppUpdateInfo
import com.lumenote.app.update.AppUpdateState
import com.lumenote.app.update.isAutomaticUpdateCheckDue
import com.lumenote.app.update.shouldShowUpdatePrompt
import java.time.Duration
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LumeNoteViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val editor = MutableStateFlow<ReminderEditorState?>(null)
    private val exactAlarmState = MutableStateFlow(container.alarmScheduler.canScheduleExactAlarms())
    private val eventsChannel = Channel<LumeNoteEvent>(Channel.BUFFERED)

    val events = eventsChannel.receiveAsFlow()
    val updateState = container.appUpdateManager.state
    private val dismissedUpdatePrompt = MutableStateFlow(
        container.updatePromptPreferences.dismissal(),
    )
    val updatePrompt = combine(updateState, dismissedUpdatePrompt) { state, dismissal ->
        (state as? AppUpdateState.Available)?.update
            ?.takeIf { update ->
                shouldShowUpdatePrompt(
                    updateVersionCode = update.versionCode,
                    dismissal = dismissal,
                    nowEpochMillis = System.currentTimeMillis(),
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = null,
    )
    private var updateCheckJob: Job? = null
    private var lastAutomaticUpdateCheckElapsedRealtime: Long? = null

    private val now = flow {
        while (true) {
            container.reminderCoordinator.refreshDueStates()
            emit(container.clock.now())
            // While the app is visible, keep a one-second watchdog so a missed
            // OEM alarm still becomes an audible notification without the old
            // 30-second card-only delay.
            delay(1_000L)
        }
    }.flowOn(Dispatchers.IO)

    private val remindersWithObservationTime = container.reminderRepository
        .observeAll()
        .map { reminders -> reminders to container.clock.now() }

    val uiState = combine(
        remindersWithObservationTime,
        container.settingsRepository.settings,
        now,
        editor,
        exactAlarmState,
    ) { reminderSnapshot, settings, periodicTime, editorState, exactAlarmsAvailable ->
        val (reminders, reminderObservationTime) = reminderSnapshot
        LumeNoteUiState(
            reminders = reminders.filterNot { it.status == ReminderStatus.CANCELLED },
            settings = settings,
            // An alarm updates Room immediately. Pairing that emission with a
            // fresh clock reading prevents a TRIGGERED reminder from being
            // evaluated against the previous 30-second ticker value.
            now = maxOf(periodicTime, reminderObservationTime),
            editor = editorState,
            exactAlarmsAvailable = exactAlarmsAvailable,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = LumeNoteUiState(),
    )

    fun beginQuickEntry(rawText: String): Boolean {
        if (rawText.isBlank()) return false
        val result = ReminderParser.parse(
            rawText = rawText,
            referenceTime = container.clock.now().atZone(container.clock.zoneId()),
        )
        editor.value = ReminderEditorState(
            mode = ReminderEditorMode.QUICK_CONFIRM,
            rawText = result.rawText,
            title = result.title,
            triggerTime = result.triggerTime.toInstant(),
            eventTime = result.eventTime?.toInstant(),
            deadlineTime = result.deadlineTime?.toInstant(),
            category = result.category,
            importance = result.importance,
            location = result.location.orEmpty(),
            remindBeforeMinutes = result.remindBeforeMinutes,
        )
        return true
    }

    fun beginNewReminder() {
        val triggerTime = container.clock.now()
            .plus(Duration.ofHours(1))
            .truncatedTo(ChronoUnit.MINUTES)
        editor.value = ReminderEditorState(
            mode = ReminderEditorMode.NEW,
            triggerTime = triggerTime,
        )
    }

    fun beginEdit(reminderId: String): Boolean {
        val reminder = uiState.value.reminders.firstOrNull { it.id == reminderId } ?: return false
        editor.value = ReminderEditorState(
            mode = ReminderEditorMode.EDIT,
            editingId = reminder.id,
            rawText = reminder.rawText,
            title = reminder.title,
            triggerTime = reminder.triggerTime,
            eventTime = reminder.eventTime,
            deadlineTime = reminder.deadlineTime,
            category = reminder.category,
            importance = reminder.importance,
            location = reminder.location.orEmpty(),
            remindBeforeMinutes = reminder.remindBeforeMinutes,
            repeatRule = reminder.repeatRule,
        )
        return true
    }

    fun beginReschedule(reminderId: String, copyAsNew: Boolean): Boolean {
        val reminder = uiState.value.reminders.firstOrNull { it.id == reminderId } ?: return false
        val fallback = container.clock.now()
            .plus(Duration.ofHours(1))
            .truncatedTo(ChronoUnit.MINUTES)
        editor.value = ReminderEditorState(
            mode = if (copyAsNew) {
                ReminderEditorMode.RESCHEDULE_COPY
            } else {
                ReminderEditorMode.RESCHEDULE_CURRENT
            },
            editingId = reminder.id,
            rawText = reminder.rawText,
            title = reminder.title,
            triggerTime = reminder.triggerTime.takeIf { it.isAfter(container.clock.now()) } ?: fallback,
            category = reminder.category,
            importance = reminder.importance,
            location = reminder.location.orEmpty(),
            remindBeforeMinutes = reminder.remindBeforeMinutes,
            repeatRule = reminder.repeatRule,
        )
        return true
    }

    fun updateEditor(updated: ReminderEditorState) {
        editor.value = updated
    }

    fun updateEditorRawText(rawText: String) {
        val current = editor.value ?: return
        if (rawText.isBlank()) {
            editor.value = current.copy(rawText = rawText, title = "")
            return
        }
        val parsed = ReminderParser.parse(
            rawText = rawText,
            referenceTime = container.clock.now().atZone(container.clock.zoneId()),
        )
        editor.value = current.copy(
            rawText = rawText,
            title = parsed.title,
            triggerTime = parsed.triggerTime.toInstant(),
            eventTime = parsed.eventTime?.toInstant(),
            deadlineTime = parsed.deadlineTime?.toInstant(),
            category = parsed.category,
            importance = parsed.importance,
            location = parsed.location.orEmpty(),
            remindBeforeMinutes = parsed.remindBeforeMinutes,
        )
    }

    fun closeEditor() {
        editor.value = null
    }

    fun saveEditor() {
        val draft = editor.value ?: return
        if (draft.title.isBlank()) return
        viewModelScope.launch {
            val now = container.clock.now()
            val updatesExisting = draft.mode == ReminderEditorMode.EDIT ||
                draft.mode == ReminderEditorMode.RESCHEDULE_CURRENT
            val existing = if (updatesExisting && draft.editingId != null) {
                container.reminderRepository.findById(draft.editingId)
            } else {
                null
            }
            val reminder = Reminder(
                id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                rawText = draft.rawText.ifBlank { draft.title.trim() },
                title = draft.title.trim(),
                triggerTime = draft.triggerTime,
                eventTime = draft.eventTime,
                deadlineTime = draft.deadlineTime,
                category = draft.category,
                importance = draft.importance,
                status = ReminderStatus.PENDING,
                nagCount = 0,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                location = draft.location.trim().ifBlank { null },
                remindBeforeMinutes = draft.remindBeforeMinutes,
                repeatRule = draft.repeatRule,
            )
            container.reminderCoordinator.save(reminder)
            editor.value = null
            eventsChannel.send(
                LumeNoteEvent.ReminderSaved(
                    reminder = reminder,
                    createdNew = !updatesExisting,
                ),
            )
        }
    }

    fun complete(reminderId: String) = launchAction {
        container.reminderCoordinator.complete(reminderId)
    }

    fun snooze(reminderId: String) = launchAction {
        container.reminderCoordinator.snooze(reminderId)
    }

    fun stop(reminderId: String) = launchAction {
        container.reminderCoordinator.stop(reminderId)
    }

    fun toggleImportance(reminderId: String) = launchAction {
        container.reminderCoordinator.toggleImportance(reminderId)
    }

    fun cancel(reminderId: String) {
        viewModelScope.launch {
            container.reminderCoordinator.cancel(reminderId)
        }
    }

    fun deletePermanently(reminderId: String) = launchAction {
        container.reminderCoordinator.deletePermanently(reminderId)
    }

    fun setNotificationsEnabled(enabled: Boolean) = launchAction {
        container.settingsRepository.setNotificationsEnabled(enabled)
        container.reminderCoordinator.applyNotificationSetting(enabled)
    }

    fun setThemeMode(mode: ThemeMode) = launchAction {
        container.settingsRepository.setThemeMode(mode)
    }

    fun setLanguage(language: AppLanguage) = launchAction {
        container.settingsRepository.setLanguage(language)
    }

    fun setSound(sound: ReminderSound) = launchAction {
        container.settingsRepository.setSound(sound)
        // Selecting a sound is a settings-only action. Re-posting an already
        // triggered notification here can play that notification's sound and
        // makes a row selection feel like an unsolicited preview.
        container.reminderCoordinator.restoreSchedules(publishExistingNotifications = false)
    }

    fun setVibrationEnabled(enabled: Boolean) = launchAction {
        container.settingsRepository.setVibrationEnabled(enabled)
        container.reminderCoordinator.restoreSchedules(publishExistingNotifications = false)
    }

    fun setSnoozeMinutes(minutes: Int) = launchAction {
        container.settingsRepository.setSnoozeMinutes(minutes)
    }

    fun setNormalNagRule(count: Int, intervalMinutes: Int) = launchAction {
        container.settingsRepository.setNormalNagRule(count, intervalMinutes)
        // Recalculate future follow-ups only. Changing a setting must never
        // re-post an already active reminder as an intrusive popup.
        container.reminderCoordinator.restoreSchedules(publishExistingNotifications = false)
    }

    fun setImportantNagRule(count: Int, intervalMinutes: Int) = launchAction {
        container.settingsRepository.setImportantNagRule(count, intervalMinutes)
        // Recalculate future follow-ups only. Changing a setting must never
        // re-post an already active reminder as an intrusive popup.
        container.reminderCoordinator.restoreSchedules(publishExistingNotifications = false)
    }

    fun resetSettings() {
        viewModelScope.launch {
            container.settingsRepository.reset()
            container.reminderCoordinator.restoreSchedules()
        }
    }

    fun deleteAllReminderData() {
        viewModelScope.launch {
            container.reminderRepository.getAll().forEach { reminder ->
                container.alarmScheduler.cancel(reminder.id)
            }
            container.notificationPublisher.dismissAll()
            container.reminderRepository.deleteAll()
            editor.value = null
        }
    }

    fun checkForUpdate() {
        startUpdateCheck()
    }

    fun checkForUpdateIfStale(nowElapsedRealtime: Long = SystemClock.elapsedRealtime()) {
        if (
            !isAutomaticUpdateCheckDue(
                lastCheckElapsedRealtime = lastAutomaticUpdateCheckElapsedRealtime,
                nowElapsedRealtime = nowElapsedRealtime,
            )
        ) {
            return
        }
        lastAutomaticUpdateCheckElapsedRealtime = nowElapsedRealtime
        startUpdateCheck()
    }

    fun downloadUpdate() = launchAction {
        container.appUpdateManager.downloadUpdate()
    }

    fun installDownloadedUpdate() {
        container.appUpdateManager.installDownloadedUpdate()
    }

    fun dismissUpdatePrompt(update: AppUpdateInfo) {
        container.updatePromptPreferences.dismiss(update.versionCode)
        dismissedUpdatePrompt.value = container.updatePromptPreferences.dismissal()
    }

    fun refreshSystemCapabilities() {
        val wasAvailable = exactAlarmState.value
        val isAvailable = container.alarmScheduler.canScheduleExactAlarms()
        exactAlarmState.value = isAvailable
        if (!wasAvailable && isAvailable) {
            viewModelScope.launch {
                container.reminderCoordinator.restoreSchedules(
                    publishExistingNotifications = false,
                )
            }
        }
    }

    fun exactAlarmSettingsIntent() = container.alarmScheduler.exactAlarmSettingsIntent()

    private fun launchAction(action: suspend () -> Unit) {
        viewModelScope.launch { action() }
    }

    private fun startUpdateCheck() {
        if (updateCheckJob?.isActive == true) return
        updateCheckJob = viewModelScope.launch {
            container.appUpdateManager.checkForUpdate()
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(
                    modelClass: Class<T>,
                    extras: CreationExtras,
                ): T {
                    @Suppress("UNCHECKED_CAST")
                    return LumeNoteViewModel(container) as T
                }
            }
    }
}
