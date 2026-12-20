package com.example.presentation.screens.phase6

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.core.model.CardArrangement
import com.example.core.model.DashboardLayoutConfig
import com.example.core.model.InformationDensity
import com.example.core.model.LayoutPreset
import com.example.data.local.db.CustomShortcutEntity
import com.example.ecosystem.marketplace.MarketplaceTemplate
import com.example.ecosystem.marketplace.TemplateImportValidation
import com.example.ecosystem.marketplace.WorkflowMarketplace
import com.example.ecosystem.shortcuts.CommandEntry
import com.example.ecosystem.shortcuts.CommandShortcutManager
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.workflow.model.WorkflowDefinition

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardCustomizeScreen(
    layoutConfig: DashboardLayoutConfig,
    onUpdateLayout: (DashboardLayoutConfig) -> Unit,
    onApplyPreset: (LayoutPreset) -> Unit = {},
    onResetDefault: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("dashboard_customize_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Custom Dashboard", style = MaterialTheme.typography.headlineSmall)
                    Text("Presets, section order, density & widget visibility", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Layout Presets", icon = Icons.Filled.DashboardCustomize) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayoutPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = layoutConfig.preset == preset,
                            onClick = { onApplyPreset(preset) },
                            label = { Text(preset.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
        item {
            SectionCard(title = "Section Arrangement") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardArrangement.entries.forEach { arr ->
                        FilterChip(
                            selected = layoutConfig.arrangement == arr,
                            onClick = { onUpdateLayout(layoutConfig.copy(arrangement = arr)) },
                            label = { Text(arr.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Information Density", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InformationDensity.entries.forEach { density ->
                        FilterChip(
                            selected = layoutConfig.density == density,
                            onClick = { onUpdateLayout(layoutConfig.copy(density = density)) },
                            label = { Text(density.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }
        item {
            SectionCard(title = "Dashboard Widgets") {
                WidgetToggle("Compact Toolbar Header", layoutConfig.showCompactToolbar) { onUpdateLayout(layoutConfig.copy(showCompactToolbar = it)) }
                WidgetToggle("Execution Statistics", layoutConfig.showStatsCard) { onUpdateLayout(layoutConfig.copy(showStatsCard = it)) }
                WidgetToggle("Permission & Health Status", layoutConfig.showPermissionCard) { onUpdateLayout(layoutConfig.copy(showPermissionCard = it)) }
                WidgetToggle("Quick Actions", layoutConfig.showQuickActionsCard) { onUpdateLayout(layoutConfig.copy(showQuickActionsCard = it)) }
                WidgetToggle("Favorite & Recent Profiles", layoutConfig.showRecentProfilesCard) { onUpdateLayout(layoutConfig.copy(showRecentProfilesCard = it)) }
                WidgetToggle("Recent Executions", layoutConfig.showRecentActivityCard) { onUpdateLayout(layoutConfig.copy(showRecentActivityCard = it)) }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onResetDefault, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("reset_dashboard_button")) {
                    Icon(Icons.Filled.Restore, contentDescription = null); Text("  Reset Dashboard to Default")
                }
            }
        }
    }
}

@Composable
private fun WidgetToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ShortcutsPaletteScreen(
    savedShortcuts: List<CustomShortcutEntity>,
    onNavigateRoute: (String) -> Unit,
    onAddShortcut: (CommandEntry) -> Unit,
    onRecordShortcutUse: (Long) -> Unit = {},
    onToggleFavorite: (Long, Boolean) -> Unit,
    onDeleteShortcut: (Long) -> Unit,
    onPinHome: (CommandEntry) -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) { CommandShortcutManager.search(query) }
    val recentShortcuts = remember(savedShortcuts) {
        savedShortcuts.filter { it.lastUsedAt > 0L }.sortedByDescending { it.lastUsedAt }.take(5)
    }
    val favoriteShortcuts = remember(savedShortcuts) {
        savedShortcuts.filter { it.isFavorite }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("shortcuts_palette_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Shortcuts & Command Palette", style = MaterialTheme.typography.headlineSmall)
                    Text("Search commands, favorites, recent & pinned shortcuts", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search all commands...") },
                modifier = Modifier.fillMaxWidth().testTag("command_palette_search")
            )
        }
        if (recentShortcuts.isNotEmpty() && query.isBlank()) {
            item {
                SectionCard(title = "Recently Used Commands", icon = Icons.Filled.History) {
                    recentShortcuts.forEach { s ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(s.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = {
                                    onRecordShortcutUse(s.id)
                                    onNavigateRoute(s.targetRoute)
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Run") }
                        }
                    }
                }
            }
        }
        if (savedShortcuts.isNotEmpty()) {
            item {
                Text(
                    if (favoriteShortcuts.isNotEmpty()) "Saved Shortcuts (${favoriteShortcuts.size} ★)" else "Saved Shortcuts",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(savedShortcuts.sortedByDescending { it.isFavorite }, key = { it.id }) { s ->
                SectionCard(title = s.label, subtitle = s.targetRoute) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            onClick = {
                                onRecordShortcutUse(s.id)
                                onNavigateRoute(s.targetRoute)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Run") }
                        IconButton(onClick = { onToggleFavorite(s.id, !s.isFavorite) }) {
                            Icon(if (s.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder, contentDescription = "Favorite")
                        }
                        IconButton(onClick = { onDeleteShortcut(s.id) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete") }
                    }
                }
            }
        }
        items(results, key = { it.id }) { cmd ->
            SectionCard(title = cmd.title, subtitle = "${cmd.category} • ${cmd.subtitle}") {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { onNavigateRoute(cmd.route) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Open") }
                    OutlinedButton(onClick = { onAddShortcut(cmd) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Save") }
                    IconButton(onClick = { onPinHome(cmd) }) { Icon(Icons.Filled.PushPin, contentDescription = "Pin to home screen") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarketplaceScreen(
    templates: List<MarketplaceTemplate>,
    importPreview: TemplateImportValidation?,
    onPreviewImportJson: (String) -> Unit,
    onConfirmImport: (WorkflowDefinition) -> Unit,
    onClearImportPreview: () -> Unit,
    onUseTemplate: (WorkflowDefinition) -> Unit,
    onTemplateExported: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf(setOf<String>()) }
    var previewedId by remember { mutableStateOf<String?>(null) }
    var importJson by remember { mutableStateOf("") }

    val cats = remember(templates) { WorkflowMarketplace.categories(templates) }
    val filtered = remember(templates, query, category, favoritesOnly, favoriteIds) {
        WorkflowMarketplace.filter(templates, query, category).filter { !favoritesOnly || it.id in favoriteIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("marketplace_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Template Marketplace", style = MaterialTheme.typography.headlineSmall)
                    Text("Offline-first • Preview, export & validated import", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Filter Library", icon = Icons.Filled.Storefront) {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search templates") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text("Favorites (${favoriteIds.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    cats.forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
        }
        item {
            SectionCard(title = "Import Workflow JSON (Validated)") {
                OutlinedTextField(value = importJson, onValueChange = { importJson = it }, label = { Text("Paste exported workflow JSON") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = { onPreviewImportJson(importJson) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Validate Before Import") }
                importPreview?.let { v ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        if (v.isValid) "Valid! Permissions: ${v.requiredPermissions.joinToString().ifBlank { "None" }}" else "Invalid: ${v.issues.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (v.isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    if (v.isValid && v.workflow != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onConfirmImport(v.workflow) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Save to Library") }
                            OutlinedButton(onClick = onClearImportPreview, modifier = Modifier.heightIn(min = 48.dp)) { Text("Cancel") }
                        }
                    }
                }
            }
        }
        items(filtered, key = { it.id }) { tpl ->
            val isFav = tpl.id in favoriteIds
            val isPreviewing = previewedId == tpl.id
            SectionCard(
                title = tpl.title,
                subtitle = "${tpl.category} • API ${tpl.minAndroidApi}+ • ${tpl.recommendedMode}",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(label = "${tpl.workflow.nodes.size} BLK", color = MaterialTheme.colorScheme.secondary)
                        IconButton(onClick = {
                            favoriteIds = if (isFav) favoriteIds - tpl.id else favoriteIds + tpl.id
                        }) {
                            Icon(
                                if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Favorite template",
                                tint = if (isFav) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            ) {
                Text(tpl.description, style = MaterialTheme.typography.bodySmall)
                Text("Permissions: ${tpl.requiredPermissions.joinToString().ifBlank { "None" }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isPreviewing) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Action Preview:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    tpl.workflow.nodes.forEachIndexed { idx, node ->
                        Text("${idx + 1}. [${node.type.label}] ${node.label}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { previewedId = if (isPreviewing) null else tpl.id },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null)
                        Text(if (isPreviewing) " Hide" else " Preview")
                    }
                    OutlinedButton(
                        onClick = {
                            val json = WorkflowMarketplace.exportTemplateJson(tpl)
                            clipboard.setText(AnnotatedString(json))
                            onTemplateExported(tpl.title)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null)
                        Text(" Export")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Button(onClick = { onUseTemplate(tpl.workflow) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("Import & Open in Editor")
                }
            }
        }
    }
}
