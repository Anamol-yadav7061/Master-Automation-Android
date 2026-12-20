package com.example.presentation.screens.phase3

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.util.Formatters
import com.example.integration.AutomationMode
import com.example.integration.IntegrationOperationLog
import com.example.integration.IntegrationStatus
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.presentation.components.EmptyStateBlock
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill

@Composable
fun integrationStatusColor(status: IntegrationStatus): Color = when (status) {
    IntegrationStatus.AVAILABLE -> MaterialTheme.colorScheme.primary
    IntegrationStatus.PERMISSION_REQUIRED,
    IntegrationStatus.AUTHORIZATION_REQUIRED,
    IntegrationStatus.SERVICE_DISCONNECTED -> MaterialTheme.colorScheme.tertiary
    IntegrationStatus.ERROR -> MaterialTheme.colorScheme.error
    IntegrationStatus.RESTRICTED,
    IntegrationStatus.UNSUPPORTED -> MaterialTheme.colorScheme.secondary
}

@Composable
fun IntegrationsScreen(
    activeMode: AutomationMode,
    shizukuSnapshot: ShizukuSnapshot,
    shizukuLogs: List<IntegrationOperationLog>,
    rootSnapshot: RootSnapshot,
    onBack: () -> Unit,
    onSelectMode: (AutomationMode) -> Unit,
    onRefreshShizuku: () -> Unit,
    onRequestShizukuAuth: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onOpenRootDashboard: () -> Unit,
    onOpenCapabilityMatrix: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("integrations_screen"),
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
                        Text("Modes & Integrations", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Standard Mode works independently • Optional bridges",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefreshShizuku, modifier = Modifier.testTag("integrations_refresh_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh statuses")
                }
            }
        }

        // Three-Mode System Selector
        item {
            SectionCard(
                title = "Execution Mode",
                subtitle = "No silent escalation. Mode changes are explicit.",
                icon = Icons.Filled.Hub
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutomationMode.entries.forEach { mode ->
                        val status = when (mode) {
                            AutomationMode.STANDARD -> IntegrationStatus.AVAILABLE
                            AutomationMode.SHIZUKU -> shizukuSnapshot.status
                            AutomationMode.ROOT -> rootSnapshot.status
                        }
                        val selected = activeMode == mode
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_option_${mode.name.lowercase()}"),
                            shape = MaterialTheme.shapes.medium,
                            color = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.background,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = { onSelectMode(mode) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        StatusPill(
                                            label = status.label,
                                            color = integrationStatusColor(status)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = mode.shortDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dedicated Shizuku Dashboard
        item {
            SectionCard(
                title = "Shizuku Dashboard",
                subtitle = shizukuSnapshot.statusDetail,
                icon = Icons.Filled.Security,
                trailing = {
                    StatusPill(
                        label = shizukuSnapshot.status.label,
                        color = integrationStatusColor(shizukuSnapshot.status)
                    )
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoMetricRow("Installed", if (shizukuSnapshot.isInstalled) "Yes (v${shizukuSnapshot.installedVersion ?: "?"})" else "No")
                    InfoMetricRow("Service Running", if (shizukuSnapshot.isServiceRunning) "Running" else "Disconnected")
                    InfoMetricRow("Authorization", if (shizukuSnapshot.isAuthorized) "Granted" else "Not Granted")
                    InfoMetricRow("API Binder Client", if (shizukuSnapshot.apiBridgePresent) "Bundled" else "Not Bundled")

                    if (!shizukuSnapshot.lastError.isNullOrBlank()) {
                        Text(
                            text = "Last error: ${shizukuSnapshot.lastError}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRequestShizukuAuth,
                            enabled = shizukuSnapshot.isInstalled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shizuku_request_auth_button")
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Authorize")
                        }
                        OutlinedButton(
                            onClick = onOpenShizukuApp,
                            enabled = shizukuSnapshot.isInstalled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("shizuku_open_app_button")
                        ) {
                            Icon(Icons.Filled.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Shizuku")
                        }
                    }

                    if (shizukuSnapshot.supportedCapabilities.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Available Capabilities", style = MaterialTheme.typography.titleSmall)
                        shizukuSnapshot.supportedCapabilities.forEach { cap ->
                            Text("• $cap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Not Supported / Restricted", style = MaterialTheme.typography.titleSmall)
                    shizukuSnapshot.unsupportedCapabilities.forEach { cap ->
                        Text("• $cap", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Setup tip: On Android 11–15, install official Shizuku, start it via Wireless Debugging or ADB, then return and tap Refresh. Shizuku does NOT provide unrestricted Root access.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Links to Root, Matrix & Diagnostics
        item {
            SectionCard(title = "System Dashboards", icon = Icons.Filled.GridView) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NavRowTile(
                        title = "Root Dashboard",
                        subtitle = rootSnapshot.statusDetail,
                        icon = Icons.Filled.Terminal,
                        pillLabel = rootSnapshot.status.label,
                        pillColor = integrationStatusColor(rootSnapshot.status),
                        onClick = onOpenRootDashboard,
                        modifier = Modifier.testTag("open_root_dashboard_tile")
                    )
                    NavRowTile(
                        title = "Capability Matrix",
                        subtitle = "Compare live Standard, Shizuku & Root readiness",
                        icon = Icons.Filled.GridView,
                        onClick = onOpenCapabilityMatrix,
                        modifier = Modifier.testTag("open_matrix_tile")
                    )
                    NavRowTile(
                        title = "Integration Diagnostics Center",
                        subtitle = "Run 15 live device, service, engine & storage checks",
                        icon = Icons.Filled.HealthAndSafety,
                        onClick = onOpenDiagnostics,
                        modifier = Modifier.testTag("open_diagnostics_tile")
                    )
                }
            }
        }

        // Recent Shizuku Logs
        if (shizukuLogs.isNotEmpty()) {
            item {
                Text("Shizuku Operation Log", style = MaterialTheme.typography.titleMedium)
            }
            items(shizukuLogs.take(10)) { log ->
                OperationLogRow(log)
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
fun RootDashboardScreen(
    snapshot: RootSnapshot,
    logs: List<IntegrationOperationLog>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleRootEnabled: (Boolean) -> Unit,
    onRequestAuth: () -> Unit,
    onRevokeAuth: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("root_dashboard_screen"),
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
                        Text("Root Dashboard", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Optional least-privilege superuser integration",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("root_refresh_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Scan root binary")
                }
            }
        }

        item {
            SectionCard(
                title = "Superuser Status",
                subtitle = snapshot.statusDetail,
                icon = Icons.Filled.Terminal,
                trailing = {
                    StatusPill(label = snapshot.status.label, color = integrationStatusColor(snapshot.status))
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoMetricRow("su Binary Detected", if (snapshot.isSuBinaryDetected) "Yes" else "No")
                    InfoMetricRow("Detected Path", snapshot.detectedSuPath ?: "None")
                    InfoMetricRow("Root Mode Enabled", if (snapshot.isRootEnabledByUser) "Enabled by user" else "Disabled")
                    InfoMetricRow("Session Authorization", if (snapshot.isAuthorized) "Authorized" else "Not Authorized")

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Root Mode", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Explicit opt-in only. Never runs silent commands.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = snapshot.isRootEnabledByUser,
                            onCheckedChange = onToggleRootEnabled,
                            modifier = Modifier.testTag("root_enable_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onRequestAuth,
                            enabled = snapshot.isSuBinaryDetected && snapshot.isRootEnabledByUser,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("root_request_auth_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Request Auth")
                        }
                        OutlinedButton(
                            onClick = onRevokeAuth,
                            enabled = snapshot.isAuthorized,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("root_revoke_auth_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Revoke")
                        }
                    }

                    if (!snapshot.lastError.isNullOrBlank()) {
                        Text(
                            text = "Last error: ${snapshot.lastError}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        item {
            SectionCard(title = "Least-Privilege Policy & Operations", icon = Icons.Filled.Security) {
                Text(
                    text = "MASTER AUTOMATION only runs a read-only `su -c id` verification when you tap Request Auth. It never bypasses Android protected screens, never executes background root scripts, and keeps Standard Mode 100% independent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (snapshot.supportedOperations.isEmpty()) {
                    Text(
                        text = "No privileged operations active.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    snapshot.supportedOperations.forEach { op ->
                        Text("• $op", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item { Text("Operation Logs (${logs.size})", style = MaterialTheme.typography.titleMedium) }
        if (logs.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Filled.Terminal,
                    title = "No Root operations logged",
                    message = "All binary scans, authorization attempts, and revocations appear here."
                )
            }
        } else {
            items(logs) { log -> OperationLogRow(log) }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun InfoMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun NavRowTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pillLabel: String? = null,
    pillColor: Color = MaterialTheme.colorScheme.secondary
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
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
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (pillLabel != null) {
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(label = pillLabel, color = pillColor)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OperationLogRow(log: IntegrationOperationLog) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(log.operation, style = MaterialTheme.typography.titleSmall)
                StatusPill(
                    label = if (log.succeeded) "OK" else "Blocked",
                    color = if (log.succeeded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                Formatters.formatTimestamp(log.timestampMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
