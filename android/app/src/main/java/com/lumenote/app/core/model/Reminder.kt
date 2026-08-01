package com.lumenote.app.core.model

import java.time.Instant
import java.util.UUID

enum class ReminderStatus(val wireValue: String) {
    PENDING("pending"),
    READY("ready"),
    TRIGGERED("triggered"),
    OVERDUE("overdue"),
    ACKNOWLEDGED("acknowledged"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromWireValue(value: String): ReminderStatus =
            entries.firstOrNull { it.wireValue == value } ?: PENDING
    }
}

enum class ReminderImportance(val wireValue: String) {
    NORMAL("normal"),
    IMPORTANT("important");

    companion object {
        fun fromWireValue(value: String): ReminderImportance =
            entries.firstOrNull { it.wireValue == value } ?: NORMAL
    }
}

enum class RepeatRule(val wireValue: String) {
    NONE("none"),
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    WEEKDAYS("weekdays"),
    WEEKENDS("weekends"),
    BIWEEKLY("biweekly"),
    YEARLY("yearly"),
    SMART_SKIP_HOLIDAYS("smartSkipHolidays");

    companion object {
        fun fromWireValue(value: String): RepeatRule =
            entries.firstOrNull { it.wireValue == value } ?: NONE
    }
}

val selectableRepeatRules: List<RepeatRule> = listOf(
    RepeatRule.NONE,
    RepeatRule.DAILY,
    RepeatRule.WEEKLY,
    RepeatRule.MONTHLY,
    RepeatRule.YEARLY,
)

enum class ReminderCategory(val wireValue: String) {
    MEETING("meeting"),
    WORK("work"),
    BUSINESS_TRIP("businessTrip"),
    TRAVEL("travel"),
    APPOINTMENT("appointment"),
    FINANCE("finance"),
    HEALTH("health"),
    LEARNING("learning"),
    SHOPPING("shopping"),
    HOUSEHOLD("household"),
    PERSONAL("personal"),
    OTHER("other");

    companion object {
        fun fromWireValue(value: String): ReminderCategory {
            // Household was part of an older taxonomy. Fold existing records
            // into Personal so the user-facing category set remains stable.
            if (value == HOUSEHOLD.wireValue) return PERSONAL
            return entries.firstOrNull { it.wireValue == value } ?: OTHER
        }
    }
}

val selectableReminderCategories: List<ReminderCategory> = listOf(
    ReminderCategory.MEETING,
    ReminderCategory.WORK,
    ReminderCategory.BUSINESS_TRIP,
    ReminderCategory.TRAVEL,
    ReminderCategory.APPOINTMENT,
    ReminderCategory.FINANCE,
    ReminderCategory.HEALTH,
    ReminderCategory.LEARNING,
    ReminderCategory.SHOPPING,
    ReminderCategory.PERSONAL,
    ReminderCategory.OTHER,
)

data class Reminder(
    val id: String = UUID.randomUUID().toString(),
    val rawText: String,
    val title: String,
    val triggerTime: Instant,
    val eventTime: Instant? = null,
    val deadlineTime: Instant? = null,
    val category: ReminderCategory = ReminderCategory.OTHER,
    val importance: ReminderImportance = ReminderImportance.NORMAL,
    val status: ReminderStatus = ReminderStatus.PENDING,
    val nagCount: Int = 0,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    val acknowledgedAt: Instant? = null,
    val completedAt: Instant? = null,
    val location: String? = null,
    val remindBeforeMinutes: Int = 0,
    val repeatRule: RepeatRule = RepeatRule.NONE,
) {
    val isOpen: Boolean
        get() = status in setOf(
            ReminderStatus.PENDING,
            ReminderStatus.READY,
            ReminderStatus.TRIGGERED,
            ReminderStatus.OVERDUE,
            ReminderStatus.ACKNOWLEDGED,
        )

    val isScheduled: Boolean
        get() = status == ReminderStatus.PENDING || status == ReminderStatus.READY

    val canNotify: Boolean
        get() = status in setOf(
            ReminderStatus.PENDING,
            ReminderStatus.READY,
            ReminderStatus.TRIGGERED,
        )

    val isRecurring: Boolean
        get() = repeatRule != RepeatRule.NONE

    val isHistoryItem: Boolean
        get() = status in setOf(
            ReminderStatus.OVERDUE,
            ReminderStatus.ACKNOWLEDGED,
            ReminderStatus.COMPLETED,
        )

    val statusSortRank: Int
        get() = when (status) {
            ReminderStatus.TRIGGERED -> 0
            ReminderStatus.READY -> 1
            ReminderStatus.PENDING -> 2
            ReminderStatus.ACKNOWLEDGED -> 3
            ReminderStatus.COMPLETED -> 4
            ReminderStatus.OVERDUE -> 5
            ReminderStatus.CANCELLED -> 6
        }
}
