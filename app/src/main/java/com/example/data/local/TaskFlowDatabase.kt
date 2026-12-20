package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ReminderEntity::class,
        TaskEntity::class,
        AlarmEntity::class,
        CalendarEventEntity::class,
        NoteEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        FocusSessionEntity::class,
        WorldClockEntity::class,
        AiMessageEntity::class,
        PendingSyncEntity::class,
        RecentlyDeletedEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class TaskFlowDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun taskDao(): TaskDao
    abstract fun alarmDao(): AlarmDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun noteDao(): NoteDao
    abstract fun habitDao(): HabitDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun worldClockDao(): WorldClockDao
    abstract fun aiMessageDao(): AiMessageDao
    abstract fun pendingSyncDao(): PendingSyncDao
    abstract fun recentlyDeletedDao(): RecentlyDeletedDao

    suspend fun clearAllUserData() {
        reminderDao().clearAll()
        taskDao().clearAll()
        alarmDao().clearAll()
        calendarEventDao().clearAll()
        noteDao().clearAll()
        habitDao().clearLogs()
        habitDao().clearHabits()
        focusSessionDao().clearAll()
        worldClockDao().clearAll()
        aiMessageDao().clearAll()
        pendingSyncDao().clearAll()
        recentlyDeletedDao().clearAll()
    }

    suspend fun seedDefaultClocksIfEmpty() {
        val clockDao = worldClockDao()
        if (clockDao.getAllSync().isEmpty()) {
            clockDao.insert(WorldClockEntity(city = "New Delhi", country = "India", timeZoneId = "Asia/Kolkata", sortOrder = 0))
            clockDao.insert(WorldClockEntity(city = "London", country = "United Kingdom", timeZoneId = "Europe/London", sortOrder = 1))
            clockDao.insert(WorldClockEntity(city = "New York", country = "United States", timeZoneId = "America/New_York", sortOrder = 2))
            clockDao.insert(WorldClockEntity(city = "Tokyo", country = "Japan", timeZoneId = "Asia/Tokyo", sortOrder = 3))
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: TaskFlowDatabase? = null

        fun getInstance(context: Context): TaskFlowDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TaskFlowDatabase::class.java,
                    "taskflow.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).seedDefaultClocksIfEmpty()
                            }
                        }
                    })
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
