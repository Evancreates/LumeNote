package com.lumenote.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.core.model.RepeatRule
import java.time.Instant

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["trigger_time_epoch_millis"]),
        Index(value = ["status"]),
    ],
)
data class ReminderEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "raw_text")
    val rawText: String,
    val title: String,
    @ColumnInfo(name = "trigger_time_epoch_millis")
    val triggerTimeEpochMillis: Long,
    @ColumnInfo(name = "event_time_epoch_millis")
    val eventTimeEpochMillis: Long?,
    @ColumnInfo(name = "deadline_time_epoch_millis")
    val deadlineTimeEpochMillis: Long?,
    val category: String,
    val importance: String,
    val status: String,
    @ColumnInfo(name = "nag_count")
    val nagCount: Int,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "updated_at_epoch_millis")
    val updatedAtEpochMillis: Long,
    @ColumnInfo(name = "acknowledged_at_epoch_millis")
    val acknowledgedAtEpochMillis: Long?,
    @ColumnInfo(name = "completed_at_epoch_millis")
    val completedAtEpochMillis: Long?,
    val location: String?,
    @ColumnInfo(name = "remind_before_minutes")
    val remindBeforeMinutes: Int,
    @ColumnInfo(name = "repeat_rule")
    val repeatRule: String,
)

fun Reminder.toEntity(): ReminderEntity = ReminderEntity(
    id = id,
    rawText = rawText,
    title = title,
    triggerTimeEpochMillis = triggerTime.toEpochMilli(),
    eventTimeEpochMillis = eventTime?.toEpochMilli(),
    deadlineTimeEpochMillis = deadlineTime?.toEpochMilli(),
    category = category.wireValue,
    importance = importance.wireValue,
    status = status.wireValue,
    nagCount = nagCount,
    createdAtEpochMillis = createdAt.toEpochMilli(),
    updatedAtEpochMillis = updatedAt.toEpochMilli(),
    acknowledgedAtEpochMillis = acknowledgedAt?.toEpochMilli(),
    completedAtEpochMillis = completedAt?.toEpochMilli(),
    location = location,
    remindBeforeMinutes = remindBeforeMinutes,
    repeatRule = repeatRule.wireValue,
)

fun ReminderEntity.toModel(): Reminder = Reminder(
    id = id,
    rawText = rawText,
    title = title,
    triggerTime = Instant.ofEpochMilli(triggerTimeEpochMillis),
    eventTime = eventTimeEpochMillis?.let(Instant::ofEpochMilli),
    deadlineTime = deadlineTimeEpochMillis?.let(Instant::ofEpochMilli),
    category = ReminderCategory.fromWireValue(category),
    importance = ReminderImportance.fromWireValue(importance),
    status = ReminderStatus.fromWireValue(status),
    nagCount = nagCount,
    createdAt = Instant.ofEpochMilli(createdAtEpochMillis),
    updatedAt = Instant.ofEpochMilli(updatedAtEpochMillis),
    acknowledgedAt = acknowledgedAtEpochMillis?.let(Instant::ofEpochMilli),
    completedAt = completedAtEpochMillis?.let(Instant::ofEpochMilli),
    location = location,
    remindBeforeMinutes = remindBeforeMinutes,
    repeatRule = RepeatRule.fromWireValue(repeatRule),
)
