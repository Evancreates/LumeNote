package com.lumenote.app.data

import com.lumenote.app.core.model.Reminder
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.data.local.ReminderDao
import com.lumenote.app.data.local.toEntity
import com.lumenote.app.data.local.toModel
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface ReminderRepository {
    fun observeAll(): Flow<List<Reminder>>

    suspend fun getAll(): List<Reminder>

    suspend fun findById(id: String): Reminder?

    suspend fun save(reminder: Reminder)

    suspend fun deleteAll()

    suspend fun deleteById(id: String)

    suspend fun replaceOccurrence(
        completed: Reminder,
        next: Reminder,
    )

    suspend fun changeStatus(
        id: String,
        status: ReminderStatus,
        changedAt: Instant = Instant.now(),
    )
}

class RoomReminderRepository(
    private val reminderDao: ReminderDao,
) : ReminderRepository {
    override fun observeAll(): Flow<List<Reminder>> =
        reminderDao.observeAll().map { entities -> entities.map { it.toModel() } }

    override suspend fun getAll(): List<Reminder> =
        reminderDao.getAll().map { it.toModel() }

    override suspend fun findById(id: String): Reminder? =
        reminderDao.findById(id)?.toModel()

    override suspend fun save(reminder: Reminder) {
        reminderDao.upsert(reminder.toEntity())
    }

    override suspend fun deleteAll() {
        reminderDao.deleteAll()
    }

    override suspend fun deleteById(id: String) {
        reminderDao.deleteById(id)
    }

    override suspend fun replaceOccurrence(
        completed: Reminder,
        next: Reminder,
    ) {
        reminderDao.replaceOccurrence(completed.toEntity(), next.toEntity())
    }

    override suspend fun changeStatus(
        id: String,
        status: ReminderStatus,
        changedAt: Instant,
    ) {
        reminderDao.updateStatus(
            id = id,
            status = status.wireValue,
            updatedAtEpochMillis = changedAt.toEpochMilli(),
            acknowledgedAtEpochMillis = changedAt
                .takeIf { status == ReminderStatus.ACKNOWLEDGED }
                ?.toEpochMilli(),
            completedAtEpochMillis = changedAt
                .takeIf { status == ReminderStatus.COMPLETED }
                ?.toEpochMilli(),
        )
    }
}
