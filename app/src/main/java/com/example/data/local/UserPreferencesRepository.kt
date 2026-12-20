package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.taskFlowDataStore: DataStore<Preferences> by preferencesDataStore(name = "taskflow_prefs")

data class UserPreferences(
    val userName: String = "",
    val themeMode: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    val hasCompletedOnboarding: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val defaultSoundKey: String = "default",
    val language: String = "English",
    val selectedWeatherCity: String = "Mumbai",
    val favoriteTools: List<String> = listOf("alarm", "timer", "weather", "focus", "habits", "notes"),
    val privacyHidePreviews: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val lastSyncAtMs: Long = 0L,
    val lastBackupAtMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val DEFAULT_SOUND_KEY = stringPreferencesKey("default_sound_key")
        val LANGUAGE = stringPreferencesKey("language")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val FAVORITE_TOOLS = stringPreferencesKey("favorite_tools")
        val PRIVACY_HIDE_PREVIEWS = booleanPreferencesKey("privacy_hide_previews")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_SYNC_AT_MS = longPreferencesKey("last_sync_at_ms")
        val LAST_BACKUP_AT_MS = longPreferencesKey("last_backup_at_ms")
    }

    val preferences: Flow<UserPreferences> = context.taskFlowDataStore.data.map { prefs ->
        val favCsv = prefs[Keys.FAVORITE_TOOLS] ?: "alarm,timer,weather,focus,habits,notes"
        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "",
            themeMode = prefs[Keys.THEME_MODE] ?: "SYSTEM",
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            defaultSoundKey = prefs[Keys.DEFAULT_SOUND_KEY] ?: "default",
            language = prefs[Keys.LANGUAGE] ?: "English",
            selectedWeatherCity = prefs[Keys.WEATHER_CITY] ?: "Mumbai",
            favoriteTools = favCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
            privacyHidePreviews = prefs[Keys.PRIVACY_HIDE_PREVIEWS] ?: false,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastSyncAtMs = prefs[Keys.LAST_SYNC_AT_MS] ?: 0L,
            lastBackupAtMs = prefs[Keys.LAST_BACKUP_AT_MS] ?: 0L
        )
    }

    suspend fun setUserName(name: String) {
        context.taskFlowDataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setThemeMode(mode: String) {
        context.taskFlowDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setOnboardingComplete(done: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setDefaultSoundKey(soundKey: String) {
        context.taskFlowDataStore.edit { it[Keys.DEFAULT_SOUND_KEY] = soundKey }
    }

    suspend fun setLanguage(language: String) {
        context.taskFlowDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setSelectedWeatherCity(city: String) {
        context.taskFlowDataStore.edit { it[Keys.WEATHER_CITY] = city }
    }

    suspend fun toggleFavoriteTool(toolId: String) {
        context.taskFlowDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_TOOLS] ?: "alarm,timer,weather,focus,habits,notes")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            if (toolId in current) current.remove(toolId) else current.add(toolId)
            prefs[Keys.FAVORITE_TOOLS] = current.joinToString(",")
        }
    }

    suspend fun setPrivacyHidePreviews(hide: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.PRIVACY_HIDE_PREVIEWS] = hide }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setLastSyncAtMs(ts: Long) {
        context.taskFlowDataStore.edit { it[Keys.LAST_SYNC_AT_MS] = ts }
    }

    suspend fun setLastBackupAtMs(ts: Long) {
        context.taskFlowDataStore.edit { it[Keys.LAST_BACKUP_AT_MS] = ts }
    }

    suspend fun clearSessionTimestamps() {
        context.taskFlowDataStore.edit {
            it[Keys.LAST_SYNC_AT_MS] = 0L
            it[Keys.LAST_BACKUP_AT_MS] = 0L
        }
    }
}
