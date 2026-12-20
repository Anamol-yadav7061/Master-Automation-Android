package com.example.workflow.engine

import com.example.core.model.SafetyLimitsConfig
import com.example.domain.model.PermissionSnapshot
import com.example.integration.AutomationMode
import com.example.integration.IntegrationStatus
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.WorkflowDefinition
import kotlin.math.abs

enum class ConflictSeverity { BLOCKING, WARNING }

data class AutomationConflict(
    val id: String,
    val title: String,
    val detail: String,
    val resolution: String,
    val severity: ConflictSeverity
)

/**
 * Detects simultaneous workflow runs, colliding schedules, dependency cycles,
 * and missing permission resources before execution.
 */
object ConflictDetector {

    fun detectForExecution(
        workflow: WorkflowDefinition,
        isAnotherSessionActive: Boolean,
        permissions: PermissionSnapshot,
        globalSafety: SafetyLimitsConfig,
        allWorkflows: Map<Long, WorkflowDefinition>,
        allCustomBlocks: Map<Long, CustomBlockDefinition>,
        isSimulation: Boolean = false,
        activeMode: AutomationMode = AutomationMode.STANDARD,
        shizukuSnapshot: ShizukuSnapshot? = null,
        rootSnapshot: RootSnapshot? = null
    ): List<AutomationConflict> {
        val conflicts = mutableListOf<AutomationConflict>()

        if (!isSimulation && isAnotherSessionActive) {
            conflicts.add(
                AutomationConflict(
                    id = "active_session",
                    title = "Active Session Conflict",
                    detail = "Another click, swipe, or workflow session is currently running.",
                    resolution = "Stop or Emergency Stop the active session before starting.",
                    severity = ConflictSeverity.BLOCKING
                )
            )
        }

        val validation = WorkflowValidator.validate(workflow, globalSafety, allWorkflows, allCustomBlocks)
        if (!validation.isValid) {
            conflicts.add(
                AutomationConflict(
                    id = "invalid_graph",
                    title = "Workflow Dependency / Graph Error",
                    detail = "${validation.errorCount} validation error(s) found in \"${workflow.name}\".",
                    resolution = "Open Validation Report in Visual Studio and fix highlighted blocks.",
                    severity = ConflictSeverity.BLOCKING
                )
            )
        }

        val needsGestures = workflow.nodes.any {
            it.type in setOf(
                com.example.workflow.model.BlockType.CLICK,
                com.example.workflow.model.BlockType.MULTI_CLICK,
                com.example.workflow.model.BlockType.DOUBLE_TAP,
                com.example.workflow.model.BlockType.LONG_PRESS,
                com.example.workflow.model.BlockType.SWIPE,
                com.example.workflow.model.BlockType.SEQUENTIAL_CLICK,
                com.example.workflow.model.BlockType.RECORDED_TAP,
                com.example.workflow.model.BlockType.RECORDED_SWIPE
            )
        }
        if (!isSimulation && needsGestures && !permissions.isAccessibilityServiceConnected) {
            conflicts.add(
                AutomationConflict(
                    id = "accessibility_missing",
                    title = "Resource Conflict: Accessibility Disconnected",
                    detail = "This workflow contains gesture blocks but Accessibility Service is not connected.",
                    resolution = "Enable Accessibility Service in Permission Center, or run Safe Test Run instead.",
                    severity = ConflictSeverity.BLOCKING
                )
            )
        }

        if (!isSimulation && activeMode == AutomationMode.SHIZUKU &&
            shizukuSnapshot != null && shizukuSnapshot.status != IntegrationStatus.AVAILABLE
        ) {
            conflicts.add(
                AutomationConflict(
                    id = "mode_shizuku_unready",
                    title = "Mode Conflict: Shizuku ${shizukuSnapshot.status.label}",
                    detail = shizukuSnapshot.statusDetail,
                    resolution = "Authorize Shizuku in Modes & Integrations, or switch explicitly to Standard Mode.",
                    severity = ConflictSeverity.WARNING
                )
            )
        }

        if (!isSimulation && activeMode == AutomationMode.ROOT &&
            rootSnapshot != null && rootSnapshot.status != IntegrationStatus.AVAILABLE
        ) {
            conflicts.add(
                AutomationConflict(
                    id = "mode_root_unready",
                    title = "Mode Conflict: Root ${rootSnapshot.status.label}",
                    detail = rootSnapshot.statusDetail,
                    resolution = "Enable and authorize Root in Root Dashboard, or switch explicitly to Standard Mode.",
                    severity = ConflictSeverity.WARNING
                )
            )
        }

        return conflicts
    }

    fun detectDuplicateSchedule(
        candidate: ScheduledTask,
        existingTasks: List<ScheduledTask>,
        collisionWindowMs: Long = 60_000L
    ): List<AutomationConflict> {
        return existingTasks
            .filter { it.id != candidate.id && it.isEnabled }
            .filter { abs(it.triggerEpochMs - candidate.triggerEpochMs) < collisionWindowMs }
            .map { other ->
                AutomationConflict(
                    id = "sched_${other.id}",
                    title = "Schedule Time Collision",
                    detail = "\"${other.workflowName}\" is already scheduled within 1 minute of this task.",
                    resolution = "Shift the trigger time or disable the overlapping schedule.",
                    severity = ConflictSeverity.WARNING
                )
            }
    }
}
