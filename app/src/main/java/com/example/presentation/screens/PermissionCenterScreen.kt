package com.example.presentation.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.PermissionSnapshot
import com.example.permissions.PermissionIntents
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill

@Composable
fun PermissionCenterScreen(
    permissions: PermissionSnapshot,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("permission_center_screen"),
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("permissions_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Permission Center", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${permissions.readyCount}/${permissions.totalChecks} checks ready",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefresh, modifier = Modifier.testTag("permissions_refresh_button")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh status")
                }
            }
        }

        // Accessibility Service
        item {
            PermissionItemCard(
                title = "Accessibility Service",
                statusLabel = when {
                    permissions.isAccessibilityServiceConnected -> "CONNECTED"
                    permissions.isAccessibilityEnabledInSettings -> "RECONNECT"
                    else -> "REQUIRED"
                },
                isReady = permissions.isAccessibilityServiceConnected,
                icon = Icons.Filled.TouchApp,
                whyNeeded = "Required to dispatch user-configured tap and swipe gestures using Android GestureDescription API. Window content reading is strictly disabled (canRetrieveWindowContent = false).",
                howToEnable = "Open Accessibility Settings → Downloaded Apps / Installed Services → MASTER AUTOMATION → Toggle On. Never grants silently.",
                actionLabel = "Open Accessibility Settings",
                onAction = { PermissionIntents.openAccessibilitySettings(context) },
                testTag = "perm_accessibility_button"
            )
        }

        // Overlay Permission
        item {
            PermissionItemCard(
                title = "Display Over Other Apps",
                statusLabel = if (permissions.isOverlayPermissionGranted) "GRANTED" else "REQUIRED",
                isReady = permissions.isOverlayPermissionGranted,
                icon = Icons.Filled.Layers,
                whyNeeded = "Required for the draggable Floating Control Panel (Start/Pause/Stop/Emergency Stop) and the on-screen target reticle point selector.",
                howToEnable = "Open Overlay Settings → Allow \"Display over other apps\" for MASTER AUTOMATION.",
                actionLabel = "Open Overlay Settings",
                onAction = { PermissionIntents.openOverlaySettings(context) },
                testTag = "perm_overlay_button"
            )
        }

        // Notification Permission
        item {
            PermissionItemCard(
                title = "Notifications (API 33+)",
                statusLabel = if (permissions.isNotificationPermissionGranted) "ALLOWED" else "RECOMMENDED",
                isReady = permissions.isNotificationPermissionGranted,
                icon = Icons.Filled.Notifications,
                whyNeeded = "Displays the persistent automation status notification with quick Emergency Stop and Close actions while the Floating Panel is active.",
                howToEnable = "Tap Allow on the Android prompt or enable notifications inside App Info.",
                actionLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.isNotificationPermissionGranted)
                    "Request Notification Permission" else "Open Notification Settings",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.isNotificationPermissionGranted) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        PermissionIntents.openNotificationSettings(context)
                    }
                },
                testTag = "perm_notification_button"
            )
        }

        // Foreground Service Readiness
        item {
            SectionCard(
                title = "Foreground Service Readiness",
                subtitle = "specialUse FGS declared for active overlay control",
                icon = Icons.Filled.Security,
                trailing = {
                    StatusPill(label = "READY", color = MaterialTheme.colorScheme.primary)
                }
            ) {
                Text(
                    text = "Android 14/15 requires explicit foregroundServiceType declarations. MASTER AUTOMATION uses specialUse solely while the floating panel is open and stops cleanly when closed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Battery Optimization
        item {
            PermissionItemCard(
                title = "Battery Optimization",
                statusLabel = if (permissions.isBatteryOptimizationIgnored) "UNRESTRICTED" else "OPTIMIZED",
                isReady = permissions.isBatteryOptimizationIgnored,
                icon = Icons.Filled.BatteryChargingFull,
                whyNeeded = "Prevents Android 15 or vendor power managers from killing the Accessibility Service or Floating Panel mid-session.",
                howToEnable = "Open Battery Settings → Set MASTER AUTOMATION to \"Unrestricted\" or \"No restrictions\".",
                actionLabel = "Open Battery Settings",
                onAction = { PermissionIntents.openBatteryOptimizationSettings(context) },
                testTag = "perm_battery_button"
            )
        }

        // Redmi 12 5G / HyperOS Troubleshooting
        item {
            SectionCard(
                title = "Troubleshooting & Restrictions",
                subtitle = "Redmi 12 5G / Android 15 / HyperOS & MIUI",
                icon = Icons.Filled.Build
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "• If Accessibility shows \"Restricted setting\" after sideloading: open App Info → tap the top-right menu (⋮) → Allow restricted settings, then re-enable Accessibility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• If the service disconnects after locking the screen: switch Battery Saver to \"No restrictions\" and lock the app in Recents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Protected screens (banking apps, lock screens, password inputs, DRM surfaces) block gesture injection by Android security policy. MASTER AUTOMATION respects those boundaries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Detected Display: ${permissions.screenWidthPx} × ${permissions.screenHeightPx} px (${permissions.screenDensityDpi} dpi)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { PermissionIntents.openAppDetails(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Open App Info")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PermissionItemCard(
    title: String,
    statusLabel: String,
    isReady: Boolean,
    icon: ImageVector,
    whyNeeded: String,
    howToEnable: String,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    SectionCard(
        title = title,
        icon = icon,
        trailing = {
            StatusPill(
                label = statusLabel,
                color = if (isReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
            )
        }
    ) {
        Text(
            text = "Why needed: $whyNeeded",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "How to enable: $howToEnable",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onAction,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Text(actionLabel)
        }
    }
}
