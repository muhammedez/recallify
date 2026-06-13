package com.example.myapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapp.data.ReminderStatus
import com.example.myapp.ui.components.EmptyState
import com.example.myapp.ui.components.HistoryReminderCard
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: ReminderViewModel
) {
    val historyReminders by viewModel.filteredHistoryReminders.collectAsStateWithLifecycle()
    val currentFilter by viewModel.historyFilter.collectAsStateWithLifecycle()
    val dateFormat = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    val filters = listOf<Pair<String, ReminderStatus?>>(
        "All" to null,
        "Completed" to ReminderStatus.COMPLETED,
        "Dismissed" to ReminderStatus.DISMISSED
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("History") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { (label, status) ->
                    FilterChip(
                        selected = currentFilter == status,
                        onClick = { viewModel.setHistoryFilter(status) },
                        label = { Text(label) }
                    )
                }
            }

            if (historyReminders.isEmpty()) {
                EmptyState(
                    title = "No history",
                    subtitle = "Completed or dismissed reminders appear here",
                    icon = Icons.Default.History
                )
            } else {
                LazyColumn {
                    items(historyReminders, key = { it.callLogId }) { reminder ->
                        HistoryReminderCard(
                            reminder = reminder,
                            dateFormat = dateFormat
                        )
                    }
                }
            }
        }
    }
}
