package com.example.myapp.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "call_nudge_prefs")

class SettingsRepository(private val context: Context) {

    private val dataStore get() = context.dataStore

    val settings: Flow<ReminderSettings> = dataStore.data.map { prefs ->
        ReminderSettings(
            defaultReminderIntervalMinutes = prefs[KEY_INTERVAL] ?: 30,
            lastScanTimeMillis = prefs[KEY_LAST_SCAN] ?: 0L,
            lastNotificationTimeMillis = prefs[KEY_LAST_NOTIFICATION] ?: 0L
        )
    }

    suspend fun setDefaultInterval(minutes: Int) {
        dataStore.edit { it[KEY_INTERVAL] = minutes }
    }

    suspend fun setLastScanTime(millis: Long) {
        dataStore.edit { it[KEY_LAST_SCAN] = millis }
    }

    suspend fun setLastNotificationTime(millis: Long) {
        dataStore.edit { it[KEY_LAST_NOTIFICATION] = millis }
    }

    companion object {
        private val KEY_INTERVAL = intPreferencesKey("default_reminder_interval_minutes")
        private val KEY_LAST_SCAN = longPreferencesKey("last_scan_time_millis")
        private val KEY_LAST_NOTIFICATION = longPreferencesKey("last_notification_time_millis")
    }
}
