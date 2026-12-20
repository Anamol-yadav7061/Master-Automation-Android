package com.example.presentation.screens.phase2

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.unit.dp
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.StatusPill
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowVariable

@Composable
fun VariablesScreen(
    variables: List<WorkflowVariable>,
    onBack: () -> Unit,
    onSave: (WorkflowVariable) -> Unit,
    onDelete: (Long) -> Unit
) {
    var editing by remember { mutableStateOf<WorkflowVariable?>(null) }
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
                    Text("Variable Inspector", style = MaterialTheme.typography.headlineMedium)
                }
                Button(onClick = { showCreate = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }
        if (variables.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.DataObject,
                    title = "No global variables",
                    message = "Define typed String, Number, Boolean, or List variables shared across workflows.",
                    actionLabel = "Add Variable",
                    onAction = { showCreate = true }
                )
            }
        } else {
            items(variables, key = { it.id }) { v ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(v.name, style = MaterialTheme.typography.titleMedium)
                                StatusPill(label = v.type.label, color = MaterialTheme.colorScheme.secondary)
                            }
                            Text(
                                "Value: ${v.value.ifEmpty { "(empty)" }} • ${if (v.isGlobal) "Global" else "Local"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editing = v }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit variable", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDelete(v.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete variable", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        VariableDialog(null, { onSave(it); showCreate = false }, { showCreate = false })
    }
    editing?.let { v ->
        VariableDialog(v, { onSave(it); editing = null }, { editing = null })
    }
}

@Composable
private fun VariableDialog(
    initial: WorkflowVariable?,
    onSave: (WorkflowVariable) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: VariableType.STRING) }
    var value by remember { mutableStateOf(initial?.value ?: "") }
    var isGlobal by remember { mutableStateOf(initial?.isGlobal ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(if (initial == null) "New Variable" else "Edit Variable") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Variable Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    VariableType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") }, singleLine = true)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Global Scope", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isGlobal, onCheckedChange = { isGlobal = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave((initial ?: WorkflowVariable(name = name)).copy(name = name.trim(), type = type, value = value, defaultValue = value, isGlobal = isGlobal))
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
