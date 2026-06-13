package com.example.myapp.settings

data class ReminderSettings(
    val defaultReminderIntervalMinutes: Int = 30,
    val lastScanTimeMillis: Long = 0L,
    val lastNotificationTimeMillis: Long = 0L
)
