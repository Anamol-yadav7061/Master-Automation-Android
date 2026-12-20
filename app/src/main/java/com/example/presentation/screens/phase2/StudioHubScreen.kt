package com.example.presentation.screens.phase2

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.integration.AutomationMode
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.workflow.model.CrashCheckpoint
import com.example.workflow.model.WorkflowDefinition

@Composable
fun StudioHubScreen(
    activeMode: AutomationMode,
    workflows: List<WorkflowDefinition>,
    incompleteCheckpoint: CrashCheckpoint?,
    onBack: () -> Unit,
    onCreateWorkflow: () -> Unit,
    onOpenWorkflow: (WorkflowDefinition) -> Unit,
    onToggleFavorite: (WorkflowDefinition) -> Unit,
    onDuplicateWorkflow: (WorkflowDefinition) -> Unit,
    onDeleteWorkflow: (WorkflowDefinition) -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenCustomBlocks: () -> Unit,
    onOpenVariables: () -> Unit,
    onOpenScheduler: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenVersions: () -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenMatrix: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onResumeCheckpoint: (CrashCheckpoint) -> Unit,
    onDiscardCheckpoint: () -> Unit,
    // Phase 4: Smart Intelligence & Advanced Workflow
    onOpenAiAssistant: () -> Unit = {},
    onOpenOcrVision: () -> Unit = {},
    onOpenAdaptiveSuggestions: () -> Unit = {},
    onOpenRecorderTimeline: () -> Unit = {},
    onOpenVersionCompare: () -> Unit = {},
    onOpenDependencies: () -> Unit = {},
    // Phase 5: Control & Monitoring
    onOpenMultiWorkflow: () -> Unit = {},
    onOpenActionQueue: () -> Unit = {},
    onOpenMonitoringHub: () -> Unit = {},
    onOpenDebuggerReplay: () -> Unit = {},
    onOpenRecoveryProfiler: () -> Unit = {},
    // Phase 6: Ecosystem & Governance
    onOpenDashboardCustomize: () -> Unit = {},
    onOpenShortcutsPalette: () -> Unit = {},
    onOpenMarketplace: () -> Unit = {},
    onOpenPlugins: () -> Unit = {},
    onOpenPrivacyCenter: () -> Unit = {},
    onOpenCompatibilityLab: () -> Unit = {},
    // Super Master Platform (Phases 7–10)
    onOpenSuperMasterHub: () -> Unit = {},
    onOpenExpressionLab: () -> Unit = {},
    onOpenRelayHub: () -> Unit = {},
    onOpenCinematicStudio: () -> Unit = {},
    onOpenTransitionsLab: () -> Unit = {},
    onOpenPromoVideo: () -> Unit = {},
    onOpenStarPlaster: () -> Unit = {},
    onOpenLocalHelp: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("studio_hub_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Text("Automation Studio", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "MASTER AUTOMATION • Phases 1–10 Platform Hub",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusPill(label = activeMode.label, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Crash Recovery Alert Banner
        if (incompleteCheckpoint != null) {
            item {
                SectionCard(
                    title = "Incomplete Session Detected",
                    subtitle = "\"${incompleteCheckpoint.workflowName}\" paused after ${incompleteCheckpoint.actionsExecuted} action(s)",
                    elevated = true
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

        // Super Master Platform Suite (Phases 7–10)
        item {
            SectionCard(
                title = "Master Platform Suites",
                subtitle = "104 expressions, Fiber runtime, 16-category catalog, Cinema & Help",
                icon = Icons.Filled.AutoAwesome
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Master Hub", Icons.Filled.Hub, onOpenSuperMasterHub, Modifier.weight(1f).testTag("studio_super_master_hub"))
                        HubTile("Expressions (104)", Icons.Filled.DataObject, onOpenExpressionLab, Modifier.weight(1f).testTag("studio_expr_lab"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Relay & Place", Icons.Filled.PushPin, onOpenRelayHub, Modifier.weight(1f).testTag("studio_relay_hub"))
                        HubTile("Flow Cinema", Icons.Filled.PlayArrow, onOpenCinematicStudio, Modifier.weight(1f).testTag("studio_cinema"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("10 Transitions", Icons.Filled.DashboardCustomize, onOpenTransitionsLab, Modifier.weight(1f).testTag("studio_transitions"))
                        HubTile("Trailer (36s)", Icons.Filled.ViewCarousel, onOpenPromoVideo, Modifier.weight(1f).testTag("studio_promo"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Star Plaster", Icons.Filled.Star, onOpenStarPlaster, Modifier.weight(1f).testTag("studio_star_plaster"))
                        HubTile("Offline Help", Icons.Filled.HealthAndSafety, onOpenLocalHelp, Modifier.weight(1f).testTag("studio_local_help"))
                    }
                }
            }
        }

        // Studio Tools Grid
        item {
            SectionCard(title = "Studio Modules", icon = Icons.Filled.AccountTree) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Visual Editor", Icons.Filled.AccountTree, onCreateWorkflow, Modifier.weight(1f).testTag("hub_visual_editor"))
                        HubTile("Templates", Icons.Filled.ViewCarousel, onOpenTemplates, Modifier.weight(1f).testTag("hub_templates"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Custom Blocks", Icons.Filled.Extension, onOpenCustomBlocks, Modifier.weight(1f))
                        HubTile("Variables", Icons.Filled.DataObject, onOpenVariables, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Scheduler", Icons.Filled.Schedule, onOpenScheduler, Modifier.weight(1f))
                        HubTile("Analytics", Icons.Filled.Analytics, onOpenAnalytics, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Backup / Restore", Icons.Filled.Backup, onOpenBackup, Modifier.weight(1f))
                        HubTile("Version History", Icons.Filled.Restore, onOpenVersions, Modifier.weight(1f))
                    }
                }
            }
        }

        // Phase 4: Smart Intelligence & Advanced Workflow
        item {
            SectionCard(title = "Smart Intelligence", subtitle = "AI drafts, OCR, visual match, recorder & diffs", icon = Icons.Filled.AutoAwesome) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("AI Assistant", Icons.Filled.AutoAwesome, onOpenAiAssistant, Modifier.weight(1f).testTag("hub_ai_assistant"))
                        HubTile("OCR & Vision", Icons.Filled.DocumentScanner, onOpenOcrVision, Modifier.weight(1f).testTag("hub_ocr_vision"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Adaptive & Tips", Icons.Filled.Lightbulb, onOpenAdaptiveSuggestions, Modifier.weight(1f).testTag("hub_adaptive"))
                        HubTile("Recorder & Timeline", Icons.Filled.FiberManualRecord, onOpenRecorderTimeline, Modifier.weight(1f).testTag("hub_recorder"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Version Diff", Icons.Filled.CompareArrows, onOpenVersionCompare, Modifier.weight(1f).testTag("hub_version_diff"))
                        HubTile("Dependencies", Icons.Filled.VerifiedUser, onOpenDependencies, Modifier.weight(1f).testTag("hub_dependencies"))
                    }
                }
            }
        }

        // Phase 5: Control & Monitoring
        item {
            SectionCard(title = "Control & Monitoring", subtitle = "Multi-workflow queue, health, debugger & profiler", icon = Icons.Filled.Speed) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Multi-Workflow", Icons.Filled.GridView, onOpenMultiWorkflow, Modifier.weight(1f).testTag("hub_multi_workflow"))
                        HubTile("Action Queue", Icons.Filled.Queue, onOpenActionQueue, Modifier.weight(1f).testTag("hub_action_queue"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Health Monitor", Icons.Filled.HealthAndSafety, onOpenMonitoringHub, Modifier.weight(1f).testTag("hub_monitoring"))
                        HubTile("Debugger & Replay", Icons.Filled.BugReport, onOpenDebuggerReplay, Modifier.weight(1f).testTag("hub_debugger"))
                    }
                    HubTile("Recovery & Profiler", Icons.Filled.Speed, onOpenRecoveryProfiler, Modifier.fillMaxWidth().testTag("hub_recovery_profiler"))
                }
            }
        }

        // Phase 6: Ecosystem & Governance
        item {
            SectionCard(title = "Ecosystem & Governance", subtitle = "Custom UI, shortcuts, marketplace, plugins & privacy", icon = Icons.Filled.Storefront) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Custom Dashboard", Icons.Filled.DashboardCustomize, onOpenDashboardCustomize, Modifier.weight(1f).testTag("hub_dashboard_custom"))
                        HubTile("Shortcuts & Palette", Icons.Filled.PushPin, onOpenShortcutsPalette, Modifier.weight(1f).testTag("hub_shortcuts"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Marketplace", Icons.Filled.Storefront, onOpenMarketplace, Modifier.weight(1f).testTag("hub_marketplace"))
                        HubTile("Plugin SDK", Icons.Filled.Extension, onOpenPlugins, Modifier.weight(1f).testTag("hub_plugins"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Privacy Center", Icons.Filled.PrivacyTip, onOpenPrivacyCenter, Modifier.weight(1f).testTag("hub_privacy"))
                        HubTile("Compatibility Lab", Icons.Filled.Security, onOpenCompatibilityLab, Modifier.weight(1f).testTag("hub_compat_lab"))
                    }
                }
            }
        }

        // System Integration & Diagnostics
        item {
            SectionCard(title = "Modes, Capability & Diagnostics", icon = Icons.Filled.Hub) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("3-Mode / Shizuku", Icons.Filled.Hub, onOpenIntegrations, Modifier.weight(1f).testTag("hub_integrations"))
                        HubTile("Capability Matrix", Icons.Filled.GridView, onOpenMatrix, Modifier.weight(1f).testTag("hub_matrix"))
                    }
                    HubTile("Integration Diagnostics Center", Icons.Filled.HealthAndSafety, onOpenDiagnostics, Modifier.fillMaxWidth().testTag("hub_diagnostics"))
                }
            }
        }

        // Saved Workflows List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Saved Workflows (${workflows.size})", style = MaterialTheme.typography.titleMedium)
                Button(onClick = onCreateWorkflow, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        if (workflows.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.AccountTree,
                    title = "No saved workflows yet",
                    message = "Open the Visual Editor or import a starter workflow from the Template Gallery.",
                    actionLabel = "Browse Templates",
                    onAction = onOpenTemplates
                )
            }
        } else {
            items(workflows, key = { it.id }) { wf ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWorkflow(wf) },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = wf.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${wf.category} • v${wf.version} • ${wf.nodes.size} blocks • ${wf.connections.size} links",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(wf) }) {
                            Icon(
                                if (wf.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favorite workflow",
                                tint = if (wf.isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDuplicateWorkflow(wf) }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate workflow", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteWorkflow(wf) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete workflow", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onOpenWorkflow(wf) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Open in studio", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun HubTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
