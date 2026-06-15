package com.muhammedez.recallify.settings

data class ReminderSettings(
    val defaultReminderIntervalMinutes: Int = 30,
    val lastScanTimeMillis: Long = 0L,
    val lastNotificationTimeMillis: Long = 0L,
    val lastWorkerRunAt: Long = 0L,
    val maxRepeatCount: Int = 0,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartMinutes: Int = 22 * 60,
    val quietHoursEndMinutes: Int = 7 * 60,
    val historyCleanupDays: Int = 30,
    val hasCompletedOnboarding: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
)
