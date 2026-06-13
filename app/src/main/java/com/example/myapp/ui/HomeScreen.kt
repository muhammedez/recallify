package com.example.myapp.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.data.MissedCallReminder
import com.example.myapp.data.ReminderStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ReminderViewModel,
    onNavigateToSettings: () -> Unit,
    initialTabIndex: Int = 0
) {
    val activeReminders by viewModel.activeReminders.collectAsStateWithLifecycle()
    val historyReminders by viewModel.historyReminders.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(initialTabIndex) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ReminderViewModel.UiEvent.ScanResult -> {
                    if (event.newCount > 0) {
                        snackbarHostState.showSnackbar("${event.newCount} new missed call(s) found")
                    } else {
                        snackbarHostState.showSnackbar("No new missed calls")
                    }
                }
                is ReminderViewModel.UiEvent.Error -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                is ReminderViewModel.UiEvent.ActionUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "Reminder ${event.action}. Undo",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        when (event.action) {
                            "marked done" -> viewModel.undoMarkCompleted(event.callLogId)
                            "dismissed" -> viewModel.undoDismissReminder(event.callLogId)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddReminderDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { phoneNumber, contactName ->
                viewModel.addReminder(phoneNumber, contactName)
                showAddDialog = false
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear All Reminders") },
            text = { Text("Remove all reminders from the list?") },
            confirmButton = {
                Button(onClick = {
                    viewModel.clearAll()
                    showClearDialog = false
                }) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("CallNudge") },
                actions = {
                    if (selectedTab == 0) {
                        IconButton(onClick = { viewModel.scanNow() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Scan now"
                            )
                        }
                        if (activeReminders.isNotEmpty()) {
                            IconButton(onClick = { showClearDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Clear all"
                                )
                            }
                        }
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add reminder"
                    )
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Active") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("History") }
                )
            }

            when (selectedTab) {
                0 -> {
                    if (activeReminders.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No reminders",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "New missed calls will appear here",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn {
                            items(activeReminders, key = { it.callLogId }) { reminder ->
                                ActiveReminderCard(reminder, viewModel, dateFormat)
                            }
                        }
                    }
                }
                1 -> {
                    if (historyReminders.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "No history",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Completed or dismissed reminders appear here",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn {
                            items(historyReminders, key = { it.callLogId }) { reminder ->
                                HistoryReminderCard(reminder, dateFormat, viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveReminderCard(
    reminder: MissedCallReminder,
    viewModel: ReminderViewModel,
    dateFormat: SimpleDateFormat
) {
    val context = LocalContext.current
    val displayName = reminder.contactName ?: reminder.phoneNumber
    val missedTime = dateFormat.format(Date(reminder.missedAt))
    val nextReminderTime = dateFormat.format(Date(reminder.nextNotifyAt))
    var showSnoozeDialog by remember { mutableStateOf(false) }
    var showDismissDialog by remember { mutableStateOf(false) }

    if (showSnoozeDialog) {
        SnoozeDialog(
            onDismiss = { showSnoozeDialog = false },
            onSnooze = { minutes ->
                viewModel.snoozeReminder(reminder.callLogId, minutes)
                showSnoozeDialog = false
            }
        )
    }

    if (showDismissDialog) {
        AlertDialog(
            onDismissRequest = { showDismissDialog = false },
            title = { Text("Dismiss Reminder") },
            text = { Text("Dismiss this reminder? It will move to History.") },
            confirmButton = {
                Button(onClick = {
                    viewModel.dismissReminder(reminder.callLogId)
                    showDismissDialog = false
                }) {
                    Text("Dismiss")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDismissDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        modifier = Modifier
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
                IconButton(onClick = { showDismissDialog = true }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Dismiss reminder"
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            ReminderDetailRow("Missed at", missedTime)
            ReminderDetailRow("Reminders sent", "${reminder.repeatCount}")
            ReminderDetailRow("Next reminder", nextReminderTime)

            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                        data = Uri.parse("tel:${reminder.phoneNumber}")
                    }
                    context.startActivity(dialIntent)
                }) {
                    Text("Call Back")
                }
                OutlinedButton(onClick = { showSnoozeDialog = true }) {
                    Text("Snooze")
                }
                Button(onClick = { viewModel.markCompleted(reminder.callLogId) }) {
                    Text("Mark Done")
                }
            }
        }
    }
}

@Composable
private fun HistoryReminderCard(
    reminder: MissedCallReminder,
    dateFormat: SimpleDateFormat,
    viewModel: ReminderViewModel
) {
    val displayName = reminder.contactName ?: reminder.phoneNumber
    val missedTime = dateFormat.format(Date(reminder.missedAt))
    val isCompleted = reminder.status == ReminderStatus.COMPLETED
    val statusLabel = if (isCompleted) "Completed" else "Dismissed"
    val statusTime = if (isCompleted) reminder.completedAt else reminder.dismissedAt
    val statusTimeStr = statusTime?.let { dateFormat.format(Date(it)) } ?: ""

    Card(
        modifier = Modifier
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
            ReminderDetailRow("Missed at", missedTime)
            if (isCompleted) {
                ReminderDetailRow("Completed", statusTimeStr)
            } else {
                ReminderDetailRow("Dismissed", statusTimeStr)
                reminder.dismissReason?.let { reason ->
                    val reasonLabel = when (reason) {
                        "MAX_REPEAT_REACHED" -> "Max repeat reached"
                        "USER_DISMISSED" -> "User dismissed"
                        else -> reason
                    }
                    ReminderDetailRow("Reason", reasonLabel)
                }
            }
            ReminderDetailRow("Status", statusLabel)
        }
    }
}

@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onAdd: (phoneNumber: String, contactName: String?) -> Unit
) {
    var phoneNumber by remember { mutableStateOf("") }
    var contactName by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Reminder") },
        text = {
            Column {
                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = { phoneNumber = it; errorMessage = null },
                    label = { Text("Phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = contactName,
                    onValueChange = { contactName = it },
                    label = { Text("Contact name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = errorMessage!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (phoneNumber.isBlank()) {
                    errorMessage = "Phone number is required"
                } else {
                    onAdd(phoneNumber.trim(), contactName.trim().ifBlank { null })
                }
            }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ReminderDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall
        )
    }
    Spacer(modifier = Modifier.height(2.dp))
}

@Composable
private fun SnoozeDialog(
    onDismiss: () -> Unit,
    onSnooze: (Int) -> Unit
) {
    var customMinutes by remember { mutableIntStateOf(0) }
    var showCustom by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Snooze Reminder") },
        text = {
            Column {
                if (!showCustom) {
                    val presets = listOf(
                        5 to "5 minutes",
                        15 to "15 minutes",
                        30 to "30 minutes",
                        60 to "1 hour",
                        120 to "2 hours"
                    )
                    presets.forEach { (minutes, label) ->
                        TextButton(
                            onClick = { onSnooze(minutes) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(
                        onClick = { showCustom = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Custom interval...")
                    }
                } else {
                    OutlinedTextField(
                        value = if (customMinutes == 0) "" else customMinutes.toString(),
                        onValueChange = {
                            customMinutes = it.filter { c -> c.isDigit() }.take(5).toIntOrNull() ?: 0
                            errorMessage = null
                        },
                        label = { Text("Minutes") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errorMessage != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showCustom = false }) {
                            Text("Back")
                        }
                        Button(onClick = {
                            if (customMinutes <= 0) {
                                errorMessage = "Enter a number of minutes"
                            } else {
                                onSnooze(customMinutes)
                            }
                        }) {
                            Text("Snooze")
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
