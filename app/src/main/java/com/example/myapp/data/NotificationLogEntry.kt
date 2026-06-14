package com.example.myapp.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notification_log")
data class NotificationLogEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val callLogId: Long,
    val notifiedAt: Long,
    val repeatCount: Int
)
