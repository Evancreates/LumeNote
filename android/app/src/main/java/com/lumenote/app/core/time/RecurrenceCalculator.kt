package com.lumenote.app.core.time

import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.core.model.RepeatRule
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

object RecurrenceCalculator {
    fun nextOccurrence(
        reminder: Reminder,
        completedAt: Instant,
        zoneId: ZoneId,
    ): Reminder? {
        if (!reminder.isRecurring) return null

        val current = reminder.triggerTime.atZone(zoneId)
        var next = when (reminder.repeatRule) {
            RepeatRule.NONE -> return null
            RepeatRule.DAILY -> current.plusDays(1)
            RepeatRule.WEEKLY -> current.plusWeeks(1)
            RepeatRule.MONTHLY -> current.plusMonths(1)
            RepeatRule.WEEKDAYS,
            RepeatRule.SMART_SKIP_HOLIDAYS -> current.plusDays(1).let { candidate ->
                generateSequence(candidate) { it.plusDays(1) }
                    .first { it.dayOfWeek !in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) }
            }
            RepeatRule.WEEKENDS -> current.plusDays(1).let { candidate ->
                generateSequence(candidate) { it.plusDays(1) }
                    .first { it.dayOfWeek in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) }
            }
            RepeatRule.BIWEEKLY -> current.plusWeeks(2)
            RepeatRule.YEARLY -> current.plusYears(1)
        }

        while (!next.toInstant().isAfter(completedAt)) {
            next = when (reminder.repeatRule) {
                RepeatRule.DAILY -> next.plusDays(1)
                RepeatRule.WEEKLY -> next.plusWeeks(1)
                RepeatRule.MONTHLY -> next.plusMonths(1)
                RepeatRule.WEEKDAYS,
                RepeatRule.SMART_SKIP_HOLIDAYS -> next.plusDays(1).let { candidate ->
                    generateSequence(candidate) { it.plusDays(1) }
                        .first { it.dayOfWeek !in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) }
                }
                RepeatRule.WEEKENDS -> next.plusDays(1).let { candidate ->
                    generateSequence(candidate) { it.plusDays(1) }
                        .first { it.dayOfWeek in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY) }
                }
                RepeatRule.BIWEEKLY -> next.plusWeeks(2)
                RepeatRule.YEARLY -> next.plusYears(1)
                RepeatRule.NONE -> return null
            }
        }

        val delta = Duration.between(reminder.triggerTime, next.toInstant())
        return reminder.copy(
            id = UUID.randomUUID().toString(),
            triggerTime = next.toInstant(),
            eventTime = reminder.eventTime?.plus(delta),
            deadlineTime = reminder.deadlineTime?.plus(delta),
            status = ReminderStatus.PENDING,
            nagCount = 0,
            createdAt = completedAt,
            updatedAt = completedAt,
            acknowledgedAt = null,
            completedAt = null,
        )
    }
}
