package com.muhammedez.recallify.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.muhammedez.recallify.calllog.MissedCallScanner
import com.muhammedez.recallify.data.AppDatabase
import com.muhammedez.recallify.data.DismissReason
import com.muhammedez.recallify.data.MissedCallReminder
import com.muhammedez.recallify.data.ReminderLogic
import com.muhammedez.recallify.data.ReminderRepository
import com.muhammedez.recallify.data.ReminderStatus
import com.muhammedez.recallify.notifications.ReminderNotificationManager
import com.muhammedez.recallify.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import java.util.Calendar

class MissedCallReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        Log.d("Recallify", "Worker started")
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
        var newReminders = 0
        for (call in missedCalls) {
            val existingByCallId = repository.getByCallLogId(call.callLogId)
            if (existingByCallId != null) continue

            val activeByPhone = repository.getActiveByPhoneNumber(call.phoneNumber)
            if (activeByPhone != null) {
                repository.update(activeByPhone.copy(
                    missedAt = call.missedAt,
                    nextNotifyAt = now
                ))
            } else {
                val reminder = MissedCallReminder(
                    callLogId = call.callLogId,
                    phoneNumber = call.phoneNumber,
                    contactName = call.contactName,
                    missedAt = call.missedAt,
                    status = ReminderStatus.ACTIVE,
                    nextNotifyAt = now,
                    createdAt = now,
                    reminderIntervalMinutes = settings.defaultReminderIntervalMinutes
                )
                if (repository.insertIfNotExists(reminder)) {
                    newReminders++
                }
            }
        }
        if (newReminders > 0) {
            Log.d("Recallify", "New reminders inserted: $newReminders")
        }

        val repaired = repository.repairActiveReminders(settings.defaultReminderIntervalMinutes)
        if (repaired > 0) {
            Log.d("Recallify", "Repaired reminders: $repaired")
        }

        val dueReminders = repository.getRemindersDueForNotification(now)
        var notificationsSent = 0
        for (reminder in dueReminders) {
            if (ReminderLogic.shouldAutoDismiss(reminder.repeatCount, settings.maxRepeatCount)) {
                repository.markDismissed(reminder.callLogId, DismissReason.MAX_REPEAT_REACHED)
                Log.d("Recallify", "Reminder dismissed: max repeat reached")
                continue
            }

            if (settings.quietHoursEnabled) {
                val calendar = Calendar.getInstance()
                calendar.timeInMillis = now
                val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
                if (ReminderLogic.isInQuietHours(currentMinutes, settings.quietHoursStartMinutes, settings.quietHoursEndMinutes)) {
                    Log.d("Recallify", "Notification skipped: quiet hours active")
                    continue
                }
            }

            notificationManager.showReminderNotification(reminder, settings)
            repository.insertNotificationLog(
                com.muhammedez.recallify.data.NotificationLogEntry(
                    callLogId = reminder.callLogId,
                    notifiedAt = now,
                    repeatCount = reminder.repeatCount + 1
                )
            )
            notificationsSent++

            val updated = reminder.copy(
                lastNotifiedAt = now,
                nextNotifyAt = now + (reminder.reminderIntervalMinutes * 60_000L),
                repeatCount = reminder.repeatCount + 1
            )
            repository.update(updated)
        }
        if (notificationsSent > 0) {
            Log.d("Recallify", "Notifications sent: $notificationsSent")
        }

        if (settings.historyCleanupDays > 0) {
            val cutoff = now - (settings.historyCleanupDays * 24 * 60 * 60 * 1000L)
            repository.deleteHistoryOlderThan(cutoff)
        }

        settingsRepository.setLastScanTime(now)
        settingsRepository.setLastWorkerRunAt(now)
        if (notificationsSent > 0) {
            settingsRepository.setLastNotificationTime(now)
        }

        Log.d("Recallify", "Worker completed")
        return Result.success()
    }
}
