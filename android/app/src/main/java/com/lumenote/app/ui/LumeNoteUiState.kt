package com.lumenote.app.ui

import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.RepeatRule
import com.lumenote.app.data.preferences.AppSettings
import java.time.Instant

data class LumeNoteUiState(
    val reminders: List<Reminder> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val now: Instant = Instant.EPOCH,
    val editor: ReminderEditorState? = null,
    val exactAlarmsAvailable: Boolean = true,
    val isLoading: Boolean = true,
)

data class ReminderEditorState(
    val mode: ReminderEditorMode = ReminderEditorMode.NEW,
    val editingId: String? = null,
    val rawText: String = "",
    val title: String = "",
    val triggerTime: Instant,
    val eventTime: Instant? = null,
    val deadlineTime: Instant? = null,
    val category: ReminderCategory = ReminderCategory.OTHER,
    val importance: ReminderImportance = ReminderImportance.NORMAL,
    val location: String = "",
    val remindBeforeMinutes: Int = 0,
    val repeatRule: RepeatRule = RepeatRule.NONE,
)

enum class ReminderEditorMode {
    NEW,
    QUICK_CONFIRM,
    EDIT,
    RESCHEDULE_CURRENT,
    RESCHEDULE_COPY,
}

sealed interface LumeNoteEvent {
    data class ReminderSaved(
        val reminder: Reminder,
        val createdNew: Boolean,
    ) : LumeNoteEvent
}
