package com.example.presentation.screens.phase2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.example.core.util.Formatters
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.SectionCard
import com.example.workflow.backup.BackupValidationResult
import com.example.workflow.model.BackupRecord
import com.example.workflow.model.WorkflowVersionSnapshot

@Composable
fun BackupScreen(
    records: List<BackupRecord>,
    pendingRestore: BackupValidationResult?,
    suggestedFileName: String,
    onBack: () -> Unit,
    onExportToUri: (android.net.Uri) -> Unit,
    onCreateAutoLocalBackup: () -> Unit,
    onPickRestoreUri: (android.net.Uri) -> Unit,
    onConfirmRestore: () -> Unit,
    onCancelRestore: () -> Unit
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportToUri(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onPickRestoreUri(uri) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Backup & Restore", style = MaterialTheme.typography.headlineMedium)
                    Text("Zero-permission Android SAF + local snapshots", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Manual & Automatic Backups", icon = Icons.Filled.Backup) {
                Text(
                    "Exports workflows, custom blocks, variables, profiles, and settings into a validated JSON bundle. Never overwrites existing records silently.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { exportLauncher.launch(suggestedFileName) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Backup (SAF)")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onCreateAutoLocalBackup,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Auto Local Backup") }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Restore")
                    }
                }
            }
        }
        item { Text("Backup History (${records.size})", style = MaterialTheme.typography.titleMedium) }
        if (records.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.Backup,
                    title = "No backup history yet",
                    message = "Create an export or local snapshot to protect your automations."
                )
            }
        } else {
            items(records, key = { it.id }) { rec ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(rec.label, style = MaterialTheme.typography.titleSmall)
                        Text("${rec.itemSummary} • ${Formatters.formatShortDate(rec.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(rec.fileName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }

    pendingRestore?.let { preview ->
        AlertDialog(
            onDismissRequest = onCancelRestore,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text("Confirm Safe Restore") },
            text = {
                Text(
                    "Validated backup (schema v${preview.schemaVersion}):\n• ${preview.workflowCount} workflows\n• ${preview.customBlockCount} custom blocks\n• ${preview.variableCount} variables\n• ${preview.profileCount} profiles\n\nExisting data will be preserved and imported items will be merged.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = { Button(onClick = onConfirmRestore) { Text("Merge & Restore") } },
            dismissButton = { TextButton(onClick = onCancelRestore) { Text("Cancel") } }
        )
    }
}

@Composable
fun VersionHistoryScreen(
    versions: List<WorkflowVersionSnapshot>,
    onBack: () -> Unit,
    onRestore: (WorkflowVersionSnapshot) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit
) {
    var renaming by remember { mutableStateOf<WorkflowVersionSnapshot?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Version History", style = MaterialTheme.typography.headlineMedium)
                    Text("${versions.size} saved snapshot(s)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (versions.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.Restore,
                    title = "No workflow snapshots yet",
                    message = "Auto-snapshots are created whenever you save a workflow in Visual Studio."
                )
            }
        } else {
            items(versions, key = { it.id }) { v ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "v${v.versionNumber} • ${if (v.isAutoSnapshot) "Auto" else "Manual"} • ${v.nodeCount} blocks / ${v.connectionCount} links",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(Formatters.formatTimestamp(v.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        TextButton(onClick = { onRestore(v) }) { Text("Restore") }
                        IconButton(onClick = { renaming = v }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Rename snapshot", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(v.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete snapshot", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    renaming?.let { v ->
        var text by remember { mutableStateOf(v.label) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text("Rename Snapshot") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Label") }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onRename(v.id, text.trim().ifBlank { v.label }); renaming = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }
}
