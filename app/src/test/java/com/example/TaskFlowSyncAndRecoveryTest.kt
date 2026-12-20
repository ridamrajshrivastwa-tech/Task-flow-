package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.cloud.CloudRecordMappers
import com.example.data.cloud.CloudSyncEngine
import com.example.data.cloud.RETENTION_30_DAYS_MS
import com.example.data.cloud.SyncRules
import com.example.data.local.BackupManager
import com.example.data.local.NoteEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.RecentlyDeletedEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.UserPreferencesRepository
import android.net.Uri
import com.example.data.repository.TaskFlowRepository
import com.example.data.weather.IndianCities
import com.example.notifications.CustomRingtoneHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TaskFlowSyncAndRecoveryTest {

    private lateinit var db: TaskFlowDatabase
    private lateinit var repo: TaskFlowRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        db = Room.inMemoryDatabaseBuilder(context, TaskFlowDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TaskFlowRepository(context, db, syncEngine = null)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun conflictResolution_lastWriteWins() {
        assertTrue(SyncRules.shouldOverwriteLocal(localUpdatedAtMs = 1000L, remoteUpdatedAtMs = 2000L))
        assertTrue(SyncRules.shouldOverwriteLocal(localUpdatedAtMs = 2000L, remoteUpdatedAtMs = 2000L))
        assertFalse(SyncRules.shouldOverwriteLocal(localUpdatedAtMs = 3000L, remoteUpdatedAtMs = 2000L))
    }

    @Test
    fun thirtyDayRetention_filtersExpiredItemsAndComputesDaysLeft() {
        val now = 1_800_000_000_000L
        val recent = RecentlyDeletedEntity(
            recordId = "rec_recent",
            kind = "note",
            title = "Recent Note",
            deletedAtMs = now - (5L * 24L * 60L * 60L * 1000L)
        )
        val expired = RecentlyDeletedEntity(
            recordId = "rec_expired",
            kind = "task",
            title = "Expired Task",
            deletedAtMs = now - RETENTION_30_DAYS_MS - 1_000L
        )
        val filtered = SyncRules.filterWithinRetentionWindow(listOf(recent, expired), now)
        assertEquals(1, filtered.size)
        assertEquals("rec_recent", filtered.first().recordId)
        assertEquals(25, SyncRules.daysRemainingInTrash(recent.deletedAtMs, now))
        assertEquals(0, SyncRules.daysRemainingInTrash(expired.deletedAtMs, now))
    }

    @Test
    fun softDelete_movesNoteAndTaskIntoRecentlyDeletedAndPreservesPayload() = runBlocking {
        val noteId = repo.saveNote(NoteEntity(title = "Sprint Notes", content = "Release checklist", syncId = "note_sync_1"))
        val taskId = repo.saveTask(TaskEntity(title = "Pay Electricity Bill", category = "Home", syncId = "task_sync_1"))

        repo.deleteNote(noteId)
        repo.deleteTask(taskId)

        assertTrue(db.noteDao().getAllSync().isEmpty())
        assertTrue(db.taskDao().getAllSync().isEmpty())

        val trashed = db.recentlyDeletedDao().getAllSync()
        assertEquals(2, trashed.size)
        val trashedNote = trashed.firstOrNull { it.recordId == "note_sync_1" }
        assertNotNull(trashedNote)
        assertEquals("Sprint Notes", trashedNote?.title)
        val map = CloudRecordMappers.jsonToMap(trashedNote!!.payloadJson)
        assertEquals("Release checklist", map["content"])
    }

    @Test
    fun pendingSyncQueue_persistsOfflineChangesAndClearsAfterFlush() = runBlocking {
        db.pendingSyncDao().upsert(
            PendingSyncEntity(
                recordId = "task_offline_1",
                kind = "task",
                action = "UPSERT",
                title = "Offline Task",
                payloadJson = """{"title":"Offline Task"}""",
                clientUpdatedAtMs = 5000L
            )
        )
        val queued = db.pendingSyncDao().getAllSync()
        assertEquals(1, queued.size)
        assertEquals("UPSERT", queued.first().action)

        db.pendingSyncDao().deleteById("task_offline_1")
        assertTrue(db.pendingSyncDao().getAllSync().isEmpty())
    }

    @Test
    fun signOutCleanup_clearsAllLocalRecordsForAccountIsolation() = runBlocking {
        repo.saveNote(NoteEntity(title = "Private A", content = "Secret A", syncId = "priv_a"))
        repo.saveTask(TaskEntity(title = "Task A", syncId = "task_a"))
        db.pendingSyncDao().upsert(PendingSyncEntity("p1", "note", "UPSERT", "Private A"))
        db.recentlyDeletedDao().upsert(RecentlyDeletedEntity("d1", "note", "Deleted A"))

        db.clearAllUserData()

        assertTrue(db.noteDao().getAllSync().isEmpty())
        assertTrue(db.taskDao().getAllSync().isEmpty())
        assertTrue(db.pendingSyncDao().getAllSync().isEmpty())
        assertTrue(db.recentlyDeletedDao().getAllSync().isEmpty())
    }

    @Test
    fun backupJson_exportAndRestorePreservesSyncIdsAndTimestamps() = runBlocking {
        val ts = 1_750_000_000_000L
        db.noteDao().insert(NoteEntity(title = "Roadmap", content = "Q4 goals", syncId = "note_rd_1", updatedAtMs = ts))
        db.reminderDao().insert(ReminderEntity(title = "Standup", triggerAtMillis = ts + 60_000L, syncId = "rem_st_1", updatedAtMs = ts))

        val json = BackupManager.exportJson(db)
        db.clearAllUserData()
        assertNull(db.noteDao().getBySyncId("note_rd_1"))

        val count = BackupManager.restoreJson(db, json)
        assertEquals(2, count)

        val restoredNote = db.noteDao().getBySyncId("note_rd_1")
        assertNotNull(restoredNote)
        assertEquals("Roadmap", restoredNote?.title)
        assertEquals(ts, restoredNote?.updatedAtMs)

        val restoredRem = db.reminderDao().getBySyncId("rem_st_1")
        assertNotNull(restoredRem)
        assertEquals("Standup", restoredRem?.title)
    }

    @Test
    fun cloudRecordMappers_roundTripPreservesNativeFields() {
        val orig = TaskEntity(
            title = "Ship Update",
            description = "Verify Firestore rules",
            dueAtMillis = 123456789L,
            priority = "HIGH",
            category = "Work",
            isCompleted = true,
            completedAtMillis = 123456999L,
            createdAtMillis = 123400000L,
            syncId = "sync_ship_1",
            updatedAtMs = 123457000L
        )
        val payload = CloudRecordMappers.taskPayload(orig)
        val restored = CloudRecordMappers.toTask("sync_ship_1", payload, 123457000L)
        assertEquals(orig.title, restored.title)
        assertEquals(orig.description, restored.description)
        assertEquals(orig.dueAtMillis, restored.dueAtMillis)
        assertEquals(orig.priority, restored.priority)
        assertEquals(orig.isCompleted, restored.isCompleted)
        assertEquals(orig.syncId, restored.syncId)
    }

    @Test
    fun indianCities_coversAll28StatesAnd8UnionTerritories() {
        assertEquals(36, IndianCities.stateAndUtCount())
        assertEquals("Kerala", IndianCities.findByName("Kochi").state)
        assertEquals("Sri Vijaya Puram", IndianCities.findByName("Andaman & Nicobar Islands").name)
        assertEquals("Leh", IndianCities.findByName("Ladakh").name)
        assertEquals(8, IndianCities.list.filter { it.isUnionTerritory }.map { it.state }.distinct().size)
    }

    @Test
    fun customRingtoneHelper_encodesAndDecodesMobileAudioUri() {
        val sampleUri = Uri.parse("content://com.android.providers.media.documents/document/audio%3A123")
        val encoded = CustomRingtoneHelper.encodeCustomUri(sampleUri)
        assertTrue(CustomRingtoneHelper.isCustomUri(encoded))
        assertEquals(sampleUri, CustomRingtoneHelper.extractUri(encoded))
        assertFalse(CustomRingtoneHelper.isCustomUri("chime"))
        assertNull(CustomRingtoneHelper.extractUri("chime"))
    }
}
