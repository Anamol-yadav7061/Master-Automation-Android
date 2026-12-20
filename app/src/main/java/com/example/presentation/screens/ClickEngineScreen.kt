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
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MyLocation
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
import com.example.core.model.ClickMode
import com.example.core.model.SafetyLimitsConfig
import com.example.core.util.Formatters
import com.example.domain.model.ActiveSessionTelemetry
import com.example.domain.model.ClickConfig
import com.example.domain.model.ClickPoint
import com.example.domain.model.PermissionSnapshot
import com.example.presentation.components.CoordinatePreviewCanvas
import com.example.presentation.components.EngineControlBar
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.presentation.components.ValueStepperRow
import com.example.presentation.components.statusAccentColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClickEngineScreen(
    config: ClickConfig,
    telemetry: ActiveSessionTelemetry,
    safety: SafetyLimitsConfig,
    permissions: PermissionSnapshot,
    onUpdateConfig: ((ClickConfig) -> ClickConfig) -> Unit,
    onAddPoint: (Float, Float) -> Unit,
    onUpdatePoint: (ClickPoint) -> Unit,
    onRemovePoint: (Long) -> Unit,
    onMovePoint: (Int, Int) -> Unit,
    onLaunchOverlayPicker: () -> Unit,
    onSaveProfile: (name: String, description: String) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onEmergencyStop: () -> Unit,
    onNavigatePermissions: () -> Unit
) {
    var editingPoint by remember { mutableStateOf<ClickPoint?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("click_engine_screen"),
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
                        text = "Auto Click",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${config.mode.label} • ${config.points.size} target(s)",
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

        // Mode Selection
        item {
            SectionCard(title = "Click Mode", subtitle = config.mode.shortDesc, icon = Icons.Filled.AdsClick) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClickMode.entries.forEach { mode ->
                        val selected = config.mode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateConfig { it.copy(mode = mode) } },
                            label = { Text(mode.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("click_mode_${mode.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        // Interactive Coordinate Preview
        item {
            SectionCard(
                title = "Target Coordinates",
                subtitle = "Tap preview to add points or use the floating reticle selector",
                icon = Icons.Filled.MyLocation,
                trailing = {
                    OutlinedButton(
                        onClick = {
                            if (permissions.isOverlayPermissionGranted) onLaunchOverlayPicker()
                            else onNavigatePermissions()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("launch_point_picker_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick")
                    }
                }
            ) {
                CoordinatePreviewCanvas(
                    points = config.points,
                    screenWidth = permissions.screenWidthPx.toFloat(),
                    screenHeight = permissions.screenHeightPx.toFloat(),
                    activeIndex = telemetry.activePointIndex,
                    onTapAddPoint = onAddPoint
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    config.points.forEachIndexed { idx, point ->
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
                                        text = point.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${Formatters.formatCoords(point.x, point.y)} • wait ${point.delayAfterMs}ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onMovePoint(idx, -1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onMovePoint(idx, 1) },
                                    enabled = idx < config.points.lastIndex
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { editingPoint = point }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit point", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onRemovePoint(point.id) },
                                    enabled = config.points.size > 1
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Remove point",
                                        tint = if (config.points.size > 1) MaterialTheme.colorScheme.error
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

        // Timing & Repetitions
        item {
            SectionCard(title = "Timing & Repetitions", icon = Icons.Filled.Tune) {
                ValueStepperRow(
                    label = "Click Interval",
                    subtitle = "Safety minimum: ${safety.minSafeIntervalMs} ms",
                    valueText = "${config.intervalMs} ms",
                    onDecrement = {
                        onUpdateConfig {
                            it.copy(intervalMs = (it.intervalMs - 50L).coerceAtLeast(safety.minSafeIntervalMs))
                        }
                    },
                    onIncrement = {
                        onUpdateConfig { it.copy(intervalMs = (it.intervalMs + 50L).coerceAtMost(10_000L)) }
                    },
                    testTagPrefix = "click_interval"
                )
                ValueStepperRow(
                    label = "Initial Delay",
                    valueText = "${config.initialDelayMs} ms",
                    onDecrement = {
                        onUpdateConfig { it.copy(initialDelayMs = (it.initialDelayMs - 100L).coerceAtLeast(0L)) }
                    },
                    onIncrement = {
                        onUpdateConfig { it.copy(initialDelayMs = (it.initialDelayMs + 100L).coerceAtMost(15_000L)) }
                    },
                    testTagPrefix = "click_initial_delay"
                )
                if (config.mode == ClickMode.LONG_PRESS) {
                    ValueStepperRow(
                        label = "Long Press Hold",
                        valueText = "${config.longPressDurationMs} ms",
                        onDecrement = {
                            onUpdateConfig {
                                it.copy(longPressDurationMs = (it.longPressDurationMs - 100L).coerceAtLeast(300L))
                            }
                        },
                        onIncrement = {
                            onUpdateConfig {
                                it.copy(longPressDurationMs = (it.longPressDurationMs + 100L).coerceAtMost(5_000L))
                            }
                        },
                        testTagPrefix = "click_long_press"
                    )
                }
                ValueStepperRow(
                    label = "Countdown",
                    valueText = "${config.countdownSeconds} s",
                    onDecrement = {
                        onUpdateConfig { it.copy(countdownSeconds = (it.countdownSeconds - 1).coerceAtLeast(0)) }
                    },
                    onIncrement = {
                        onUpdateConfig { it.copy(countdownSeconds = (it.countdownSeconds + 1).coerceAtMost(15)) }
                    },
                    testTagPrefix = "click_countdown"
                )
                ValueStepperRow(
                    label = "Session Duration Cap",
                    subtitle = "0 = use safety limit (${safety.maxSessionDurationSec}s)",
                    valueText = if (config.maxDurationSeconds == 0) "Safety" else "${config.maxDurationSeconds}s",
                    onDecrement = {
                        onUpdateConfig { it.copy(maxDurationSeconds = (it.maxDurationSeconds - 30).coerceAtLeast(0)) }
                    },
                    onIncrement = {
                        onUpdateConfig {
                            it.copy(
                                maxDurationSeconds = (it.maxDurationSeconds + 30)
                                    .coerceAtMost(safety.maxSessionDurationSec)
                            )
                        }
                    },
                    testTagPrefix = "click_duration"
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
                                it.copy(repetitionCount = (it.repetitionCount + 1).coerceAtMost(safety.maxRepetitionCount))
                            }
                        },
                        testTagPrefix = "click_reps"
                    )
                }
            }
        }

        // Actions
        item {
            SectionCard(title = "Execution Controls", elevated = true) {
                EngineControlBar(
                    status = telemetry.status,
                    canStart = permissions.canExecuteGestures,
                    startLabel = if (permissions.canExecuteGestures) "Start Click Automation" else "Enable Accessibility",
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
                        .testTag("save_click_profile_button")
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save Configuration as Profile")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    editingPoint?.let { point ->
        EditPointDialog(
            point = point,
            maxWidth = permissions.screenWidthPx.toFloat(),
            maxHeight = permissions.screenHeightPx.toFloat(),
            onSave = { updated ->
                onUpdatePoint(updated)
                editingPoint = null
            },
            onDismiss = { editingPoint = null }
        )
    }

    if (showSaveDialog) {
        SaveProfileDialog(
            title = "Save Click Profile",
            onSave = { name, desc ->
                onSaveProfile(name, desc)
                showSaveDialog = false
            },
            onDismiss = { showSaveDialog = false }
        )
    }
}

@Composable
private fun EditPointDialog(
    point: ClickPoint,
    maxWidth: Float,
    maxHeight: Float,
    onSave: (ClickPoint) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember(point) { mutableStateOf(point.label) }
    var xText by remember(point) { mutableStateOf(point.x.toInt().toString()) }
    var yText by remember(point) { mutableStateOf(point.y.toInt().toString()) }
    var delayText by remember(point) { mutableStateOf(point.delayAfterMs.toString()) }
    var holdText by remember(point) { mutableStateOf(point.holdDurationMs.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text("Edit Target Point") },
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
                        value = xText,
                        onValueChange = { xText = it.filter(Char::isDigit) },
                        label = { Text("X (0-${maxWidth.toInt()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = yText,
                        onValueChange = { yText = it.filter(Char::isDigit) },
                        label = { Text("Y (0-${maxHeight.toInt()})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = delayText,
                        onValueChange = { delayText = it.filter(Char::isDigit) },
                        label = { Text("Delay (ms)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = holdText,
                        onValueChange = { holdText = it.filter(Char::isDigit) },
                        label = { Text("Hold (ms)") },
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
                    val nx = (xText.toFloatOrNull() ?: point.x).coerceIn(0f, maxWidth)
                    val ny = (yText.toFloatOrNull() ?: point.y).coerceIn(0f, maxHeight)
                    val nd = (delayText.toLongOrNull() ?: point.delayAfterMs).coerceAtLeast(25L)
                    val nh = (holdText.toLongOrNull() ?: point.holdDurationMs).coerceIn(20L, 5_000L)
                    onSave(
                        point.copy(
                            label = label.ifBlank { point.label },
                            x = nx,
                            y = ny,
                            delayAfterMs = nd,
                            holdDurationMs = nh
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

@Composable
internal fun SaveProfileDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    onSave: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.testTag("profile_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), description.trim()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("profile_save_confirm_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
