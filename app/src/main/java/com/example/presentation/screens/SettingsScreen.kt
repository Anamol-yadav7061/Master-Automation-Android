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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import com.example.core.model.AppLanguage
import com.example.core.model.AppSettings
import com.example.core.model.CardArrangement
import com.example.core.model.DashboardLayoutConfig
import com.example.core.model.FloatingPanelConfig
import com.example.core.model.InformationDensity
import com.example.core.model.LayoutPreset
import com.example.core.model.MotionMode
import com.example.core.model.NavigationStyle
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SafetyPreset
import com.example.core.model.ThemeMode
import com.example.core.util.Formatters
import com.example.domain.model.PermissionSnapshot
import com.example.presentation.components.ConfirmActionDialog
import com.example.presentation.components.SectionCard
import com.example.presentation.components.ValueStepperRow
import com.example.storage.StorageSummary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    permissions: PermissionSnapshot,
    storageSummary: StorageSummary,
    isOverlayRunning: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onUpdateClickDefaults: (Long, Long, Long, Int) -> Unit,
    onUpdateSwipeDefaults: (Long, Long, Int) -> Unit,
    onUpdateFloatingPanel: (FloatingPanelConfig) -> Unit,
    onToggleOverlay: () -> Unit,
    onApplySafetyPreset: (SafetyPreset) -> Unit,
    onUpdateSafety: (SafetyLimitsConfig) -> Unit,
    onApplyLayoutPreset: (LayoutPreset) -> Unit,
    onUpdateLayout: (DashboardLayoutConfig) -> Unit,
    onNavigatePermissions: () -> Unit,
    onClearCache: () -> Unit,
    onClearHistory: () -> Unit,
    onResetToDefaults: () -> Unit,
    onNavigateStudio: (() -> Unit)? = null,
    onNavigateBackup: (() -> Unit)? = null,
    onNavigateIntegrations: (() -> Unit)? = null,
    onNavigateDiagnostics: (() -> Unit)? = null,
    onNavigatePrivacy: (() -> Unit)? = null,
    onNavigateCompatibility: (() -> Unit)? = null,
    onSetLanguage: (AppLanguage) -> Unit = {},
    onSetMotionMode: (MotionMode) -> Unit = {},
    onSetCalmMode: (Boolean) -> Unit = {},
    onSignOutLocalAccount: () -> Unit = {},
    onNavigatePromoVideo: (() -> Unit)? = null,
    onNavigateLocalHelp: (() -> Unit)? = null,
    onNavigateStarPlaster: (() -> Unit)? = null
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Offline-first configuration • Phases 1–6 Complete",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. General
        item {
            SectionCard(title = "General", icon = Icons.Filled.Settings) {
                ToggleRow(
                    title = "Keep Screen On",
                    subtitle = "Prevent display sleep while configuring sessions",
                    checked = settings.keepScreenOn,
                    onCheckedChange = onSetKeepScreenOn
                )
                ToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile confirmation on key controls",
                    checked = settings.hapticFeedback,
                    onCheckedChange = onSetHapticFeedback
                )
                ToggleRow(
                    title = "Calm Mode (Reduce Motion)",
                    subtitle = "Replaces intense bursts with static calm posters",
                    checked = settings.calmMode,
                    onCheckedChange = onSetCalmMode
                )
            }
        }

        // 1B. Language, Motion Mode, Trailer & Offline Help
        item {
            SectionCard(
                title = "Language, Motion & Help",
                subtitle = "English / हिंदी • Cinematic / Balanced / Off • Offline HTML Guide",
                icon = Icons.Filled.Palette
            ) {
                Text("Language / भाषा", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("lang_chip_${lang.code}")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Motion Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MotionMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.motionMode == mode,
                            onClick = { onSetMotionMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("motion_chip_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (settings.localAccountEnabled)
                        "Local Profile: ${settings.localAccountName} (Star Plaster Unlocked)"
                    else "Local Profile: Not enabled (optional, core automation unrestricted)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onNavigatePromoVideo != null) {
                        OutlinedButton(onClick = onNavigatePromoVideo, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_promo_btn")) {
                            Text("Watch Trailer")
                        }
                    }
                    if (onNavigateLocalHelp != null) {
                        OutlinedButton(onClick = onNavigateLocalHelp, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_help_btn")) {
                            Text("Offline Help")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onNavigateStarPlaster != null) {
                        OutlinedButton(onClick = onNavigateStarPlaster, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_star_btn")) {
                            Text("Star Plaster")
                        }
                    }
                    if (settings.localAccountEnabled) {
                        OutlinedButton(onClick = onSignOutLocalAccount, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("Sign Out Profile")
                        }
                    }
                }
            }
        }

        // 2. Theme
        item {
            SectionCard(title = "Theme", subtitle = "Minimal Graphite Dark & Soft Warm-Gray Light", icon = Icons.Filled.Palette) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("theme_mode_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 3. Layout Customization
        item {
            SectionCard(
                title = "Layout Customization",
                subtitle = "Active preset: ${settings.layout.preset.label}",
                icon = Icons.Filled.DashboardCustomize
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LayoutPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = settings.layout.preset == preset,
                            onClick = { onApplyLayoutPreset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("layout_preset_${preset.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Density", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InformationDensity.entries.forEach { d ->
                        FilterChip(
                            selected = settings.layout.density == d,
                            onClick = { onUpdateLayout(settings.layout.copy(density = d)) },
                            label = { Text(d.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Dashboard Arrangement", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardArrangement.entries.forEach { arr ->
                        FilterChip(
                            selected = settings.layout.arrangement == arr,
                            onClick = { onUpdateLayout(settings.layout.copy(arrangement = arr)) },
                            label = { Text(arr.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Navigation Bar Labels", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavigationStyle.entries.forEach { nav ->
                        FilterChip(
                            selected = settings.layout.navigationStyle == nav,
                            onClick = { onUpdateLayout(settings.layout.copy(navigationStyle = nav)) },
                            label = { Text(nav.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow(
                    title = "Compact Toolbar Header",
                    checked = settings.layout.showCompactToolbar,
                    onCheckedChange = { onUpdateLayout(settings.layout.copy(showCompactToolbar = it)) }
                )
                ToggleRow(
                    title = "Show Statistics Card",
                    checked = settings.layout.showStatsCard,
                    onCheckedChange = { onUpdateLayout(settings.layout.copy(showStatsCard = it)) }
                )
                ToggleRow(
                    title = "Show Permission Card",
                    checked = settings.layout.showPermissionCard,
                    onCheckedChange = { onUpdateLayout(settings.layout.copy(showPermissionCard = it)) }
                )
                ToggleRow(
                    title = "Show Quick Navigation Card",
                    checked = settings.layout.showQuickActionsCard,
                    onCheckedChange = { onUpdateLayout(settings.layout.copy(showQuickActionsCard = it)) }
                )
                ToggleRow(
                    title = "Show Recent Profiles Card",
                    checked = settings.layout.showRecentProfilesCard,
                    onCheckedChange = { onUpdateLayout(settings.layout.copy(showRecentProfilesCard = it)) }
                )
                ToggleRow(
                    title = "Show Recent Activity Card",
                    checked = settings.layout.showRecentActivityCard,
                    onCheckedChange = { onUpdateLayout(settings.layout.copy(showRecentActivityCard = it)) }
                )
            }
        }

        // 4. Click Defaults
        item {
            SectionCard(title = "Click Settings", icon = Icons.Filled.AdsClick) {
                ValueStepperRow(
                    label = "Default Interval",
                    valueText = "${settings.defaultClickIntervalMs} ms",
                    onDecrement = {
                        onUpdateClickDefaults(
                            (settings.defaultClickIntervalMs - 50L).coerceAtLeast(25L),
                            settings.defaultInitialDelayMs,
                            settings.defaultLongPressMs,
                            settings.defaultCountdownSec
                        )
                    },
                    onIncrement = {
                        onUpdateClickDefaults(
                            (settings.defaultClickIntervalMs + 50L).coerceAtMost(5_000L),
                            settings.defaultInitialDelayMs,
                            settings.defaultLongPressMs,
                            settings.defaultCountdownSec
                        )
                    }
                )
                ValueStepperRow(
                    label = "Default Initial Delay",
                    valueText = "${settings.defaultInitialDelayMs} ms",
                    onDecrement = {
                        onUpdateClickDefaults(
                            settings.defaultClickIntervalMs,
                            (settings.defaultInitialDelayMs - 100L).coerceAtLeast(0L),
                            settings.defaultLongPressMs,
                            settings.defaultCountdownSec
                        )
                    },
                    onIncrement = {
                        onUpdateClickDefaults(
                            settings.defaultClickIntervalMs,
                            (settings.defaultInitialDelayMs + 100L).coerceAtMost(10_000L),
                            settings.defaultLongPressMs,
                            settings.defaultCountdownSec
                        )
                    }
                )
                ValueStepperRow(
                    label = "Default Long Press",
                    valueText = "${settings.defaultLongPressMs} ms",
                    onDecrement = {
                        onUpdateClickDefaults(
                            settings.defaultClickIntervalMs,
                            settings.defaultInitialDelayMs,
                            (settings.defaultLongPressMs - 100L).coerceAtLeast(300L),
                            settings.defaultCountdownSec
                        )
                    },
                    onIncrement = {
                        onUpdateClickDefaults(
                            settings.defaultClickIntervalMs,
                            settings.defaultInitialDelayMs,
                            (settings.defaultLongPressMs + 100L).coerceAtMost(5_000L),
                            settings.defaultCountdownSec
                        )
                    }
                )
            }
        }

        // 5. Swipe Defaults
        item {
            SectionCard(title = "Swipe Settings", icon = Icons.Filled.Swipe) {
                ValueStepperRow(
                    label = "Default Swipe Duration",
                    valueText = "${settings.defaultSwipeDurationMs} ms",
                    onDecrement = {
                        onUpdateSwipeDefaults(
                            (settings.defaultSwipeDurationMs - 50L).coerceAtLeast(50L),
                            settings.defaultSwipeDelayMs,
                            settings.defaultSwipeRepetitions
                        )
                    },
                    onIncrement = {
                        onUpdateSwipeDefaults(
                            (settings.defaultSwipeDurationMs + 50L).coerceAtMost(3_000L),
                            settings.defaultSwipeDelayMs,
                            settings.defaultSwipeRepetitions
                        )
                    }
                )
                ValueStepperRow(
                    label = "Default Inter-Swipe Delay",
                    valueText = "${settings.defaultSwipeDelayMs} ms",
                    onDecrement = {
                        onUpdateSwipeDefaults(
                            settings.defaultSwipeDurationMs,
                            (settings.defaultSwipeDelayMs - 50L).coerceAtLeast(50L),
                            settings.defaultSwipeRepetitions
                        )
                    },
                    onIncrement = {
                        onUpdateSwipeDefaults(
                            settings.defaultSwipeDurationMs,
                            (settings.defaultSwipeDelayMs + 50L).coerceAtMost(5_000L),
                            settings.defaultSwipeRepetitions
                        )
                    }
                )
                ValueStepperRow(
                    label = "Default Repetitions",
                    valueText = "${settings.defaultSwipeRepetitions}",
                    onDecrement = {
                        onUpdateSwipeDefaults(
                            settings.defaultSwipeDurationMs,
                            settings.defaultSwipeDelayMs,
                            (settings.defaultSwipeRepetitions - 1).coerceAtLeast(1)
                        )
                    },
                    onIncrement = {
                        onUpdateSwipeDefaults(
                            settings.defaultSwipeDurationMs,
                            settings.defaultSwipeDelayMs,
                            (settings.defaultSwipeRepetitions + 1).coerceAtMost(500)
                        )
                    }
                )
            }
        }

        // 6. Floating Panel
        item {
            val fp = settings.floatingPanel
            SectionCard(
                title = "Floating Panel",
                subtitle = "Position (${fp.xOffset}, ${fp.yOffset})",
                icon = Icons.Filled.Layers
            ) {
                Text(
                    text = "Panel Size: ${(fp.sizeScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = fp.sizeScale,
                    onValueChange = { onUpdateFloatingPanel(fp.copy(sizeScale = it)) },
                    valueRange = 0.75f..1.35f
                )
                Text(
                    text = "Transparency: ${(fp.alpha * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall
                )
                Slider(
                    value = fp.alpha,
                    onValueChange = { onUpdateFloatingPanel(fp.copy(alpha = it)) },
                    valueRange = 0.45f..1.0f
                )
                ToggleRow(
                    title = "Start in Compact Mode",
                    checked = fp.compactMode,
                    onCheckedChange = { onUpdateFloatingPanel(fp.copy(compactMode = it)) }
                )
                ToggleRow(
                    title = "Show Start / Pause Button",
                    checked = fp.showStartPause,
                    onCheckedChange = { onUpdateFloatingPanel(fp.copy(showStartPause = it)) }
                )
                ToggleRow(
                    title = "Show Stop Button",
                    checked = fp.showStop,
                    onCheckedChange = { onUpdateFloatingPanel(fp.copy(showStop = it)) }
                )
                ToggleRow(
                    title = "Show + Point Button",
                    checked = fp.showAddPoint,
                    onCheckedChange = { onUpdateFloatingPanel(fp.copy(showAddPoint = it)) }
                )
                ToggleRow(
                    title = "Show + Swipe Button",
                    checked = fp.showAddSwipe,
                    onCheckedChange = { onUpdateFloatingPanel(fp.copy(showAddSwipe = it)) }
                )
                ToggleRow(
                    title = "Show Minimize Button",
                    checked = fp.showMinimize,
                    onCheckedChange = { onUpdateFloatingPanel(fp.copy(showMinimize = it)) }
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        if (permissions.isOverlayPermissionGranted) onToggleOverlay()
                        else onNavigatePermissions()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        when {
                            isOverlayRunning -> "Close Floating Panel"
                            permissions.isOverlayPermissionGranted -> "Preview Floating Panel"
                            else -> "Grant Overlay Permission"
                        }
                    )
                }
            }
        }

        // 7. Automation Safety
        item {
            val sf = settings.safety
            SectionCard(
                title = "Automation Safety",
                subtitle = "Active preset: ${sf.preset.label} • Never silently disabled",
                icon = Icons.Filled.Shield
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SafetyPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = sf.preset == preset,
                            onClick = { onApplySafetyPreset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("safety_preset_${preset.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                ValueStepperRow(
                    label = "Max Session Duration",
                    valueText = "${sf.maxSessionDurationSec}s",
                    onDecrement = {
                        onUpdateSafety(sf.copy(maxSessionDurationSec = (sf.maxSessionDurationSec - 60).coerceAtLeast(30)))
                    },
                    onIncrement = {
                        onUpdateSafety(sf.copy(maxSessionDurationSec = (sf.maxSessionDurationSec + 60).coerceAtMost(7200)))
                    }
                )
                ValueStepperRow(
                    label = "Max Action Count",
                    valueText = "${sf.maxActionCount}",
                    onDecrement = {
                        onUpdateSafety(sf.copy(maxActionCount = (sf.maxActionCount - 100).coerceAtLeast(50)))
                    },
                    onIncrement = {
                        onUpdateSafety(sf.copy(maxActionCount = (sf.maxActionCount + 100).coerceAtMost(50_000)))
                    }
                )
                ValueStepperRow(
                    label = "Max Repetitions",
                    valueText = "${sf.maxRepetitionCount}",
                    onDecrement = {
                        onUpdateSafety(sf.copy(maxRepetitionCount = (sf.maxRepetitionCount - 50).coerceAtLeast(10)))
                    },
                    onIncrement = {
                        onUpdateSafety(sf.copy(maxRepetitionCount = (sf.maxRepetitionCount + 50).coerceAtMost(20_000)))
                    }
                )
                ValueStepperRow(
                    label = "Min Safe Interval",
                    valueText = "${sf.minSafeIntervalMs} ms",
                    onDecrement = {
                        onUpdateSafety(sf.copy(minSafeIntervalMs = (sf.minSafeIntervalMs - 25L).coerceAtLeast(25L)))
                    },
                    onIncrement = {
                        onUpdateSafety(sf.copy(minSafeIntervalMs = (sf.minSafeIntervalMs + 25L).coerceAtMost(2_000L)))
                    }
                )
                ToggleRow(
                    title = "Stop on Execution Error",
                    checked = sf.stopOnExecutionError,
                    onCheckedChange = { onUpdateSafety(sf.copy(stopOnExecutionError = it)) }
                )
                ToggleRow(
                    title = "Prevent Duplicate Sessions",
                    checked = sf.preventDuplicateSessions,
                    onCheckedChange = { onUpdateSafety(sf.copy(preventDuplicateSessions = it)) }
                )
            }
        }

        // 8. Permissions, Studio, Backup & System Tools
        item {
            SectionCard(
                title = "Permissions & System Tools",
                subtitle = "${permissions.readyCount}/${permissions.totalChecks} checks ready",
                icon = Icons.Filled.Security
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onNavigatePermissions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Open Permission Center")
                    }
                    if (onNavigateStudio != null || onNavigateBackup != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onNavigateStudio != null) {
                                OutlinedButton(
                                    onClick = onNavigateStudio,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Studio")
                                }
                            }
                            if (onNavigateBackup != null) {
                                OutlinedButton(
                                    onClick = onNavigateBackup,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Backup")
                                }
                            }
                        }
                    }
                    if (onNavigateIntegrations != null || onNavigateDiagnostics != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onNavigateIntegrations != null) {
                                OutlinedButton(
                                    onClick = onNavigateIntegrations,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Modes")
                                }
                            }
                            if (onNavigateDiagnostics != null) {
                                OutlinedButton(
                                    onClick = onNavigateDiagnostics,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.HealthAndSafety, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Diagnostics")
                                }
                            }
                        }
                    }
                    if (onNavigatePrivacy != null || onNavigateCompatibility != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onNavigatePrivacy != null) {
                                OutlinedButton(
                                    onClick = onNavigatePrivacy,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Privacy")
                                }
                            }
                            if (onNavigateCompatibility != null) {
                                OutlinedButton(
                                    onClick = onNavigateCompatibility,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Compat Lab")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Storage
        item {
            SectionCard(title = "Storage", subtitle = "100% local & offline — no cloud sync or telemetry", icon = Icons.Filled.Storage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Database", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatBytes(storageSummary.databaseBytes), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Cache", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Formatters.formatBytes(storageSummary.cacheBytes), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Clear Cache") }
                    OutlinedButton(
                        onClick = { showClearHistoryDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text("Clear History") }
                }
            }
        }

        // 10. About + Reset
        item {
            SectionCard(title = "About", icon = Icons.Filled.Info) {
                Text(
                    text = "MASTER AUTOMATION",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Version 10.0.0 • Advanced Android Automation Platform",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Target: Redmi 12 5G / Android 15 (ARM64) & Android 10+ • Offline local storage via Room v3 & DataStore • Flow & Fiber Engine • 104-Function Expressions • 16-Category Catalog • Optional consent-gated Firebase AI Logic • Zero hidden telemetry.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reset_defaults_button")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Settings to Default")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showResetDialog) {
        ConfirmActionDialog(
            title = "Reset Settings?",
            message = "Restore theme, layout, floating panel, default timings, and safety limits to Default Premium values. Profiles and history will be preserved.",
            confirmLabel = "Reset",
            isDestructive = true,
            onConfirm = {
                onResetToDefaults()
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    if (showClearHistoryDialog) {
        ConfirmActionDialog(
            title = "Clear Session History?",
            message = "Delete all locally saved automation session history records?",
            confirmLabel = "Clear",
            isDestructive = true,
            onConfirm = {
                onClearHistory()
                showClearHistoryDialog = false
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
