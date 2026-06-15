package com.muhammedez.recallify.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateTimeHelper {

    private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val fullFormat = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault())
    private val monthDayFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    fun formatMissedTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val today = Calendar.getInstance().also { it.timeInMillis = nowMillis }
        val yesterday = Calendar.getInstance().also { it.timeInMillis = nowMillis; it.add(Calendar.DAY_OF_YEAR, -1) }
        val ts = Calendar.getInstance().also { it.timeInMillis = timestampMillis }

        val prefix = when {
            isSameDay(ts, today) -> "Today at"
            isSameDay(ts, yesterday) -> "Yesterday at"
            else -> monthDayFormat.format(Date(timestampMillis)) + " at"
        }
        return "$prefix ${timeFormat.format(Date(timestampMillis))}"
    }

    fun formatNextReminder(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMin = TimeUnit.MILLISECONDS.toMinutes(timestampMillis - nowMillis)
        return when {
            diffMin <= 0 -> "Now"
            diffMin < 60 -> "In $diffMin min"
            diffMin < 120 -> "In 1 hour"
            else -> {
                val hours = diffMin / 60
                val mins = diffMin % 60
                if (mins == 0L) "In $hours hr" else "In $hours hr $mins min"
            }
        }
    }

    fun formatDateTime(timestampMillis: Long): String {
        return fullFormat.format(Date(timestampMillis))
    }

    fun formatStatusTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val today = Calendar.getInstance().also { it.timeInMillis = nowMillis }
        val yesterday = Calendar.getInstance().also { it.timeInMillis = nowMillis; it.add(Calendar.DAY_OF_YEAR, -1) }
        val ts = Calendar.getInstance().also { it.timeInMillis = timestampMillis }

        val prefix = when {
            isSameDay(ts, today) -> "Today"
            isSameDay(ts, yesterday) -> "Yesterday"
            else -> monthDayFormat.format(Date(timestampMillis))
        }
        return "$prefix at ${timeFormat.format(Date(timestampMillis))}"
    }

    fun formatNotificationTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = nowMillis - timestampMillis
        val timePart = timeFormat.format(Date(timestampMillis))
        return when {
            diff < 24 * 60 * 60 * 1000L -> "Reminded at $timePart"
            diff < 48 * 60 * 60 * 1000L -> "Yesterday at $timePart"
            else -> SimpleDateFormat("MMM d 'at' h:mm a", Locale.getDefault()).format(Date(timestampMillis))
        }
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
