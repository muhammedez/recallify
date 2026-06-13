package com.example.myapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.myapp.data.MissedCallReminder
import com.example.myapp.data.ReminderStatus
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun HistoryReminderCard(
    reminder: MissedCallReminder,
    dateFormat: SimpleDateFormat,
    modifier: Modifier = Modifier
) {
    val displayName = reminder.contactName ?: reminder.phoneNumber
    val missedTime = dateFormat.format(Date(reminder.missedAt))
    val isCompleted = reminder.status == ReminderStatus.COMPLETED
    val statusLabel = if (isCompleted) "Completed" else "Dismissed"
    val statusTime = if (isCompleted) reminder.completedAt else reminder.dismissedAt
    val statusTimeStr = statusTime?.let { dateFormat.format(Date(it)) } ?: ""

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = displayName, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reminder.phoneNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            DetailRow("Missed at", missedTime)
            if (isCompleted) {
                DetailRow("Completed", statusTimeStr)
            } else {
                DetailRow("Dismissed", statusTimeStr)
                reminder.dismissReason?.let { reason ->
                    val reasonLabel = when (reason) {
                        "MAX_REPEAT_REACHED" -> "Max repeat reached"
                        "USER_DISMISSED" -> "User dismissed"
                        else -> reason
                    }
                    DetailRow("Reason", reasonLabel)
                }
            }
            DetailRow("Status", statusLabel)
        }
    }
}
