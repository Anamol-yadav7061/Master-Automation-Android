package com.example.presentation.screens.supermaster

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppSettings
import com.example.crossplace.DeepLinkHandoffHub
import com.example.crossplace.PlaceTriggerManager
import com.example.crossplace.RelayDestination
import com.example.crossplace.RelayEngine
import com.example.crossplace.RelaySource
import com.example.engine.catalog.BlockCatalogRegistry
import com.example.engine.catalog.CatalogSupportStatus
import com.example.engine.expressions.ExpressionEngine
import com.example.engine.fiber.FiberRuntime
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.ui.motion.ExpandableSearchPill
import com.example.ui.motion.SquashToggleSwitch

@Composable
fun SuperMasterHubScreen(
    settings: AppSettings,
    onOpenExpressionLab: () -> Unit,
    onOpenRelayHub: () -> Unit,
    onOpenCinematicStudio: () -> Unit,
    onOpenTransitionsLab: () -> Unit,
    onOpenPromoVideo: () -> Unit,
    onOpenStarPlaster: () -> Unit,
    onOpenLocalHelp: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val runtime = remember { FiberRuntime() }
    val fibers by runtime.fibers.collectAsState()
    val logs by runtime.logs.collectAsState()
    val comet by runtime.comet.collectAsState()

    var catalogQuery by remember { mutableStateOf("") }
    val filteredCategories = remember(catalogQuery) {
        if (catalogQuery.isBlank()) BlockCatalogRegistry.categories
        else BlockCatalogRegistry.categories.filter { cat ->
            cat.name.contains(catalogQuery, ignoreCase = true) ||
                cat.description.contains(catalogQuery, ignoreCase = true) ||
                cat.representativeBlocks.any { it.name.contains(catalogQuery, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("super_master_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Image(
                    painter = painterResource(id = R.drawable.logo_master_automation_w400dp),
                    contentDescription = "MASTER AUTOMATION",
                    modifier = Modifier.height(38.dp).weight(1f),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // Quick Launchers for all Super Master modules
        item {
            SectionCard(
                title = "Platform Suites",
                subtitle = "104 expressions • Fiber runtime • 16 categories • Cinema & Help"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Expressions (104)", Icons.Filled.Calculate, Modifier.weight(1f), "hub_expr_btn", onOpenExpressionLab)
                        HubTile("Relay & Place", Icons.Filled.Router, Modifier.weight(1f), "hub_relay_btn", onOpenRelayHub)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Flow Cinema", Icons.Filled.Movie, Modifier.weight(1f), "hub_cinema_btn", onOpenCinematicStudio)
                        HubTile("10 Transitions", Icons.Filled.Animation, Modifier.weight(1f), "hub_trans_btn", onOpenTransitionsLab)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HubTile("Watch Trailer", Icons.Filled.PlayArrow, Modifier.weight(1f), "hub_promo_btn", onOpenPromoVideo)
                        HubTile("Star Plaster", Icons.Filled.AutoAwesome, Modifier.weight(1f), "hub_star_btn", onOpenStarPlaster)
                    }
                    HubTile("Offline Help Guide (EN / HI)", Icons.AutoMirrored.Filled.Help, Modifier.fillMaxWidth(), "hub_help_btn", onOpenLocalHelp)
                }
            }
        }

        // Cooperative Fiber Runtime Demo + Transparent 30-block indicator
        item {
            SectionCard(
                title = "Flow & Fiber Engine",
                subtitle = "Active fibers: ${fibers.size} • Free indicator: ${runtime.runningBlockCount}/${runtime.freeBlockIndicatorLimit} running blocks",
                trailing = {
                    StatusPill(
                        label = "COMET #${comet.tick}",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val flow = runtime.buildSampleDemoFlow()
                            val fib = runtime.startFiber(flow)
                            repeat(6) {
                                runtime.stepFiber(fib.fiberId) { expr, env ->
                                    ExpressionEngine.evaluate(expr, env)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("run_fiber_demo_btn")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("Run Demo Fiber")
                    }
                    OutlinedButton(
                        onClick = { runtime.stopAll() },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("Halt All")
                    }
                }
                if (logs.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    logs.take(4).forEach { entry ->
                        Text(
                            text = "[${entry.fiberId}] ${entry.message}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 16-Category Block Catalog Registry (418 target blocks)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("16-Category Block Catalog", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${BlockCatalogRegistry.categories.size} categories • ${BlockCatalogRegistry.totalTargetBlocks} documented reference blocks",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ExpandableSearchPill(query = catalogQuery, onQueryChange = { catalogQuery = it }, placeholder = "Filter...")
            }
        }

        items(filteredCategories, key = { it.id }) { cat ->
            SectionCard(
                title = "${cat.name} (${cat.targetCount} target)",
                subtitle = cat.description,
                icon = Icons.Filled.Category
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    cat.representativeBlocks.forEach { block ->
                        val color = when (block.status) {
                            CatalogSupportStatus.SUPPORTED -> MaterialTheme.colorScheme.primary
                            CatalogSupportStatus.PERMISSION_REQUIRED -> MaterialTheme.colorScheme.tertiary
                            CatalogSupportStatus.LIMITED -> MaterialTheme.colorScheme.secondary
                            CatalogSupportStatus.PLANNED -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(block.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(block.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(block.status.label, color)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp).testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
fun ExpressionLabScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    var expr by remember { mutableStateOf("sha256(\"master\")") }
    var result by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }

    val filtered = remember(filter) {
        if (filter.isBlank()) ExpressionEngine.catalog
        else ExpressionEngine.catalog.filter {
            it.name.contains(filter, true) || it.category.contains(filter, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("expression_lab_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Expression Lab (${ExpressionEngine.allFunctionNames.size} Functions)", style = MaterialTheme.typography.headlineSmall)
                    Text("Supports +a, ++a, !a, array[-1], +\"0xFF\" & \"{Now;dateFormat;MMM dd}\"", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Live Evaluator") {
                OutlinedTextField(
                    value = expr,
                    onValueChange = { expr = it },
                    label = { Text("Expression") },
                    modifier = Modifier.fillMaxWidth().testTag("expr_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            result = runCatching { ExpressionEngine.toText(ExpressionEngine.evaluate(expr)) }
                                .getOrElse { "Error: ${it.message}" }
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("expr_eval_btn")
                    ) { Text("Evaluate") }
                    OutlinedButton(onClick = { expr = "\"Today is {Now;dateFormat;MMM dd}\"" }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Date Sample")
                    }
                    OutlinedButton(onClick = { expr = "+\"0xFF\"" }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Hex Sample")
                    }
                }
                if (result.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(result, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                label = { Text("Filter ${ExpressionEngine.allFunctionNames.size} functions...") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.name }) { fn ->
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { expr = fn.example },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(fn.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text("${fn.category} • ${fn.example}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("Try", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@Composable
fun RelayHubScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val engine = remember { RelayEngine() }
    val records by engine.records.collectAsState()
    var payload by remember { mutableStateOf("Workflow completed cleanly.") }
    var consentExternal by remember { mutableStateOf(false) }
    var deepLinkInput by remember { mutableStateOf("masterautomation://route/expression_lab") }
    var deepLinkResult by remember { mutableStateOf("") }
    val rules = remember { PlaceTriggerManager.defaultRules() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).testTag("relay_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                Column {
                    Text("Relay & Place Hub", style = MaterialTheme.typography.headlineSmall)
                    Text("Consent-gated event routing, Deep Link hub & Geo/Place triggers", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            SectionCard(title = "Cross-Place Relay Engine") {
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it },
                    label = { Text("Relay payload") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Allow external destinations (consent)", style = MaterialTheme.typography.bodySmall)
                    SquashToggleSwitch(checked = consentExternal, onCheckedChange = { consentExternal = it })
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { engine.dispatch(RelaySource.MANUAL, RelayDestination.LOCAL_LOG, payload, consentExternal) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Send Local") }
                    OutlinedButton(
                        onClick = { engine.dispatch(RelaySource.MANUAL, RelayDestination.SHARE_SHEET, payload, consentExternal) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Send External") }
                }
                Spacer(Modifier.height(8.dp))
                records.take(4).forEach { r ->
                    Text(
                        "${if (r.delivered) "✓" else "✕"} [${r.destination.label}] ${r.note}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (r.delivered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        item {
            SectionCard(title = "Deep Link & Handoff Hub (masterautomation://)") {
                OutlinedTextField(
                    value = deepLinkInput,
                    onValueChange = { deepLinkInput = it },
                    label = { Text("URI") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { deepLinkResult = DeepLinkHandoffHub.parse(deepLinkInput).toString() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Validate Deep Link") }
                if (deepLinkResult.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(deepLinkResult, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
        item {
            SectionCard(title = "Geo / Place Triggers", subtitle = "OEM battery caveat disclosed for HyperOS/MIUI") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rules.forEach { rule ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rule.name, style = MaterialTheme.typography.bodyMedium)
                                Text("${rule.kind.label} • ${rule.conditionDetail} → ${rule.targetAction}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(if (rule.enabled) "READY" else "OFF", if (rule.enabled) MaterialTheme.colorScheme.primary else Color(0xFF858D96))
                        }
                    }
                }
            }
        }
    }
}
