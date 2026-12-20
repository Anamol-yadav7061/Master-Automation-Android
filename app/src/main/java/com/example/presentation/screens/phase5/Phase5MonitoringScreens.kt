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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.monitoring.ExecutionReplaySummary
import com.example.monitoring.HealthCheckItem
import com.example.monitoring.HealthState
import com.example.monitoring.PerformanceSnapshot
import com.example.monitoring.SmartErrorExplanation
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.system.BatteryPolicy
import com.example.system.BatterySnapshot
import com.example.system.NetworkSnapshot
import com.example.workflow.engine.WorkflowDebugSnapshot
import com.example.workflow.recovery.RecoveryRecord

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MonitoringHubScreen(
    battery: BatterySnapshot,
    batteryThreshold: Int,
    batteryPolicy: BatteryPolicy,
    network: NetworkSnapshot,
    healthItems: List<HealthCheckItem>,
    onThresholdChange: (Int) -> Unit,
    onPolicyChange: (BatteryPolicy) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("monitoring_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Column {
                        Text("Health & Device Monitor", style = MaterialTheme.typography.headlineSmall)
                        Text("Zero polling • On-demand checks", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh") }
            }
        }
        item {
            SectionCard(title = "Battery-Aware Policy", subtitle = "${battery.percent}% • ${battery.statusLabel} • ${battery.temperatureC}°C", icon = Icons.Filled.BatteryChargingFull) {
                Text("Low-battery threshold: $batteryThreshold%", style = MaterialTheme.typography.labelMedium)
                Slider(value = batteryThreshold.toFloat(), onValueChange = { onThresholdChange(it.toInt()) }, valueRange = 5f..80f)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BatteryPolicy.entries.forEach { p ->
                        FilterChip(selected = batteryPolicy == p, onClick = { onPolicyChange(p) }, label = { Text(p.label) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        }
        item {
            SectionCard(title = "Network-Aware Status", subtitle = "On-demand only — zero hidden background monitoring", icon = Icons.Filled.NetworkCheck) {
                Text("Connection: ${network.kind.label} • Validated: ${network.isValidated}", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            SectionCard(title = "Automation Health Monitor (${healthItems.size} checks)", icon = Icons.Filled.HealthAndSafety) {
                Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Refresh Readiness") }
            }
        }
        items(healthItems) { h ->
            SectionCard(
                title = h.component,
                trailing = {
                    StatusPill(
                        label = h.state.label,
                        color = when (h.state) {
                            HealthState.HEALTHY -> MaterialTheme.colorScheme.primary
                            HealthState.DEGRADED -> MaterialTheme.colorScheme.tertiary
                            HealthState.UNAVAILABLE -> MaterialTheme.colorScheme.error
                        }
                    )
                }
            ) {
                Text(h.detail, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun DebuggerAndReplayScreen(
    debugSnapshot: WorkflowDebugSnapshot,
    replays: List<ExecutionReplaySummary>,
    onStepNext: () -> Unit,
    onStop: () -> Unit,
    onClearReplays: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("debugger_replay_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Debugger & Replay", style = MaterialTheme.typography.headlineSmall)
                    Text("Inspection-only replay • Never auto-replays gestures", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(
                title = "Live Visual Debugger",
                subtitle = if (debugSnapshot.isRunning) "Node: ${debugSnapshot.activeNodeLabel}" else "Idle",
                icon = Icons.Filled.BugReport
            ) {
                Text("Actions: ${debugSnapshot.actionsExecuted} • Loop: ${debugSnapshot.loopStateSummary}", style = MaterialTheme.typography.bodySmall)
                if (debugSnapshot.variables.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Variables: ${debugSnapshot.variables.entries.joinToString { "${it.key}=${it.value}" }}", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onStepNext, enabled = debugSnapshot.isPausedForDebug, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Step Next") }
                    OutlinedButton(onClick = onStop, enabled = debugSnapshot.isRunning, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Stop") }
                }
                debugSnapshot.logs.takeLast(8).forEach { log ->
                    Text("[${log.level}] ${log.message}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        item {
            SectionCard(title = "Execution Replay History (${replays.size})", icon = Icons.Filled.History) {
                OutlinedButton(onClick = onClearReplays, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Clear Replay History") }
            }
        }
        items(replays, key = { it.id }) { rep ->
            SectionCard(
                title = rep.workflowName,
                subtitle = "${rep.modeLabel} • ${rep.totalDurationMs}ms • ${rep.actionsCompleted} ok / ${rep.actionsFailed} fail",
                trailing = { StatusPill(label = rep.status, color = MaterialTheme.colorScheme.secondary) }
            ) {
                Text(rep.diagnosticsSummary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun RecoveryAndProfilerScreen(
    perf: PerformanceSnapshot,
    recoveryHistory: List<RecoveryRecord>,
    lastError: SmartErrorExplanation?,
    onRefresh: () -> Unit,
    onExplainSampleError: (String) -> Unit,
    onClearRecoveryHistory: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("recovery_profiler_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Recovery & Profiler", style = MaterialTheme.typography.headlineSmall)
                    Text("Performance metrics, bounded retries & smart error help", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Performance Profiler", icon = Icons.Filled.Speed) {
                Text("Engine: ${perf.activeEngine}", style = MaterialTheme.typography.bodySmall)
                Text("Actions: ${perf.actionCount} ok / ${perf.failedActions} failed • Avg: ${perf.avgActionDurationMs}ms", style = MaterialTheme.typography.bodySmall)
                Text("Available RAM: ${perf.availableMemoryMb} MB • Battery: ${perf.batteryPercent}%", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Capture Snapshot") }
            }
        }
        item {
            SectionCard(title = "Smart Error Explanation") {
                if (lastError == null) {
                    Text("No active errors. Inspect how errors are explained below:", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = { onExplainSampleError("Accessibility dispatcher not connected") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Inspect Accessibility Error Guide")
                    }
                } else {
                    Text("${lastError.title} (${lastError.errorCode})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                    Text("Cause: ${lastError.possibleCause}", style = MaterialTheme.typography.bodySmall)
                    Text("Fix: ${lastError.suggestedSolution}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("Retryable: ${lastError.retryAvailable} • ${lastError.recoveryStatus}", style = MaterialTheme.typography.labelSmall)
                    Text("Technical: ${lastError.technicalLog}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Recovery History (${recoveryHistory.size})") {
                if (recoveryHistory.isEmpty()) {
                    Text("No recovery events recorded.", style = MaterialTheme.typography.bodySmall)
                } else {
                    OutlinedButton(onClick = onClearRecoveryHistory, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Clear History") }
                }
            }
        }
        items(recoveryHistory) { rec ->
            SectionCard(title = "${rec.workflowName} — ${rec.strategy.label}", subtitle = "${rec.outcome} (${rec.attemptsUsed} retries)") {
                Text(rec.message, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
