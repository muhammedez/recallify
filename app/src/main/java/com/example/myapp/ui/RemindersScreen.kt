package com.example.myapp.ui

import android.content.Context
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.ui.components.DateTimeHelper
import com.example.myapp.ui.components.EmptyState
import com.example.myapp.ui.components.ReminderCard
import com.example.myapp.ui.components.SnoozeDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    viewModel: ReminderViewModel,
    onNavigateToDetail: (Long) -> Unit
) {
    val activeReminders by viewModel.activeReminders.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var showSnoozeDialogForId by remember { mutableStateOf<Long?>(null) }
    var showDismissDialogForId by remember { mutableStateOf<Long?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val now = System.currentTimeMillis()
    val context = LocalContext.current

    var prefillPhone by remember { mutableStateOf<String?>(null) }
    var prefillName by remember { mutableStateOf<String?>(null) }

    val pickContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickContact()
    ) { uri ->
        if (uri != null) {
            val parts = parseContactUri(context, uri)
            prefillPhone = parts.first
            prefillName = parts.second
            showAddDialog = true
        }
    }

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
            onDismiss = {
                showAddDialog = false
                prefillPhone = null
                prefillName = null
            },
            onAdd = { phone, name ->
                viewModel.addReminder(phone, name)
                showAddDialog = false
                prefillPhone = null
                prefillName = null
            },
            onPickContact = { pickContactLauncher.launch(null) },
            prefillPhoneNumber = prefillPhone,
            prefillContactName = prefillName
        )
    }

    showSnoozeDialogForId?.let { callLogId ->
        SnoozeDialog(
            onDismiss = { showSnoozeDialogForId = null },
            onSnooze = { minutes ->
                viewModel.snoozeReminder(callLogId, minutes)
                showSnoozeDialogForId = null
            }
        )
    }

    showDismissDialogForId?.let { callLogId ->
        val reminder = activeReminders.find { it.callLogId == callLogId }
        DismissConfirmDialog(
            contactName = reminder?.contactName ?: reminder?.phoneNumber ?: "",
            onConfirm = {
                viewModel.dismissReminder(callLogId)
                showDismissDialogForId = null
            },
            onDismiss = { showDismissDialogForId = null }
        )
    }

    val lastScanTime = settings?.lastScanTimeMillis?.takeIf { it > 0 }
    val subtitleText = buildString {
        append("${activeReminders.size} active")
        if (lastScanTime != null) {
            append(" \u00b7 Last scan ${DateTimeHelper.formatMissedTime(lastScanTime, now)}")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "CallNudge",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                windowInsets = WindowInsets(top = 4.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(12.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add reminder"
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (activeReminders.isEmpty()) {
                EmptyState(
                    title = "No active reminders",
                    subtitle = "Missed calls you need to handle will appear here.",
                    icon = Icons.Default.Notifications
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 4.dp, bottom = 80.dp)
                ) {
                    items(activeReminders, key = { it.callLogId }) { reminder ->
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + slideInVertically()
                        ) {
                            ReminderCard(
                                reminder = reminder,
                                onMarkDone = { viewModel.markCompleted(it) },
                                onSnooze = { showSnoozeDialogForId = it },
                                onDismiss = { showDismissDialogForId = it },
                                onCardClick = { onNavigateToDetail(it) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onAdd: (phoneNumber: String, contactName: String?) -> Unit,
    onPickContact: () -> Unit,
    prefillPhoneNumber: String? = null,
    prefillContactName: String? = null
) {
    var phoneNumber by remember(prefillPhoneNumber) { mutableStateOf(prefillPhoneNumber ?: "") }
    var contactName by remember(prefillContactName) { mutableStateOf(prefillContactName ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Reminder") },
        text = {
            Column {
                TextButton(
                    onClick = onPickContact,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.Contacts,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Choose from contacts")
                }
                Spacer(modifier = Modifier.height(8.dp))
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

private fun parseContactUri(context: Context, uri: android.net.Uri): Pair<String, String?> {
    try {
        var phone = ""
        var name: String? = null
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                if (nameIdx >= 0) name = cursor.getString(nameIdx)
                val contactIdIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                if (contactIdIdx >= 0) {
                    val contactId = cursor.getString(contactIdIdx)
                    val phoneCursor = context.contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        null,
                        "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                        arrayOf(contactId),
                        null
                    )
                    phoneCursor?.use { pc ->
                        if (pc.moveToFirst()) {
                            val numIdx = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            if (numIdx >= 0) phone = pc.getString(numIdx)
                        }
                    }
                }
            }
        }
        return phone to name
    } catch (_: SecurityException) {
        return "" to null
    }
}

@Composable
private fun DismissConfirmDialog(
    contactName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dismiss reminder?") },
        text = {
            Text("You will stop receiving reminders for this missed call from $contactName.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Dismiss")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
