package com.muhammedez.recallify.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun PermissionScreen(
    callLogGranted: Boolean,
    callLogPermanentlyDenied: Boolean,
    contactsGranted: Boolean,
    contactsPermanentlyDenied: Boolean,
    notificationsGranted: Boolean,
    notificationsPermanentlyDenied: Boolean,
    onRequestPermissions: () -> Unit
) {
    val allPermanentlyDenied = callLogPermanentlyDenied || contactsPermanentlyDenied || notificationsPermanentlyDenied

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Permissions Required",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(24.dp))

        PermissionStatusRow(
            label = "Call log access",
            description = "Recallify needs call log permission to detect missed calls.\nYour call data stays on your phone.",
            granted = callLogGranted,
            permanentlyDenied = callLogPermanentlyDenied
        )
        Spacer(modifier = Modifier.height(16.dp))
        PermissionStatusRow(
            label = "Contacts",
            description = "Recallify needs contacts permission to look up contact names and auto-fill phone numbers.",
            granted = contactsGranted,
            permanentlyDenied = contactsPermanentlyDenied
        )
        Spacer(modifier = Modifier.height(16.dp))
        PermissionStatusRow(
            label = "Notifications",
            description = "Recallify needs notification permission to remind you about missed calls.",
            granted = notificationsGranted,
            permanentlyDenied = notificationsPermanentlyDenied
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (allPermanentlyDenied) {
            Text(
                text = "Permission is required for Recallify to work properly.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRequestPermissions) {
                Text("Open App Settings")
            }
        } else {
            Button(onClick = onRequestPermissions) {
                Text("Grant Permissions")
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    description: String,
    granted: Boolean,
    permanentlyDenied: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(end = 12.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = if (granted) "Granted" else if (permanentlyDenied) "Denied permanently"
                else "Not granted",
                style = MaterialTheme.typography.bodySmall,
                color = if (granted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
