package com.muhammedez.recallify.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.muhammedez.recallify.data.AppDatabase
import com.muhammedez.recallify.data.ReminderRepository
import com.muhammedez.recallify.data.ReminderStatus
import com.muhammedez.recallify.data.SettingsManager
import com.muhammedez.recallify.notifications.ReminderNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val callLogId =
            intent.getLongExtra(ReminderNotificationManager.EXTRA_CALL_LOG_ID, -1)
        val notificationId =
            intent.getIntExtra(ReminderNotificationManager.EXTRA_NOTIFICATION_ID, -1)
        val phoneNumber =
            intent.getStringExtra(ReminderNotificationManager.EXTRA_PHONE_NUMBER) ?: ""

        if (callLogId == -1L) return

        val db = AppDatabase.getDatabase(context)
        val repository = ReminderRepository(db.reminderDao())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        when (intent.action) {
            ReminderNotificationManager.ACTION_CALL_BACK -> {
                try {
                    val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:$phoneNumber")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(dialIntent)
                } catch (_: Exception) { }
            }
            ReminderNotificationManager.ACTION_MARK_DONE -> {
                scope.launch {
                    try {
                        val reminder = repository.getByCallLogId(callLogId)
                        if (reminder?.status == ReminderStatus.ACTIVE) {
                            repository.markCompleted(callLogId)
                        }
                    } catch (_: Exception) { }
                }
                cancelNotification(context, notificationId)
            }
            ReminderNotificationManager.ACTION_SNOOZE -> {
                val settingsManager = SettingsManager(context)
                val interval = settingsManager.defaultReminderIntervalMinutes
                scope.launch {
                    try {
                        val reminder = repository.getByCallLogId(callLogId)
                        if (reminder?.status == ReminderStatus.ACTIVE) {
                            repository.snooze(callLogId, interval)
                        }
                    } catch (_: Exception) { }
                }
                cancelNotification(context, notificationId)
            }
        }
    }

    private fun cancelNotification(context: Context, notificationId: Int) {
        try {
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.cancel(notificationId)
        } catch (_: Exception) { }
    }
}
