package com.muhammedez.recallify.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNotificationLogEntry(entry: NotificationLogEntry)

    @Query("SELECT * FROM notification_log WHERE callLogId = :callLogId ORDER BY notifiedAt DESC")
    suspend fun getNotificationLogByCallLogId(callLogId: Long): List<NotificationLogEntry>

    @Query("SELECT * FROM missed_call_reminders WHERE status = 'ACTIVE' ORDER BY missedAt DESC")
    fun getActiveReminders(): Flow<List<MissedCallReminder>>

    @Query("SELECT * FROM missed_call_reminders WHERE status IN ('COMPLETED', 'DISMISSED') ORDER BY missedAt DESC")
    fun getHistoryReminders(): Flow<List<MissedCallReminder>>

    @Query("SELECT * FROM missed_call_reminders WHERE callLogId = :callLogId")
    suspend fun getByCallLogId(callLogId: Long): MissedCallReminder?

    @Query("SELECT * FROM missed_call_reminders WHERE status = 'ACTIVE' AND phoneNumber = :phoneNumber LIMIT 1")
    suspend fun getActiveByPhoneNumber(phoneNumber: String): MissedCallReminder?

    @Query("SELECT * FROM missed_call_reminders WHERE status = 'ACTIVE' AND nextNotifyAt <= :now")
    suspend fun getRemindersDueForNotification(now: Long): List<MissedCallReminder>

    @Query("SELECT * FROM missed_call_reminders WHERE status = 'ACTIVE'")
    suspend fun getAllActiveReminders(): List<MissedCallReminder>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(reminder: MissedCallReminder)

    @Update
    suspend fun update(reminder: MissedCallReminder)

    @Query("UPDATE missed_call_reminders SET status = :status, completedAt = :completedAt WHERE callLogId = :callLogId")
    suspend fun updateStatus(callLogId: Long, status: ReminderStatus, completedAt: Long? = null)

    @Query("UPDATE missed_call_reminders SET status = 'DISMISSED', dismissedAt = :dismissedAt, dismissReason = :reason WHERE callLogId = :callLogId")
    suspend fun updateDismiss(callLogId: Long, dismissedAt: Long?, reason: String?)

    @Query("UPDATE missed_call_reminders SET status = 'ACTIVE', completedAt = NULL, dismissedAt = NULL, dismissReason = NULL WHERE callLogId = :callLogId")
    suspend fun undoToActive(callLogId: Long)

    @Query("DELETE FROM missed_call_reminders WHERE status != 'ACTIVE' AND ((status = 'COMPLETED' AND completedAt < :cutoff) OR (status = 'DISMISSED' AND dismissedAt < :cutoff))")
    suspend fun deleteHistoryOlderThan(cutoff: Long)

    @Query("DELETE FROM missed_call_reminders")
    suspend fun deleteAll()

    @Query("DELETE FROM missed_call_reminders WHERE callLogId = :callLogId")
    suspend fun deleteByCallLogId(callLogId: Long)
}
