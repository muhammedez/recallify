package com.example.myapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.data.SettingsManager
import com.example.myapp.ui.components.PermissionItem
import com.example.myapp.ui.components.PermissionWarningCard
import com.example.myapp.ui.components.SettingsSection
import com.example.myapp.ui.components.StatusCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ReminderViewModel,
    onNavigateToPrivacy: () -> Unit,
    callLogGranted: Boolean = false,
    notificationsGranted: Boolean = false
) {
    val context = LocalContext.current
    val settingsManager = remember { SettingsManager(context) }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeCount by viewModel.activeReminderCount.collectAsStateWithLifecycle()
    val workerStatus by viewModel.workerStatus.collectAsStateWithLifecycle()

    var quietEnabled by remember { mutableStateOf(settingsManager.quietHoursEnabled) }
    var quietStartH by remember { mutableStateOf(settingsManager.quietHoursStartMinutes / 60) }
    var quietStartM by remember { mutableStateOf(settingsManager.quietHoursStartMinutes % 60) }
    var quietEndH by remember { mutableStateOf(settingsManager.quietHoursEndMinutes / 60) }
    var quietEndM by remember { mutableStateOf(settingsManager.quietHoursEndMinutes % 60) }

    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    val intervals = listOf(
        15 to "15 minutes",
        30 to "30 minutes",
        60 to "1 hour"
    )

    val maxRepeatOptions = listOf(
        0 to "Never",
        3 to "After 3 reminders",
        5 to "After 5 reminders",
        10 to "After 10 reminders"
    )

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Reminder Settings
            SettingsSection(title = "Reminder Settings") {
                // Interval
                Text(
                    text = "Reminder Interval",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "How often to send reminder notifications",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                val currentInterval = settingsManager.defaultReminderIntervalMinutes
                intervals.forEach { (minutes, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { settingsManager.defaultReminderIntervalMinutes = minutes }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = currentInterval == minutes,
                            onClick = { settingsManager.defaultReminderIntervalMinutes = minutes }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                // Max Repeat
                Text(
                    text = "Max Reminders",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Auto-dismiss after reaching the limit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                val currentMax = settingsManager.maxRepeatCount
                maxRepeatOptions.forEach { (count, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { settingsManager.maxRepeatCount = count }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.RadioButton(
                            selected = currentMax == count,
                            onClick = { settingsManager.maxRepeatCount = count }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(16.dp))

                // Quiet Hours
                Text(
                    text = "Quiet Hours",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Skip notifications during quiet hours",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (quietEnabled) "Enabled" else "Disabled",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = quietEnabled,
                        onCheckedChange = {
                            quietEnabled = it
                            settingsManager.quietHoursEnabled = it
                        }
                    )
                }
                if (quietEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Start time", style = MaterialTheme.typography.bodyMedium)
                        TimePickerCompact(
                            hour = quietStartH,
                            minute = quietStartM,
                            onHourChange = {
                                quietStartH = it
                                settingsManager.quietHoursStartMinutes = quietStartH * 60 + quietStartM
                            },
                            onMinuteChange = {
                                quietStartM = it
                                settingsManager.quietHoursStartMinutes = quietStartH * 60 + quietStartM
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("End time", style = MaterialTheme.typography.bodyMedium)
                        TimePickerCompact(
                            hour = quietEndH,
                            minute = quietEndM,
                            onHourChange = {
                                quietEndH = it
                                settingsManager.quietHoursEndMinutes = quietEndH * 60 + quietEndM
                            },
                            onMinuteChange = {
                                quietEndM = it
                                settingsManager.quietHoursEndMinutes = quietEndH * 60 + quietEndM
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(24.dp))

            // History Cleanup
            Text(
                text = "History Cleanup",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Auto-delete completed/dismissed reminders older than",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            val cleanupDays = settingsManager.historyCleanupDays
            listOf(
                0 to "Never",
                7 to "7 days",
                30 to "30 days",
                90 to "90 days"
            ).forEach { (days, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { settingsManager.historyCleanupDays = days }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = cleanupDays == days,
                        onClick = { settingsManager.historyCleanupDays = days }
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(text = label, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(24.dp))

            // Permissions
            SettingsSection(title = "Permissions") {
                PermissionWarningCard(
                    permissions = listOf(
                        PermissionItem(
                            label = "Call log access",
                            granted = callLogGranted
                        ),
                        PermissionItem(
                            label = "Notifications",
                            granted = notificationsGranted
                        )
                    )
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(24.dp))

            // Status
            SettingsSection(title = "Status") {
                val lastScan = settings?.lastScanTimeMillis?.takeIf { it > 0 }
                val lastNotif = settings?.lastNotificationTimeMillis?.takeIf { it > 0 }

                StatusCard(
                    items = listOfNotNull(
                        "Last scan" to (lastScan?.let { dateFormat.format(Date(it)) } ?: "Never"),
                        "Last reminder sent" to (lastNotif?.let { dateFormat.format(Date(it)) } ?: "Never"),
                        "Active reminders" to "$activeCount",
                        "Worker status" to workerStatus
                    )
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(24.dp))

            // Privacy
            SettingsSection(title = "Privacy") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToPrivacy() }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Privacy & About",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "\u2192",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(24.dp))

            // Debug Tools
            SettingsSection(title = "Debug Tools") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.scanNow() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Run Scan Now")
                        }
                        OutlinedButton(
                            onClick = { viewModel.sendTestNotification() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Notification")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.runWorkerNow() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Run Worker Now")
                        }
                        OutlinedButton(
                            onClick = { viewModel.resetOnboarding() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Reset Onboarding")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimePickerCompact(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = if (hour < 10) "0$hour" else "$hour",
            onValueChange = {
                val v = it.filter { c -> c.isDigit() }.take(2).toIntOrNull() ?: return@OutlinedTextField
                if (v in 0..23) onHourChange(v)
            },
            modifier = Modifier.width(64.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Text(":")
        OutlinedTextField(
            value = if (minute < 10) "0$minute" else "$minute",
            onValueChange = {
                val v = it.filter { c -> c.isDigit() }.take(2).toIntOrNull() ?: return@OutlinedTextField
                if (v in 0..59) onMinuteChange(v)
            },
            modifier = Modifier.width(64.dp),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}
