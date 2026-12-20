package com.example.ecosystem.privacy

import com.example.domain.model.PermissionSnapshot
import com.example.ecosystem.plugin.InstalledPlugin
import com.example.storage.StorageSummary
import com.example.system.NetworkSnapshot

data class PermissionDisclosure(
    val permissionName: String,
    val statusLabel: String,
    val usedByFeature: String,
    val whyNeeded: String
)

data class PrivacyOverview(
    val permissions: List<PermissionDisclosure>,
    val storageSummary: StorageSummary,
    val aiStatus: String,
    val networkStatus: String,
    val recordingActive: Boolean,
    val pluginPermissionSummary: String,
    val zeroTelemetryStatement: String = "Zero hidden telemetry, zero secret recording, zero ads, and explicit consent before any AI cloud request."
)

/**
 * Phase 6 Feature 29 — Privacy Control Center data builder.
 */
object PrivacyCenterProvider {
    fun buildOverview(
        permissions: PermissionSnapshot,
        storage: StorageSummary,
        network: NetworkSnapshot,
        recordingActive: Boolean,
        plugins: List<InstalledPlugin>
    ): PrivacyOverview {
        val disclosures = listOf(
            PermissionDisclosure(
                permissionName = "Accessibility Service",
                statusLabel = if (permissions.isAccessibilityServiceConnected) "Connected" else "Off",
                usedByFeature = "Standard Mode Click, Swipe & Workflow Engines",
                whyNeeded = "Dispatches user-configured taps and swipes only after explicit Start."
            ),
            PermissionDisclosure(
                permissionName = "Display Over Other Apps",
                statusLabel = if (permissions.isOverlayPermissionGranted) "Granted" else "Not Granted",
                usedByFeature = "Floating Control Panel & Point Picker",
                whyNeeded = "Shows quick Start/Pause/Emergency Stop controls above other apps."
            ),
            PermissionDisclosure(
                permissionName = "Notifications",
                statusLabel = if (permissions.isNotificationPermissionGranted) "Granted" else "Optional",
                usedByFeature = "Foreground Service & Stop Notification",
                whyNeeded = "Keeps active session controls visible on Android 13–15."
            ),
            PermissionDisclosure(
                permissionName = "Foreground Service (specialUse)",
                statusLabel = "Manifest",
                usedByFeature = "Floating Control Panel",
                whyNeeded = "Keeps the panel responsive only while open; stops immediately on close."
            ),
            PermissionDisclosure(
                permissionName = "Network State (Normal)",
                statusLabel = "Install-time",
                usedByFeature = "Smart If/Else Network Conditions",
                whyNeeded = "On-demand connectivity check when running network-aware workflows."
            ),
            PermissionDisclosure(
                permissionName = "Internet (via Firebase AI Logic)",
                statusLabel = "Consent-gated",
                usedByFeature = "Optional AI Workflow Assistant",
                whyNeeded = "Used strictly when you toggle consent and tap Generate Draft. Offline automation needs no internet."
            ),
            PermissionDisclosure(
                permissionName = "Storage / Photos",
                statusLabel = "Zero broad permissions",
                usedByFeature = "SAF Backups & Visual Matcher",
                whyNeeded = "Uses Android Photo Picker & SAF document picker — never requests READ_MEDIA_*."
            )
        )

        val enabledPlugins = plugins.filter { it.isEnabled }
        val pluginSummary = if (enabledPlugins.isEmpty()) {
            "0 active plugins."
        } else {
            "${enabledPlugins.size} active sandboxed plugin(s): " +
                enabledPlugins.joinToString { "${it.manifest.name} (${it.approvedCapabilities.size} caps)" }
        }

        return PrivacyOverview(
            permissions = disclosures,
            storageSummary = storage,
            aiStatus = "Firebase AI Logic configured (App Check). Requests sent ONLY with explicit per-session consent.",
            networkStatus = if (network.isAvailable) "Device online (${network.kind.label}) — no background sync" else "Device offline — all local automation works",
            recordingActive = recordingActive,
            pluginPermissionSummary = pluginSummary
        )
    }
}
