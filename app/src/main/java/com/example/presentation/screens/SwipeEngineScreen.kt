package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.automation.swipeengine.SwipeEngine
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SwipeDirection
import com.example.core.util.Formatters
import com.example.domain.model.ActiveSessionTelemetry
import com.example.domain.model.PermissionSnapshot
import com.example.domain.model.SwipeConfig
import com.example.domain.model.SwipeSegment
import com.example.presentation.components.EngineControlBar
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.presentation.components.SwipePathPreviewCanvas
import com.example.presentation.components.ValueStepperRow
import com.example.presentation.components.statusAccentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwipeEngineScreen(
    config: SwipeConfig,
    telemetry: ActiveSessionTelemetry,
    safety: SafetyLimitsConfig,
    permissions: PermissionSnapshot,
    onApplyDirectionPreset: (SwipeDirection) -> Unit,
    onUpdateConfig: ((SwipeConfig) -> SwipeConfig) -> Unit,
    onAddSegment: (SwipeSegment) -> Unit,
    onUpdateSegment: (SwipeSegment) -> Unit,
    onRemoveSegment: (Long) -> Unit,
    onSaveProfile: (name: String, description: String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onEmergencyStop: () -> Unit,
    onNavigatePermissions: () -> Unit
) {
    var editingSegment by remember { mutableStateOf<SwipeSegment?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("swipe_engine_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Swipe Automation",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${config.direction.label} • ${config.segments.size} segment(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = telemetry.status.label.uppercase(),
                    color = statusAccentColor(telemetry.status)
                )
            }
        }

        // Direction Presets
        item {
            SectionCard(title = "Direction Presets", icon = Icons.Filled.Swipe) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SwipeDirection.entries.forEach { dir ->
                        FilterChip(
                            selected = config.direction == dir,
                            onClick = { onApplyDirectionPreset(dir) },
                            label = { Text(dir.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("swipe_dir_${dir.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        // Visual Swipe Path Preview & Sequence
        item {
            SectionCard(
                title = "Path Preview & Sequence",
                subtitle = "Visualize swipe trajectory scaled to ${permissions.screenWidthPx}×${permissions.screenHeightPx}",
                icon = Icons.Filled.Timeline,
                trailing = {
                    OutlinedButton(
                        onClick = {
                            val newSeg = SwipeEngine.buildPresetSegment(
                                id = System.currentTimeMillis(),
                                direction = config.direction,
                                screenWidth = permissions.screenWidthPx.toFloat(),
                                screenHeight = permissions.screenHeightPx.toFloat()
                            ).copy(label = "Swipe ${config.segments.size + 1}")
                            onAddSegment(newSeg)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_swipe_segment_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            ) {
                SwipePathPreviewCanvas(
                    segments = config.segments,
                    screenWidth = permissions.screenWidthPx.toFloat(),
                    screenHeight = permissions.screenHeightPx.toFloat(),
                    activeIndex = telemetry.activePointIndex
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    config.segments.forEachIndexed { idx, seg ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = seg.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${Formatters.formatCoords(seg.startX, seg.startY)} → ${Formatters.formatCoords(seg.endX, seg.endY)} • ${seg.durationMs}ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingSegment = seg }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit swipe", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveSegment(seg.id) },
                                    enabled = config.segments.size > 1
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Delete swipe",
                                        tint = if (config.segments.size > 1) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Swipe Timing
        item {
            SectionCard(title = "Timing & Repetitions", icon = Icons.Filled.Tune) {
                ValueStepperRow(
                    label = "Delay Between Swipes",
                    valueText = "${config.delayBetweenSwipesMs} ms",
                    onDecrement = {
                        onUpdateConfig {
                            it.copy(
                                delayBetweenSwipesMs = (it.delayBetweenSwipesMs - 50L)
                                    .coerceAtLeast(safety.minSafeIntervalMs)
                            )
                        }
                    },
                    onIncrement = {
                        onUpdateConfig {
                            it.copy(delayBetweenSwipesMs = (it.delayBetweenSwipesMs + 50L).coerceAtMost(15_000L))
                        }
                    },
                    testTagPrefix = "swipe_delay"
                )
                ValueStepperRow(
                    label = "Countdown",
                    valueText = "${config.countdownSeconds} s",
                    onDecrement = {
                        onUpdateConfig { it.copy(countdownSeconds = (it.countdownSeconds - 1).coerceAtLeast(0)) }
                    },
                    onIncrement = {
                        onUpdateConfig { it.copy(countdownSeconds = (it.countdownSeconds + 1).coerceAtMost(15)) }
                    },
                    testTagPrefix = "swipe_countdown"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Infinite Loop Mode", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Capped by safety max (${safety.maxRepetitionCount} reps)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.infiniteLoop,
                        onCheckedChange = { enabled -> onUpdateConfig { it.copy(infiniteLoop = enabled) } }
                    )
                }
                if (!config.infiniteLoop) {
                    ValueStepperRow(
                        label = "Repetition Count",
                        valueText = "${config.repetitionCount}",
                        onDecrement = {
                            onUpdateConfig { it.copy(repetitionCount = (it.repetitionCount - 1).coerceAtLeast(1)) }
                        },
                        onIncrement = {
                            onUpdateConfig {
                                it.copy(
                                    repetitionCount = (it.repetitionCount + 1)
                                        .coerceAtMost(safety.maxRepetitionCount)
                                )
                            }
                        },
                        testTagPrefix = "swipe_reps"
                    )
                }
            }
        }

        // Execution Controls
        item {
            SectionCard(title = "Execution Controls", elevated = true) {
                EngineControlBar(
                    status = telemetry.status,
                    canStart = permissions.canExecuteGestures,
                    startLabel = if (permissions.canExecuteGestures) "Start Swipe Automation" else "Enable Accessibility",
                    onStart = { if (permissions.canExecuteGestures) onStart() else onNavigatePermissions() },
                    onPause = onPause,
                    onResume = onResume,
                    onStop = onStop,
                    onEmergencyStop = onEmergencyStop
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("save_swipe_profile_button")
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Swipe Preset")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    editingSegment?.let { seg ->
        EditSwipeSegmentDialog(
            segment = seg,
            maxWidth = permissions.screenWidthPx.toFloat(),
            maxHeight = permissions.screenHeightPx.toFloat(),
            onSave = { updated ->
                onUpdateSegment(updated)
                editingSegment = null
            },
            onDismiss = { editingSegment = null }
        )
    }

    if (showSaveDialog) {
        SaveProfileDialog(
            title = "Save Swipe Preset",
            onSave = { name, desc ->
                onSaveProfile(name, desc)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false }
        )
    }
}

@Composable
private fun EditSwipeSegmentDialog(
    segment: SwipeSegment,
    maxWidth: Float,
    maxHeight: Float,
    onSave: (SwipeSegment) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(segment) { mutableStateOf(segment.label) }
    var sx by remember(segment) { mutableStateOf(segment.startX.toInt().toString()) }
    var sy by remember(segment) { mutableStateOf(segment.startY.toInt().toString()) }
    var ex by remember(segment) { mutableStateOf(segment.endX.toInt().toString()) }
    var ey by remember(segment) { mutableStateOf(segment.endY.toInt().toString()) }
    var dur by remember(segment) { mutableStateOf(segment.durationMs.toString()) }
    var delay by remember(segment) { mutableStateOf(segment.delayAfterMs.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Edit Swipe Segment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sx,
                        onValueChange = { sx = it.filter(Char::isDigit) },
                        label = { Text("Start X") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sy,
                        onValueChange = { sy = it.filter(Char::isDigit) },
                        label = { Text("Start Y") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ex,
                        onValueChange = { ex = it.filter(Char::isDigit) },
                        label = { Text("End X") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ey,
                        onValueChange = { ey = it.filter(Char::isDigit) },
                        label = { Text("End Y") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dur,
                        onValueChange = { dur = it.filter(Char::isDigit) },
                        label = { Text("Duration (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = delay,
                        onValueChange = { delay = it.filter(Char::isDigit) },
                        label = { Text("Delay (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        segment.copy(
                            label = label.ifBlank { segment.label },
                            startX = (sx.toFloatOrNull() ?: segment.startX).coerceIn(0f, maxWidth),
                            startY = (sy.toFloatOrNull() ?: segment.startY).coerceIn(0f, maxHeight),
                            endX = (ex.toFloatOrNull() ?: segment.endX).coerceIn(0f, maxWidth),
                            endY = (ey.toFloatOrNull() ?: segment.endY).coerceIn(0f, maxHeight),
                            durationMs = (dur.toLongOrNull() ?: segment.durationMs).coerceIn(50L, 10_000L),
                            delayAfterMs = (delay.toLongOrNull() ?: segment.delayAfterMs).coerceAtLeast(0L)
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
