package com.example.presentation.screens.phase6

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.example.core.util.Formatters
import com.example.data.local.db.PrivacyAuditLogEntity
import com.example.ecosystem.compatibility.CompatibilityReport
import com.example.ecosystem.compatibility.CompatibilityVerdict
import com.example.ecosystem.plugin.InstalledPlugin
import com.example.ecosystem.plugin.PluginCapability
import com.example.ecosystem.plugin.PluginSdk
import com.example.ecosystem.plugin.PluginValidationResult
import com.example.ecosystem.privacy.PrivacyOverview
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.workflow.model.WorkflowDefinition

@Composable
fun PluginSdkScreen(
    plugins: List<InstalledPlugin>,
    preview: PluginValidationResult?,
    onValidateManifest: (String) -> Unit,
    onInstallPlugin: (PluginValidationResult, Set<PluginCapability>) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onRemovePlugin: (String) -> Unit,
    onBack: () -> Unit
) {
    var manifestJson by remember { mutableStateOf(PluginSdk.sampleManifestJson()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("plugin_sdk_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Plugin Developer SDK", style = MaterialTheme.typography.headlineSmall)
                    Text("Declarative manifest only • Zero arbitrary code execution", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Register Plugin Manifest", icon = Icons.Filled.Extension) {
                OutlinedTextField(value = manifestJson, onValueChange = { manifestJson = it }, label = { Text("Plugin JSON Manifest") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { onValidateManifest(manifestJson) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("validate_plugin_button")) {
                    Text("Validate Manifest")
                }
                preview?.let { res ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (res.isValid) "Valid & sandboxed. Capabilities: ${res.manifest?.declaredCapabilities?.joinToString { it.label }.orEmpty()}"
                        else "Rejected: ${res.issues.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (res.isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    if (res.isValid && res.manifest != null) {
                        var approvedCaps by remember(res.manifest.pluginId) { mutableStateOf(res.manifest.declaredCapabilities) }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Approve Capabilities Explicitly:", style = MaterialTheme.typography.labelMedium)
                        res.manifest.declaredCapabilities.forEach { cap ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = cap in approvedCaps,
                                    onCheckedChange = { checked ->
                                        approvedCaps = if (checked) approvedCaps + cap else approvedCaps - cap
                                    }
                                )
                                Column {
                                    Text(cap.label, style = MaterialTheme.typography.bodySmall)
                                    Text(cap.riskNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { onInstallPlugin(res, approvedCaps) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Install With ${approvedCaps.size} Approved Capability(ies)") }
                    }
                }
            }
        }
        items(plugins, key = { it.manifest.pluginId }) { p ->
            val diag = PluginSdk.diagnose(p)
            SectionCard(
                title = "${p.manifest.name} v${p.manifest.version}",
                subtitle = "${p.manifest.author} • ${diag.status}",
                trailing = { Switch(checked = p.isEnabled, onCheckedChange = { onToggleEnabled(p.manifest.pluginId, it) }) }
            ) {
                Text(diag.detail, style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = { onRemovePlugin(p.manifest.pluginId) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = null); Text("  Remove Plugin")
                }
            }
        }
    }
}

@Composable
fun PrivacyCenterScreen(
    overview: PrivacyOverview?,
    auditLogs: List<PrivacyAuditLogEntity>,
    workflows: List<WorkflowDefinition> = emptyList(),
    backupCount: Int = 0,
    onRefresh: () -> Unit,
    onClearHistory: () -> Unit,
    onDeleteRecordings: () -> Unit,
    onDeleteWorkflow: (WorkflowDefinition) -> Unit = {},
    onOpenBackups: () -> Unit = {},
    onClearAuditLogs: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("privacy_center_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Privacy Control Center", style = MaterialTheme.typography.headlineSmall)
                    Text("Transparent permissions, AI consent & data deletion", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        overview?.let { o ->
            item {
                SectionCard(title = "Privacy Commitment", icon = Icons.Filled.PrivacyTip) {
                    Text(o.zeroTelemetryStatement, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("AI Status: ${o.aiStatus}", style = MaterialTheme.typography.labelSmall)
                    Text("Network: ${o.networkStatus}", style = MaterialTheme.typography.labelSmall)
                    Text("Recording Active: ${if (o.recordingActive) "YES (explicit session)" else "NO"}", style = MaterialTheme.typography.labelSmall)
                    Text("Plugins: ${o.pluginPermissionSummary}", style = MaterialTheme.typography.labelSmall)
                    Text("Local DB: ${Formatters.formatBytes(o.storageSummary.databaseBytes)} • Cache: ${Formatters.formatBytes(o.storageSummary.cacheBytes)}", style = MaterialTheme.typography.labelSmall)
                }
            }
            item {
                SectionCard(title = "Data Deletion Controls", icon = Icons.Filled.Security) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onClearHistory, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Clear History") }
                        OutlinedButton(onClick = onDeleteRecordings, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Delete Recordings") }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onClearAuditLogs, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Clear Audit Log") }
                        Button(onClick = onRefresh, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Refresh") }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = onOpenBackups, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Manage Local Backups ($backupCount)")
                    }
                }
            }
            if (workflows.isNotEmpty()) {
                item {
                    SectionCard(title = "Delete Selected Workflows (${workflows.size})") {
                        workflows.forEach { wf ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(wf.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteWorkflow(wf) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete workflow ${wf.name}", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
            items(o.permissions) { perm ->
                SectionCard(
                    title = perm.permissionName,
                    subtitle = perm.usedByFeature,
                    trailing = { StatusPill(label = perm.statusLabel, color = MaterialTheme.colorScheme.secondary) }
                ) {
                    Text(perm.whyNeeded, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (auditLogs.isNotEmpty()) {
            item { Text("Local Privacy & Import Audit Log", style = MaterialTheme.typography.titleMedium) }
            items(auditLogs.take(15), key = { it.id }) { log ->
                SectionCard(title = "${log.category}: ${log.action}") {
                    Text(log.detail, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun CompatibilityLabScreen(
    report: CompatibilityReport?,
    onRunCheck: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("compatibility_lab_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Compatibility Lab", style = MaterialTheme.typography.headlineSmall)
                    Text("Inspect real device API, resolution, modes & dependencies", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Run Device Compatibility Check", icon = Icons.Filled.Security) {
                Button(onClick = onRunCheck, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("run_compat_lab_button")) {
                    Text("Inspect This Device")
                }
            }
        }
        report?.let { r ->
            item {
                SectionCard(
                    title = r.verdict.label,
                    subtitle = r.deviceSummary,
                    trailing = {
                        StatusPill(
                            label = r.verdict.label,
                            color = when (r.verdict) {
                                CompatibilityVerdict.COMPATIBLE -> MaterialTheme.colorScheme.primary
                                CompatibilityVerdict.COMPATIBLE_WITH_LIMITATIONS, CompatibilityVerdict.NEEDS_RECALIBRATION -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                    }
                ) {
                    Text("Resolution: ${r.resolution} • ${r.densityDpi}dpi • ${r.orientation}", style = MaterialTheme.typography.bodySmall)
                    Text("Mode: ${r.activeMode}", style = MaterialTheme.typography.bodySmall)
                }
            }
            items(r.details) { d ->
                SectionCard(title = d.area, subtitle = d.value, trailing = { StatusPill(label = d.status, color = MaterialTheme.colorScheme.secondary) }) {}
            }
            if (r.restrictions.isNotEmpty()) {
                item {
                    SectionCard(title = "Known Platform Restrictions") {
                        r.restrictions.forEach { res ->
                            Text("• $res", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
