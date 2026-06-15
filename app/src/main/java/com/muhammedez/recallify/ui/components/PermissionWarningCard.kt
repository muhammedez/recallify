package com.muhammedez.recallify.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class PermissionItem(
    val label: String,
    val granted: Boolean,
    val permanentlyDenied: Boolean = false
)

@Composable
fun PermissionWarningCard(
    permissions: List<PermissionItem>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        permissions.forEachIndexed { index, item ->
            PermissionStatusRow(item)
            if (index < permissions.size - 1) {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(item: PermissionItem) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (item.granted) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = if (item.granted) "${item.label} granted" else "${item.label} not granted",
            tint = if (item.granted) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(end = 12.dp)
        )
        Column {
            Text(
                text = item.label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = when {
                    item.granted -> "Granted"
                    item.permanentlyDenied -> "Denied permanently"
                    else -> "Not granted"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (item.granted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }
    }
}
