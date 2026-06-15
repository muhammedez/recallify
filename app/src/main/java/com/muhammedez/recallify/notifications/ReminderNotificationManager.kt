package com.muhammedez.recallify.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muhammedez.recallify.MainActivity
import com.muhammedez.recallify.data.MissedCallReminder
import com.muhammedez.recallify.data.ReminderLogic
import com.muhammedez.recallify.data.ReminderStatus
import com.muhammedez.recallify.receiver.NotificationActionReceiver
import com.muhammedez.recallify.settings.ReminderSettings
import java.util.Calendar

class ReminderNotificationManager(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "recallify_reminders"
        const val CHANNEL_NAME = "Missed Call Reminders"
        const val CHANNEL_DESC = "Repeated reminders for missed calls you have not handled."
        const val ACTION_CALL_BACK = "com.muhammedez.recallify.ACTION_CALL_BACK"
        const val ACTION_MARK_DONE = "com.muhammedez.recallify.ACTION_MARK_DONE"
        const val ACTION_SNOOZE = "com.muhammedez.recallify.ACTION_SNOOZE"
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
                description = CHANNEL_DESC
            }
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun isNotificationChannelCreated(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            return manager.getNotificationChannel(CHANNEL_ID) != null
        }
        return true
    }

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun canSendNotification(reminder: MissedCallReminder, settings: ReminderSettings): Boolean {
        if (reminder.status != ReminderStatus.ACTIVE) {
            Log.d("Recallify", "Notification skipped: reminder not active")
            return false
        }
        if (!hasNotificationPermission()) {
            Log.w("Recallify", "Notification skipped: permission missing")
            return false
        }
        if (!isNotificationChannelCreated()) {
            Log.w("Recallify", "Notification skipped: channel not created")
            return false
        }
        if (settings.quietHoursEnabled) {
            val calendar = Calendar.getInstance()
            val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
            if (ReminderLogic.isInQuietHours(currentMinutes, settings.quietHoursStartMinutes, settings.quietHoursEndMinutes)) {
                Log.d("Recallify", "Notification skipped: quiet hours active")
                return false
            }
        }
        if (ReminderLogic.shouldAutoDismiss(reminder.repeatCount, settings.maxRepeatCount)) {
            Log.d("Recallify", "Notification skipped: max repeat reached")
            return false
        }
        if (reminder.nextNotifyAt > System.currentTimeMillis()) {
            Log.d("Recallify", "Notification skipped: not due yet")
            return false
        }
        return true
    }

    fun showReminderNotification(reminder: MissedCallReminder, settings: ReminderSettings = ReminderSettings()) {
        if (!canSendNotification(reminder, settings)) return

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

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Recallify")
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

        if (!settings.soundEnabled) {
            builder.setSilent(true)
        }
        if (settings.vibrationEnabled) {
            builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        } else {
            builder.setVibrate(longArrayOf(0))
        }

        val notification = builder.build()

        try {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(notificationId, notification)
            Log.d("Recallify", "Notification sent: reminder #${reminder.repeatCount + 1}")
        } catch (e: SecurityException) {
            Log.w("Recallify", "Notification failed: permission denied")
        } catch (e: Exception) {
            Log.w("Recallify", "Notification failed: ${e.message}")
        }
    }

    fun cancelNotification(callLogId: Long) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(callLogId.toInt())
    }
}
