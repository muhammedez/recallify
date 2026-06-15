package com.muhammedez.recallify.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "recallify_prefs")

class SettingsRepository(private val context: Context) {

    private val dataStore get() = context.dataStore

    val settings: Flow<ReminderSettings> = dataStore.data.map { prefs ->
        ReminderSettings(
            defaultReminderIntervalMinutes = prefs[KEY_INTERVAL] ?: 30,
            lastScanTimeMillis = prefs[KEY_LAST_SCAN] ?: 0L,
            lastNotificationTimeMillis = prefs[KEY_LAST_NOTIFICATION] ?: 0L,
            lastWorkerRunAt = prefs[KEY_LAST_WORKER_RUN] ?: 0L,
            maxRepeatCount = prefs[KEY_MAX_REPEAT] ?: 0,
            quietHoursEnabled = prefs[KEY_QUIET_ENABLED] ?: false,
            quietHoursStartMinutes = prefs[KEY_QUIET_START] ?: (22 * 60),
            quietHoursEndMinutes = prefs[KEY_QUIET_END] ?: (7 * 60),
            historyCleanupDays = prefs[KEY_HISTORY_CLEANUP] ?: 30,
            hasCompletedOnboarding = prefs[KEY_ONBOARDING] ?: false,
            soundEnabled = prefs[KEY_SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[KEY_VIBRATION_ENABLED] ?: true
        )
    }

    suspend fun setDefaultInterval(minutes: Int) {
        dataStore.edit { it[KEY_INTERVAL] = minutes }
    }

    suspend fun setDefaultReminderInterval(minutes: Int) {
        dataStore.edit { it[KEY_INTERVAL] = minutes }
    }

    suspend fun setLastScanTime(millis: Long) {
        dataStore.edit { it[KEY_LAST_SCAN] = millis }
    }

    suspend fun setLastNotificationTime(millis: Long) {
        dataStore.edit { it[KEY_LAST_NOTIFICATION] = millis }
    }

    suspend fun setLastWorkerRunAt(millis: Long) {
        dataStore.edit { it[KEY_LAST_WORKER_RUN] = millis }
    }

    suspend fun setMaxRepeatCount(count: Int) {
        dataStore.edit { it[KEY_MAX_REPEAT] = count }
    }

    suspend fun setQuietHours(enabled: Boolean, startMinutes: Int, endMinutes: Int) {
        dataStore.edit {
            it[KEY_QUIET_ENABLED] = enabled
            it[KEY_QUIET_START] = startMinutes
            it[KEY_QUIET_END] = endMinutes
        }
    }

    suspend fun setQuietHoursEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_QUIET_ENABLED] = enabled }
    }

    suspend fun setQuietHoursStart(minutes: Int) {
        dataStore.edit { it[KEY_QUIET_START] = minutes }
    }

    suspend fun setQuietHoursEnd(minutes: Int) {
        dataStore.edit { it[KEY_QUIET_END] = minutes }
    }

    suspend fun setHistoryCleanupDays(days: Int) {
        dataStore.edit { it[KEY_HISTORY_CLEANUP] = days }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING] = completed }
    }

    suspend fun resetOnboarding() {
        dataStore.edit { it.remove(KEY_ONBOARDING) }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_SOUND_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        dataStore.edit { it[KEY_VIBRATION_ENABLED] = enabled }
    }

    companion object {
        private val KEY_INTERVAL = intPreferencesKey("default_reminder_interval_minutes")
        private val KEY_LAST_SCAN = longPreferencesKey("last_scan_time_millis")
        private val KEY_LAST_NOTIFICATION = longPreferencesKey("last_notification_time_millis")
        private val KEY_LAST_WORKER_RUN = longPreferencesKey("last_worker_run_at")
        private val KEY_MAX_REPEAT = intPreferencesKey("max_repeat_count")
        private val KEY_QUIET_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        private val KEY_QUIET_START = intPreferencesKey("quiet_hours_start_minutes")
        private val KEY_QUIET_END = intPreferencesKey("quiet_hours_end_minutes")
        private val KEY_HISTORY_CLEANUP = intPreferencesKey("history_cleanup_days")
        private val KEY_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    }
}
