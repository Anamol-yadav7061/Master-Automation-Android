package com.example.presentation.screens.phase2

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.presentation.components.StatusPill
import com.example.workflow.catalog.BlockCatalog
import com.example.workflow.engine.AutomationConflict
import com.example.workflow.engine.WorkflowDebugSnapshot
import com.example.workflow.engine.WorkflowValidationReport
import com.example.workflow.model.BlockCategory
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowNode
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VisualStudioScreen(
    workflow: WorkflowDefinition,
    selectedNodeIds: Set<String>,
    pendingFromPort: Pair<String, String>?,
    canUndo: Boolean,
    canRedo: Boolean,
    customBlocks: List<CustomBlockDefinition>,
    validationReport: WorkflowValidationReport,
    debugSnapshot: WorkflowDebugSnapshot,
    conflicts: List<AutomationConflict>,
    onBack: () -> Unit,
    onRenameWorkflow: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAutoArrange: () -> Unit,
    onValidate: () -> Unit,
    onSave: () -> Unit,
    onSaveSnapshot: (String) -> Unit,
    onAddBlock: (BlockType) -> Unit,
    onAddCustomBlock: (CustomBlockDefinition) -> Unit,
    onMoveNode: (String, Float, Float) -> Unit,
    onSelectNode: (String, Boolean) -> Unit,
    onClearSelection: () -> Unit,
    onPortClick: (String, String, Boolean) -> Unit,
    onDeleteConnection: (String) -> Unit,
    onUpdateNodeParams: (String, String, Map<String, String>) -> Unit,
    onToggleBreakpoint: (String) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onGroupSelected: () -> Unit,
    onRunSimulation: () -> Unit,
    onRunDebugStep: () -> Unit,
    onRunReal: () -> Unit,
    onStepNext: () -> Unit,
    onStopRun: () -> Unit,
    onClearConflicts: () -> Unit,
    onUpdateSafety: (com.example.workflow.model.WorkflowSafetyConfig) -> Unit = {}
) {
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(0.85f) }
    var multiSelectMode by remember { mutableStateOf(false) }

    var showLibrary by remember { mutableStateOf(false) }
    var showInspector by remember { mutableStateOf(false) }
    var showDebugPanel by remember { mutableStateOf(false) }
    var showValidationDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showSnapshotDialog by remember { mutableStateOf(false) }
    var showSafetyDialog by remember { mutableStateOf(false) }

    val selectedNode = workflow.nodes.firstOrNull { it.id in selectedNodeIds }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("visual_studio_screen")
    ) {
        // Top Toolbar
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showRenameDialog = true }
                    ) {
                        Text(
                            text = workflow.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "v${workflow.version} • ${workflow.nodes.size} blocks • ${workflow.connections.size} links • Zoom ${(zoom * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onUndo, enabled = canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo) {
                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = onSave, modifier = Modifier.testTag("studio_save_button")) {
                        Icon(Icons.Filled.Save, contentDescription = "Save workflow", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = showLibrary,
                        onClick = { showLibrary = true },
                        label = { Text("+ Block") },
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("studio_add_block_chip")
                    )
                    FilterChip(
                        selected = multiSelectMode,
                        onClick = { multiSelectMode = !multiSelectMode },
                        label = { Text("Multi (${selectedNodeIds.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = false,
                        onClick = onAutoArrange,
                        label = { Text("Arrange") },
                        leadingIcon = { Icon(Icons.Filled.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            onValidate()
                            showValidationDialog = true
                        },
                        label = { Text(if (validationReport.isValid) "Valid" else "${validationReport.errorCount} Err") },
                        leadingIcon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showSnapshotDialog = true },
                        label = { Text("Snapshot") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showSafetyDialog = true },
                        label = { Text("Safety") },
                        leadingIcon = { Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("studio_safety_chip")
                    )
                    if (selectedNodeIds.size >= 2) {
                        FilterChip(
                            selected = false,
                            onClick = onGroupSelected,
                            label = { Text("Group") },
                            leadingIcon = { Icon(Icons.Filled.GroupWork, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    if (selectedNode != null) {
                        FilterChip(
                            selected = false,
                            onClick = { showInspector = true },
                            label = { Text("Inspect") },
                            leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        IconButton(onClick = onDuplicateSelected) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate selected", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDeleteSelected) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete selected", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Link banner when connecting ports
        if (pendingFromPort != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Linking from output port — tap any target node's IN dot",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    TextButton(onClick = onClearSelection) { Text("Cancel") }
                }
            }
        }

        // Central Pan/Zoom Node Canvas + Minimap
        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        val linkColor = MaterialTheme.colorScheme.secondary
        val activeLinkColor = MaterialTheme.colorScheme.tertiary
        val errColor = MaterialTheme.colorScheme.error
        val primaryColor = MaterialTheme.colorScheme.primary

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoomChange, _ ->
                        panX += pan.x
                        panY += pan.y
                        zoom = (zoom * zoomChange).coerceIn(0.45f, 1.8f)
                    }
                }
        ) {
            // Grid + Bézier Connections Layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = (48f * zoom).coerceAtLeast(18f)
                var gx = (panX % step)
                while (gx < size.width) {
                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += step
                }
                var gy = (panY % step)
                while (gy < size.height) {
                    drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += step
                }

                val nodeMap = workflow.nodes.associateBy { it.id }
                workflow.connections.forEach { conn ->
                    val from = nodeMap[conn.fromNodeId] ?: return@forEach
                    val to = nodeMap[conn.toNodeId] ?: return@forEach
                    val isErr = conn.id in validationReport.invalidConnectionIds
                    val isActive = debugSnapshot.currentNodeId == conn.fromNodeId || debugSnapshot.currentNodeId == conn.toNodeId
                    val startX = (from.x + 178f) * zoom + panX
                    val startY = (from.y + 46f) * zoom + panY
                    val endX = to.x * zoom + panX
                    val endY = (to.y + 46f) * zoom + panY
                    val ctrlOffset = ((endX - startX).coerceAtLeast(60f)) * 0.45f

                    val path = Path().apply {
                        moveTo(startX, startY)
                        cubicTo(
                            startX + ctrlOffset, startY,
                            endX - ctrlOffset, endY,
                            endX, endY
                        )
                    }
                    drawPath(
                        path = path,
                        color = when {
                            isErr -> errColor
                            isActive -> activeLinkColor
                            else -> linkColor
                        },
                        style = Stroke(width = if (isActive) 5f else 3f)
                    )
                }
            }

            // Draggable Node Cards
            workflow.nodes.forEach { node ->
                val isSelected = node.id in selectedNodeIds
                val isExecuting = debugSnapshot.currentNodeId == node.id
                val isError = node.id in debugSnapshot.errorNodeIds || node.id in validationReport.unreachableNodeIds
                val borderColor = when {
                    isExecuting -> MaterialTheme.colorScheme.tertiary
                    isError -> MaterialTheme.colorScheme.error
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline
                }

                val dispX = (node.x * zoom + panX).roundToInt()
                val dispY = (node.y * zoom + panY).roundToInt()

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(dispX, dispY) }
                        .width((178f * zoom).coerceAtLeast(116f).dp)
                        .clickable {
                            onSelectNode(node.id, multiSelectMode)
                        }
                        .pointerInput(node.id, zoom) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onMoveNode(node.id, dragAmount.x / zoom, dragAmount.y / zoom)
                            }
                        },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isExecuting) MaterialTheme.colorScheme.surfaceContainerHigh
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(if (isSelected || isExecuting) 2.dp else 1.dp, borderColor)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = node.type.category.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (node.isBreakpoint) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            }
                        }
                        Text(
                            text = node.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Input port dots
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                node.inputPorts.forEach { port ->
                                    PortDot(
                                        label = port.label,
                                        isInput = true,
                                        highlighted = pendingFromPort != null,
                                        onClick = { onPortClick(node.id, port.id, true) }
                                    )
                                }
                            }
                            // Output port dots
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                node.outputPorts.forEach { port ->
                                    val isSource = pendingFromPort?.first == node.id && pendingFromPort.second == port.id
                                    PortDot(
                                        label = port.label,
                                        isInput = false,
                                        highlighted = isSource,
                                        onClick = { onPortClick(node.id, port.id, false) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Minimap Overlay (Top Right)
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(width = 112.dp, height = 74.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    val maxCoordX = (workflow.nodes.maxOfOrNull { it.x + 200f } ?: 900f).coerceAtLeast(600f)
                    val maxCoordY = (workflow.nodes.maxOfOrNull { it.y + 120f } ?: 600f).coerceAtLeast(400f)
                    workflow.nodes.forEach { n ->
                        val mx = (n.x / maxCoordX) * size.width
                        val my = (n.y / maxCoordY) * size.height
                        drawRect(
                            color = if (n.id in selectedNodeIds) primaryColor else linkColor,
                            topLeft = Offset(mx, my),
                            size = androidx.compose.ui.geometry.Size(10f, 6f)
                        )
                    }
                }
            }
        }

        // Bottom Execution & Debugger Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (debugSnapshot.isRunning) {
                    if (debugSnapshot.isPausedForDebug) {
                        Button(
                            onClick = onStepNext,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Step Next") }
                    }
                    Button(
                        onClick = onStopRun,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Stop")
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            onRunSimulation()
                            showDebugPanel = true
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("studio_sim_run_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test Run", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onRunDebugStep()
                            showDebugPanel = true
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("studio_debug_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Debug", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onRunReal()
                            showDebugPanel = true
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("studio_run_real_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Run", maxLines = 1)
                    }
                }
                IconButton(onClick = { showDebugPanel = true }) {
                    Icon(Icons.Filled.BugReport, contentDescription = "Open debugger log")
                }
            }
        }
    }

    // Block Library Dialog
    if (showLibrary) {
        BlockLibraryDialog(
            customBlocks = customBlocks,
            onSelectBlock = {
                onAddBlock(it)
                showLibrary = false
            },
            onSelectCustomBlock = {
                onAddCustomBlock(it)
                showLibrary = false
            },
            onDismiss = { showLibrary = false }
        )
    }

    // Properties Inspector Dialog
    if (showInspector && selectedNode != null) {
        NodeInspectorDialog(
            node = selectedNode,
            connections = workflow.connections.filter { it.fromNodeId == selectedNode.id || it.toNodeId == selectedNode.id },
            onSave = { label, params ->
                onUpdateNodeParams(selectedNode.id, label, params)
                showInspector = false
            },
            onToggleBreakpoint = { onToggleBreakpoint(selectedNode.id) },
            onDeleteConnection = onDeleteConnection,
            onDismiss = { showInspector = false }
        )
    }

    // Validation Dialog
    if (showValidationDialog) {
        AlertDialog(
            onDismissRequest = { showValidationDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text("Validation Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Errors: ${validationReport.errorCount} • Warnings: ${validationReport.warningCount} • Est. Actions: ${validationReport.estimatedActionCount}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (validationReport.issues.isEmpty()) {
                        Text("All blocks, ports, and safety bounds are valid!", color = MaterialTheme.colorScheme.primary)
                    } else {
                        validationReport.issues.take(12).forEach { issue ->
                            Text(
                                text = "• [${issue.severity}] ${issue.message}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (issue.severity == com.example.workflow.engine.ValidationSeverity.ERROR)
                                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showValidationDialog = false }) { Text("Close") }
            }
        )
    }

    // Conflict Alert
    if (conflicts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onClearConflicts,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text("Automation Conflict Detected") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    conflicts.forEach { c ->
                        Text("${c.title}: ${c.detail}\nFix: ${c.resolution}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = onClearConflicts) { Text("Understood") }
            }
        )
    }

    // Safe Test Run & Debugger Sheet Dialog
    if (showDebugPanel) {
        DebuggerReportDialog(
            snapshot = debugSnapshot,
            onStepNext = onStepNext,
            onStop = onStopRun,
            onDismiss = { showDebugPanel = false }
        )
    }

    if (showRenameDialog) {
        var name by remember { mutableStateOf(workflow.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text("Rename Workflow") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onRenameWorkflow(name.trim().ifBlank { workflow.name }); showRenameDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSnapshotDialog) {
        var label by remember { mutableStateOf("Milestone v${workflow.version}") }
        AlertDialog(
            onDismissRequest = { showSnapshotDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            title = { Text("Create Version Snapshot") },
            text = { OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Snapshot Label") }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onSaveSnapshot(label.trim()); showSnapshotDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSnapshotDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSafetyDialog) {
        WorkflowSafetyDialog(
            initial = workflow.safetyConfig,
            onSave = {
                onUpdateSafety(it)
                showSafetyDialog = false
            },
            onDismiss = { showSafetyDialog = false }
        )
    }
}

@Composable
private fun WorkflowSafetyDialog(
    initial: com.example.workflow.model.WorkflowSafetyConfig,
    onSave: (com.example.workflow.model.WorkflowSafetyConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var maxDuration by remember { mutableStateOf(initial.maxDurationSec.toString()) }
    var maxTotal by remember { mutableStateOf(initial.maxTotalActions.toString()) }
    var maxClicks by remember { mutableStateOf(initial.maxClicks.toString()) }
    var maxSwipes by remember { mutableStateOf(initial.maxSwipes.toString()) }
    var maxLoopIter by remember { mutableStateOf(initial.maxLoopIterations.toString()) }
    var maxReps by remember { mutableStateOf(initial.maxRepetitions.toString()) }
    var maxNested by remember { mutableStateOf(initial.maxNestedLoops.toString()) }
    var maxRetry by remember { mutableStateOf(initial.maxRetryCount.toString()) }
    var maxCustom by remember { mutableStateOf(initial.maxCustomBlockExecutions.toString()) }
    var stopOnError by remember { mutableStateOf(initial.stopOnError) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Workflow Safety Limits") },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "Effective limits are always min(workflow, global). Global safety cannot be bypassed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item { OutlinedTextField(value = maxDuration, onValueChange = { maxDuration = it.filter(Char::isDigit) }, label = { Text("Max Duration (sec)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxTotal, onValueChange = { maxTotal = it.filter(Char::isDigit) }, label = { Text("Max Total Actions") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxClicks, onValueChange = { maxClicks = it.filter(Char::isDigit) }, label = { Text("Max Clicks") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxSwipes, onValueChange = { maxSwipes = it.filter(Char::isDigit) }, label = { Text("Max Swipes") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxLoopIter, onValueChange = { maxLoopIter = it.filter(Char::isDigit) }, label = { Text("Max Loop Iterations") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxReps, onValueChange = { maxReps = it.filter(Char::isDigit) }, label = { Text("Max Repetitions") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxNested, onValueChange = { maxNested = it.filter(Char::isDigit) }, label = { Text("Max Nested Loops (1-5)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxRetry, onValueChange = { maxRetry = it.filter(Char::isDigit) }, label = { Text("Max Retry Count (0-10)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = maxCustom, onValueChange = { maxCustom = it.filter(Char::isDigit) }, label = { Text("Max Custom Block Runs") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Stop on Error", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = stopOnError, onCheckedChange = { stopOnError = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        maxDurationSec = (maxDuration.toIntOrNull() ?: initial.maxDurationSec).coerceAtLeast(10),
                        maxTotalActions = (maxTotal.toIntOrNull() ?: initial.maxTotalActions).coerceAtLeast(1),
                        maxClicks = (maxClicks.toIntOrNull() ?: initial.maxClicks).coerceAtLeast(1),
                        maxSwipes = (maxSwipes.toIntOrNull() ?: initial.maxSwipes).coerceAtLeast(1),
                        maxLoopIterations = (maxLoopIter.toIntOrNull() ?: initial.maxLoopIterations).coerceAtLeast(1),
                        maxRepetitions = (maxReps.toIntOrNull() ?: initial.maxRepetitions).coerceAtLeast(1),
                        maxNestedLoops = (maxNested.toIntOrNull() ?: initial.maxNestedLoops).coerceIn(1, 5),
                        maxRetryCount = (maxRetry.toIntOrNull() ?: initial.maxRetryCount).coerceIn(0, 10),
                        maxCustomBlockExecutions = (maxCustom.toIntOrNull() ?: initial.maxCustomBlockExecutions).coerceIn(1, 1000),
                        stopOnError = stopOnError
                    )
                )
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PortDot(
    label: String,
    isInput: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val dotColor = if (highlighted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isInput) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(if (highlighted) dotColor else MaterialTheme.colorScheme.background)
                    .border(2.dp, dotColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(3.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        if (!isInput) {
            Spacer(modifier = Modifier.width(3.dp))
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockLibraryDialog(
    customBlocks: List<CustomBlockDefinition>,
    onSelectBlock: (BlockType) -> Unit,
    onSelectCustomBlock: (CustomBlockDefinition) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<BlockCategory?>(null) }

    val matchingBuiltIn = remember(query, selectedCategory) {
        val base = if (query.isNotBlank()) BlockCatalog.searchBlocks(query)
        else if (selectedCategory != null && selectedCategory != BlockCategory.CUSTOM)
            BlockCatalog.blocksInCategory(selectedCategory!!)
        else BlockCatalog.searchBlocks("")
        base
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Block Library") },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search 50+ blocks…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("All") })
                    BlockCategory.entries.forEach { cat ->
                        FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat.label) })
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (selectedCategory == null || selectedCategory == BlockCategory.CUSTOM) {
                        items(customBlocks.filter { query.isBlank() || it.name.contains(query, true) }) { cb ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onSelectCustomBlock(cb) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${cb.name} (Custom v${cb.version})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.tertiary)
                                    Text(cb.description.ifBlank { "Reusable custom block" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (selectedCategory != BlockCategory.CUSTOM) {
                        items(matchingBuiltIn) { bt ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable { onSelectBlock(bt) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(bt.label, style = MaterialTheme.typography.titleSmall)
                                    Text("${bt.category.label} • ${bt.shortDesc}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun NodeInspectorDialog(
    node: WorkflowNode,
    connections: List<com.example.workflow.model.WorkflowConnection>,
    onSave: (String, Map<String, String>) -> Unit,
    onToggleBreakpoint: () -> Unit,
    onDeleteConnection: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(node) { mutableStateOf(node.label) }
    var editableParams by remember(node) { mutableStateOf(node.params.toMutableMap()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Inspect: ${node.type.label}") },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Node Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Debugger Breakpoint", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = node.isBreakpoint, onCheckedChange = { onToggleBreakpoint() })
                    }
                }
                items(editableParams.keys.toList()) { key ->
                    OutlinedTextField(
                        value = editableParams[key].orEmpty(),
                        onValueChange = { v ->
                            editableParams = editableParams.toMutableMap().apply { put(key, v) }
                        },
                        label = { Text(key) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (connections.isNotEmpty()) {
                    item {
                        Text("Connections (${connections.size})", style = MaterialTheme.typography.titleSmall)
                    }
                    items(connections) { conn ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${conn.fromPortId} → ${conn.toPortId}", style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { onDeleteConnection(conn.id) }) { Text("Remove") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(label.ifBlank { node.label }, editableParams.toMap()) }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun DebuggerReportDialog(
    snapshot: WorkflowDebugSnapshot,
    onStepNext: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (snapshot.isSimulation) "SIMULATION Report" else "Live Debugger")
                StatusPill(
                    label = if (snapshot.isSimulation) "NO GESTURES" else "REAL",
                    color = if (snapshot.isSimulation) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        "Status: ${snapshot.status?.label ?: (if (snapshot.isPausedForDebug) "Paused at Breakpoint" else "Running")} • Actions: ${snapshot.actionsExecuted} (Clicks: ${snapshot.clicksExecuted}, Swipes: ${snapshot.swipesExecuted})",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text("Loop State: ${snapshot.loopStateSummary}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (snapshot.executedOrder.isNotEmpty()) {
                    item {
                        Text("Execution Order: ${snapshot.executedOrder.joinToString(" → ")}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                    }
                }
                if (snapshot.branchDecisions.isNotEmpty()) {
                    item {
                        Text("Branches: ${snapshot.branchDecisions.joinToString(" | ")}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (snapshot.variables.isNotEmpty()) {
                    item {
                        Text("Variables: ${snapshot.variables.entries.joinToString { "${it.key}=${it.value}" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                item { Text("Execution Logs (${snapshot.logs.size})", style = MaterialTheme.typography.titleSmall) }
                items(snapshot.logs.takeLast(40)) { entry ->
                    Text(
                        text = "[${entry.level}] ${entry.message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = when (entry.level) {
                            com.example.workflow.engine.LogLevel.ERROR -> MaterialTheme.colorScheme.error
                            com.example.workflow.engine.LogLevel.SIM -> MaterialTheme.colorScheme.secondary
                            com.example.workflow.engine.LogLevel.BRANCH -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        },
        confirmButton = {
            if (snapshot.isPausedForDebug) {
                Button(onClick = onStepNext) { Text("Step Next") }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (snapshot.isRunning) {
                TextButton(onClick = onStop) { Text("Stop") }
            }
        }
    )
}
