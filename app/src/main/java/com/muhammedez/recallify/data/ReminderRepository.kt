package com.muhammedez.recallify.data

import kotlinx.coroutines.flow.Flow

class ReminderRepository(private val dao: ReminderDao) {

    fun getActiveReminders(): Flow<List<MissedCallReminder>> = dao.getActiveReminders()

    fun getHistoryReminders(): Flow<List<MissedCallReminder>> = dao.getHistoryReminders()

    suspend fun getByCallLogId(callLogId: Long): MissedCallReminder? = dao.getByCallLogId(callLogId)

    suspend fun getActiveByPhoneNumber(phoneNumber: String): MissedCallReminder? =
        dao.getActiveByPhoneNumber(phoneNumber)

    suspend fun getRemindersDueForNotification(now: Long): List<MissedCallReminder> =
        dao.getRemindersDueForNotification(now)

    suspend fun getAllActiveReminders(): List<MissedCallReminder> =
        dao.getAllActiveReminders()

    suspend fun insertNotificationLog(entry: NotificationLogEntry) =
        dao.insertNotificationLogEntry(entry)

    suspend fun getNotificationLog(callLogId: Long): List<NotificationLogEntry> =
        dao.getNotificationLogByCallLogId(callLogId)

    suspend fun insertIfNotExists(reminder: MissedCallReminder): Boolean {
        val existing = dao.getByCallLogId(reminder.callLogId)
        if (existing == null) {
            dao.insert(reminder)
            return true
        }
        return false
    }

    suspend fun update(reminder: MissedCallReminder) = dao.update(reminder)

    suspend fun markCompleted(callLogId: Long) {
        dao.updateStatus(callLogId, ReminderStatus.COMPLETED, System.currentTimeMillis())
    }

    suspend fun markDismissed(callLogId: Long, reason: String) {
        dao.updateDismiss(callLogId, System.currentTimeMillis(), reason)
    }

    suspend fun undoComplete(callLogId: Long) {
        dao.undoToActive(callLogId)
    }

    suspend fun undoDismiss(callLogId: Long) {
        dao.undoToActive(callLogId)
    }

    suspend fun snooze(callLogId: Long, intervalMinutes: Int) {
        val reminder = dao.getByCallLogId(callLogId) ?: return
        val newNext = System.currentTimeMillis() + (intervalMinutes * 60_000L)
        dao.update(reminder.copy(nextNotifyAt = newNext, reminderIntervalMinutes = intervalMinutes))
    }

    suspend fun deleteHistoryOlderThan(cutoffMillis: Long) = dao.deleteHistoryOlderThan(cutoffMillis)

    suspend fun deleteAll() = dao.deleteAll()

    suspend fun deleteByCallLogId(callLogId: Long) = dao.deleteByCallLogId(callLogId)

    suspend fun repairActiveReminders(defaultIntervalMinutes: Int): Int {
        var repairedCount = 0
        val now = System.currentTimeMillis()
        val active = dao.getAllActiveReminders()
        for (r in active) {
            var needsUpdate = false
            var updated = r

            if (r.repeatCount < 0) {
                updated = updated.copy(repeatCount = 0)
                needsUpdate = true
            }
            if (r.reminderIntervalMinutes <= 0) {
                updated = updated.copy(reminderIntervalMinutes = defaultIntervalMinutes)
                needsUpdate = true
            }
            if (r.nextNotifyAt <= 0L) {
                updated = updated.copy(nextNotifyAt = now)
                needsUpdate = true
            }
            if (needsUpdate) {
                dao.update(updated)
                repairedCount++
            }
        }
        return repairedCount
    }
}
