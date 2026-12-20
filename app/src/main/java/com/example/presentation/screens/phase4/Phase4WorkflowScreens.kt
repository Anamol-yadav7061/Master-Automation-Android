package com.example.presentation.screens.phase4

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.workflow.deps.DependencyStatus
import com.example.workflow.deps.WorkflowDependencyReport
import com.example.workflow.diff.WorkflowDiffReport
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVersionSnapshot
import com.example.workflow.recorder.RecordingSession
import com.example.workflow.timeline.TimelineEntry

@Composable
fun RecorderAndTimelineScreen(
    recording: RecordingSession,
    timelineEntries: List<TimelineEntry>,
    totalDurationMs: Long,
    onStartRecording: (String) -> Unit,
    onStopRecording: () -> Unit,
    onRecordTap: (Int, Int) -> Unit,
    onRecordSwipe: (Int, Int, Int, Int) -> Unit,
    onDeleteRecorded: (String) -> Unit,
    onSaveRecordingAsWorkflow: () -> Unit,
    onSaveRecordingAsComponent: () -> Unit,
    onTimelineMove: (Int, Boolean) -> Unit,
    onTimelineDuplicate: (String) -> Unit,
    onTimelineDelete: (String) -> Unit,
    onTimelineUndo: () -> Unit,
    onTimelineRedo: () -> Unit,
    onSyncTimelineToEditor: () -> Unit,
    onBack: () -> Unit
) {
    var recName by remember { mutableStateOf("Quick Gesture Capture") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("recorder_timeline_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Recorder & Timeline", style = MaterialTheme.typography.headlineSmall)
                    Text("Explicit recording (passwords excluded) • Linear timeline sync", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(
                title = "Workflow Recorder",
                subtitle = if (recording.isRecording) "Recording active (${recording.actions.size} actions)" else "Idle — never records secretly",
                icon = Icons.Filled.FiberManualRecord,
                trailing = {
                    StatusPill(
                        label = if (recording.isRecording) "REC" else "IDLE",
                        color = if (recording.isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                }
            ) {
                OutlinedTextField(value = recName, onValueChange = { recName = it }, label = { Text("Recording name") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!recording.isRecording) {
                        Button(onClick = { onStartRecording(recName) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rec_start_button")) {
                            Icon(Icons.Filled.FiberManualRecord, contentDescription = null)
                            Text("  Start")
                        }
                    } else {
                        Button(onClick = onStopRecording, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("rec_stop_button")) {
                            Icon(Icons.Filled.Stop, contentDescription = null)
                            Text("  Stop")
                        }
                    }
                    OutlinedButton(onClick = { onRecordTap(540, 1200) }, enabled = recording.isRecording, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("+ Tap") }
                    OutlinedButton(onClick = { onRecordSwipe(540, 1750, 540, 650) }, enabled = recording.isRecording, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("+ Swipe") }
                }
                if (recording.actions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    recording.actions.forEach { a ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${a.type.label}: ${a.label} (+${a.delayBeforeMs}ms)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteRecorded(a.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Remove action") }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onSaveRecordingAsWorkflow, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Save Workflow") }
                        OutlinedButton(onClick = onSaveRecordingAsComponent, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("To Component") }
                    }
                }
            }
        }
        item {
            SectionCard(
                title = "Timeline Editor",
                subtitle = "${timelineEntries.size} step(s) • Est. total ${totalDurationMs}ms",
                icon = Icons.Filled.Timeline,
                trailing = {
                    Row {
                        IconButton(onClick = onTimelineUndo) { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo") }
                        IconButton(onClick = onTimelineRedo) { Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo") }
                    }
                }
            ) {
                Button(onClick = onSyncTimelineToEditor, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Apply Timeline Changes to Graph")
                }
            }
        }
        itemsIndexed(timelineEntries, key = { _, e -> e.nodeId }) { idx, entry ->
            SectionCard(
                title = "${idx + 1}. ${entry.label}",
                subtitle = "${entry.type.label} • Est. ${entry.estimatedDurationMs}ms"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onTimelineMove(idx, true) }) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up") }
                    IconButton(onClick = { onTimelineMove(idx, false) }) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down") }
                    IconButton(onClick = { onTimelineDuplicate(entry.nodeId) }) { Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate") }
                    IconButton(onClick = { onTimelineDelete(entry.nodeId) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                }
            }
        }
    }
}

@Composable
fun VersionCompareScreen(
    versions: List<WorkflowVersionSnapshot>,
    diffReport: WorkflowDiffReport?,
    onCompare: (WorkflowVersionSnapshot, WorkflowVersionSnapshot) -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("version_compare_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Version Comparison", style = MaterialTheme.typography.headlineSmall)
                    Text("Inspect added/removed actions, params, vars & order", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Saved Snapshots (${versions.size})", icon = Icons.Filled.CompareArrows) {
                if (versions.size < 2) {
                    Text("Save at least two workflow snapshots to compare changes.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Button(
                        onClick = { onCompare(versions[1], versions[0]) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("compare_latest_button")
                    ) { Text("Compare Latest 2 Snapshots") }
                }
            }
        }
        diffReport?.let { r ->
            item {
                SectionCard(
                    title = "${r.leftTitle} → ${r.rightTitle}",
                    subtitle = if (r.hasChanges) "Differences found" else "Identical structure"
                ) {
                    if (r.addedActions.isNotEmpty()) Text("Added: ${r.addedActions.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    if (r.removedActions.isNotEmpty()) Text("Removed: ${r.removedActions.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    r.modifiedParameters.forEach { p ->
                        Text("Param ${p.nodeLabel}.${p.paramKey}: ${p.oldValue} → ${p.newValue}", style = MaterialTheme.typography.bodySmall)
                    }
                    r.changedConditions.forEach { c -> Text("Condition: $c", style = MaterialTheme.typography.bodySmall) }
                    r.changedVariables.forEach { v -> Text("Variable: $v", style = MaterialTheme.typography.bodySmall) }
                    if (r.executionOrderChanged) Text("Execution order changed.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}

@Composable
fun DependencyReportScreen(
    workflow: WorkflowDefinition,
    report: WorkflowDependencyReport?,
    onRunCheck: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("dependency_report_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Dependency Manager", style = MaterialTheme.typography.headlineSmall)
                    Text("Pre-execution audit for \"${workflow.name}\"", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Pre-Execution Audit", icon = Icons.Filled.VerifiedUser) {
                Button(onClick = onRunCheck, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("run_dep_check_button")) {
                    Text("Inspect Dependencies")
                }
            }
        }
        report?.let { r ->
            item {
                StatusPill(
                    label = if (r.canExecuteSafely) "READY (${r.warningCount} WARN)" else "BLOCKED (${r.missingCount} MISSING)",
                    color = if (r.canExecuteSafely) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            items(r.items) { item ->
                SectionCard(
                    title = "${item.category}: ${item.name}",
                    trailing = {
                        StatusPill(
                            label = item.status.label,
                            color = when (item.status) {
                                DependencyStatus.READY -> MaterialTheme.colorScheme.primary
                                DependencyStatus.WARNING -> MaterialTheme.colorScheme.tertiary
                                DependencyStatus.MISSING -> MaterialTheme.colorScheme.error
                            }
                        )
                    }
                ) {
                    Text(item.detail, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
