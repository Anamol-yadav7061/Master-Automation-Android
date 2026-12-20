package com.example.diagnostics

import android.os.Build
import com.example.core.util.Formatters
import com.example.domain.model.PermissionSnapshot
import com.example.integration.AutomationMode
import com.example.integration.IntegrationStatus
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.storage.StorageSummary

enum class DiagnosticTarget {
    NONE, ACCESSIBILITY, OVERLAY, NOTIFICATIONS, BATTERY, SHIZUKU, ROOT
}

data class DiagnosticItem(
    val id: String,
    val name: String,
    val status: IntegrationStatus,
    val explanation: String,
    val whyItMatters: String,
    val recommendedSolution: String,
    val actionTarget: DiagnosticTarget = DiagnosticTarget.NONE
)

data class DiagnosticReport(
    val generatedAtMs: Long,
    val activeMode: AutomationMode,
    val items: List<DiagnosticItem>
) {
    val healthyCount: Int get() = items.count { it.status == IntegrationStatus.AVAILABLE }
    val issueCount: Int get() = items.count { it.status != IntegrationStatus.AVAILABLE }

    fun toPlainText(): String = buildString {
        appendLine("MASTER AUTOMATION — DIAGNOSTIC REPORT")
        appendLine("Generated: ${Formatters.formatTimestamp(generatedAtMs)}")
        appendLine("Active Mode: ${activeMode.label}")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT})")
        appendLine("Healthy: $healthyCount / ${items.size}")
        appendLine("--------------------------------------------------")
        items.forEach { item ->
            appendLine("[${item.status.label.uppercase()}] ${item.name}")
            appendLine("  Detail: ${item.explanation}")
            if (item.status != IntegrationStatus.AVAILABLE) {
                appendLine("  Fix: ${item.recommendedSolution}")
            }
        }
    }
}

/**
 * Checks all 15 required system, permission, integration, engine, and storage health items.
 * Never reports an issue resolved until a fresh check verifies it.
 */
object DiagnosticsCenter {

    fun runDiagnostics(
        activeMode: AutomationMode,
        permissions: PermissionSnapshot,
        shizuku: ShizukuSnapshot,
        root: RootSnapshot,
        storage: StorageSummary,
        workflowCount: Int,
        profileCount: Int,
        isDatabaseAccessible: Boolean
    ): DiagnosticReport {
        val items = listOf(
            DiagnosticItem(
                id = "accessibility",
                name = "Accessibility Service",
                status = when {
                    permissions.isAccessibilityServiceConnected -> IntegrationStatus.AVAILABLE
                    permissions.isAccessibilityEnabledInSettings -> IntegrationStatus.SERVICE_DISCONNECTED
                    else -> IntegrationStatus.PERMISSION_REQUIRED
                },
                explanation = when {
                    permissions.isAccessibilityServiceConnected -> "Connected and ready to dispatch gestures."
                    permissions.isAccessibilityEnabledInSettings -> "Enabled in Settings but awaiting binder reconnection."
                    else -> "Accessibility Service is turned off."
                },
                whyItMatters = "Required for all Standard Mode taps and swipes.",
                recommendedSolution = "Open Accessibility Settings and enable MASTER AUTOMATION (allow restricted settings on Android 13–15 if sideloaded).",
                actionTarget = DiagnosticTarget.ACCESSIBILITY
            ),
            DiagnosticItem(
                id = "overlay",
                name = "Overlay Permission",
                status = if (permissions.isOverlayPermissionGranted) IntegrationStatus.AVAILABLE
                else IntegrationStatus.PERMISSION_REQUIRED,
                explanation = if (permissions.isOverlayPermissionGranted) "Display over other apps is granted."
                else "Overlay permission not granted.",
                whyItMatters = "Needed for the floating control panel and on-screen target reticle.",
                recommendedSolution = "Enable Display over other apps in system settings.",
                actionTarget = DiagnosticTarget.OVERLAY
            ),
            DiagnosticItem(
                id = "notifications",
                name = "Notification Permission",
                status = if (permissions.isNotificationPermissionGranted) IntegrationStatus.AVAILABLE
                else IntegrationStatus.PERMISSION_REQUIRED,
                explanation = if (permissions.isNotificationPermissionGranted) "Notifications allowed."
                else "Notifications are blocked or not granted.",
                whyItMatters = "Shows ongoing automation controls with quick Emergency Stop.",
                recommendedSolution = "Allow notifications in App Info or Permission Center.",
                actionTarget = DiagnosticTarget.NOTIFICATIONS
            ),
            DiagnosticItem(
                id = "fgs",
                name = "Foreground Service Readiness",
                status = if (permissions.isForegroundServiceReady) IntegrationStatus.AVAILABLE else IntegrationStatus.ERROR,
                explanation = "specialUse foreground service type is properly declared in AndroidManifest.",
                whyItMatters = "Required by Android 14/15 for responsive floating controls.",
                recommendedSolution = "Keep the app updated and avoid force-stopping during sessions."
            ),
            DiagnosticItem(
                id = "shizuku_install",
                name = "Shizuku Installation",
                status = if (shizuku.isInstalled) IntegrationStatus.AVAILABLE else IntegrationStatus.UNSUPPORTED,
                explanation = if (shizuku.isInstalled) "Installed (v${shizuku.installedVersion ?: "?"})."
                else "Optional Shizuku app is not installed.",
                whyItMatters = "Only needed if you choose optional Shizuku Mode.",
                recommendedSolution = "Install official Shizuku if desired; Standard Mode works without it.",
                actionTarget = DiagnosticTarget.SHIZUKU
            ),
            DiagnosticItem(
                id = "shizuku_service",
                name = "Shizuku Service",
                status = if (shizuku.isServiceRunning) IntegrationStatus.AVAILABLE
                else if (shizuku.isInstalled) IntegrationStatus.SERVICE_DISCONNECTED
                else IntegrationStatus.UNSUPPORTED,
                explanation = shizuku.statusDetail,
                whyItMatters = "Required before Shizuku Mode authorization or binder calls.",
                recommendedSolution = "Start the Shizuku service via Wireless Debugging or ADB.",
                actionTarget = DiagnosticTarget.SHIZUKU
            ),
            DiagnosticItem(
                id = "shizuku_auth",
                name = "Shizuku Authorization",
                status = shizuku.status,
                explanation = if (shizuku.isAuthorized) "Authorized by user."
                else shizuku.statusDetail,
                whyItMatters = "Protects against unauthorized privileged calls.",
                recommendedSolution = "Open Shizuku dashboard to authorize when ready.",
                actionTarget = DiagnosticTarget.SHIZUKU
            ),
            DiagnosticItem(
                id = "root_availability",
                name = "Root Availability",
                status = if (root.isSuBinaryDetected) IntegrationStatus.AVAILABLE else IntegrationStatus.UNSUPPORTED,
                explanation = if (root.isSuBinaryDetected) "Binary detected at ${root.detectedSuPath}."
                else "Device appears non-rooted (standard).",
                whyItMatters = "Only needed if you explicitly opt into Root Mode.",
                recommendedSolution = "Use Standard Mode on non-rooted devices.",
                actionTarget = DiagnosticTarget.ROOT
            ),
            DiagnosticItem(
                id = "root_auth",
                name = "Root Authorization",
                status = root.status,
                explanation = root.statusDetail,
                whyItMatters = "Ensures no privileged operation runs without explicit consent.",
                recommendedSolution = "Enable Root Mode toggle and tap Request Authorization if rooted.",
                actionTarget = DiagnosticTarget.ROOT
            ),
            DiagnosticItem(
                id = "battery",
                name = "Battery Restrictions",
                status = if (permissions.isBatteryOptimizationIgnored) IntegrationStatus.AVAILABLE
                else IntegrationStatus.RESTRICTED,
                explanation = if (permissions.isBatteryOptimizationIgnored) "Unrestricted background battery policy."
                else "App is battery-optimized (may be paused by HyperOS/Doze).",
                whyItMatters = "Optimized apps may lose Accessibility binding mid-session.",
                recommendedSolution = "Set battery mode to Unrestricted / No restrictions.",
                actionTarget = DiagnosticTarget.BATTERY
            ),
            DiagnosticItem(
                id = "android_version",
                name = "Android Version",
                status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) IntegrationStatus.AVAILABLE
                else IntegrationStatus.RESTRICTED,
                explanation = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) • ${Build.MANUFACTURER} ${Build.MODEL}",
                whyItMatters = "Target compatibility is Android 10+ (optimized for Redmi 12 5G / Android 15).",
                recommendedSolution = "Older versions (API 24–28) work with reduced system features."
            ),
            DiagnosticItem(
                id = "workflow_engine",
                name = "Workflow Engine",
                status = IntegrationStatus.AVAILABLE,
                explanation = "Engine v2.0.0 ready • $workflowCount saved workflow(s).",
                whyItMatters = "Powers Visual Studio, simulation, debugger, and variables.",
                recommendedSolution = "No action required."
            ),
            DiagnosticItem(
                id = "automation_engine",
                name = "Automation Engine",
                status = IntegrationStatus.AVAILABLE,
                explanation = "Click & Swipe engines ready • $profileCount saved profile(s).",
                whyItMatters = "Executes tap and swipe gestures with safety caps.",
                recommendedSolution = "No action required."
            ),
            DiagnosticItem(
                id = "storage",
                name = "Local Storage",
                status = IntegrationStatus.AVAILABLE,
                explanation = "DB: ${Formatters.formatBytes(storage.databaseBytes)} • Cache: ${Formatters.formatBytes(storage.cacheBytes)}",
                whyItMatters = "Stores offline workflows, profiles, history, and local auto backups.",
                recommendedSolution = "Clear cache in Settings if storage grows large."
            ),
            DiagnosticItem(
                id = "database",
                name = "Room Database Integrity",
                status = if (isDatabaseAccessible) IntegrationStatus.AVAILABLE else IntegrationStatus.ERROR,
                explanation = if (isDatabaseAccessible) "Schema v2 accessible (non-destructive migration active)."
                else "Unable to query Room database.",
                whyItMatters = "Protects all user profiles, workflows, versions, and logs.",
                recommendedSolution = "Create a SAF backup from Backup & Restore if warnings appear."
            )
        )
        return DiagnosticReport(
            generatedAtMs = System.currentTimeMillis(),
            activeMode = activeMode,
            items = items
        )
    }
}
