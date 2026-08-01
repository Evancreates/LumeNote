package com.lumenote.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY trigger_time_epoch_millis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY trigger_time_epoch_millis ASC")
    suspend fun getAll(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): ReminderEntity?

    @Upsert
    suspend fun upsert(reminder: ReminderEntity)

    @Upsert
    suspend fun upsertAll(reminders: List<ReminderEntity>)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: String)

    @Transaction
    suspend fun replaceOccurrence(
        completed: ReminderEntity,
        next: ReminderEntity,
    ) {
        upsertAll(listOf(completed, next))
    }

    @Query(
        """
        UPDATE reminders
        SET status = :status,
            updated_at_epoch_millis = :updatedAtEpochMillis,
            acknowledged_at_epoch_millis = COALESCE(
                :acknowledgedAtEpochMillis,
                acknowledged_at_epoch_millis
            ),
            completed_at_epoch_millis = COALESCE(
                :completedAtEpochMillis,
                completed_at_epoch_millis
            )
        WHERE id = :id
        """,
    )
    suspend fun updateStatus(
        id: String,
        status: String,
        updatedAtEpochMillis: Long,
        acknowledgedAtEpochMillis: Long?,
        completedAtEpochMillis: Long?,
    )
}
