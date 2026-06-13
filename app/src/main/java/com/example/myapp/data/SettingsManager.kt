package com.example.myapp.data

import android.content.Context
import android.content.SharedPreferences

class SettingsManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("call_nudge_settings", Context.MODE_PRIVATE)

    var defaultReminderIntervalMinutes: Int
        get() = prefs.getInt(KEY_INTERVAL, 30)
        set(value) = prefs.edit().putInt(KEY_INTERVAL, value).apply()

    companion object {
        private const val KEY_INTERVAL = "default_reminder_interval_minutes"
    }
}
