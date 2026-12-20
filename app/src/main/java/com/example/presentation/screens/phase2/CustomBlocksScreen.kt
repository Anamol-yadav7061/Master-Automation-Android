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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.presentation.components.EmptyStateBlock
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.CustomBlockParameter
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowDefinition

@Composable
fun CustomBlocksScreen(
    blocks: List<CustomBlockDefinition>,
    workflows: List<WorkflowDefinition>,
    onBack: () -> Unit,
    onSaveBlock: (CustomBlockDefinition) -> Unit,
    onToggleFavorite: (CustomBlockDefinition) -> Unit,
    onDuplicate: (CustomBlockDefinition) -> Unit,
    onDelete: (CustomBlockDefinition) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<CustomBlockDefinition?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    val filtered = remember(blocks, query) {
        blocks.filter {
            query.isBlank() || it.name.contains(query, true) || it.category.contains(query, true)
        }
    }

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
                    Text("Custom Blocks", style = MaterialTheme.typography.headlineMedium)
                }
                Button(onClick = { showCreate = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search custom blocks…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (filtered.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.Extension,
                    title = "No custom blocks yet",
                    message = "Package reusable parameters and workflows into versioned blocks.",
                    actionLabel = "Create Custom Block",
                    onAction = { showCreate = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { block ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(block.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${block.category} • v${block.version} • ${block.parameters.size} param(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(block) }) {
                                Icon(
                                    if (block.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = "Favorite",
                                    tint = if (block.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editing = block }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDuplicate(block) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDelete(block) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (block.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(block.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CustomBlockEditorDialog(
            initial = null,
            workflows = workflows,
            onSave = { onSaveBlock(it); showCreate = false },
            onDismiss = { showCreate = false }
        )
    }

    editing?.let { b ->
        CustomBlockEditorDialog(
            initial = b,
            workflows = workflows,
            onSave = { onSaveBlock(it); editing = null },
            onDismiss = { editing = null }
        )
    }
}

@Composable
private fun CustomBlockEditorDialog(
    initial: CustomBlockDefinition?,
    workflows: List<WorkflowDefinition>,
    onSave: (CustomBlockDefinition) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Reusable") }
    var paramName by remember { mutableStateOf(initial?.parameters?.firstOrNull()?.name ?: "delayMs") }
    var paramDefault by remember { mutableStateOf(initial?.parameters?.firstOrNull()?.defaultValue ?: "300") }
    var linkedWfJson by remember { mutableStateOf(initial?.internalWorkflowJson ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(if (initial == null) "New Custom Block" else "Edit Custom Block") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Block Name") }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = paramName, onValueChange = { paramName = it }, label = { Text("Primary Parameter") }, singleLine = true)
                OutlinedTextField(value = paramDefault, onValueChange = { paramDefault = it }, label = { Text("Default Value") }, singleLine = true)
                if (workflows.isNotEmpty()) {
                    TextButton(onClick = {
                        linkedWfJson = WorkflowJsonCodec.encodeWorkflow(workflows.first())
                    }) {
                        Text(
                            if (linkedWfJson.isBlank()) "Attach \"${workflows.first().name}\" as internal workflow"
                            else "Internal workflow attached (tap to replace)"
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val params = if (paramName.isNotBlank()) {
                        listOf(CustomBlockParameter(paramName.trim(), VariableType.STRING, paramDefault))
                    } else emptyList()
                    onSave(
                        (initial ?: CustomBlockDefinition(name = name)).copy(
                            name = name.trim(),
                            description = desc.trim(),
                            category = category.trim().ifBlank { "Reusable" },
                            parameters = params,
                            internalWorkflowJson = linkedWfJson
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
