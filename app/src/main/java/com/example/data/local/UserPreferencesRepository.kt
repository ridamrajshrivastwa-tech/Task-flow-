package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.taskFlowDataStore: DataStore<Preferences> by preferencesDataStore(name = "taskflow_prefs")

data class UserPreferences(
    val userName: String = "",
    val themeMode: String = "BLUE_PURPLE", // BLUE_PURPLE, LIGHT, DARK, BLACK_BLUE, WHITE_BLUE
    val accentKey: String = "PURPLE",      // BLUE, PURPLE, CYAN, ROSE, EMERALD, AMBER, INDIGO
    val cardStyle: String = "ELEVATED",    // ELEVATED, GLASS, FLAT
    val backgroundStyle: String = "AURORA", // AURORA, MIDNIGHT, SERENITY, GALLERY, GRADIENT, SOLID, SOFT
    val customBackgroundVersion: Long = 0L,
    val backgroundDimAlpha: Float = 0.25f,
    val iconStyle: String = "GRADIENT",    // GRADIENT, SOFT
    val fontScale: Float = 1.0f,
    val use24HourClock: Boolean = false,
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
    val lastBackupAtMs: Long = 0L,
    // RR REMINDER extensions persisted cleanly without destructive Room migration
    val myDaySectionsCsv: String = "CLOCK,WEATHER,ALARMS,REMINDERS,TASKS,EVENTS,HABITS,SHORTCUTS",
    val dailyFocusTargetMinutes: Int = 60,
    val smartWakeAlarmIdsCsv: String = "",
    val favoriteWorldClockIdsCsv: String = "",
    val meditationFavoritesCsv: String = "rain,ocean,instrumental",
    val meditationMixesJson: String = "[]",
    val meditationHistoryJson: String = "[]",
    val privateNotePin: String = "",
    val lockedNoteIdsCsv: String = "",
    val reminderMetaJson: String = "{}",
    val heyReminderEnabled: Boolean = true,
    // Brahmastra Edition zero-migration metadata
    val taskMetaJson: String = "{}",
    val noteMetaJson: String = "{}",
    val habitMetaJson: String = "{}",
    val alarmHistoryJson: String = "[]",
    val bedtimeScheduleJson: String = "{}",
    val defaultAlarmSoundKey: String = "alarm_seven_am_breakthrough",
    val defaultTimerSoundKey: String = "reminder_rapid_beep",
    val defaultTimerMinutes: Int = 20,
    val multiTimersJson: String = "[]",
    val appLockEnabled: Boolean = false,
    val appLockPinHash: String = "",
    val appLockTimeoutSeconds: Int = 30,
    val appLockHideRecents: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_KEY = stringPreferencesKey("accent_key")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val BACKGROUND_STYLE = stringPreferencesKey("background_style")
        val CUSTOM_BG_VERSION = longPreferencesKey("custom_bg_version")
        val BG_DIM_ALPHA = floatPreferencesKey("bg_dim_alpha")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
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
        val MY_DAY_SECTIONS = stringPreferencesKey("my_day_sections_csv")
        val DAILY_FOCUS_TARGET = intPreferencesKey("daily_focus_target_min")
        val SMART_WAKE_ALARM_IDS = stringPreferencesKey("smart_wake_alarm_ids")
        val FAVORITE_CLOCK_IDS = stringPreferencesKey("favorite_clock_ids")
        val MEDITATION_FAVS = stringPreferencesKey("meditation_favorites_csv")
        val MEDITATION_MIXES = stringPreferencesKey("meditation_mixes_json")
        val MEDITATION_HISTORY = stringPreferencesKey("meditation_history_json")
        val PRIVATE_NOTE_PIN = stringPreferencesKey("private_note_pin")
        val LOCKED_NOTE_IDS = stringPreferencesKey("locked_note_ids_csv")
        val REMINDER_META = stringPreferencesKey("reminder_meta_json")
        val HEY_REMINDER_ENABLED = booleanPreferencesKey("hey_reminder_enabled")
        val TASK_META = stringPreferencesKey("task_meta_json")
        val NOTE_META = stringPreferencesKey("note_meta_json")
        val HABIT_META = stringPreferencesKey("habit_meta_json")
        val ALARM_HISTORY = stringPreferencesKey("alarm_history_json")
        val BEDTIME_SCHEDULE = stringPreferencesKey("bedtime_schedule_json")
        val DEFAULT_ALARM_SOUND = stringPreferencesKey("default_alarm_sound_key")
        val DEFAULT_TIMER_SOUND = stringPreferencesKey("default_timer_sound_key")
        val DEFAULT_TIMER_MIN = intPreferencesKey("default_timer_minutes")
        val MULTI_TIMERS = stringPreferencesKey("multi_timers_json")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val APP_LOCK_TIMEOUT_SEC = intPreferencesKey("app_lock_timeout_sec")
        val APP_LOCK_HIDE_RECENTS = booleanPreferencesKey("app_lock_hide_recents")
    }

    val preferences: Flow<UserPreferences> = context.taskFlowDataStore.data.map { prefs ->
        val favCsv = prefs[Keys.FAVORITE_TOOLS] ?: "alarm,timer,weather,focus,habits,notes"
        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "",
            themeMode = prefs[Keys.THEME_MODE] ?: "BLUE_PURPLE",
            accentKey = prefs[Keys.ACCENT_KEY] ?: "PURPLE",
            cardStyle = prefs[Keys.CARD_STYLE] ?: "ELEVATED",
            backgroundStyle = prefs[Keys.BACKGROUND_STYLE] ?: "AURORA",
            customBackgroundVersion = prefs[Keys.CUSTOM_BG_VERSION] ?: 0L,
            backgroundDimAlpha = (prefs[Keys.BG_DIM_ALPHA] ?: 0.25f).coerceIn(0.0f, 0.78f),
            iconStyle = prefs[Keys.ICON_STYLE] ?: "GRADIENT",
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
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
            lastBackupAtMs = prefs[Keys.LAST_BACKUP_AT_MS] ?: 0L,
            myDaySectionsCsv = prefs[Keys.MY_DAY_SECTIONS]
                ?: "CLOCK,WEATHER,ALARMS,REMINDERS,TASKS,EVENTS,HABITS,SHORTCUTS",
            dailyFocusTargetMinutes = prefs[Keys.DAILY_FOCUS_TARGET] ?: 60,
            smartWakeAlarmIdsCsv = prefs[Keys.SMART_WAKE_ALARM_IDS] ?: "",
            favoriteWorldClockIdsCsv = prefs[Keys.FAVORITE_CLOCK_IDS] ?: "",
            meditationFavoritesCsv = prefs[Keys.MEDITATION_FAVS] ?: "rain,ocean,instrumental",
            meditationMixesJson = prefs[Keys.MEDITATION_MIXES] ?: "[]",
            meditationHistoryJson = prefs[Keys.MEDITATION_HISTORY] ?: "[]",
            privateNotePin = prefs[Keys.PRIVATE_NOTE_PIN] ?: "",
            lockedNoteIdsCsv = prefs[Keys.LOCKED_NOTE_IDS] ?: "",
            reminderMetaJson = prefs[Keys.REMINDER_META] ?: "{}",
            heyReminderEnabled = prefs[Keys.HEY_REMINDER_ENABLED] ?: true,
            taskMetaJson = prefs[Keys.TASK_META] ?: "{}",
            noteMetaJson = prefs[Keys.NOTE_META] ?: "{}",
            habitMetaJson = prefs[Keys.HABIT_META] ?: "{}",
            alarmHistoryJson = prefs[Keys.ALARM_HISTORY] ?: "[]",
            bedtimeScheduleJson = prefs[Keys.BEDTIME_SCHEDULE] ?: "{}",
            defaultAlarmSoundKey = prefs[Keys.DEFAULT_ALARM_SOUND] ?: "alarm_seven_am_breakthrough",
            defaultTimerSoundKey = prefs[Keys.DEFAULT_TIMER_SOUND] ?: "reminder_rapid_beep",
            defaultTimerMinutes = prefs[Keys.DEFAULT_TIMER_MIN] ?: 20,
            multiTimersJson = prefs[Keys.MULTI_TIMERS] ?: "[]",
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH] ?: "",
            appLockTimeoutSeconds = prefs[Keys.APP_LOCK_TIMEOUT_SEC] ?: 30,
            appLockHideRecents = prefs[Keys.APP_LOCK_HIDE_RECENTS] ?: true
        )
    }

    suspend fun setUserName(name: String) {
        context.taskFlowDataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setThemeMode(mode: String) {
        context.taskFlowDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setAccentKey(key: String) {
        context.taskFlowDataStore.edit { it[Keys.ACCENT_KEY] = key }
    }

    suspend fun setCardStyle(style: String) {
        context.taskFlowDataStore.edit { it[Keys.CARD_STYLE] = style }
    }

    suspend fun setBackgroundStyle(style: String) {
        context.taskFlowDataStore.edit { it[Keys.BACKGROUND_STYLE] = style }
    }

    suspend fun setCustomBackgroundVersion(version: Long) {
        context.taskFlowDataStore.edit { it[Keys.CUSTOM_BG_VERSION] = version }
    }

    suspend fun setBackgroundDimAlpha(alpha: Float) {
        context.taskFlowDataStore.edit { it[Keys.BG_DIM_ALPHA] = alpha.coerceIn(0.0f, 0.78f) }
    }

    suspend fun setIconStyle(style: String) {
        context.taskFlowDataStore.edit { it[Keys.ICON_STYLE] = style }
    }

    suspend fun setFontScale(scale: Float) {
        context.taskFlowDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.88f, 1.2f) }
    }

    suspend fun setUse24HourClock(use24h: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.USE_24H_CLOCK] = use24h }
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

    suspend fun setMyDaySectionsCsv(csv: String) {
        context.taskFlowDataStore.edit { it[Keys.MY_DAY_SECTIONS] = csv }
    }

    suspend fun setDailyFocusTargetMinutes(minutes: Int) {
        context.taskFlowDataStore.edit { it[Keys.DAILY_FOCUS_TARGET] = minutes.coerceIn(10, 480) }
    }

    suspend fun setSmartWakeAlarm(alarmId: Int, enabled: Boolean) {
        context.taskFlowDataStore.edit { prefs ->
            val set = (prefs[Keys.SMART_WAKE_ALARM_IDS] ?: "")
                .split(",").mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
            if (enabled) set.add(alarmId) else set.remove(alarmId)
            prefs[Keys.SMART_WAKE_ALARM_IDS] = set.sorted().joinToString(",")
        }
    }

    suspend fun toggleFavoriteWorldClock(clockId: Int) {
        context.taskFlowDataStore.edit { prefs ->
            val set = (prefs[Keys.FAVORITE_CLOCK_IDS] ?: "")
                .split(",").mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
            if (clockId in set) set.remove(clockId) else set.add(clockId)
            prefs[Keys.FAVORITE_CLOCK_IDS] = set.sorted().joinToString(",")
        }
    }

    suspend fun toggleMeditationFavorite(soundKey: String) {
        context.taskFlowDataStore.edit { prefs ->
            val set = (prefs[Keys.MEDITATION_FAVS] ?: "rain,ocean,instrumental")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
            if (soundKey in set) set.remove(soundKey) else set.add(soundKey)
            prefs[Keys.MEDITATION_FAVS] = set.joinToString(",")
        }
    }

    suspend fun setMeditationMixesJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.MEDITATION_MIXES] = json }
    }

    suspend fun setMeditationHistoryJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.MEDITATION_HISTORY] = json }
    }

    suspend fun setPrivateNotePin(pin: String) {
        context.taskFlowDataStore.edit { it[Keys.PRIVATE_NOTE_PIN] = pin }
    }

    suspend fun toggleLockedNote(noteId: Int) {
        context.taskFlowDataStore.edit { prefs ->
            val set = (prefs[Keys.LOCKED_NOTE_IDS] ?: "")
                .split(",").mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
            if (noteId in set) set.remove(noteId) else set.add(noteId)
            prefs[Keys.LOCKED_NOTE_IDS] = set.sorted().joinToString(",")
        }
    }

    suspend fun setReminderMetaJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.REMINDER_META] = json }
    }

    suspend fun setHeyReminderEnabled(enabled: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.HEY_REMINDER_ENABLED] = enabled }
    }

    suspend fun setTaskMetaJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.TASK_META] = json }
    }

    suspend fun setNoteMetaJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.NOTE_META] = json }
    }

    suspend fun setHabitMetaJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.HABIT_META] = json }
    }

    suspend fun setAlarmHistoryJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.ALARM_HISTORY] = json }
    }

    suspend fun setBedtimeScheduleJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.BEDTIME_SCHEDULE] = json }
    }

    suspend fun setDefaultAlarmSoundKey(soundKey: String) {
        context.taskFlowDataStore.edit { it[Keys.DEFAULT_ALARM_SOUND] = soundKey }
    }

    suspend fun setDefaultTimerSoundKey(soundKey: String) {
        context.taskFlowDataStore.edit { it[Keys.DEFAULT_TIMER_SOUND] = soundKey }
    }

    suspend fun setDefaultTimerMinutes(minutes: Int) {
        context.taskFlowDataStore.edit { it[Keys.DEFAULT_TIMER_MIN] = minutes.coerceIn(1, 360) }
    }

    suspend fun setMultiTimersJson(json: String) {
        context.taskFlowDataStore.edit { it[Keys.MULTI_TIMERS] = json }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setAppLockPinHash(pinHash: String) {
        context.taskFlowDataStore.edit { it[Keys.APP_LOCK_PIN_HASH] = pinHash }
    }

    suspend fun setAppLockTimeoutSeconds(seconds: Int) {
        context.taskFlowDataStore.edit { it[Keys.APP_LOCK_TIMEOUT_SEC] = seconds.coerceAtLeast(0) }
    }

    suspend fun setAppLockHideRecents(hide: Boolean) {
        context.taskFlowDataStore.edit { it[Keys.APP_LOCK_HIDE_RECENTS] = hide }
    }

    suspend fun appendAlarmHistoryEvent(alarmId: Int, label: String, event: String) {
        context.taskFlowDataStore.edit { prefs ->
            val current = BrahmastraCodec.decodeAlarmHistory(prefs[Keys.ALARM_HISTORY] ?: "[]")
            val entry = AlarmHistoryEntry(
                id = "ah_${System.currentTimeMillis()}_${alarmId}",
                alarmId = alarmId,
                label = label.ifBlank { "Alarm" },
                event = event,
                timestampMs = System.currentTimeMillis()
            )
            prefs[Keys.ALARM_HISTORY] = BrahmastraCodec.encodeAlarmHistory(listOf(entry) + current)
        }
    }

    suspend fun clearSessionTimestamps() {
        context.taskFlowDataStore.edit {
            it[Keys.LAST_SYNC_AT_MS] = 0L
            it[Keys.LAST_BACKUP_AT_MS] = 0L
        }
    }
}
