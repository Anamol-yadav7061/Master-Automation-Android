package com.example.presentation.screens.phase3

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.core.util.Formatters
import com.example.diagnostics.DiagnosticReport
import com.example.diagnostics.DiagnosticTarget
import com.example.integration.AutomationMode
import com.example.integration.CapabilityRow
import com.example.permissions.PermissionIntents
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.MetricTile
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill

@Composable
fun CapabilityMatrixScreen(
    activeMode: AutomationMode,
    rows: List<CapabilityRow>,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("capability_matrix_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Capability Matrix", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Live runtime probe • Active: ${activeMode.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("matrix_refresh_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh capability matrix")
                }
            }
        }

        if (rows.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.GridView,
                    title = "Capability matrix pending",
                    message = "Tap refresh to inspect current device, permission, and integration states.",
                    actionLabel = "Scan Now",
                    onAction = onRefresh
                )
            }
        } else {
            items(rows, key = { it.featureName }) { row ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.featureName,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                label = row.currentReadiness.label,
                                color = integrationStatusColor(row.currentReadiness)
                            )
                        }
                        Text(
                            text = "Requires: ${row.requiredPermissions} • Min: ${row.minAndroid}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ModeBadgeCell("Standard", row.standardStatus.label, integrationStatusColor(row.standardStatus), Modifier.weight(1f))
                            ModeBadgeCell("Shizuku", row.shizukuStatus.label, integrationStatusColor(row.shizukuStatus), Modifier.weight(1f))
                            ModeBadgeCell("Root", row.rootStatus.label, integrationStatusColor(row.rootStatus), Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun ModeBadgeCell(
    mode: String,
    statusText: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(mode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(statusText, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

@Composable
fun DiagnosticsScreen(
    report: DiagnosticReport?,
    historyCount: Int,
    onBack: () -> Unit,
    onRunDiagnostics: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenRootDashboard: () -> Unit,
    onReportCopied: () -> Unit
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("diagnostics_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Diagnostics Center", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "15 live system, permission, integration & storage checks",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            SectionCard(title = "Run & Export Report", icon = Icons.Filled.HealthAndSafety) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (report != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(
                                label = "Healthy",
                                value = "${report.healthyCount}/${report.items.size}",
                                icon = Icons.Filled.HealthAndSafety,
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Attention / Optional",
                                value = report.issueCount.toString(),
                                icon = Icons.Filled.GridView,
                                accent = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Last run: ${Formatters.formatTimestamp(report.generatedAtMs)} • Mode: ${report.activeMode.label} • History: $historyCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRunDiagnostics,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("run_diagnostics_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Recheck All")
                        }
                        OutlinedButton(
                            onClick = {
                                report?.let {
                                    clipboard.setText(AnnotatedString(it.toPlainText()))
                                    onReportCopied()
                                }
                            },
                            enabled = report != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("copy_diagnostics_button")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Report")
                        }
                    }
                    if (historyCount > 0) {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Report History")
                        }
                    }
                }
            }
        }

        if (report == null) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.HealthAndSafety,
                    title = "No diagnostic snapshot yet",
                    message = "Tap Recheck All to run a fresh verification across all 15 subsystems.",
                    actionLabel = "Run Diagnostics",
                    onAction = onRunDiagnostics
                )
            }
        } else {
            items(report.items, key = { it.id }) { item ->
                val actionLabel = when (item.actionTarget) {
                    DiagnosticTarget.ACCESSIBILITY -> "Open Accessibility"
                    DiagnosticTarget.OVERLAY -> "Open Overlay"
                    DiagnosticTarget.NOTIFICATIONS -> "Open Notifications"
                    DiagnosticTarget.BATTERY -> "Battery Settings"
                    DiagnosticTarget.SHIZUKU -> "Shizuku Dashboard"
                    DiagnosticTarget.ROOT -> "Root Dashboard"
                    DiagnosticTarget.NONE -> null
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                label = item.status.label,
                                color = integrationStatusColor(item.status)
                            )
                        }
                        Text(item.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("Why it matters: ${item.whyItMatters}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (item.status != com.example.integration.IntegrationStatus.AVAILABLE) {
                            Text(
                                "Recommended: ${item.recommendedSolution}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (actionLabel != null && item.status != com.example.integration.IntegrationStatus.AVAILABLE) {
                            TextButton(
                                onClick = {
                                    when (item.actionTarget) {
                                        DiagnosticTarget.ACCESSIBILITY -> PermissionIntents.openAccessibilitySettings(context)
                                        DiagnosticTarget.OVERLAY -> PermissionIntents.openOverlaySettings(context)
                                        DiagnosticTarget.NOTIFICATIONS -> PermissionIntents.openNotificationSettings(context)
                                        DiagnosticTarget.BATTERY -> PermissionIntents.openBatteryOptimizationSettings(context)
                                        DiagnosticTarget.SHIZUKU -> onOpenIntegrations()
                                        DiagnosticTarget.ROOT -> onOpenRootDashboard()
                                        DiagnosticTarget.NONE -> Unit
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(actionLabel)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
