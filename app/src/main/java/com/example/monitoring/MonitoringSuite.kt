package com.example.monitoring

import com.example.domain.model.PermissionSnapshot
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.system.BatterySnapshot

// ---- Feature 20: Execution Replay Models (Inspection-Only; Never Auto-Replays) ----
data class ReplayEvent(
    val timestampMs: Long,
    val nodeId: String,
    val label: String,
    val status: String,
    val detail: String,
    val authorizedScreenshotUri: String? = null
)

data class ExecutionReplaySummary(
    val id: Long = 0L,
    val workflowId: Long,
    val workflowName: String,
    val status: String,
    val modeLabel: String,
    val startedAt: Long,
    val endedAt: Long,
    val totalDurationMs: Long,
    val actionsCompleted: Int,
    val actionsFailed: Int,
    val events: List<ReplayEvent>,
    val diagnosticsSummary: String
)

// ---- Feature 22: Performance Profiler (Low-Overhead On-Demand Snapshot) ----
data class PerformanceSnapshot(
    val workflowDurationMs: Long = 0L,
    val avgActionDurationMs: Long = 0L,
    val actionCount: Int = 0,
    val failedActions: Int = 0,
    val queueDurationMs: Long = 0L,
    val activeEngine: String = "Standard (Accessibility)",
    val availableMemoryMb: Long = 0L,
    val batteryPercent: Int = 100
)

object PerformanceProfiler {
    fun capture(
        workflowDurationMs: Long,
        actionCount: Int,
        failedActions: Int,
        queueDurationMs: Long,
        activeEngine: String,
        battery: BatterySnapshot
    ): PerformanceSnapshot {
        val rt = Runtime.getRuntime()
        val freeMb = (rt.maxMemory() - (rt.totalMemory() - rt.freeMemory())) / (1024L * 1024L)
        val avg = if (actionCount > 0) workflowDurationMs / actionCount else 0L
        return PerformanceSnapshot(
            workflowDurationMs = workflowDurationMs.coerceAtLeast(0L),
            avgActionDurationMs = avg.coerceAtLeast(0L),
            actionCount = actionCount.coerceAtLeast(0),
            failedActions = failedActions.coerceAtLeast(0),
            queueDurationMs = queueDurationMs.coerceAtLeast(0L),
            activeEngine = activeEngine,
            availableMemoryMb = freeMb.coerceAtLeast(0L),
            batteryPercent = battery.percent
        )
    }
}

// ---- Feature 23: Automation Health Monitor (12 Real-Time Readiness Checks) ----
enum class HealthState(val label: String) {
    HEALTHY("Ready"),
    DEGRADED("Limited"),
    UNAVAILABLE("Off / Missing")
}

data class HealthCheckItem(
    val component: String,
    val state: HealthState,
    val detail: String
)

object AutomationHealthMonitor {
    fun checkAll(
        permissions: PermissionSnapshot,
        shizuku: ShizukuSnapshot,
        root: RootSnapshot,
        isOverlayRunning: Boolean,
        databaseReady: Boolean,
        storageFreeMb: Long,
        ocrSupportsBitmap: Boolean = false
    ): List<HealthCheckItem> = listOf(
        HealthCheckItem(
            "Accessibility Service",
            if (permissions.isAccessibilityServiceConnected) HealthState.HEALTHY else HealthState.UNAVAILABLE,
            if (permissions.isAccessibilityServiceConnected) "Connected for touch gestures." else "Not enabled in Android Settings."
        ),
        HealthCheckItem(
            "Overlay Permission",
            if (permissions.isOverlayPermissionGranted) HealthState.HEALTHY else HealthState.UNAVAILABLE,
            if (permissions.isOverlayPermissionGranted) "Display over other apps granted." else "Permission needed for floating panel."
        ),
        HealthCheckItem(
            "Foreground Service",
            if (isOverlayRunning) HealthState.HEALTHY else HealthState.DEGRADED,
            if (isOverlayRunning) "Active specialUse floating panel running." else "Idle until floating panel launches."
        ),
        HealthCheckItem(
            "Notification Permission",
            if (permissions.isNotificationPermissionGranted) HealthState.HEALTHY else HealthState.DEGRADED,
            if (permissions.isNotificationPermissionGranted) "Stop controls can notify." else "Recommended on Android 13+."
        ),
        HealthCheckItem(
            "Workflow Engine",
            HealthState.HEALTHY,
            "Graph + Smart If/Else engine v4.0 ready."
        ),
        HealthCheckItem(
            "Click Engine",
            if (permissions.canExecuteGestures) HealthState.HEALTHY else HealthState.DEGRADED,
            if (permissions.canExecuteGestures) "Ready to dispatch taps." else "Needs Accessibility connection."
        ),
        HealthCheckItem(
            "Swipe Engine",
            if (permissions.canExecuteGestures) HealthState.HEALTHY else HealthState.DEGRADED,
            if (permissions.canExecuteGestures) "Ready to dispatch swipes." else "Needs Accessibility connection."
        ),
        HealthCheckItem(
            "OCR Engine",
            if (ocrSupportsBitmap) HealthState.HEALTHY else HealthState.DEGRADED,
            if (ocrSupportsBitmap) "Full bitmap OCR ready." else "Permitted text-node matcher ready (no ML Kit AAR bundled)."
        ),
        HealthCheckItem(
            "Shizuku Integration",
            when {
                shizuku.isAuthorized && shizuku.isServiceRunning -> HealthState.HEALTHY
                shizuku.isInstalled -> HealthState.DEGRADED
                else -> HealthState.UNAVAILABLE
            },
            shizuku.status.label
        ),
        HealthCheckItem(
            "Root Integration",
            when {
                root.isAuthorized -> HealthState.HEALTHY
                root.isSuBinaryDetected -> HealthState.DEGRADED
                else -> HealthState.UNAVAILABLE
            },
            root.status.label
        ),
        HealthCheckItem(
            "Database (Room v3)",
            if (databaseReady) HealthState.HEALTHY else HealthState.UNAVAILABLE,
            if (databaseReady) "All tables migrated & accessible." else "Database unavailable."
        ),
        HealthCheckItem(
            "Local Storage",
            if (storageFreeMb >= 50L) HealthState.HEALTHY else HealthState.DEGRADED,
            "${storageFreeMb} MB available locally."
        )
    )
}

// ---- Feature 24: Smart Error Explanation ----
data class SmartErrorExplanation(
    val title: String,
    val errorCode: String,
    val affectedModule: String,
    val possibleCause: String,
    val suggestedSolution: String,
    val retryAvailable: Boolean,
    val recoveryStatus: String,
    val technicalLog: String
)

object SmartErrorExplainer {
    fun explain(rawMessage: String, module: String = "Automation"): SmartErrorExplanation {
        val lower = rawMessage.lowercase()
        return when {
            "accessibility" in lower || "dispatcher not connected" in lower -> SmartErrorExplanation(
                title = "Accessibility Service Not Connected",
                errorCode = "ERR_ACCESSIBILITY_OFF",
                affectedModule = module,
                possibleCause = "The service is disabled, restricted by Android 13–15 sideload settings, or stopped by OEM battery optimization.",
                suggestedSolution = "Open Permission Center → Enable Accessibility Service for MASTER AUTOMATION and set battery to Unrestricted.",
                retryAvailable = true,
                recoveryStatus = "Recoverable after permission grant",
                technicalLog = rawMessage
            )
            "secure" in lower || "protected" in lower -> SmartErrorExplanation(
                title = "Protected Screen Blocked",
                errorCode = "ERR_SECURE_WINDOW",
                affectedModule = module,
                possibleCause = "Android FLAG_SECURE or a banking/password screen blocks inspection.",
                suggestedSolution = "Switch away from the protected screen. MASTER AUTOMATION never bypasses secure windows.",
                retryAvailable = false,
                recoveryStatus = "Blocked by platform security",
                technicalLog = rawMessage
            )
            "app check" in lower || "403" in lower -> SmartErrorExplanation(
                title = "Firebase AI App Check Rejected",
                errorCode = "ERR_AI_APPCHECK_403",
                affectedModule = "AI Workflow Assistant",
                possibleCause = "Debug token or signing fingerprint mismatch on Firebase App Check.",
                suggestedSolution = "Use offline Studio workflows, or verify Firebase App Check provisioning for this build.",
                retryAvailable = false,
                recoveryStatus = "Offline automation unaffected",
                technicalLog = rawMessage
            )
            "timeout" in lower || "timed out" in lower -> SmartErrorExplanation(
                title = "Operation Timed Out",
                errorCode = "ERR_TIMEOUT",
                affectedModule = module,
                possibleCause = "Target text/image did not appear in time or the network/AI call stalled.",
                suggestedSolution = "Increase the timeout window or verify the target element and network connection.",
                retryAvailable = true,
                recoveryStatus = "Bounded retry available",
                technicalLog = rawMessage
            )
            "safety" in lower || "limit" in lower -> SmartErrorExplanation(
                title = "Safety Limit Reached",
                errorCode = "ERR_SAFETY_CAP",
                affectedModule = "Safety Guard",
                possibleCause = "Configured action, duration, loop, or retry limit was reached.",
                suggestedSolution = "Review workflow loop conditions or adjust Safety Presets in Settings before rerunning.",
                retryAvailable = false,
                recoveryStatus = "Stopped cleanly by Safety Guard",
                technicalLog = rawMessage
            )
            "consent" in lower -> SmartErrorExplanation(
                title = "User Consent Required",
                errorCode = "ERR_CONSENT_REQUIRED",
                affectedModule = "AI Workflow Assistant",
                possibleCause = "Cloud AI prompt consent toggle has not been enabled.",
                suggestedSolution = "Enable the explicit consent toggle only if you want your prompt sent to Firebase AI.",
                retryAvailable = true,
                recoveryStatus = "Waiting for user approval",
                technicalLog = rawMessage
            )
            else -> SmartErrorExplanation(
                title = "Execution Error",
                errorCode = "ERR_GENERAL",
                affectedModule = module,
                possibleCause = "Unexpected state or invalid workflow configuration.",
                suggestedSolution = "Validate dependencies and review the technical log below.",
                retryAvailable = true,
                recoveryStatus = "Check diagnostics",
                technicalLog = rawMessage
            )
        }
    }
}
