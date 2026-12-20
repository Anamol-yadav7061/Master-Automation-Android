package com.example.ecosystem.compatibility

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import com.example.domain.model.PermissionSnapshot
import com.example.integration.AutomationMode
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.intelligence.adaptive.AdaptiveCalibrator
import com.example.intelligence.adaptive.ScreenProfile
import com.example.workflow.deps.DependencyStatus
import com.example.workflow.deps.WorkflowDependencyManager
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVariable

enum class CompatibilityVerdict(val label: String) {
    COMPATIBLE("Compatible"),
    COMPATIBLE_WITH_LIMITATIONS("Compatible with Limitations"),
    PERMISSION_REQUIRED("Permission Required"),
    UNSUPPORTED("Unsupported"),
    NEEDS_RECALIBRATION("Needs Recalibration"),
    ERROR("Error")
}

data class CompatibilityDetailItem(
    val area: String,
    val value: String,
    val status: String
)

data class CompatibilityReport(
    val verdict: CompatibilityVerdict,
    val deviceSummary: String,
    val androidVersion: String,
    val resolution: String,
    val densityDpi: Int,
    val orientation: String,
    val activeMode: String,
    val details: List<CompatibilityDetailItem>,
    val restrictions: List<String>
)

/**
 * Phase 6 Feature 30 — Automation Compatibility Lab.
 * Inspects actual device capabilities, permissions, mode readiness, dependencies, and calibration
 * without claiming support without checking.
 */
object CompatibilityLab {

    fun currentScreenProfile(context: Context): ScreenProfile {
        val dm = context.resources.displayMetrics
        val orient = if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            "LANDSCAPE"
        } else {
            "PORTRAIT"
        }
        return ScreenProfile(
            widthPx = dm.widthPixels,
            heightPx = dm.heightPixels,
            densityDpi = dm.densityDpi,
            orientation = orient,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        )
    }

    fun inspectWorkflow(
        workflow: WorkflowDefinition?,
        screen: ScreenProfile,
        savedCalibration: ScreenProfile?,
        permissions: PermissionSnapshot,
        activeMode: AutomationMode,
        shizuku: ShizukuSnapshot,
        root: RootSnapshot,
        globalVariables: List<WorkflowVariable>,
        allWorkflows: Map<Long, WorkflowDefinition>,
        allCustomBlocks: Map<Long, CustomBlockDefinition>,
        sdkInt: Int = Build.VERSION.SDK_INT,
        releaseVersion: String = Build.VERSION.RELEASE ?: "Unknown"
    ): CompatibilityReport {
        val details = mutableListOf<CompatibilityDetailItem>()
        val restrictions = mutableListOf<String>()

        details.add(CompatibilityDetailItem("Android Version", "Android $releaseVersion (API $sdkInt)", if (sdkInt >= 29) "Supported" else "Legacy"))
        details.add(CompatibilityDetailItem("Device Model", screen.deviceModel, "Detected"))
        details.add(CompatibilityDetailItem("Screen Resolution", "${screen.widthPx} x ${screen.heightPx} px", "Measured"))
        details.add(CompatibilityDetailItem("Display Density", "${screen.densityDpi} dpi", "Measured"))
        details.add(CompatibilityDetailItem("Orientation", screen.orientation, "Active"))
        details.add(CompatibilityDetailItem("Accessibility", if (permissions.isAccessibilityServiceConnected) "Connected" else "Off", if (permissions.isAccessibilityServiceConnected) "Ready" else "Missing"))
        details.add(CompatibilityDetailItem("Overlay", if (permissions.isOverlayPermissionGranted) "Granted" else "Not Granted", if (permissions.isOverlayPermissionGranted) "Ready" else "Optional"))
        details.add(CompatibilityDetailItem("Shizuku", shizuku.status.label, if (shizuku.isAuthorized && shizuku.isServiceRunning) "Ready" else "Optional"))
        details.add(CompatibilityDetailItem("Root", root.status.label, if (root.isAuthorized) "Ready" else "Optional"))

        if (sdkInt >= 33) {
            restrictions.add("Android 13–15 restricts sideloaded Accessibility Services until enabled under App Info → Allow restricted settings.")
        }
        restrictions.add("Protected screens (FLAG_SECURE, banking, lock screen, system password inputs) cannot be automated or captured.")
        if (sdkInt >= 34) {
            restrictions.add("Foreground service specialUse must stop when the floating panel closes; Doze may defer scheduled alarms.")
        }

        var verdict = CompatibilityVerdict.COMPATIBLE

        if (workflow != null) {
            val depReport = WorkflowDependencyManager.inspect(
                workflow = workflow,
                permissions = permissions,
                globalVariables = globalVariables,
                allWorkflows = allWorkflows,
                allCustomBlocks = allCustomBlocks,
                activeMode = activeMode,
                shizuku = shizuku,
                root = root,
                sdkInt = sdkInt
            )
            details.add(
                CompatibilityDetailItem(
                    "Workflow Dependencies",
                    "${depReport.items.size} checked (${depReport.missingCount} missing, ${depReport.warningCount} warnings)",
                    if (depReport.canExecuteSafely) "Pass" else "Action Needed"
                )
            )
            val hasUnsupported = workflow.nodes.any { it.type == BlockType.REPLAY_RECORDING && it.params["recordingName"].isNullOrBlank() }
            if (hasUnsupported) {
                verdict = CompatibilityVerdict.ERROR
            } else if (!permissions.canExecuteGestures && workflow.nodes.any { it.type in setOf(BlockType.CLICK, BlockType.SWIPE, BlockType.MULTI_CLICK, BlockType.DOUBLE_TAP, BlockType.LONG_PRESS) }) {
                verdict = CompatibilityVerdict.PERMISSION_REQUIRED
            } else if (depReport.missingCount > 0) {
                verdict = if (depReport.items.any { it.category == "Permission" && it.status == DependencyStatus.MISSING })
                    CompatibilityVerdict.PERMISSION_REQUIRED else CompatibilityVerdict.ERROR
            } else if (savedCalibration != null && AdaptiveCalibrator.detectDrift(savedCalibration, screen) != null) {
                verdict = CompatibilityVerdict.NEEDS_RECALIBRATION
                restrictions.add(AdaptiveCalibrator.detectDrift(savedCalibration, screen)!!)
            } else if (sdkInt < 29 || depReport.warningCount > 0) {
                verdict = CompatibilityVerdict.COMPATIBLE_WITH_LIMITATIONS
            }
        } else {
            if (!permissions.canExecuteGestures) verdict = CompatibilityVerdict.PERMISSION_REQUIRED
            else if (sdkInt < 29) verdict = CompatibilityVerdict.COMPATIBLE_WITH_LIMITATIONS
        }

        if (activeMode == AutomationMode.SHIZUKU && !(shizuku.isServiceRunning && shizuku.isAuthorized) && verdict == CompatibilityVerdict.COMPATIBLE) {
            verdict = CompatibilityVerdict.COMPATIBLE_WITH_LIMITATIONS
        }
        if (activeMode == AutomationMode.ROOT && !root.isAuthorized && verdict == CompatibilityVerdict.COMPATIBLE) {
            verdict = CompatibilityVerdict.COMPATIBLE_WITH_LIMITATIONS
        }

        return CompatibilityReport(
            verdict = verdict,
            deviceSummary = "${screen.deviceModel} • Android $releaseVersion (API $sdkInt)",
            androidVersion = "Android $releaseVersion (API $sdkInt)",
            resolution = "${screen.widthPx} x ${screen.heightPx}",
            densityDpi = screen.densityDpi,
            orientation = screen.orientation,
            activeMode = activeMode.label,
            details = details,
            restrictions = restrictions
        )
    }
}
