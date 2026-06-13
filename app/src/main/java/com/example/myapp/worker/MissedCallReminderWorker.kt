package com.example.myapp.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.myapp.calllog.MissedCallScanner
import com.example.myapp.data.AppDatabase
import com.example.myapp.data.DismissReason
import com.example.myapp.data.MissedCallReminder
import com.example.myapp.data.ReminderRepository
import com.example.myapp.data.ReminderStatus
import com.example.myapp.notifications.ReminderNotificationManager
import com.example.myapp.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import java.util.Calendar

class MissedCallReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.getDatabase(applicationContext)
        val repository = ReminderRepository(db.reminderDao())
        val scanner = MissedCallScanner(applicationContext)
        val notificationManager = ReminderNotificationManager(applicationContext)
        val settingsRepository = SettingsRepository(applicationContext)

        val now = System.currentTimeMillis()
        val settings = settingsRepository.settings.first()
        val sinceTime = if (settings.lastScanTimeMillis > 0) {
            settings.lastScanTimeMillis
        } else {
            now - 24 * 60 * 60 * 1000L
        }

        val missedCalls = scanner.scanMissedCallsSince(sinceTime)
        for (call in missedCalls) {
            val existing = repository.getByCallLogId(call.callLogId)
            if (existing == null) {
                val reminder = MissedCallReminder(
                    callLogId = call.callLogId,
                    phoneNumber = call.phoneNumber,
                    contactName = call.contactName,
                    missedAt = call.missedAt,
                    status = ReminderStatus.ACTIVE,
                    nextNotifyAt = now,
                    createdAt = now
                )
                repository.insertIfNotExists(reminder)
            }
        }

        val dueReminders = repository.getRemindersDueForNotification(now)
        for (reminder in dueReminders) {
            if (settings.maxRepeatCount > 0 && reminder.repeatCount >= settings.maxRepeatCount) {
                repository.markDismissed(reminder.callLogId, DismissReason.MAX_REPEAT_REACHED)
                continue
            }

            if (settings.quietHoursEnabled) {
                val calendar = Calendar.getInstance()
                calendar.timeInMillis = now
                val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
                val start = settings.quietHoursStartMinutes
                val end = settings.quietHoursEndMinutes
                val inQuietHours = if (start <= end) {
                    currentMinutes in start until end
                } else {
                    currentMinutes >= start || currentMinutes < end
                }
                if (inQuietHours) continue
            }

            notificationManager.showReminderNotification(reminder)

            val updated = reminder.copy(
                lastNotifiedAt = now,
                nextNotifyAt = now + (reminder.reminderIntervalMinutes * 60_000L),
                repeatCount = reminder.repeatCount + 1
            )
            repository.update(updated)
        }

        if (settings.historyCleanupDays > 0) {
            val cutoff = now - (settings.historyCleanupDays * 24 * 60 * 60 * 1000L)
            repository.deleteHistoryOlderThan(cutoff)
        }

        settingsRepository.setLastScanTime(now)
        if (dueReminders.isNotEmpty()) {
            settingsRepository.setLastNotificationTime(now)
        }

        return Result.success()
    }
}
