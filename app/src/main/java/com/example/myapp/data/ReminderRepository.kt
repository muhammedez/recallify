package com.example.myapp.data

import kotlinx.coroutines.flow.Flow

class ReminderRepository(private val dao: ReminderDao) {

    fun getActiveReminders(): Flow<List<MissedCallReminder>> = dao.getActiveReminders()

    fun getHistoryReminders(): Flow<List<MissedCallReminder>> = dao.getHistoryReminders()

    suspend fun getByCallLogId(callLogId: Long): MissedCallReminder? = dao.getByCallLogId(callLogId)

    suspend fun getRemindersDueForNotification(now: Long): List<MissedCallReminder> =
        dao.getRemindersDueForNotification(now)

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
        dao.update(reminder.copy(nextNotifyAt = newNext))
    }

    suspend fun deleteHistoryOlderThan(cutoffMillis: Long) = dao.deleteHistoryOlderThan(cutoffMillis)

    suspend fun deleteAll() = dao.deleteAll()

    suspend fun deleteByCallLogId(callLogId: Long) = dao.deleteByCallLogId(callLogId)
}
