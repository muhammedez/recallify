package com.muhammedez.recallify.data

object ReminderLogic {

    fun isInQuietHours(currentTimeMinutes: Int, startMinutes: Int, endMinutes: Int): Boolean {
        return if (startMinutes <= endMinutes) {
            currentTimeMinutes in startMinutes until endMinutes
        } else {
            currentTimeMinutes >= startMinutes || currentTimeMinutes < endMinutes
        }
    }

    fun shouldAutoDismiss(repeatCount: Int, maxRepeatCount: Int): Boolean {
        return maxRepeatCount > 0 && repeatCount >= maxRepeatCount
    }

    fun isReminderDue(nextNotifyAt: Long, currentTime: Long): Boolean {
        return nextNotifyAt <= currentTime
    }

    fun shouldCleanUp(timestamp: Long?, cutoff: Long, historyCleanupDays: Int): Boolean {
        return historyCleanupDays > 0 && timestamp != null && timestamp < cutoff
    }
}
