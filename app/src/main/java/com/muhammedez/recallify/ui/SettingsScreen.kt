package com.muhammedez.recallify.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.muhammedez.recallify.ui.components.DateTimeHelper
import com.muhammedez.recallify.ui.components.PermissionItem
import com.muhammedez.recallify.ui.components.PermissionWarningCard
import com.muhammedez.recallify.ui.components.SettingsSection
import com.muhammedez.recallify.ui.components.StatusCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ReminderViewModel,
    onNavigateToPrivacy: () -> Unit,
    callLogGranted: Boolean = false,
    contactsGranted: Boolean = false,
    notificationsGranted: Boolean = false
) {
    val context = LocalContext.current

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeCount by viewModel.activeReminderCount.collectAsStateWithLifecycle()
    val workerStatus by viewModel.workerStatus.collectAsStateWithLifecycle()
    val notificationWarning by viewModel.notificationWarning.collectAsStateWithLifecycle()

    val quietEnabled = settings?.quietHoursEnabled ?: false
    val quietStartH = (settings?.quietHoursStartMinutes ?: 0) / 60
    val quietStartM = (settings?.quietHoursStartMinutes ?: 0) % 60
    val quietEndH = (settings?.quietHoursEndMinutes ?: 0) / 60
    val quietEndM = (settings?.quietHoursEndMinutes ?: 0) % 60
    var showTechnicalInfo by remember { mutableStateOf(false) }
    val now = System.currentTimeMillis()

    val intervals = listOf(15 to "15 minutes", 30 to "30 minutes", 60 to "1 hour")
    val maxRepeatOptions = listOf(
        0 to ("Never" to "Reminders repeat indefinitely until handled"),
        3 to ("After 3" to "Gentle limit for casual calls"),
        5 to ("After 5" to "Recommended for most users"),
        10 to ("After 10" to "For high-priority contacts only")
    )
    val cleanupOptions = listOf(0 to "Never", 7 to "7 days", 30 to "30 days", 90 to "90 days")

    val openBatterySettings: () -> Unit = {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                context.startActivity(intent)
            } catch (_: Exception) { }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = MaterialTheme.typography.titleMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = WindowInsets(top = 4.dp)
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
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.setReminderInterval(minutes) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = settings?.defaultReminderIntervalMinutes == minutes, onClick = { viewModel.setReminderInterval(minutes) })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("Max reminders", fontWeight = FontWeight.Medium)
                        maxRepeatOptions.forEach { (count, pair) ->
                            val (label, description) = pair
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.setMaxRepeatCount(count) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = settings?.maxRepeatCount == count, onClick = { viewModel.setMaxRepeatCount(count) })
                                Column(modifier = Modifier.padding(start = 8.dp)) {
                                    Text(label, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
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
                            Switch(checked = quietEnabled, onCheckedChange = { viewModel.setQuietHoursEnabled(it) })
                        }
                        if (quietEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Start", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
                                TimePicker(quietStartH, quietStartM, { viewModel.setQuietHoursStart(it * 60 + quietStartM) }, { viewModel.setQuietHoursStart(quietStartH * 60 + it) })
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("End", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
                                TimePicker(quietEndH, quietEndM, { viewModel.setQuietHoursEnd(it * 60 + quietEndM) }, { viewModel.setQuietHoursEnd(quietEndH * 60 + it) })
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("History cleanup", fontWeight = FontWeight.Medium)
                        cleanupOptions.forEach { (days, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.setHistoryCleanupDays(days) }.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = settings?.historyCleanupDays == days, onClick = { viewModel.setHistoryCleanupDays(days) })
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SettingsSection(title = "Notification Behavior") {
                val s = settings
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sound", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = s?.soundEnabled ?: true,
                                onCheckedChange = { viewModel.setSoundEnabled(it) }
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Vibration", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = s?.vibrationEnabled ?: true,
                                onCheckedChange = { viewModel.setVibrationEnabled(it) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SettingsSection(title = "Reminder Reliability") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "If reminders are delayed, disable battery optimization for Recallify in Android settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = openBatterySettings,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Open battery settings")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SettingsSection(title = "Permissions") {
                PermissionWarningCard(
                    permissions = listOf(
                        PermissionItem("Call log access", callLogGranted),
                        PermissionItem("Contacts", contactsGranted),
                        PermissionItem("Notifications", notificationsGranted)
                    )
                )
                notificationWarning?.let { warning ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        warning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SettingsSection(title = "Status") {
                val lastScan = settings?.lastScanTimeMillis?.takeIf { it > 0 }
                val lastNotif = settings?.lastNotificationTimeMillis?.takeIf { it > 0 }
                val lastWorkerRun = settings?.lastWorkerRunAt?.takeIf { it > 0 }
                StatusCard(
                    items = listOfNotNull(
                        "Background reminders" to (if (workerStatus == "Running" || workerStatus == "Enqueued") "Active" else workerStatus),
                        "Last scan" to (lastScan?.let { DateTimeHelper.formatMissedTime(it, now) } ?: "Never"),
                        "Last reminder sent" to (lastNotif?.let { DateTimeHelper.formatMissedTime(it, now) } ?: "Never"),
                        "Active reminders" to "$activeCount"
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = { showTechnicalInfo = !showTechnicalInfo }
                ) {
                    Text(
                        if (showTechnicalInfo) "Technical info \u25b4" else "Technical info \u25be",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                AnimatedVisibility(visible = showTechnicalInfo) {
                    StatusCard(
                        items = listOfNotNull(
                            "Last worker run" to (lastWorkerRun?.let { DateTimeHelper.formatMissedTime(it, now) } ?: "Never"),
                            "Next reminder check" to "System scheduled"
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            SettingsSection(title = "Privacy") {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToPrivacy() }.padding(vertical = 12.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Privacy & About", style = MaterialTheme.typography.bodyMedium)
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (com.muhammedez.recallify.BuildConfig.DEBUG) {
                SettingsSection(title = "Debug Tools") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.scanNow() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Run Scan Now") }
                            OutlinedButton(onClick = { viewModel.sendTestNotification() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Test Notification") }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.runReminderCheckNow() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Run Reminder Check") }
                            OutlinedButton(onClick = { viewModel.runWorkerNow() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Run Worker Now") }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.resetOnboarding() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(6.dp)) { Text("Reset Onboarding") }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            AppVersionFooter()
        }
    }
}

@Composable
private fun AppVersionFooter() {
    val context = LocalContext.current
    val versionName = remember {
        try {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
        } catch (e: Exception) { "\u2014" }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Recallify v$versionName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        )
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
