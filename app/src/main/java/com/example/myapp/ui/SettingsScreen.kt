package com.example.myapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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

    val intervals = listOf(15 to "15 minutes", 30 to "30 minutes", 60 to "1 hour")
    val maxRepeatOptions = listOf(0 to "Never", 3 to "After 3", 5 to "After 5", 10 to "After 10")
    val cleanupOptions = listOf(0 to "Never", 7 to "7 days", 30 to "30 days", 90 to "90 days")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = WindowInsets(0.dp)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 16.dp)
        ) {
            SettingsSection(title = "Reminder Settings") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Reminder interval", fontWeight = FontWeight.Medium)
                        intervals.forEach { (minutes, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { settingsManager.defaultReminderIntervalMinutes = minutes }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = settingsManager.defaultReminderIntervalMinutes == minutes, onClick = { settingsManager.defaultReminderIntervalMinutes = minutes })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("Max reminders", fontWeight = FontWeight.Medium)
                        maxRepeatOptions.forEach { (count, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { settingsManager.maxRepeatCount = count }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = settingsManager.maxRepeatCount == count, onClick = { settingsManager.maxRepeatCount = count })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("Quiet hours", fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (quietEnabled) "Enabled" else "Disabled", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = quietEnabled, onCheckedChange = { quietEnabled = it; settingsManager.quietHoursEnabled = it })
                        }
                        if (quietEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Start", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
                                TimePicker(quietStartH, quietStartM, { quietStartH = it; settingsManager.quietHoursStartMinutes = quietStartH * 60 + quietStartM }, { quietStartM = it; settingsManager.quietHoursStartMinutes = quietStartH * 60 + quietStartM })
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("End", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
                                TimePicker(quietEndH, quietEndM, { quietEndH = it; settingsManager.quietHoursEndMinutes = quietEndH * 60 + quietEndM }, { quietEndM = it; settingsManager.quietHoursEndMinutes = quietEndH * 60 + quietEndM })
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("History cleanup", fontWeight = FontWeight.Medium)
                        cleanupOptions.forEach { (days, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { settingsManager.historyCleanupDays = days }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = settingsManager.historyCleanupDays == days, onClick = { settingsManager.historyCleanupDays = days })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SettingsSection(title = "Permissions") {
                PermissionWarningCard(
                    permissions = listOf(
                        PermissionItem("Call log access", callLogGranted),
                        PermissionItem("Notifications", notificationsGranted)
                    )
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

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

            SettingsSection(title = "Privacy") {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToPrivacy() }.padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Privacy & About", style = MaterialTheme.typography.bodyMedium)
                    Text("\u2192", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SettingsSection(title = "Debug Tools") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.scanNow() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Run Scan Now") }
                        OutlinedButton(onClick = { viewModel.sendTestNotification() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Test Notification") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.runWorkerNow() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Run Worker Now") }
                        OutlinedButton(onClick = { viewModel.resetOnboarding() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Reset Onboarding") }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun TimePicker(
    hour: Int,
    minute: Int,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = if (hour < 10) "0$hour" else "$hour",
            onValueChange = { val v = it.filter { c -> c.isDigit() }.take(2).toIntOrNull() ?: return@OutlinedTextField; if (v in 0..23) onHourChange(v) },
            modifier = Modifier.width(60.dp), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Text(":", style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = if (minute < 10) "0$minute" else "$minute",
            onValueChange = { val v = it.filter { c -> c.isDigit() }.take(2).toIntOrNull() ?: return@OutlinedTextField; if (v in 0..59) onMinuteChange(v) },
            modifier = Modifier.width(60.dp), singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}
