package com.example.data.cloud

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.R
import com.example.auth.isFirebaseAvailable
import com.example.data.local.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class TaskFlowCloudRepository(
    private val context: Context,
    private val injectedDb: FirebaseFirestore? = null
) {
    private val appContext = context.applicationContext

    private val db: FirebaseFirestore? by lazy {
        if (injectedDb != null) return@lazy injectedDb
        if (!isFirebaseAvailable(appContext)) return@lazy null
        runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.getOrNull()
    }

    private val auth: FirebaseAuth? by lazy {
        if (!isFirebaseAvailable(appContext)) return@lazy null
        runCatching { Firebase.auth }.getOrNull()
    }

    fun isCloudAvailable(): Boolean = db != null && auth != null

    private fun requireDb(): FirebaseFirestore =
        db ?: throw IllegalStateException("Cloud database is not configured in this build.")

    private fun requireUserId(): String {
        val uid = auth?.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in before accessing cloud data.")
        }
        return uid
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { UUID.randomUUID().toString().replace("-", "").take(20) }.take(120)
    }

    fun observeProfile(expectedUid: String): Flow<UserProfileCloud?> {
        val database = db ?: return emptyFlow()
        val firebaseAuth = auth ?: return emptyFlow()
        return flow {
            val uid = requireUserId()
            if (uid != expectedUid) return@flow
            val path = "users/$uid"
            emitAll(
                database.collection("users").document(uid)
                    .snapshots()
                    .map { snap -> snap.toObject(UserProfileCloud::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        if (firebaseAuth.currentUser?.uid == uid) {
                            handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeRecords(expectedUid: String): Flow<List<CloudRecord>> {
        val database = db ?: return emptyFlow()
        val firebaseAuth = auth ?: return emptyFlow()
        return flow {
            val uid = requireUserId()
            if (uid != expectedUid) return@flow
            val path = "users/$uid/records"
            emitAll(
                database.collection("users").document(uid).collection("records")
                    .snapshots()
                    .map { snap -> snap.toObjects(CloudRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        if (firebaseAuth.currentUser?.uid == uid) {
                            handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeBackups(expectedUid: String): Flow<List<BackupSnapshot>> {
        val database = db ?: return emptyFlow()
        val firebaseAuth = auth ?: return emptyFlow()
        return flow {
            val uid = requireUserId()
            if (uid != expectedUid) return@flow
            val path = "users/$uid/backups"
            emitAll(
                database.collection("users").document(uid).collection("backups")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(BackupSnapshot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        if (firebaseAuth.currentUser?.uid == uid) {
                            handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    suspend fun upsertUserProfile(prefs: UserPreferences, lastBackupAtMs: Long? = null): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val user = auth?.currentUser
            val docRef = requireDb().collection("users").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            val displayName = (prefs.userName.ifBlank { user?.displayName.orEmpty() }).ifBlank { "TaskFlow User" }.take(120)
            val fields = mutableMapOf<String, Any?>(
                "displayName" to displayName,
                "email" to (user?.email ?: "").take(254),
                "photoUrl" to (user?.photoUrl?.toString() ?: "").take(1024),
                "phoneNumber" to (user?.phoneNumber ?: "").take(32),
                "themeMode" to prefs.themeMode.takeIf { it in listOf("SYSTEM", "LIGHT", "DARK") }.orEmpty().ifBlank { "SYSTEM" },
                "notificationsEnabled" to prefs.notificationsEnabled,
                "vibrationEnabled" to prefs.vibrationEnabled,
                "defaultSoundKey" to prefs.defaultSoundKey.take(40),
                "language" to prefs.language.take(40),
                "selectedWeatherCity" to prefs.selectedWeatherCity.take(80),
                "favoriteToolsCsv" to prefs.favoriteTools.joinToString(",").take(300),
                "privacyHidePreviews" to prefs.privacyHidePreviews,
                "autoBackupEnabled" to prefs.autoBackupEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lastBackupAtMs != null) {
                fields["lastBackupAtMs"] = lastBackupAtMs.coerceAtLeast(0L)
            }
            if (!existing.exists()) {
                fields["userId"] = uid
                fields["lastBackupAtMs"] = (lastBackupAtMs ?: 0L).coerceAtLeast(0L)
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields.filterValues { it != null }).await()
            } else {
                docRef.update(fields.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRecord(
        recordId: String,
        kind: String,
        title: String,
        summary: String,
        payload: Map<String, Any?>,
        deleted: Boolean,
        deletedAtMs: Long,
        clientUpdatedAtMs: Long
    ): Result<Unit> {
        var path = "users/unauthenticated/records/$recordId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(recordId)
            val docRef = requireDb().collection("users").document(uid).collection("records").document(safeId)
            path = docRef.path
            val existing = docRef.get().await()
            val cleanPayload = payload.filterValues { it != null }.entries.take(30).associate { it.key to it.value }
            val safeTitle = title.ifBlank { "Untitled" }.take(240)
            val safeSummary = summary.take(500)

            if (!existing.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "kind" to kind,
                    "title" to safeTitle,
                    "summary" to safeSummary,
                    "payload" to cleanPayload,
                    "deleted" to deleted,
                    "deletedAtMs" to deletedAtMs.coerceAtLeast(0L),
                    "clientUpdatedAtMs" to clientUpdatedAtMs.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createMap).await()
            } else {
                val remoteUpdated = existing.getLong("clientUpdatedAtMs") ?: 0L
                // Last-write-wins conflict protection
                if (clientUpdatedAtMs >= remoteUpdated) {
                    val updateMap = mapOf(
                        "title" to safeTitle,
                        "summary" to safeSummary,
                        "payload" to cleanPayload,
                        "deleted" to deleted,
                        "deletedAtMs" to deletedAtMs.coerceAtLeast(0L),
                        "clientUpdatedAtMs" to clientUpdatedAtMs.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updateMap).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setRecordSoftDeleted(recordId: String, deleted: Boolean, deletedAtMs: Long): Result<Unit> {
        var path = "users/unauthenticated/records/$recordId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(recordId)
            val docRef = requireDb().collection("users").document(uid).collection("records").document(safeId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "deleted" to deleted,
                    "deletedAtMs" to if (deleted) deletedAtMs.coerceAtLeast(0L) else 0L,
                    "clientUpdatedAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun permanentlyDeleteRecord(recordId: String): Result<Unit> {
        var path = "users/unauthenticated/records/$recordId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeId(recordId)
            val docRef = requireDb().collection("users").document(uid).collection("records").document(safeId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createBackupSnapshot(
        label: String,
        backupType: String,
        activeRecords: List<CloudRecord>
    ): Result<BackupSnapshot> {
        var path = "users/unauthenticated/backups"
        return try {
            val uid = requireUserId()
            val backupId = "bk_${System.currentTimeMillis()}"
            val docRef = requireDb().collection("users").document(uid).collection("backups").document(backupId)
            path = docRef.path

            val boundedItems = activeRecords.take(150).map { rec ->
                mapOf(
                    "recordId" to sanitizeId(rec.id),
                    "kind" to rec.kind,
                    "title" to rec.title.take(240),
                    "summary" to rec.summary.take(500),
                    "payload" to rec.payload.filterValues { it != null }
                )
            }
            val nowMs = System.currentTimeMillis()
            val noteCount = activeRecords.count { it.kind == "note" }.toLong()
            val reminderCount = activeRecords.count { it.kind == "reminder" }.toLong()
            val taskCount = activeRecords.count { it.kind == "task" }.toLong()
            val eventCount = activeRecords.count { it.kind == "event" }.toLong()
            val habitCount = activeRecords.count { it.kind == "habit" }.toLong()

            val payload = mapOf(
                "userId" to uid,
                "label" to label.ifBlank { "Backup" }.take(80),
                "backupType" to if (backupType == "AUTO") "AUTO" else "MANUAL",
                "itemCount" to activeRecords.size.toLong().coerceAtMost(5000L),
                "noteCount" to noteCount,
                "reminderCount" to reminderCount,
                "taskCount" to taskCount,
                "eventCount" to eventCount,
                "habitCount" to habitCount,
                "status" to "COMPLETED",
                "snapshotItems" to boundedItems,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            val userDoc = requireDb().collection("users").document(uid)
            val profileSnap = userDoc.get().await()
            if (profileSnap.exists()) {
                userDoc.update(
                    mapOf(
                        "lastBackupAtMs" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(
                BackupSnapshot(
                    id = backupId,
                    userId = uid,
                    label = label,
                    backupType = backupType,
                    itemCount = activeRecords.size.toLong(),
                    noteCount = noteCount,
                    reminderCount = reminderCount,
                    taskCount = taskCount,
                    eventCount = eventCount,
                    habitCount = habitCount,
                    status = "COMPLETED",
                    snapshotItems = boundedItems
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBackup(backupId: String): Result<Unit> {
        var path = "users/unauthenticated/backups/$backupId"
        return try {
            val uid = requireUserId()
            val docRef = requireDb().collection("users").document(uid).collection("backups").document(sanitizeId(backupId))
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllRecordsOnce(): Result<List<CloudRecord>> {
        var path = "users/unauthenticated/records"
        return try {
            val uid = requireUserId()
            val col = requireDb().collection("users").document(uid).collection("records")
            path = col.path
            val snap = col.get().await()
            Result.success(snap.toObjects(CloudRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserCloudData(): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val database = requireDb()
            val recordsSnap = database.collection("users").document(uid).collection("records").get().await()
            recordsSnap.documents.forEach { it.reference.delete().await() }
            val backupsSnap = database.collection("users").document(uid).collection("backups").get().await()
            backupsSnap.documents.forEach { it.reference.delete().await() }
            database.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
