package com.muhammedez.recallify.data

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("recallify_settings", Context.MODE_PRIVATE)

    var defaultReminderIntervalMinutes: Int
        get() = prefs.getInt(KEY_INTERVAL, 30)
        set(value) = prefs.edit().putInt(KEY_INTERVAL, value).apply()

    var maxRepeatCount: Int
        get() = prefs.getInt(KEY_MAX_REPEAT, 0)
        set(value) = prefs.edit().putInt(KEY_MAX_REPEAT, value).apply()

    var quietHoursEnabled: Boolean
        get() = prefs.getBoolean(KEY_QUIET_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_QUIET_ENABLED, value).apply()

    var quietHoursStartMinutes: Int
        get() = prefs.getInt(KEY_QUIET_START, 22 * 60)
        set(value) = prefs.edit().putInt(KEY_QUIET_START, value).apply()

    var quietHoursEndMinutes: Int
        get() = prefs.getInt(KEY_QUIET_END, 7 * 60)
        set(value) = prefs.edit().putInt(KEY_QUIET_END, value).apply()

    var historyCleanupDays: Int
        get() = prefs.getInt(KEY_HISTORY_CLEANUP, 30)
        set(value) = prefs.edit().putInt(KEY_HISTORY_CLEANUP, value).apply()

    companion object {
        private const val KEY_INTERVAL = "default_reminder_interval_minutes"
        private const val KEY_MAX_REPEAT = "max_repeat_count"
        private const val KEY_QUIET_ENABLED = "quiet_hours_enabled"
        private const val KEY_QUIET_START = "quiet_hours_start_minutes"
        private const val KEY_QUIET_END = "quiet_hours_end_minutes"
        private const val KEY_HISTORY_CLEANUP = "history_cleanup_days"
    }
}
