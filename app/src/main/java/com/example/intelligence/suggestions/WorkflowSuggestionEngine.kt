package com.example.intelligence.suggestions

import com.example.workflow.engine.WorkflowValidator
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition

enum class SuggestionKind(val label: String) {
    REPEATED_ACTIONS("Repeated Actions"),
    MISSING_ERROR_HANDLING("Missing Error Handling"),
    MISSING_STOP_CONDITION("Missing Stop Condition"),
    EXCESSIVE_REPETITION("Excessive Repetition"),
    INVALID_DEPENDENCY("Invalid Dependency"),
    REUSABLE_COMPONENT("Reusable Component")
}

data class WorkflowSuggestion(
    val id: String,
    val kind: SuggestionKind,
    val severity: String,
    val title: String,
    val detail: String,
    val nodeIds: List<String> = emptyList()
)

/**
 * Local, offline, optional workflow optimization analyzer (Phase 4 Feature 6).
 * Never mutates workflows automatically.
 */
object WorkflowSuggestionEngine {

    fun analyze(
        workflow: WorkflowDefinition,
        allWorkflows: Map<Long, WorkflowDefinition> = emptyMap(),
        allCustomBlocks: Map<Long, CustomBlockDefinition> = emptyMap()
    ): List<WorkflowSuggestion> {
        val out = mutableListOf<WorkflowSuggestion>()

        // 1. Repeated action sequences (3+ identical consecutive block types)
        val nonFrame = workflow.nodes.filter { it.type != BlockType.START && it.type != BlockType.END }
        var runCount = 1
        for (i in 1 until nonFrame.size) {
            if (nonFrame[i].type == nonFrame[i - 1].type) {
                runCount++
                if (runCount == 3) {
                    out.add(
                        WorkflowSuggestion(
                            id = "rep_${nonFrame[i].id}",
                            kind = SuggestionKind.REPEATED_ACTIONS,
                            severity = "INFO",
                            title = "Repeated ${nonFrame[i].type.label} blocks",
                            detail = "3+ consecutive ${nonFrame[i].type.label} blocks can be grouped into a Repeat loop or Custom Block.",
                            nodeIds = listOf(nonFrame[i - 2].id, nonFrame[i - 1].id, nonFrame[i].id)
                        )
                    )
                }
            } else {
                runCount = 1
            }
        }

        // 2. Missing error handling on workflows with external/action nodes
        val hasAction = workflow.nodes.any { it.type in setOf(BlockType.CLICK, BlockType.SWIPE, BlockType.SUBWORKFLOW, BlockType.CUSTOM_BLOCK) }
        val hasErrorHandler = workflow.nodes.any { it.type == BlockType.ERROR_HANDLER || it.type == BlockType.PERMISSION_CHECK }
        if (hasAction && !hasErrorHandler && workflow.nodes.size >= 4) {
            out.add(
                WorkflowSuggestion(
                    id = "err_missing",
                    kind = SuggestionKind.MISSING_ERROR_HANDLING,
                    severity = "WARNING",
                    title = "No Permission Check or Error Handler",
                    detail = "Add a Permission Check before action nodes or an Error Handler branch for safer recovery."
                )
            )
        }

        // 3. Missing stop condition (loops or no END/STOP)
        val hasEnd = workflow.nodes.any { it.type == BlockType.END || it.type == BlockType.STOP || it.type == BlockType.STOP_AUTOMATION }
        if (!hasEnd) {
            out.add(
                WorkflowSuggestion(
                    id = "stop_missing",
                    kind = SuggestionKind.MISSING_STOP_CONDITION,
                    severity = "WARNING",
                    title = "Missing explicit End/Stop block",
                    detail = "Add an End or Stop Automation block so execution terminates cleanly."
                )
            )
        }
        workflow.nodes.filter { it.type == BlockType.WHILE_LOOP }.forEach { loop ->
            val hasLimit = workflow.nodes.any { it.type == BlockType.EXECUTION_LIMIT }
            if (!hasLimit) {
                out.add(
                    WorkflowSuggestion(
                        id = "while_${loop.id}",
                        kind = SuggestionKind.MISSING_STOP_CONDITION,
                        severity = "WARNING",
                        title = "While Loop lacks Execution Limit block",
                        detail = "Loop \"${loop.label}\" relies only on global safety limits. Add an Execution Limit block.",
                        nodeIds = listOf(loop.id)
                    )
                )
            }
        }

        // 4. Excessive repetition
        workflow.nodes.forEach { node ->
            val count = (node.params["count"] ?: node.params["iterations"])?.toIntOrNull() ?: 0
            if (count > 200) {
                out.add(
                    WorkflowSuggestion(
                        id = "excess_${node.id}",
                        kind = SuggestionKind.EXCESSIVE_REPETITION,
                        severity = "WARNING",
                        title = "High repetition count ($count)",
                        detail = "Block \"${node.label}\" repeats $count times. Verify battery, cooldown, and safety limits.",
                        nodeIds = listOf(node.id)
                    )
                )
            }
        }

        // 5. Invalid dependencies
        val valReport = WorkflowValidator.validate(workflow, allWorkflows = allWorkflows, allCustomBlocks = allCustomBlocks)
        valReport.issues.filter { it.message.contains("missing", ignoreCase = true) || it.message.contains("not found", ignoreCase = true) || it.message.contains("cycle", ignoreCase = true) }
            .forEachIndexed { idx, issue ->
                out.add(
                    WorkflowSuggestion(
                        id = "dep_$idx",
                        kind = SuggestionKind.INVALID_DEPENDENCY,
                        severity = "ERROR",
                        title = "Dependency issue detected",
                        detail = issue.message,
                        nodeIds = listOfNotNull(issue.nodeId)
                    )
                )
            }

        // 6. Reusable component opportunities
        if (workflow.nodes.size >= 6 && workflow.nodes.none { it.type == BlockType.CUSTOM_BLOCK }) {
            out.add(
                WorkflowSuggestion(
                    id = "reusable_opp",
                    kind = SuggestionKind.REUSABLE_COMPONENT,
                    severity = "INFO",
                    title = "Reusable component opportunity",
                    detail = "This workflow has ${workflow.nodes.size} blocks. Extract repeated sub-flows into a Custom Block library component."
                )
            )
        }

        return out
    }
}
