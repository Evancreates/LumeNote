package com.lumenote.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ReminderEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class LumeNoteDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao

    companion object {
        private const val DATABASE_NAME = "lumenote.db"

        fun create(context: Context): LumeNoteDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                LumeNoteDatabase::class.java,
                DATABASE_NAME,
            ).build()
    }
}
