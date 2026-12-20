package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.SessionCompletionStatus
import com.example.core.util.Formatters
import com.example.domain.model.SessionHistoryRecord
import com.example.presentation.components.ConfirmActionDialog
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.StatusPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(
    records: List<SessionHistoryRecord>,
    onDeleteRecord: (Long) -> Unit,
    onClearAll: () -> Unit,
    onOpenAnalytics: (() -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<SessionCompletionStatus?>(null) }
    var selectedRecord by remember { mutableStateOf<SessionHistoryRecord?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(records, searchQuery, statusFilter) {
        records.filter { rec ->
            val matchesQuery = searchQuery.isBlank() ||
                rec.profileName.contains(searchQuery, ignoreCase = true) ||
                rec.modeLabel.contains(searchQuery, ignoreCase = true) ||
                (rec.errorMessage?.contains(searchQuery, ignoreCase = true) == true)
            val matchesStatus = statusFilter == null || rec.completionStatus == statusFilter
            matchesQuery && matchesStatus
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("history_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("History", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${records.size} local session record(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenAnalytics != null) {
                        IconButton(
                            onClick = onOpenAnalytics,
                            modifier = Modifier.testTag("history_open_analytics")
                        ) {
                            Icon(Icons.Filled.Analytics, contentDescription = "Open analytics", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        enabled = records.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("clear_history_button")
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search sessions…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("All") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                SessionCompletionStatus.entries.forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.History,
                    title = if (records.isEmpty()) "No automation history" else "No matching records",
                    message = if (records.isEmpty())
                        "Completed, stopped, and interrupted sessions are logged locally with full timing details."
                    else "Try a different search query or clear status filter."
                )
            }
        } else {
            items(filtered, key = { it.id }) { rec ->
                val pillColor = when (rec.completionStatus) {
                    SessionCompletionStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                    SessionCompletionStatus.ERROR -> MaterialTheme.colorScheme.error
                    SessionCompletionStatus.EMERGENCY_STOPPED -> MaterialTheme.colorScheme.error
                    SessionCompletionStatus.SAFETY_LIMIT_REACHED -> MaterialTheme.colorScheme.tertiary
                    SessionCompletionStatus.STOPPED_BY_USER -> MaterialTheme.colorScheme.secondary
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedRecord = rec },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.profileName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rec.type.label} • ${rec.modeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(label = rec.completionStatus.label, color = pillColor)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${Formatters.formatShortDate(rec.startedAt)} • ${Formatters.formatDuration(rec.durationMs)} • ${rec.actionsExecuted} actions",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { onDeleteRecord(rec.id) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Delete record",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    selectedRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { selectedRecord = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text(rec.profileName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailRow("Type", "${rec.type.label} (${rec.modeLabel})")
                    DetailRow("Status", rec.completionStatus.label)
                    DetailRow("Started", Formatters.formatTimestamp(rec.startedAt))
                    DetailRow("Ended", Formatters.formatTimestamp(rec.endedAt))
                    DetailRow("Duration", Formatters.formatDuration(rec.durationMs))
                    DetailRow("Actions Executed", rec.actionsExecuted.toString())
                    if (!rec.errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Note / Error: ${rec.errorMessage}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedRecord = null }) { Text("Close") }
            }
        )
    }

    if (showClearDialog) {
        ConfirmActionDialog(
            title = "Clear All History?",
            message = "This removes all ${records.size} local session history records from this device.",
            confirmLabel = "Clear All",
            isDestructive = true,
            onConfirm = {
                onClearAll()
                showClearDialog = false
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
