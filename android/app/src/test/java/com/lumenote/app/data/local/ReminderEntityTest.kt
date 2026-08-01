package com.lumenote.app.data.local

import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.core.model.RepeatRule
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderEntityTest {
    @Test
    fun `entity round trip keeps every user field`() {
        val reminder = Reminder(
            id = "reminder-id",
            rawText = "下周六去南京出差，提前一天提醒我",
            title = "南京出差",
            triggerTime = Instant.parse("2026-07-24T04:00:00Z"),
            eventTime = Instant.parse("2026-07-25T01:00:00Z"),
            deadlineTime = Instant.parse("2026-07-25T09:00:00Z"),
            category = ReminderCategory.BUSINESS_TRIP,
            importance = ReminderImportance.IMPORTANT,
            status = ReminderStatus.READY,
            nagCount = 2,
            createdAt = Instant.parse("2026-07-17T02:00:00Z"),
            updatedAt = Instant.parse("2026-07-17T03:00:00Z"),
            acknowledgedAt = Instant.parse("2026-07-17T04:00:00Z"),
            completedAt = null,
            location = "南京",
            remindBeforeMinutes = 1_260,
            repeatRule = RepeatRule.WEEKLY,
        )

        assertEquals(reminder, reminder.toEntity().toModel())
        assertEquals("下周六去南京出差，提前一天提醒我", reminder.toEntity().rawText)
    }
}
