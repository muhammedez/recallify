package com.example.myapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SnoozeDialog(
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
