package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileCloud(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val phoneNumber: String = "",
    val themeMode: String = "SYSTEM",
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val defaultSoundKey: String = "default",
    val language: String = "English",
    val selectedWeatherCity: String = "Mumbai",
    val favoriteToolsCsv: String = "alarm,timer,weather,focus,habits,notes",
    val privacyHidePreviews: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val lastBackupAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = "note",
    val title: String = "",
    val summary: String = "",
    val payload: Map<String, Any?> = emptyMap(),
    val deleted: Boolean = false,
    val deletedAtMs: Long = 0L,
    val clientUpdatedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BackupSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Backup",
    val backupType: String = "MANUAL",
    val itemCount: Long = 0L,
    val noteCount: Long = 0L,
    val reminderCount: Long = 0L,
    val taskCount: Long = 0L,
    val eventCount: Long = 0L,
    val habitCount: Long = 0L,
    val status: String = "COMPLETED",
    val snapshotItems: List<Map<String, Any?>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class SyncStatus {
    SYNCED,
    SYNCING,
    OFFLINE_PENDING,
    ERROR
}

data class SyncBannerState(
    val status: SyncStatus = SyncStatus.SYNCED,
    val pendingCount: Int = 0,
    val lastSyncAtMs: Long = 0L,
    val lastBackupAtMs: Long = 0L,
    val message: String = "All changes synced to cloud"
)

const val RETENTION_30_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
