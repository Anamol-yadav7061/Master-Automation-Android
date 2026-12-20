package com.example.presentation.screens.phase5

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.automation.queue.ActionQueueState
import com.example.automation.queue.QueuedActionStatus
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.workflow.manager.ManagedWorkflowEntry
import com.example.workflow.manager.MultiWorkflowManager
import com.example.workflow.model.WorkflowDefinition

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiWorkflowScreen(
    workflows: List<WorkflowDefinition>,
    onOpenWorkflow: (WorkflowDefinition) -> Unit,
    onEnqueueWorkflow: (WorkflowDefinition) -> Unit,
    onOpenQueue: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var favOnly by remember { mutableStateOf(false) }

    val entries = remember(workflows) {
        workflows.map { wf ->
            ManagedWorkflowEntry(workflow = wf, tags = MultiWorkflowManager.extractTags(wf), lastRunAt = wf.updatedAt)
        }
    }
    val cats = remember(entries) { MultiWorkflowManager.categories(entries) }
    val filtered = remember(entries, query, selectedCategory, favOnly) {
        MultiWorkflowManager.filter(entries, query, selectedCategory, favOnly)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("multi_workflow_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Column {
                        Text("Multi-Workflow Manager", style = MaterialTheme.typography.headlineSmall)
                        Text("Categories, tags, favorites & conflict guard", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedButton(onClick = onOpenQueue, modifier = Modifier.heightIn(min = 48.dp)) { Text("Queue") }
            }
        }
        item {
            SectionCard(title = "Search & Filter") {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search workflows or tags") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = favOnly, onClick = { favOnly = !favOnly }, label = { Text("Favorites") }, modifier = Modifier.heightIn(min = 48.dp))
                    cats.forEach { c ->
                        FilterChip(selected = selectedCategory == c, onClick = { selectedCategory = c }, label = { Text(c) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        }
        items(filtered, key = { it.workflow.id }) { e ->
            SectionCard(
                title = e.workflow.name,
                subtitle = "${e.workflow.category} • ${e.workflow.nodes.size} blocks • Tags: ${e.tags.joinToString().ifBlank { "none" }}",
                trailing = { StatusPill(label = e.status.label, color = MaterialTheme.colorScheme.secondary) }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onOpenWorkflow(e.workflow) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Open") }
                    OutlinedButton(onClick = { onEnqueueWorkflow(e.workflow) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("  Queue")
                    }
                }
            }
        }
    }
}

@Composable
fun ActionQueueScreen(
    queueState: ActionQueueState,
    onReorder: (String, Boolean) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: (String) -> Unit,
    onEmergencyStop: () -> Unit,
    onClearFinished: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("action_queue_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Action Queue", style = MaterialTheme.typography.headlineSmall)
                    Text("${queueState.pendingCount} pending • Cap ${queueState.maxQueueSize}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Queue Controls", icon = Icons.Filled.Queue) {
                LinearProgressIndicator(progress = { queueState.progressFraction }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (queueState.isPaused) {
                        Button(onClick = onResume, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null); Text(" Resume")
                        }
                    } else {
                        Button(onClick = onPause, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Icon(Icons.Filled.Pause, contentDescription = null); Text(" Pause")
                        }
                    }
                    OutlinedButton(onClick = onEmergencyStop, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("queue_emergency_stop")) {
                        Icon(Icons.Filled.Stop, contentDescription = null); Text(" Stop All")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = onClearFinished, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Clear Completed / Cancelled")
                }
            }
        }
        items(queueState.items, key = { it.id }) { item ->
            SectionCard(
                title = item.title,
                subtitle = item.subtitle,
                trailing = {
                    StatusPill(
                        label = item.status.label,
                        color = when (item.status) {
                            QueuedActionStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                            QueuedActionStatus.FAILED, QueuedActionStatus.CANCELLED -> MaterialTheme.colorScheme.error
                            QueuedActionStatus.RUNNING -> MaterialTheme.colorScheme.tertiary
                            QueuedActionStatus.PENDING -> MaterialTheme.colorScheme.secondary
                        }
                    )
                }
            ) {
                if (item.status == QueuedActionStatus.PENDING) {
                    Row {
                        IconButton(onClick = { onReorder(item.id, true) }) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up") }
                        IconButton(onClick = { onReorder(item.id, false) }) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down") }
                        IconButton(onClick = { onCancel(item.id) }) { Icon(Icons.Filled.Cancel, contentDescription = "Cancel") }
                    }
                }
                item.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}
