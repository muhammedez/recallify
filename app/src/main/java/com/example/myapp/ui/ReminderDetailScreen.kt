package com.example.myapp.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import com.example.myapp.data.ReminderStatus
import com.example.myapp.ui.components.ConfirmDialog
import com.example.myapp.ui.components.DetailRow
import com.example.myapp.ui.components.SnoozeDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDetailScreen(
    callLogId: Long,
    viewModel: ReminderViewModel,
    onBack: () -> Unit
) {
    val reminder by viewModel.detailReminder.collectAsStateWithLifecycle()
    var showSnoozeDialog by remember { mutableStateOf(false) }
    var showDismissDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }
    val context = LocalContext.current

    LaunchedEffect(callLogId) {
        viewModel.loadReminderByCallLogId(callLogId)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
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
                else -> {}
            }
        }
    }

    if (showDismissDialog) {
        ConfirmDialog(
            title = "Dismiss Reminder",
            message = "Dismiss this reminder? It will move to History.",
            confirmLabel = "Dismiss",
            onConfirm = {
                reminder?.let { viewModel.dismissReminder(it.callLogId) }
                showDismissDialog = false
            },
            onDismiss = { showDismissDialog = false }
        )
    }

    if (showSnoozeDialog) {
        SnoozeDialog(
            onDismiss = { showSnoozeDialog = false },
            onSnooze = { minutes ->
                reminder?.let { viewModel.snoozeReminder(it.callLogId, minutes) }
                showSnoozeDialog = false
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Reminder Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        val r = reminder

        if (r == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Loading...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        val displayName = r.contactName ?: r.phoneNumber
        val missedTime = dateFormat.format(Date(r.missedAt))
        val nextReminderTime = dateFormat.format(Date(r.nextNotifyAt))
        val lastNotifiedStr = r.lastNotifiedAt?.let { dateFormat.format(Date(it)) } ?: "Never"
        val isActive = r.status == ReminderStatus.ACTIVE

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = displayName, style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = r.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DetailRow("Status", r.status.name)
                    DetailRow("Missed at", missedTime)
                    DetailRow("Repeat count", "${r.repeatCount}")
                    DetailRow("Next reminder", nextReminderTime)
                    DetailRow("Last notified", lastNotifiedStr)

                    if (!isActive) {
                        Spacer(modifier = Modifier.height(4.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(4.dp))
                        if (r.status == ReminderStatus.COMPLETED) {
                            r.completedAt?.let {
                                DetailRow("Completed at", dateFormat.format(Date(it)))
                            }
                        } else if (r.status == ReminderStatus.DISMISSED) {
                            r.dismissedAt?.let {
                                DetailRow("Dismissed at", dateFormat.format(Date(it)))
                            }
                            r.dismissReason?.let { reason ->
                                val reasonLabel = when (reason) {
                                    "MAX_REPEAT_REACHED" -> "Max repeat reached"
                                    "USER_DISMISSED" -> "User dismissed"
                                    else -> reason
                                }
                                DetailRow("Dismiss reason", reasonLabel)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:${r.phoneNumber}")
                        }
                        context.startActivity(dialIntent)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Call Back")
                }
                OutlinedButton(
                    onClick = { showSnoozeDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Snooze")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.markCompleted(r.callLogId) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Mark Done")
                }
                if (isActive) {
                    OutlinedButton(
                        onClick = { showDismissDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text("Dismiss")
                    }
                }
            }
        }
    }
}
