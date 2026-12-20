package com.example.data.cloud

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.data.local.HabitLogEntity
import com.example.data.local.PendingSyncEntity
import com.example.data.local.RecentlyDeletedEntity
import com.example.data.local.TaskFlowDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.auth.safeCurrentUser
import com.example.notifications.TaskFlowScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val TAG = "CloudSyncEngine"

class CloudSyncEngine(
    private val context: Context,
    private val localDb: TaskFlowDatabase,
    private val prefsRepo: UserPreferencesRepository,
    private val cloudRepo: TaskFlowCloudRepository = TaskFlowCloudRepository(context)
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var recordsListenerJob: Job? = null
    private var backupsListenerJob: Job? = null
    private var autoBackupJob: Job? = null
    private var activeUid: String? = null
    private var networkCallbackRegistered = false

    private val _syncState = MutableStateFlow(SyncBannerState())
    val syncState: StateFlow<SyncBannerState> = _syncState.asStateFlow()

    private val _backups = MutableStateFlow<List<BackupSnapshot>>(emptyList())
    val backups: StateFlow<List<BackupSnapshot>> = _backups.asStateFlow()

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            scope.launch {
                if (activeUid != null && cloudRepo.isCloudAvailable() && safeCurrentUser(context)?.uid == activeUid) {
                    flushPendingQueue()
                }
            }
        }
    }

    fun startForUser(uid: String) {
        if (!cloudRepo.isCloudAvailable()) {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.OFFLINE_PENDING,
                message = "Offline mode • saved locally on device"
            )
            return
        }
        if (activeUid == uid && recordsListenerJob?.isActive == true) return
        stop()
        activeUid = uid
        registerNetworkCallback()

        scope.launch {
            purgeExpiredTrash()
            val prefs = prefsRepo.preferences.first()
            cloudRepo.upsertUserProfile(prefs)
            _syncState.value = _syncState.value.copy(
                lastSyncAtMs = prefs.lastSyncAtMs,
                lastBackupAtMs = prefs.lastBackupAtMs
            )
            // First push any queued offline mutations, then pull latest cloud state
            flushPendingQueue()
            pushAllLocalIfRemoteEmpty()
        }

        recordsListenerJob = scope.launch {
            try {
                cloudRepo.observeRecords(uid).collect { remoteRecords ->
                    applyRemoteRecords(remoteRecords)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Records listener ended: ${e.message}")
                _syncState.value = _syncState.value.copy(
                    status = if (!cloudRepo.isOnline()) SyncStatus.OFFLINE_PENDING else SyncStatus.ERROR,
                    message = if (!cloudRepo.isOnline()) "Offline • waiting to reconnect" else "Sync paused"
                )
            }
        }

        backupsListenerJob = scope.launch {
            try {
                cloudRepo.observeBackups(uid).collect { list ->
                    _backups.value = list
                    val latestMs = list.firstOrNull()?.createdAt?.toDate()?.time ?: 0L
                    if (latestMs > 0L) {
                        prefsRepo.setLastBackupAtMs(latestMs)
                        _syncState.value = _syncState.value.copy(lastBackupAtMs = latestMs)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Backups listener ended: ${e.message}")
            }
        }
    }

    fun stop() {
        activeUid = null
        recordsListenerJob?.cancel()
        recordsListenerJob = null
        backupsListenerJob?.cancel()
        backupsListenerJob = null
        autoBackupJob?.cancel()
        autoBackupJob = null
        unregisterNetworkCallback()
        _backups.value = emptyList()
    }

    private fun registerNetworkCallback() {
        if (networkCallbackRegistered) return
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
            networkCallbackRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register network callback: ${e.message}")
        }
    }

    private fun unregisterNetworkCallback() {
        if (!networkCallbackRegistered) return
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Exception) {
        } finally {
            networkCallbackRegistered = false
        }
    }

    suspend fun enqueueUpsert(
        recordId: String,
        kind: String,
        title: String,
        summary: String,
        payload: Map<String, Any?>,
        updatedAtMs: Long = System.currentTimeMillis()
    ) {
        localDb.pendingSyncDao().upsert(
            PendingSyncEntity(
                recordId = recordId,
                kind = kind,
                action = "UPSERT",
                title = title.ifBlank { "Untitled" }.take(240),
                summary = summary.take(500),
                payloadJson = CloudRecordMappers.mapToJson(payload),
                deletedAtMs = 0L,
                clientUpdatedAtMs = updatedAtMs
            )
        )
        triggerBackgroundSyncAndAutoBackup()
    }

    suspend fun enqueueSoftDelete(
        recordId: String,
        kind: String,
        title: String,
        summary: String,
        payload: Map<String, Any?>,
        deletedAtMs: Long = System.currentTimeMillis()
    ) {
        localDb.recentlyDeletedDao().upsert(
            RecentlyDeletedEntity(
                recordId = recordId,
                kind = kind,
                title = title.ifBlank { "Untitled" }.take(240),
                summary = summary.take(500),
                payloadJson = CloudRecordMappers.mapToJson(payload),
                deletedAtMs = deletedAtMs
            )
        )
        localDb.pendingSyncDao().upsert(
            PendingSyncEntity(
                recordId = recordId,
                kind = kind,
                action = "SOFT_DELETE",
                title = title.ifBlank { "Untitled" }.take(240),
                summary = summary.take(500),
                payloadJson = CloudRecordMappers.mapToJson(payload),
                deletedAtMs = deletedAtMs,
                clientUpdatedAtMs = deletedAtMs
            )
        )
        triggerBackgroundSyncAndAutoBackup()
    }

    suspend fun restoreDeletedItem(recordId: String): Boolean {
        val trashed = localDb.recentlyDeletedDao().getById(recordId) ?: return false
        val now = System.currentTimeMillis()
        val payload = CloudRecordMappers.jsonToMap(trashed.payloadJson)
        applyActiveRecordToRoom(trashed.kind, trashed.recordId, payload, now, forceOverwrite = true)
        localDb.recentlyDeletedDao().deleteById(recordId)
        localDb.pendingSyncDao().upsert(
            PendingSyncEntity(
                recordId = recordId,
                kind = trashed.kind,
                action = "UPSERT",
                title = trashed.title,
                summary = trashed.summary,
                payloadJson = trashed.payloadJson,
                deletedAtMs = 0L,
                clientUpdatedAtMs = now
            )
        )
        triggerBackgroundSyncAndAutoBackup()
        return true
    }

    suspend fun restoreAllDeleted(): Int {
        val now = System.currentTimeMillis()
        val valid = SyncRules.filterWithinRetentionWindow(localDb.recentlyDeletedDao().getAllSync(), now)
        var restored = 0
        valid.forEach { item ->
            if (restoreDeletedItem(item.recordId)) restored++
        }
        return restored
    }

    suspend fun permanentlyDeleteItem(recordId: String) {
        localDb.recentlyDeletedDao().deleteById(recordId)
        localDb.pendingSyncDao().upsert(
            PendingSyncEntity(
                recordId = recordId,
                kind = "note",
                action = "PERMANENT_DELETE",
                title = "",
                clientUpdatedAtMs = System.currentTimeMillis()
            )
        )
        triggerBackgroundSyncAndAutoBackup()
    }

    suspend fun purgeExpiredTrash() {
        val now = System.currentTimeMillis()
        val cutoff = now - RETENTION_30_DAYS_MS
        val expired = localDb.recentlyDeletedDao().getAllSync().filter { it.deletedAtMs < cutoff }
        localDb.recentlyDeletedDao().deleteOlderThan(cutoff)
        if (expired.isNotEmpty() && activeUid != null && cloudRepo.isOnline()) {
            expired.forEach { cloudRepo.permanentlyDeleteRecord(it.recordId) }
        }
    }

    private fun triggerBackgroundSyncAndAutoBackup() {
        scope.launch {
            flushPendingQueue()
        }
        autoBackupJob?.cancel()
        autoBackupJob = scope.launch {
            delay(8_000L)
            val prefs = prefsRepo.preferences.first()
            if (prefs.autoBackupEnabled && activeUid != null && cloudRepo.isOnline()) {
                createBackup("Auto Backup", "AUTO")
            }
        }
    }

    suspend fun flushPendingQueue() {
        val uid = activeUid ?: return
        if (!cloudRepo.isCloudAvailable() || safeCurrentUser(context)?.uid != uid) return
        val pending = localDb.pendingSyncDao().getAllSync()
        if (pending.isEmpty()) {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.SYNCED,
                pendingCount = 0,
                message = "All changes synced to cloud"
            )
            return
        }
        if (!cloudRepo.isOnline()) {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.OFFLINE_PENDING,
                pendingCount = pending.size,
                message = "Offline • ${pending.size} change(s) queued"
            )
            return
        }

        _syncState.value = _syncState.value.copy(
            status = SyncStatus.SYNCING,
            pendingCount = pending.size,
            message = "Syncing ${pending.size} change(s)..."
        )
        var failedCount = 0
        for (item in pending) {
            val result = when (item.action) {
                "PERMANENT_DELETE" -> cloudRepo.permanentlyDeleteRecord(item.recordId)
                "SOFT_DELETE" -> cloudRepo.upsertRecord(
                    recordId = item.recordId,
                    kind = item.kind,
                    title = item.title,
                    summary = item.summary,
                    payload = CloudRecordMappers.jsonToMap(item.payloadJson),
                    deleted = true,
                    deletedAtMs = item.deletedAtMs,
                    clientUpdatedAtMs = item.clientUpdatedAtMs
                )
                else -> cloudRepo.upsertRecord(
                    recordId = item.recordId,
                    kind = item.kind,
                    title = item.title,
                    summary = item.summary,
                    payload = CloudRecordMappers.jsonToMap(item.payloadJson),
                    deleted = false,
                    deletedAtMs = 0L,
                    clientUpdatedAtMs = item.clientUpdatedAtMs
                )
            }
            if (result.isSuccess) {
                localDb.pendingSyncDao().deleteById(item.recordId)
            } else {
                failedCount++
                localDb.pendingSyncDao().upsert(item.copy(retryCount = item.retryCount + 1))
            }
        }
        val now = System.currentTimeMillis()
        if (failedCount == 0) {
            prefsRepo.setLastSyncAtMs(now)
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.SYNCED,
                pendingCount = 0,
                lastSyncAtMs = now,
                message = "All changes synced to cloud"
            )
        } else {
            _syncState.value = _syncState.value.copy(
                status = SyncStatus.OFFLINE_PENDING,
                pendingCount = failedCount,
                message = "$failedCount change(s) waiting to retry"
            )
        }
    }

    suspend fun pullCloudNow(): Result<Int> {
        val uid = activeUid ?: return Result.failure(IllegalStateException("Not signed in."))
        if (!cloudRepo.isCloudAvailable() || safeCurrentUser(context)?.uid != uid) {
            return Result.failure(IllegalStateException("Cloud sync is unavailable in this build."))
        }
        _syncState.value = _syncState.value.copy(status = SyncStatus.SYNCING, message = "Syncing with cloud...")
        flushPendingQueue()
        val fetched = cloudRepo.fetchAllRecordsOnce()
        return fetched.map { records ->
            applyRemoteRecords(records)
            records.count { !it.deleted }
        }.onFailure { err ->
            _syncState.value = _syncState.value.copy(
                status = if (!cloudRepo.isOnline()) SyncStatus.OFFLINE_PENDING else SyncStatus.ERROR,
                message = err.localizedMessage ?: "Cloud sync failed"
            )
        }
    }

    suspend fun syncProfilePreferences(prefs: UserPreferences) {
        if (activeUid != null && cloudRepo.isOnline()) {
            cloudRepo.upsertUserProfile(prefs)
        }
    }

    private suspend fun pushAllLocalIfRemoteEmpty() {
        val existingRemote = cloudRepo.fetchAllRecordsOnce().getOrNull() ?: return
        if (existingRemote.isNotEmpty()) {
            applyRemoteRecords(existingRemote)
            return
        }
        val allLocal = collectAllActiveRecordsAsCloud()
        allLocal.forEach { rec ->
            cloudRepo.upsertRecord(
                recordId = rec.id,
                kind = rec.kind,
                title = rec.title,
                summary = rec.summary,
                payload = rec.payload,
                deleted = false,
                deletedAtMs = 0L,
                clientUpdatedAtMs = rec.clientUpdatedAtMs
            )
        }
        if (allLocal.isNotEmpty()) {
            val now = System.currentTimeMillis()
            prefsRepo.setLastSyncAtMs(now)
            _syncState.value = _syncState.value.copy(lastSyncAtMs = now)
        }
    }

    private suspend fun applyRemoteRecords(remoteRecords: List<CloudRecord>) {
        val pendingIds = localDb.pendingSyncDao().getAllSync().map { it.recordId }.toSet()
        val now = System.currentTimeMillis()
        val cutoff = now - RETENTION_30_DAYS_MS

        for (rec in remoteRecords) {
            if (rec.id in pendingIds) continue
            if (rec.deleted) {
                removeActiveRecordFromRoom(rec.kind, rec.id)
                if (rec.deletedAtMs >= cutoff) {
                    localDb.recentlyDeletedDao().upsert(
                        RecentlyDeletedEntity(
                            recordId = rec.id,
                            kind = rec.kind,
                            title = rec.title,
                            summary = rec.summary,
                            payloadJson = CloudRecordMappers.mapToJson(rec.payload),
                            deletedAtMs = rec.deletedAtMs
                        )
                    )
                } else {
                    localDb.recentlyDeletedDao().deleteById(rec.id)
                    cloudRepo.permanentlyDeleteRecord(rec.id)
                }
            } else {
                localDb.recentlyDeletedDao().deleteById(rec.id)
                applyActiveRecordToRoom(
                    kind = rec.kind,
                    syncId = rec.id,
                    payload = rec.payload,
                    remoteUpdatedAtMs = rec.clientUpdatedAtMs,
                    forceOverwrite = false
                )
            }
        }
        localDb.recentlyDeletedDao().deleteOlderThan(cutoff)
        prefsRepo.setLastSyncAtMs(now)
        _syncState.value = _syncState.value.copy(
            status = if (pendingIds.isEmpty()) SyncStatus.SYNCED else SyncStatus.OFFLINE_PENDING,
            pendingCount = pendingIds.size,
            lastSyncAtMs = now,
            message = if (pendingIds.isEmpty()) "All changes synced to cloud" else "${pendingIds.size} change(s) queued"
        )
    }

    private suspend fun applyActiveRecordToRoom(
        kind: String,
        syncId: String,
        payload: Map<String, Any?>,
        remoteUpdatedAtMs: Long,
        forceOverwrite: Boolean
    ) {
        when (kind) {
            "reminder" -> {
                val existing = localDb.reminderDao().getBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val entity = CloudRecordMappers.toReminder(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    val id = if (existing == null) localDb.reminderDao().insert(entity).toInt() else {
                        localDb.reminderDao().update(entity); existing.id
                    }
                    TaskFlowScheduler.scheduleReminder(context, entity.copy(id = id))
                }
            }
            "task" -> {
                val existing = localDb.taskDao().getBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val entity = CloudRecordMappers.toTask(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    if (existing == null) localDb.taskDao().insert(entity) else localDb.taskDao().update(entity)
                }
            }
            "alarm" -> {
                val existing = localDb.alarmDao().getBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val entity = CloudRecordMappers.toAlarm(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    val id = if (existing == null) localDb.alarmDao().insert(entity).toInt() else {
                        localDb.alarmDao().update(entity); existing.id
                    }
                    TaskFlowScheduler.scheduleAlarm(context, entity.copy(id = id))
                }
            }
            "event" -> {
                val existing = localDb.calendarEventDao().getBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val entity = CloudRecordMappers.toEvent(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    if (existing == null) localDb.calendarEventDao().insert(entity) else localDb.calendarEventDao().update(entity)
                }
            }
            "note" -> {
                val existing = localDb.noteDao().getBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val entity = CloudRecordMappers.toNote(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    if (existing == null) localDb.noteDao().insert(entity) else localDb.noteDao().update(entity)
                }
            }
            "habit" -> {
                val existing = localDb.habitDao().getHabitBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val (entity, dates) = CloudRecordMappers.toHabit(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    val habitId = if (existing == null) localDb.habitDao().insertHabit(entity).toInt() else {
                        localDb.habitDao().updateHabit(entity); existing.id
                    }
                    localDb.habitDao().deleteLogsForHabit(habitId)
                    dates.forEach { d -> localDb.habitDao().upsertLog(HabitLogEntity(habitId, d, true)) }
                }
            }
            "focus_session" -> {
                val existing = localDb.focusSessionDao().getBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val entity = CloudRecordMappers.toFocus(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    if (existing == null) localDb.focusSessionDao().insert(entity) else localDb.focusSessionDao().update(entity)
                }
            }
            "world_clock" -> {
                val existing = localDb.worldClockDao().getBySyncId(syncId)
                if (existing == null || forceOverwrite || SyncRules.shouldOverwriteLocal(existing.updatedAtMs, remoteUpdatedAtMs)) {
                    val entity = CloudRecordMappers.toWorldClock(syncId, payload, remoteUpdatedAtMs, existing?.id ?: 0)
                    if (existing == null) localDb.worldClockDao().insert(entity) else localDb.worldClockDao().update(entity)
                }
            }
        }
    }

    private suspend fun removeActiveRecordFromRoom(kind: String, syncId: String) {
        when (kind) {
            "reminder" -> {
                localDb.reminderDao().getBySyncId(syncId)?.let {
                    TaskFlowScheduler.cancelReminder(context, it.id)
                    localDb.reminderDao().deleteBySyncId(syncId)
                }
            }
            "task" -> localDb.taskDao().deleteBySyncId(syncId)
            "alarm" -> {
                localDb.alarmDao().getBySyncId(syncId)?.let {
                    TaskFlowScheduler.cancelAlarm(context, it.id)
                    localDb.alarmDao().deleteBySyncId(syncId)
                }
            }
            "event" -> localDb.calendarEventDao().deleteBySyncId(syncId)
            "note" -> localDb.noteDao().deleteBySyncId(syncId)
            "habit" -> {
                localDb.habitDao().getHabitBySyncId(syncId)?.let {
                    localDb.habitDao().deleteLogsForHabit(it.id)
                    localDb.habitDao().deleteHabitBySyncId(syncId)
                }
            }
            "focus_session" -> localDb.focusSessionDao().deleteBySyncId(syncId)
            "world_clock" -> localDb.worldClockDao().deleteBySyncId(syncId)
        }
    }

    private suspend fun collectAllActiveRecordsAsCloud(): List<CloudRecord> {
        val list = mutableListOf<CloudRecord>()
        localDb.reminderDao().getAllSync().forEach { r ->
            list.add(CloudRecord(id = r.syncId, kind = "reminder", title = r.title, summary = r.category, payload = CloudRecordMappers.reminderPayload(r), clientUpdatedAtMs = r.updatedAtMs))
        }
        localDb.taskDao().getAllSync().forEach { t ->
            list.add(CloudRecord(id = t.syncId, kind = "task", title = t.title, summary = t.category, payload = CloudRecordMappers.taskPayload(t), clientUpdatedAtMs = t.updatedAtMs))
        }
        localDb.alarmDao().getAllSync().forEach { a ->
            list.add(CloudRecord(id = a.syncId, kind = "alarm", title = a.label, summary = "%02d:%02d".format(a.hour, a.minute), payload = CloudRecordMappers.alarmPayload(a), clientUpdatedAtMs = a.updatedAtMs))
        }
        localDb.calendarEventDao().getAllSync().forEach { e ->
            list.add(CloudRecord(id = e.syncId, kind = "event", title = e.title, summary = e.dateKey, payload = CloudRecordMappers.eventPayload(e), clientUpdatedAtMs = e.updatedAtMs))
        }
        localDb.noteDao().getAllSync().forEach { n ->
            list.add(CloudRecord(id = n.syncId, kind = "note", title = n.title, summary = n.content.take(80), payload = CloudRecordMappers.notePayload(n), clientUpdatedAtMs = n.updatedAtMs))
        }
        val logsByHabit = localDb.habitDao().getAllLogsSync().groupBy { it.habitId }
        localDb.habitDao().getAllHabitsSync().forEach { h ->
            list.add(CloudRecord(id = h.syncId, kind = "habit", title = h.name, summary = "${h.targetPerDay}/day", payload = CloudRecordMappers.habitPayload(h, logsByHabit[h.id].orEmpty()), clientUpdatedAtMs = h.updatedAtMs))
        }
        localDb.focusSessionDao().getAllSync().forEach { f ->
            list.add(CloudRecord(id = f.syncId, kind = "focus_session", title = f.label, summary = "${f.durationMinutes} min", payload = CloudRecordMappers.focusPayload(f), clientUpdatedAtMs = f.updatedAtMs))
        }
        localDb.worldClockDao().getAllSync().forEach { c ->
            list.add(CloudRecord(id = c.syncId, kind = "world_clock", title = c.city, summary = c.country, payload = CloudRecordMappers.worldClockPayload(c), clientUpdatedAtMs = c.updatedAtMs))
        }
        return list
    }

    suspend fun createBackup(label: String, backupType: String = "MANUAL"): Result<BackupSnapshot> {
        val records = collectAllActiveRecordsAsCloud()
        val result = cloudRepo.createBackupSnapshot(label, backupType, records)
        result.onSuccess {
            val now = System.currentTimeMillis()
            prefsRepo.setLastBackupAtMs(now)
            _syncState.value = _syncState.value.copy(lastBackupAtMs = now)
        }
        return result
    }

    suspend fun restoreFromBackup(snapshot: BackupSnapshot): Result<Int> {
        return try {
            val now = System.currentTimeMillis()
            var count = 0
            for (raw in snapshot.snapshotItems) {
                val recordId = raw["recordId"] as? String ?: continue
                val kind = raw["kind"] as? String ?: continue
                val title = raw["title"] as? String ?: "Restored Item"
                val summary = raw["summary"] as? String ?: ""
                @Suppress("UNCHECKED_CAST")
                val payload = (raw["payload"] as? Map<String, Any?>) ?: emptyMap()
                applyActiveRecordToRoom(kind, recordId, payload, now, forceOverwrite = true)
                localDb.recentlyDeletedDao().deleteById(recordId)
                enqueueUpsert(recordId, kind, title, summary, payload, now)
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAllCloudData(): Result<Unit> = cloudRepo.deleteAllUserCloudData()
}
