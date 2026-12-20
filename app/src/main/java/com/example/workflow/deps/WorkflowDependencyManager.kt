package com.example.workflow.deps

import android.os.Build
import com.example.domain.model.PermissionSnapshot
import com.example.integration.AutomationMode
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.workflow.engine.ValidationSeverity
import com.example.workflow.engine.WorkflowValidator
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVariable

enum class DependencyStatus(val label: String) {
    READY("Ready"),
    WARNING("Warning"),
    MISSING("Missing")
}

data class DependencyCheckItem(
    val category: String,
    val name: String,
    val status: DependencyStatus,
    val detail: String
)

data class WorkflowDependencyReport(
    val workflowName: String,
    val items: List<DependencyCheckItem>,
    val canExecuteSafely: Boolean
) {
    val missingCount: Int get() = items.count { it.status == DependencyStatus.MISSING }
    val warningCount: Int get() = items.count { it.status == DependencyStatus.WARNING }
}

/**
 * Phase 4 Feature 12 — Pre-execution Workflow Dependency Manager.
 * Audits permissions, variables, custom blocks, subworkflows, engines, API compatibility,
 * missing resources, and invalid connections before execution.
 */
object WorkflowDependencyManager {

    private val VAR_REF_REGEX = Regex("\\{\\{\\s*([a-zA-Z_][a-zA-Z0-9_]*)\\s*\\}\\}")

    fun inspect(
        workflow: WorkflowDefinition,
        permissions: PermissionSnapshot,
        globalVariables: List<WorkflowVariable>,
        allWorkflows: Map<Long, WorkflowDefinition>,
        allCustomBlocks: Map<Long, CustomBlockDefinition>,
        activeMode: AutomationMode,
        shizuku: ShizukuSnapshot,
        root: RootSnapshot,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): WorkflowDependencyReport {
        val items = mutableListOf<DependencyCheckItem>()

        // 1. Permissions
        val needsGesture = workflow.nodes.any {
            it.type in setOf(BlockType.CLICK, BlockType.DOUBLE_TAP, BlockType.LONG_PRESS, BlockType.MULTI_CLICK, BlockType.SWIPE, BlockType.RECORDED_TAP, BlockType.RECORDED_SWIPE)
        }
        if (needsGesture) {
            items.add(
                DependencyCheckItem(
                    category = "Permission",
                    name = "Accessibility Service",
                    status = if (permissions.canExecuteGestures) DependencyStatus.READY else DependencyStatus.MISSING,
                    detail = if (permissions.canExecuteGestures) "Connected and ready." else "Required for real touch gestures."
                )
            )
        }

        // 2. Automation Engine Mode
        when (activeMode) {
            AutomationMode.STANDARD -> items.add(
                DependencyCheckItem("Engine", "Standard Mode", DependencyStatus.READY, "Uses Android AccessibilityService.")
            )
            AutomationMode.SHIZUKU -> items.add(
                DependencyCheckItem(
                    "Engine", "Shizuku Mode",
                    if (shizuku.isAuthorized && shizuku.isServiceRunning) DependencyStatus.READY else DependencyStatus.WARNING,
                    "Status: ${shizuku.status.label}. Never escalates silently."
                )
            )
            AutomationMode.ROOT -> items.add(
                DependencyCheckItem(
                    "Engine", "Root Mode",
                    if (root.isAuthorized) DependencyStatus.READY else DependencyStatus.WARNING,
                    "Status: ${root.status.label}. Requires explicit authorization."
                )
            )
        }

        // 3. Variables referenced via {{name}} or SET/GET nodes
        val declaredVars = (globalVariables + workflow.localVariables).map { it.name }.toSet() +
            workflow.nodes.filter { it.type == BlockType.CREATE_VARIABLE || it.type == BlockType.SET_VARIABLE }
                .mapNotNull { it.params["name"]?.trim()?.takeIf(String::isNotEmpty) }.toSet()

        val referencedVars = mutableSetOf<String>()
        workflow.nodes.forEach { node ->
            node.params.values.forEach { v ->
                VAR_REF_REGEX.findAll(v).forEach { referencedVars.add(it.groupValues[1]) }
            }
            if (node.type in setOf(BlockType.GET_VARIABLE, BlockType.INCREMENT, BlockType.DECREMENT)) {
                node.params["name"]?.trim()?.takeIf(String::isNotEmpty)?.let { referencedVars.add(it) }
            }
        }
        referencedVars.forEach { vName ->
            items.add(
                DependencyCheckItem(
                    category = "Variable",
                    name = vName,
                    status = if (vName in declaredVars) DependencyStatus.READY else DependencyStatus.WARNING,
                    detail = if (vName in declaredVars) "Declared." else "Referenced but not declared globally or locally."
                )
            )
        }

        // 4. Custom Blocks
        workflow.nodes.filter { it.type == BlockType.CUSTOM_BLOCK }.forEach { node ->
            val cb = node.customBlockId?.let { allCustomBlocks[it] }
            items.add(
                DependencyCheckItem(
                    category = "Custom Block",
                    name = node.label,
                    status = if (cb != null) DependencyStatus.READY else DependencyStatus.MISSING,
                    detail = if (cb != null) "Linked component v${cb.version}." else "Missing custom block ID ${node.customBlockId}."
                )
            )
        }

        // 5. Subworkflows
        workflow.nodes.filter { it.type == BlockType.SUBWORKFLOW }.forEach { node ->
            val subId = node.params["workflowId"]?.toLongOrNull()
            val sub = subId?.let { allWorkflows[it] }
            items.add(
                DependencyCheckItem(
                    category = "Subworkflow",
                    name = node.label,
                    status = if (sub != null) DependencyStatus.READY else DependencyStatus.MISSING,
                    detail = if (sub != null) "Linked \"${sub.name}\"." else "Target subworkflow ID $subId not found."
                )
            )
        }

        // 6. Android Compatibility
        val apiStatus = if (sdkInt >= 29) DependencyStatus.READY else DependencyStatus.WARNING
        items.add(
            DependencyCheckItem(
                category = "Compatibility",
                name = "Android API $sdkInt",
                status = apiStatus,
                detail = if (sdkInt >= 29) "Fully supported (Android 10+)." else "Below recommended Android 10 (API 29) target."
            )
        )

        // 7. Graph validation & invalid connections
        val graphReport = WorkflowValidator.validate(workflow, allWorkflows = allWorkflows, allCustomBlocks = allCustomBlocks)
        if (graphReport.issues.isEmpty()) {
            items.add(DependencyCheckItem("Connections", "Workflow Graph", DependencyStatus.READY, "All connections valid."))
        } else {
            graphReport.issues.forEach { issue ->
                items.add(
                    DependencyCheckItem(
                        category = "Connections",
                        name = issue.nodeId ?: "Graph",
                        status = if (issue.severity == ValidationSeverity.ERROR) DependencyStatus.MISSING else DependencyStatus.WARNING,
                        detail = issue.message
                    )
                )
            }
        }

        val canRun = items.none { it.status == DependencyStatus.MISSING }
        return WorkflowDependencyReport(
            workflowName = workflow.name,
            items = items,
            canExecuteSafely = canRun
        )
    }
}
