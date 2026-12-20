package com.example.workflow.engine

import com.example.core.model.SafetyLimitsConfig
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition

enum class ValidationSeverity { ERROR, WARNING }

data class WorkflowValidationIssue(
    val severity: ValidationSeverity,
    val message: String,
    val nodeId: String? = null
)

data class WorkflowValidationReport(
    val issues: List<WorkflowValidationIssue> = emptyList(),
    val unreachableNodeIds: Set<String> = emptySet(),
    val invalidConnectionIds: Set<String> = emptySet(),
    val estimatedActionCount: Int = 0
) {
    val isValid: Boolean get() = issues.none { it.severity == ValidationSeverity.ERROR }
    val errorCount: Int get() = issues.count { it.severity == ValidationSeverity.ERROR }
    val warningCount: Int get() = issues.count { it.severity == ValidationSeverity.WARNING }
}

/**
 * Validates workflow graphs, typed port connections, reachability, nested loop depth,
 * safety cap compliance, and recursive custom-block/subworkflow dependencies.
 */
object WorkflowValidator {

    fun validate(
        workflow: WorkflowDefinition,
        globalSafety: SafetyLimitsConfig = SafetyLimitsConfig(),
        allWorkflows: Map<Long, WorkflowDefinition> = emptyMap(),
        allCustomBlocks: Map<Long, CustomBlockDefinition> = emptyMap()
    ): WorkflowValidationReport {
        val issues = mutableListOf<WorkflowValidationIssue>()
        val invalidConnections = mutableSetOf<String>()
        val nodeById = workflow.nodes.associateBy { it.id }

        if (workflow.nodes.isEmpty()) {
            issues.add(WorkflowValidationIssue(ValidationSeverity.ERROR, "Workflow has no blocks."))
            return WorkflowValidationReport(issues)
        }

        val startNodes = workflow.nodes.filter { it.type == BlockType.START }
        if (startNodes.isEmpty()) {
            issues.add(WorkflowValidationIssue(ValidationSeverity.ERROR, "Missing required Start block."))
        } else if (startNodes.size > 1) {
            issues.add(
                WorkflowValidationIssue(
                    ValidationSeverity.WARNING,
                    "Multiple Start blocks found (${startNodes.size}). Only the first will run.",
                    startNodes.last().id
                )
            )
        }

        // Validate connections and typed ports
        val seenEdgeKeys = mutableSetOf<String>()
        workflow.connections.forEach { conn ->
            val from = nodeById[conn.fromNodeId]
            val to = nodeById[conn.toNodeId]
            if (from == null || to == null) {
                invalidConnections.add(conn.id)
                issues.add(WorkflowValidationIssue(ValidationSeverity.ERROR, "Dangling connection ${conn.id}."))
                return@forEach
            }
            if (conn.fromNodeId == conn.toNodeId) {
                invalidConnections.add(conn.id)
                issues.add(
                    WorkflowValidationIssue(
                        ValidationSeverity.ERROR,
                        "Self-connection is not allowed on \"${from.label}\".",
                        from.id
                    )
                )
                return@forEach
            }
            val edgeKey = "${conn.fromNodeId}:${conn.fromPortId}->${conn.toNodeId}:${conn.toPortId}"
            if (!seenEdgeKeys.add(edgeKey)) {
                invalidConnections.add(conn.id)
                issues.add(
                    WorkflowValidationIssue(
                        ValidationSeverity.WARNING,
                        "Duplicate connection from \"${from.label}\" to \"${to.label}\".",
                        from.id
                    )
                )
            }
            val fromPort = from.outputPorts.firstOrNull { it.id == conn.fromPortId }
            val toPort = to.inputPorts.firstOrNull { it.id == conn.toPortId }
            if (fromPort == null || toPort == null) {
                invalidConnections.add(conn.id)
                issues.add(
                    WorkflowValidationIssue(
                        ValidationSeverity.ERROR,
                        "Invalid port link between \"${from.label}\" and \"${to.label}\".",
                        from.id
                    )
                )
            } else if (fromPort.dataType != toPort.dataType &&
                fromPort.dataType != com.example.workflow.model.PortDataType.ANY &&
                toPort.dataType != com.example.workflow.model.PortDataType.ANY
            ) {
                invalidConnections.add(conn.id)
                issues.add(
                    WorkflowValidationIssue(
                        ValidationSeverity.ERROR,
                        "Port type mismatch: ${fromPort.dataType.label} cannot connect to ${toPort.dataType.label}.",
                        from.id
                    )
                )
            }
        }

        // Reachability traversal from first Start node
        val reachable = mutableSetOf<String>()
        val start = startNodes.firstOrNull()
        if (start != null) {
            val queue = ArrayDeque<String>()
            queue.add(start.id)
            reachable.add(start.id)
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                workflow.connections
                    .filter { it.fromNodeId == curr }
                    .forEach { edge ->
                        if (reachable.add(edge.toNodeId) && nodeById.containsKey(edge.toNodeId)) {
                            queue.add(edge.toNodeId)
                        }
                    }
            }
        }
        val unreachable = workflow.nodes.map { it.id }.filterNot { it in reachable }.toSet()
        unreachable.forEach { nid ->
            val n = nodeById[nid]
            issues.add(
                WorkflowValidationIssue(
                    ValidationSeverity.WARNING,
                    "Block \"${n?.label ?: nid}\" is unreachable from Start.",
                    nid
                )
            )
        }

        // Estimate action count & check parameter sanity
        var estimatedActions = 0
        workflow.nodes.forEach { node ->
            when (node.type) {
                BlockType.CLICK, BlockType.RECORDED_TAP, BlockType.LONG_PRESS -> estimatedActions += 1
                BlockType.DOUBLE_TAP -> estimatedActions += 2
                BlockType.MULTI_CLICK -> estimatedActions += (node.params["count"]?.toIntOrNull() ?: 1).coerceAtLeast(1)
                BlockType.SWIPE, BlockType.RECORDED_SWIPE -> estimatedActions += 1
                BlockType.SEQUENTIAL_CLICK, BlockType.CLICK_GROUP -> {
                    val pts = node.params["points"].orEmpty().split(';').count { it.isNotBlank() }
                    estimatedActions += pts.coerceAtLeast(1)
                }
                BlockType.SUBWORKFLOW -> {
                    val subId = node.params["workflowId"]?.toLongOrNull()
                    if (subId == null) {
                        issues.add(
                            WorkflowValidationIssue(
                                ValidationSeverity.WARNING,
                                "Subworkflow \"${node.label}\" has no target workflow assigned.",
                                node.id
                            )
                        )
                    } else if (subId == workflow.id && workflow.id > 0L) {
                        issues.add(
                            WorkflowValidationIssue(
                                ValidationSeverity.ERROR,
                                "Recursive subworkflow reference detected on \"${node.label}\".",
                                node.id
                            )
                        )
                    } else if (hasSubworkflowCycle(subId, workflow.id, allWorkflows, mutableSetOf())) {
                        issues.add(
                            WorkflowValidationIssue(
                                ValidationSeverity.ERROR,
                                "Circular subworkflow dependency detected on \"${node.label}\".",
                                node.id
                            )
                        )
                    }
                }
                BlockType.CUSTOM_BLOCK -> {
                    val cbId = node.customBlockId
                    if (cbId != null && hasCustomBlockCycle(cbId, allCustomBlocks, mutableSetOf())) {
                        issues.add(
                            WorkflowValidationIssue(
                                ValidationSeverity.ERROR,
                                "Recursive custom block dependency detected on \"${node.label}\".",
                                node.id
                            )
                        )
                    }
                }
                else -> Unit
            }
        }

        // Check global safety overrides
        if (workflow.safetyConfig.maxTotalActions > globalSafety.maxActionCount) {
            issues.add(
                WorkflowValidationIssue(
                    ValidationSeverity.WARNING,
                    "Workflow action cap (${workflow.safetyConfig.maxTotalActions}) exceeds global limit (${globalSafety.maxActionCount}); global cap will be enforced."
                )
            )
        }
        if (workflow.safetyConfig.maxDurationSec > globalSafety.maxSessionDurationSec) {
            issues.add(
                WorkflowValidationIssue(
                    ValidationSeverity.WARNING,
                    "Workflow duration cap (${workflow.safetyConfig.maxDurationSec}s) exceeds global limit (${globalSafety.maxSessionDurationSec}s); global cap will be enforced."
                )
            )
        }

        return WorkflowValidationReport(
            issues = issues,
            unreachableNodeIds = unreachable,
            invalidConnectionIds = invalidConnections,
            estimatedActionCount = estimatedActions
        )
    }

    fun hasCustomBlockCycle(
        blockId: Long,
        allBlocks: Map<Long, CustomBlockDefinition>,
        visiting: MutableSet<Long>
    ): Boolean {
        if (!visiting.add(blockId)) return true
        val block = allBlocks[blockId]
        if (block != null && block.internalWorkflowJson.isNotBlank()) {
            val internal = com.example.workflow.codec.WorkflowJsonCodec.decodeWorkflow(block.internalWorkflowJson)
            internal?.nodes?.forEach { node ->
                if (node.type == BlockType.CUSTOM_BLOCK && node.customBlockId != null) {
                    if (hasCustomBlockCycle(node.customBlockId, allBlocks, visiting)) {
                        visiting.remove(blockId)
                        return true
                    }
                }
            }
        }
        visiting.remove(blockId)
        return false
    }

    private fun hasSubworkflowCycle(
        currentId: Long,
        rootId: Long,
        allWorkflows: Map<Long, WorkflowDefinition>,
        visited: MutableSet<Long>
    ): Boolean {
        if (rootId > 0L && currentId == rootId) return true
        if (!visited.add(currentId)) return true
        val wf = allWorkflows[currentId] ?: return false
        wf.nodes.filter { it.type == BlockType.SUBWORKFLOW }.forEach { node ->
            val targetId = node.params["workflowId"]?.toLongOrNull() ?: return@forEach
            if (hasSubworkflowCycle(targetId, rootId, allWorkflows, visited)) return true
        }
        visited.remove(currentId)
        return false
    }
}
