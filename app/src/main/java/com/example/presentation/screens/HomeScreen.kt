package com.example.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AutomationStatus
import com.example.core.model.CardArrangement
import com.example.core.model.DashboardLayoutConfig
import com.example.core.model.InformationDensity
import com.example.core.model.ProfileType
import com.example.core.util.Formatters
import com.example.domain.model.ActiveSessionTelemetry
import com.example.domain.model.AutomationProfile
import com.example.domain.model.DashboardStats
import com.example.domain.model.PermissionSnapshot
import com.example.domain.model.SessionHistoryRecord
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.EngineControlBar
import com.example.presentation.components.MetricTile
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.presentation.components.statusAccentColor

@Composable
fun HomeScreen(
    telemetry: ActiveSessionTelemetry,
    stats: DashboardStats,
    permissions: PermissionSnapshot,
    recentProfiles: List<AutomationProfile>,
    recentHistory: List<SessionHistoryRecord>,
    layoutConfig: DashboardLayoutConfig,
    isOverlayRunning: Boolean,
    onQuickStartClick: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onEmergencyStop: () -> Unit,
    onToggleOverlay: () -> Unit,
    onNavigateClicker: () -> Unit,
    onNavigateSwipe: () -> Unit,
    onNavigateProfiles: () -> Unit,
    onNavigateHistory: () -> Unit,
    onNavigatePermissions: () -> Unit,
    onNavigateSettings: () -> Unit,
    onLoadProfile: (AutomationProfile) -> Unit,
    activeModeLabel: String = "Standard Mode",
    incompleteCheckpoint: com.example.workflow.model.CrashCheckpoint? = null,
    onResumeCheckpoint: (com.example.workflow.model.CrashCheckpoint) -> Unit = {},
    onDiscardCheckpoint: () -> Unit = {},
    onNavigateStudio: () -> Unit = {},
    onNavigateIntegrations: () -> Unit = {},
    onNavigateDiagnostics: () -> Unit = {},
    onNavigateShortcuts: () -> Unit = {},
    onNavigateSuperMasterHub: () -> Unit = {},
    onNavigatePromoVideo: () -> Unit = {}
) {
    val verticalSpacing = when (layoutConfig.density) {
        InformationDensity.COMPACT -> 10.dp
        InformationDensity.STANDARD -> 14.dp
        InformationDensity.RELAXED -> 18.dp
    }
    val cardPadding = when (layoutConfig.density) {
        InformationDensity.COMPACT -> 12.dp
        InformationDensity.STANDARD -> 16.dp
        InformationDensity.RELAXED -> 20.dp
    }

    val statusCard: @Composable () -> Unit = {
        SectionCard(
            title = if (layoutConfig.showCompactToolbar) "Status" else "Automation Control",
            subtitle = telemetry.statusMessage,
            icon = Icons.Filled.TouchApp,
            padding = cardPadding,
            elevated = true,
            trailing = {
                StatusPill(
                    label = telemetry.status.label.uppercase(),
                    color = statusAccentColor(telemetry.status)
                )
            }
        ) {
            if (telemetry.status == AutomationStatus.COUNTDOWN) {
                Text(
                    text = "Starting in ${telemetry.countdownRemainingSec}s",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(8.dp))
            } else if (telemetry.status == AutomationStatus.RUNNING || telemetry.status == AutomationStatus.PAUSED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Actions: ${telemetry.actionsExecuted}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Elapsed: ${Formatters.formatDuration(telemetry.elapsedMs)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            EngineControlBar(
                status = telemetry.status,
                canStart = permissions.canExecuteGestures,
                startLabel = if (permissions.canExecuteGestures) "Start Quick Click" else "Setup Accessibility",
                onStart = {
                    if (permissions.canExecuteGestures) onQuickStartClick() else onNavigatePermissions()
                },
                onPause = onPause,
                onResume = onResume,
                onStop = onStop,
                onEmergencyStop = onEmergencyStop
            )

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    if (permissions.isOverlayPermissionGranted) onToggleOverlay() else onNavigatePermissions()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("home_toggle_overlay_button"),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Icon(Icons.Filled.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isOverlayRunning -> "Close Floating Panel"
                        permissions.isOverlayPermissionGranted -> "Launch Floating Panel"
                        else -> "Enable Overlay Panel"
                    }
                )
            }
        }
    }

    val statsCard: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricTile(
                label = "Total Sessions",
                value = stats.totalSessions.toString(),
                icon = Icons.Filled.Timer,
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                label = "Total Actions",
                value = stats.totalExecutedActions.toString(),
                icon = Icons.Filled.AdsClick,
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    }

    val permissionCard: @Composable () -> Unit = {
        val accReady = permissions.isAccessibilityServiceConnected
        SectionCard(
            title = "Permission & Service Status",
            subtitle = "${permissions.readyCount} of ${permissions.totalChecks} checks ready",
            icon = Icons.Filled.Security,
            padding = cardPadding,
            trailing = {
                TextButton(
                    onClick = onNavigatePermissions,
                    modifier = Modifier.testTag("home_open_permissions_button")
                ) {
                    Text("Manage")
                }
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (accReady) Icons.Filled.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (accReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (accReady) "Accessibility On" else "Accessibility Off",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (permissions.isOverlayPermissionGranted) Icons.Filled.CheckCircle
                            else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (permissions.isOverlayPermissionGranted) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (permissions.isOverlayPermissionGranted) "Overlay Ready" else "Overlay Needed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    val quickActionsCard: @Composable () -> Unit = {
        SectionCard(
            title = "Quick Navigation",
            padding = cardPadding
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionButton(
                    label = "Clicker",
                    icon = Icons.Filled.AdsClick,
                    onClick = onNavigateClicker,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_clicker")
                )
                QuickActionButton(
                    label = "Swipe",
                    icon = Icons.Filled.Swipe,
                    onClick = onNavigateSwipe,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_swipe")
                )
                QuickActionButton(
                    label = "Settings",
                    icon = Icons.Filled.Settings,
                    onClick = onNavigateSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_settings")
                )
            }
        }
    }

    val studioSystemCard: @Composable () -> Unit = {
        SectionCard(
            title = "Automation Studio & System",
            subtitle = "Visual studio, AI assistant, shortcuts & diagnostics",
            icon = Icons.Filled.AccountTree,
            padding = cardPadding
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionButton(
                    label = "Studio",
                    icon = Icons.Filled.AccountTree,
                    onClick = onNavigateStudio,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_studio")
                )
                QuickActionButton(
                    label = "Palette",
                    icon = Icons.Filled.Search,
                    onClick = onNavigateShortcuts,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_shortcuts")
                )
                QuickActionButton(
                    label = "Modes",
                    icon = Icons.Filled.Hub,
                    onClick = onNavigateIntegrations,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_integrations")
                )
                QuickActionButton(
                    label = "Diag",
                    icon = Icons.Filled.HealthAndSafety,
                    onClick = onNavigateDiagnostics,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_open_diagnostics")
                )
            }
        }
    }

    val recentProfilesCard: @Composable () -> Unit = {
        SectionCard(
            title = "Recent Profiles",
            icon = Icons.Filled.Bookmarks,
            padding = cardPadding,
            trailing = {
                TextButton(onClick = onNavigateProfiles) {
                    Text("View All")
                }
            }
        ) {
            if (recentProfiles.isEmpty()) {
                EmptyStateBlock(
                    icon = Icons.Filled.Bookmarks,
                    title = "No saved profiles yet",
                    message = "Save a click or swipe setup to launch it quickly from here.",
                    actionLabel = "Create Profile",
                    onAction = onNavigateProfiles
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentProfiles.forEach { profile ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLoadProfile(profile) },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (profile.type == ProfileType.CLICK) Icons.Filled.AdsClick else Icons.Filled.Swipe,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${profile.type.label} • ${profile.repetitionCount} reps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Load profile",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val recentActivityCard: @Composable () -> Unit = {
        SectionCard(
            title = "Recent Activity",
            icon = Icons.Filled.History,
            padding = cardPadding,
            trailing = {
                TextButton(onClick = onNavigateHistory) {
                    Text("History")
                }
            }
        ) {
            if (recentHistory.isEmpty()) {
                EmptyStateBlock(
                    icon = Icons.Filled.History,
                    title = "No sessions recorded",
                    message = "Executed automation sessions are logged locally on this device."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentHistory.forEach { rec ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.profileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rec.modeLabel} • ${Formatters.formatShortDate(rec.startedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${rec.actionsExecuted} acts",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(id = R.drawable.logo_master_automation_w400dp),
                    contentDescription = "MASTER AUTOMATION",
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(42.dp),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                )
                if (!layoutConfig.showCompactToolbar) {
                    Text(
                        text = "$activeModeLabel • Advanced Android Automation Platform",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onNavigateSuperMasterHub,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_master_hub_btn")
                        ) {
                            Text("Master Hub")
                        }
                        OutlinedButton(
                            onClick = onNavigatePromoVideo,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("home_promo_btn")
                        ) {
                            Text("Watch Trailer")
                        }
                    }
                }
            }
        }

        if (incompleteCheckpoint != null) {
            item {
                SectionCard(
                    title = "Incomplete Session Detected",
                    subtitle = "\"${incompleteCheckpoint.workflowName}\" paused after ${incompleteCheckpoint.actionsExecuted} action(s)",
                    elevated = true,
                    padding = cardPadding
                ) {
                    Text(
                        text = "Review before resuming to avoid repeating consequential actions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onResumeCheckpoint(incompleteCheckpoint) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Resume") }
                        OutlinedButton(
                            onClick = onDiscardCheckpoint,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Discard") }
                    }
                }
            }
        }

        val orderedBlocks: List<@Composable () -> Unit> = when (layoutConfig.arrangement) {
            CardArrangement.STATUS_FIRST -> listOfNotNull(
                statusCard,
                studioSystemCard,
                if (layoutConfig.showStatsCard) statsCard else null,
                if (layoutConfig.showPermissionCard) permissionCard else null,
                if (layoutConfig.showQuickActionsCard) quickActionsCard else null,
                if (layoutConfig.showRecentProfilesCard) recentProfilesCard else null,
                if (layoutConfig.showRecentActivityCard) recentActivityCard else null
            )
            CardArrangement.METRICS_FIRST -> listOfNotNull(
                if (layoutConfig.showStatsCard) statsCard else null,
                statusCard,
                studioSystemCard,
                if (layoutConfig.showQuickActionsCard) quickActionsCard else null,
                if (layoutConfig.showPermissionCard) permissionCard else null,
                if (layoutConfig.showRecentProfilesCard) recentProfilesCard else null,
                if (layoutConfig.showRecentActivityCard) recentActivityCard else null
            )
            CardArrangement.PROFILES_FIRST -> listOfNotNull(
                if (layoutConfig.showRecentProfilesCard) recentProfilesCard else null,
                statusCard,
                studioSystemCard,
                if (layoutConfig.showStatsCard) statsCard else null,
                if (layoutConfig.showPermissionCard) permissionCard else null,
                if (layoutConfig.showQuickActionsCard) quickActionsCard else null,
                if (layoutConfig.showRecentActivityCard) recentActivityCard else null
            )
        }

        items(orderedBlocks.size) { idx ->
            orderedBlocks[idx]()
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
