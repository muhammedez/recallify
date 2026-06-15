package com.muhammedez.recallify.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "missed_call_reminders")
data class MissedCallReminder(
    @PrimaryKey
    val callLogId: Long,
    val phoneNumber: String,
    val contactName: String?,
    val missedAt: Long,
    val status: ReminderStatus = ReminderStatus.ACTIVE,
    val reminderIntervalMinutes: Int = 30,
    val lastNotifiedAt: Long? = null,
    val nextNotifyAt: Long,
    val repeatCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val dismissedAt: Long? = null,
    val dismissReason: String? = null
)

enum class ReminderStatus {
    ACTIVE, COMPLETED, DISMISSED
}

object DismissReason {
    const val MAX_REPEAT_REACHED = "MAX_REPEAT_REACHED"
    const val USER_DISMISSED = "USER_DISMISSED"
}
