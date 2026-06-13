package com.example.myapp.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.myapp.MainActivity
import com.example.myapp.data.MissedCallReminder
import com.example.myapp.receiver.NotificationActionReceiver

class ReminderNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "call_nudge_reminders"
        const val CHANNEL_NAME = "CallNudge"
        const val ACTION_CALL_BACK = "com.example.myapp.ACTION_CALL_BACK"
        const val ACTION_MARK_DONE = "com.example.myapp.ACTION_MARK_DONE"
        const val ACTION_SNOOZE = "com.example.myapp.ACTION_SNOOZE"
        const val EXTRA_CALL_LOG_ID = "call_log_id"
        const val EXTRA_PHONE_NUMBER = "phone_number"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_OPEN_ACTIVE_TAB = "open_active_tab"
    }

    fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "CallNudge missed call reminders"
            }
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun showReminderNotification(reminder: MissedCallReminder) {
        val notificationId = reminder.callLogId.toInt()
        val displayName = reminder.contactName ?: reminder.phoneNumber

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ACTIVE_TAB, true)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context, notificationId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callBackIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_CALL_BACK
            putExtra(EXTRA_CALL_LOG_ID, reminder.callLogId)
            putExtra(EXTRA_PHONE_NUMBER, reminder.phoneNumber)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val callBackPendingIntent = PendingIntent.getBroadcast(
            context, notificationId + 100, callBackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(EXTRA_CALL_LOG_ID, reminder.callLogId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context, notificationId + 200, markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_CALL_LOG_ID, reminder.callLogId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context, notificationId + 300, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("CallNudge")
            .setContentText("Missed call from $displayName")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Missed call from $displayName\nReminder #${reminder.repeatCount + 1}")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(false)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Call Back", callBackPendingIntent)
            .addAction(0, "Mark Done", markDonePendingIntent)
            .addAction(0, "Snooze", snoozePendingIntent)
            .build()

        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    fun cancelNotification(callLogId: Long) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(callLogId.toInt())
    }
}
