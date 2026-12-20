package com.example.presentation.screens.phase2

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.util.Formatters
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.SectionCard
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.WorkflowDefinition

@Composable
fun SchedulerScreen(
    tasks: List<ScheduledTask>,
    workflows: List<WorkflowDefinition>,
    onBack: () -> Unit,
    onSaveTask: (ScheduledTask) -> Unit,
    onToggleEnabled: (ScheduledTask, Boolean) -> Unit,
    onDeleteTask: (ScheduledTask) -> Unit
) {
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Text("Scheduler", style = MaterialTheme.typography.headlineMedium)
                }
                Button(onClick = { showCreate = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Schedule")
                }
            }
        }
        item {
            SectionCard(title = "Android Scheduling Note", icon = Icons.Filled.Info) {
                Text(
                    "Uses battery-friendly AlarmManager (setAndAllowWhileIdle) without privileged exact-alarm permissions. Android Doze or HyperOS restrictions may delay or skip tasks if the process is stopped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (tasks.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.Schedule,
                    title = "No scheduled tasks",
                    message = "Schedule a workflow with permission checks and duplicate collision detection.",
                    actionLabel = "Add Schedule",
                    onAction = { showCreate = true }
                )
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.workflowName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Next: ${Formatters.formatTimestamp(task.triggerEpochMs)} • Repeat: ${if (task.repeatIntervalMinutes == 0) "Once" else "Every ${task.repeatIntervalMinutes}m"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = task.isEnabled, onCheckedChange = { onToggleEnabled(task, it) })
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Last status: ${task.lastStatus}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            IconButton(onClick = { onDeleteTask(task) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete schedule", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateScheduleDialog(
            workflows = workflows,
            onSave = { onSaveTask(it); showCreate = false },
            onDismiss = { showCreate = false }
        )
    }
}

@Composable
private fun CreateScheduleDialog(
    workflows: List<WorkflowDefinition>,
    onSave: (ScheduledTask) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedWf by remember { mutableStateOf(workflows.firstOrNull()) }
    var customName by remember { mutableStateOf(workflows.firstOrNull()?.name ?: "Scheduled Workflow") }
    var delayMinutes by remember { mutableStateOf("15") }
    var repeatMinutes by remember { mutableStateOf("0") }
    var reqAcc by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Schedule Automation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (workflows.isNotEmpty()) {
                    Text("Workflow", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        workflows.take(3).forEach { wf ->
                            FilterChip(
                                selected = selectedWf?.id == wf.id,
                                onClick = { selectedWf = wf; customName = wf.name },
                                label = { Text(wf.name) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text("Task Name") }, singleLine = true)
                }
                OutlinedTextField(
                    value = delayMinutes,
                    onValueChange = { delayMinutes = it.filter(Char::isDigit) },
                    label = { Text("Start in (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = repeatMinutes,
                    onValueChange = { repeatMinutes = it.filter(Char::isDigit) },
                    label = { Text("Repeat every (min, 0 = once)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Require Accessibility", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reqAcc, onCheckedChange = { reqAcc = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val mins = (delayMinutes.toLongOrNull() ?: 15L).coerceAtLeast(1L)
                onSave(
                    ScheduledTask(
                        workflowId = selectedWf?.id ?: 0L,
                        workflowName = customName.ifBlank { "Scheduled Task" },
                        triggerEpochMs = System.currentTimeMillis() + mins * 60_000L,
                        repeatIntervalMinutes = (repeatMinutes.toIntOrNull() ?: 0).coerceAtLeast(0),
                        requireAccessibility = reqAcc
                    )
                )
            }) { Text("Schedule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
