package com.lumenote.app.core.time

import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.RepeatRule
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RecurrenceCalculatorTest {
    private val zoneId = ZoneId.of("Asia/Shanghai")

    @Test
    fun none_hasNoNextOccurrence() {
        val reminder = reminderAt("2026-07-17T10:00:00+08:00", RepeatRule.NONE)

        assertNull(
            RecurrenceCalculator.nextOccurrence(
                reminder = reminder,
                completedAt = Instant.parse("2026-07-17T03:00:00Z"),
                zoneId = zoneId,
            ),
        )
    }

    @Test
    fun weekdayFromFriday_movesToMondayAtSameLocalTime() {
        val reminder = reminderAt("2026-07-17T10:00:00+08:00", RepeatRule.WEEKDAYS)

        val next = RecurrenceCalculator.nextOccurrence(
            reminder = reminder,
            completedAt = Instant.parse("2026-07-17T03:00:00Z"),
            zoneId = zoneId,
        )

        assertNotNull(next)
        assertEquals(
            ZonedDateTime.parse("2026-07-20T10:00:00+08:00").toInstant(),
            next?.triggerTime,
        )
    }

    @Test
    fun dailySkipsOccurrencesAlreadyInThePast() {
        val reminder = reminderAt("2026-07-17T10:00:00+08:00", RepeatRule.DAILY)

        val next = RecurrenceCalculator.nextOccurrence(
            reminder = reminder,
            completedAt = ZonedDateTime.parse("2026-07-20T12:00:00+08:00").toInstant(),
            zoneId = zoneId,
        )

        assertEquals(
            ZonedDateTime.parse("2026-07-21T10:00:00+08:00").toInstant(),
            next?.triggerTime,
        )
    }

    private fun reminderAt(value: String, rule: RepeatRule): Reminder = Reminder(
        id = "recurring-id",
        rawText = "test",
        title = "test",
        triggerTime = ZonedDateTime.parse(value).toInstant(),
        repeatRule = rule,
    )
}
