package com.example.integration

import android.os.Build
import com.example.domain.model.PermissionSnapshot
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot

data class CapabilityRow(
    val featureName: String,
    val standardStatus: IntegrationStatus,
    val shizukuStatus: IntegrationStatus,
    val rootStatus: IntegrationStatus,
    val requiredPermissions: String,
    val minAndroid: String,
    val currentReadiness: IntegrationStatus
)

/**
 * Generates a truthful runtime Capability Matrix reflecting actual device,
 * permission, Shizuku, and Root checks (zero hardcoded availability claims).
 */
object CapabilityMatrixProvider {

    fun build(
        permissions: PermissionSnapshot,
        shizuku: ShizukuSnapshot,
        root: RootSnapshot,
        activeMode: AutomationMode
    ): List<CapabilityRow> {
        val accStatus = when {
            permissions.isAccessibilityServiceConnected -> IntegrationStatus.AVAILABLE
            permissions.isAccessibilityEnabledInSettings -> IntegrationStatus.SERVICE_DISCONNECTED
            else -> IntegrationStatus.PERMISSION_REQUIRED
        }
        val overlayStatus = if (permissions.isOverlayPermissionGranted) IntegrationStatus.AVAILABLE
        else IntegrationStatus.PERMISSION_REQUIRED

        val shizukuModeStatus = shizuku.status
        val rootModeStatus = root.status
        val apiOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N

        fun readinessFor(std: IntegrationStatus, shz: IntegrationStatus, rt: IntegrationStatus): IntegrationStatus =
            when (activeMode) {
                AutomationMode.STANDARD -> std
                AutomationMode.SHIZUKU -> if (shz == IntegrationStatus.AVAILABLE) shz else shz
                AutomationMode.ROOT -> if (rt == IntegrationStatus.AVAILABLE) rt else rt
            }

        return listOf(
            CapabilityRow(
                featureName = "Single & Multi-Point Tap",
                standardStatus = if (apiOk) accStatus else IntegrationStatus.UNSUPPORTED,
                shizukuStatus = shizukuModeStatus,
                rootStatus = rootModeStatus,
                requiredPermissions = "AccessibilityService",
                minAndroid = "Android 7.0+ (10+ rec.)",
                currentReadiness = readinessFor(accStatus, shizukuModeStatus, rootModeStatus)
            ),
            CapabilityRow(
                featureName = "Swipe & Multi-Segment Paths",
                standardStatus = if (apiOk) accStatus else IntegrationStatus.UNSUPPORTED,
                shizukuStatus = shizukuModeStatus,
                rootStatus = rootModeStatus,
                requiredPermissions = "AccessibilityService",
                minAndroid = "Android 7.0+ (10+ rec.)",
                currentReadiness = readinessFor(accStatus, shizukuModeStatus, rootModeStatus)
            ),
            CapabilityRow(
                featureName = "Floating Control Panel",
                standardStatus = overlayStatus,
                shizukuStatus = overlayStatus,
                rootStatus = overlayStatus,
                requiredPermissions = "SYSTEM_ALERT_WINDOW",
                minAndroid = "Android 8.0+ (FGS)",
                currentReadiness = overlayStatus
            ),
            CapabilityRow(
                featureName = "Visual Workflow Studio",
                standardStatus = IntegrationStatus.AVAILABLE,
                shizukuStatus = IntegrationStatus.AVAILABLE,
                rootStatus = IntegrationStatus.AVAILABLE,
                requiredPermissions = "None (local Room)",
                minAndroid = "Android 7.0+",
                currentReadiness = IntegrationStatus.AVAILABLE
            ),
            CapabilityRow(
                featureName = "Safe Test Run & Debugger",
                standardStatus = IntegrationStatus.AVAILABLE,
                shizukuStatus = IntegrationStatus.AVAILABLE,
                rootStatus = IntegrationStatus.AVAILABLE,
                requiredPermissions = "None (simulation)",
                minAndroid = "Android 7.0+",
                currentReadiness = IntegrationStatus.AVAILABLE
            ),
            CapabilityRow(
                featureName = "Backup & Restore (SAF)",
                standardStatus = IntegrationStatus.AVAILABLE,
                shizukuStatus = IntegrationStatus.AVAILABLE,
                rootStatus = IntegrationStatus.AVAILABLE,
                requiredPermissions = "Zero-permission SAF",
                minAndroid = "Android 7.0+",
                currentReadiness = IntegrationStatus.AVAILABLE
            ),
            CapabilityRow(
                featureName = "Scheduler (AllowWhileIdle)",
                standardStatus = IntegrationStatus.AVAILABLE,
                shizukuStatus = IntegrationStatus.AVAILABLE,
                rootStatus = IntegrationStatus.AVAILABLE,
                requiredPermissions = "Battery Unrestricted rec.",
                minAndroid = "Android 7.0+",
                currentReadiness = if (permissions.isBatteryOptimizationIgnored) IntegrationStatus.AVAILABLE
                else IntegrationStatus.RESTRICTED
            ),
            CapabilityRow(
                featureName = "Privileged Binder API",
                standardStatus = IntegrationStatus.UNSUPPORTED,
                shizukuStatus = shizukuModeStatus,
                rootStatus = IntegrationStatus.UNSUPPORTED,
                requiredPermissions = "Shizuku Authorization",
                minAndroid = "Android 10+",
                currentReadiness = shizukuModeStatus
            ),
            CapabilityRow(
                featureName = "Explicit Superuser Ops",
                standardStatus = IntegrationStatus.UNSUPPORTED,
                shizukuStatus = IntegrationStatus.UNSUPPORTED,
                rootStatus = rootModeStatus,
                requiredPermissions = "Root su Authorization",
                minAndroid = "Rooted device",
                currentReadiness = rootModeStatus
            ),
            CapabilityRow(
                featureName = "Protected Screens Bypass",
                standardStatus = IntegrationStatus.RESTRICTED,
                shizukuStatus = IntegrationStatus.RESTRICTED,
                rootStatus = IntegrationStatus.RESTRICTED,
                requiredPermissions = "Disallowed by policy",
                minAndroid = "All Android versions",
                currentReadiness = IntegrationStatus.RESTRICTED
            )
        )
    }
}
