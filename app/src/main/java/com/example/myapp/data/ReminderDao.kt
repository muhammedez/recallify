package com.example.myapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Query("SELECT * FROM missed_call_reminders WHERE status = 'ACTIVE' ORDER BY missedAt DESC")
    fun getActiveReminders(): Flow<List<MissedCallReminder>>

    @Query("SELECT * FROM missed_call_reminders WHERE callLogId = :callLogId")
    suspend fun getByCallLogId(callLogId: Long): MissedCallReminder?

    @Query("SELECT * FROM missed_call_reminders WHERE status = 'ACTIVE' AND nextNotifyAt <= :now")
    suspend fun getRemindersDueForNotification(now: Long): List<MissedCallReminder>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(reminder: MissedCallReminder)

    @Update
    suspend fun update(reminder: MissedCallReminder)

    @Query("UPDATE missed_call_reminders SET status = :status, completedAt = :completedAt WHERE callLogId = :callLogId")
    suspend fun updateStatus(callLogId: Long, status: ReminderStatus, completedAt: Long? = null)

    @Query("DELETE FROM missed_call_reminders")
    suspend fun deleteAll()

    @Query("DELETE FROM missed_call_reminders WHERE callLogId = :callLogId")
    suspend fun deleteByCallLogId(callLogId: Long)
}
