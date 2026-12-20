package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, triggerAtMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isCompleted = 0 ORDER BY triggerAtMillis ASC")
    suspend fun getActiveSync(): List<ReminderEntity>

    @Query("SELECT * FROM reminders")
    suspend fun getAllSync(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Int): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReminderEntity): Long

    @Update
    suspend fun update(item: ReminderEntity)

    @Delete
    suspend fun delete(item: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM reminders WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("DELETE FROM reminders")
    suspend fun clearAll()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, COALESCE(dueAtMillis, 9999999999999) ASC, createdAtMillis DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllSync(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Int): TaskEntity?

    @Query("SELECT * FROM tasks WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TaskEntity): Long

    @Update
    suspend fun update(item: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM tasks WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("DELETE FROM tasks")
    suspend fun clearAll()
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1")
    suspend fun getEnabledSync(): List<AlarmEntity>

    @Query("SELECT * FROM alarms")
    suspend fun getAllSync(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id")
    suspend fun getById(id: Int): AlarmEntity?

    @Query("SELECT * FROM alarms WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AlarmEntity): Long

    @Update
    suspend fun update(item: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM alarms WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("DELETE FROM alarms")
    suspend fun clearAll()
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY dateKey ASC, startHour ASC, startMinute ASC")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events")
    suspend fun getAllSync(): List<CalendarEventEntity>

    @Query("SELECT * FROM calendar_events WHERE id = :id")
    suspend fun getById(id: Int): CalendarEventEntity?

    @Query("SELECT * FROM calendar_events WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): CalendarEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CalendarEventEntity): Long

    @Update
    suspend fun update(item: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM calendar_events WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("DELETE FROM calendar_events")
    suspend fun clearAll()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAtMillis DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllSync(): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Int): NoteEntity?

    @Query("SELECT * FROM notes WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: NoteEntity): Long

    @Update
    suspend fun update(item: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM notes WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("DELETE FROM notes")
    suspend fun clearAll()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAtMillis ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_logs")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getAllHabitsSync(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabitById(id: Int): HabitEntity?

    @Query("SELECT * FROM habits WHERE syncId = :syncId LIMIT 1")
    suspend fun getHabitBySyncId(syncId: String): HabitEntity?

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllLogsSync(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId")
    suspend fun getLogsForHabit(habitId: Int): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(item: HabitEntity): Long

    @Update
    suspend fun updateHabit(item: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabitById(id: Int)

    @Query("DELETE FROM habits WHERE syncId = :syncId")
    suspend fun deleteHabitBySyncId(syncId: String)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteLog(habitId: Int, dateKey: String)

    @Query("DELETE FROM habits")
    suspend fun clearHabits()

    @Query("DELETE FROM habit_logs")
    suspend fun clearLogs()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtMillis DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllSync(): List<FocusSessionEntity>

    @Query("SELECT * FROM focus_sessions WHERE id = :id")
    suspend fun getById(id: Int): FocusSessionEntity?

    @Query("SELECT * FROM focus_sessions WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): FocusSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: FocusSessionEntity): Long

    @Update
    suspend fun update(item: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM focus_sessions WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface WorldClockDao {
    @Query("SELECT * FROM world_clocks ORDER BY sortOrder ASC, city ASC")
    fun observeAll(): Flow<List<WorldClockEntity>>

    @Query("SELECT * FROM world_clocks")
    suspend fun getAllSync(): List<WorldClockEntity>

    @Query("SELECT * FROM world_clocks WHERE id = :id")
    suspend fun getById(id: Int): WorldClockEntity?

    @Query("SELECT * FROM world_clocks WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): WorldClockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WorldClockEntity): Long

    @Update
    suspend fun update(item: WorldClockEntity)

    @Query("DELETE FROM world_clocks WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM world_clocks WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)

    @Query("DELETE FROM world_clocks")
    suspend fun clearAll()
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages ORDER BY timestampMillis ASC")
    fun observeAll(): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AiMessageEntity): Long

    @Query("DELETE FROM ai_messages")
    suspend fun clearAll()
}

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync ORDER BY clientUpdatedAtMs ASC")
    fun observeAll(): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync ORDER BY clientUpdatedAtMs ASC")
    suspend fun getAllSync(): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PendingSyncEntity)

    @Query("DELETE FROM pending_sync WHERE recordId = :recordId")
    suspend fun deleteById(recordId: String)

    @Query("DELETE FROM pending_sync")
    suspend fun clearAll()
}

@Dao
interface RecentlyDeletedDao {
    @Query("SELECT * FROM recently_deleted ORDER BY deletedAtMs DESC")
    fun observeAll(): Flow<List<RecentlyDeletedEntity>>

    @Query("SELECT * FROM recently_deleted ORDER BY deletedAtMs DESC")
    suspend fun getAllSync(): List<RecentlyDeletedEntity>

    @Query("SELECT * FROM recently_deleted WHERE recordId = :recordId LIMIT 1")
    suspend fun getById(recordId: String): RecentlyDeletedEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecentlyDeletedEntity)

    @Query("DELETE FROM recently_deleted WHERE recordId = :recordId")
    suspend fun deleteById(recordId: String)

    @Query("DELETE FROM recently_deleted WHERE deletedAtMs < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long)

    @Query("DELETE FROM recently_deleted")
    suspend fun clearAll()
}
