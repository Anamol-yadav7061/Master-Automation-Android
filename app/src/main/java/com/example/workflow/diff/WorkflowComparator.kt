package com.example.workflow.diff

import com.example.workflow.model.BlockType
import com.example.workflow.model.WorkflowDefinition

data class ParameterChange(
    val nodeLabel: String,
    val paramKey: String,
    val oldValue: String,
    val newValue: String
)

data class WorkflowDiffReport(
    val leftTitle: String,
    val rightTitle: String,
    val addedActions: List<String> = emptyList(),
    val removedActions: List<String> = emptyList(),
    val modifiedParameters: List<ParameterChange> = emptyList(),
    val changedConditions: List<String> = emptyList(),
    val changedVariables: List<String> = emptyList(),
    val executionOrderChanged: Boolean = false,
    val leftOrder: List<String> = emptyList(),
    val rightOrder: List<String> = emptyList()
) {
    val hasChanges: Boolean
        get() = addedActions.isNotEmpty() ||
            removedActions.isNotEmpty() ||
            modifiedParameters.isNotEmpty() ||
            changedConditions.isNotEmpty() ||
            changedVariables.isNotEmpty() ||
            executionOrderChanged
}

/**
 * Phase 4 Feature 11 — Compares two workflow versions and reports structural differences.
 */
object WorkflowComparator {

    fun compare(
        base: WorkflowDefinition,
        target: WorkflowDefinition,
        baseTitle: String = "v${base.version}",
        targetTitle: String = "v${target.version}"
    ): WorkflowDiffReport {
        val baseNodes = base.nodes.associateBy { it.id }
        val targetNodes = target.nodes.associateBy { it.id }

        val added = target.nodes.filter { it.id !in baseNodes }.map { "${it.label} (${it.type.label})" }
        val removed = base.nodes.filter { it.id !in targetNodes }.map { "${it.label} (${it.type.label})" }

        val paramChanges = mutableListOf<ParameterChange>()
        val condChanges = mutableListOf<String>()

        baseNodes.forEach { (id, bNode) ->
            val tNode = targetNodes[id] ?: return@forEach
            val allKeys = (bNode.params.keys + tNode.params.keys).sorted()
            for (k in allKeys) {
                val bv = bNode.params[k].orEmpty()
                val tv = tNode.params[k].orEmpty()
                if (bv != tv) {
                    paramChanges.add(ParameterChange(tNode.label, k, bv.ifBlank { "<empty>" }, tv.ifBlank { "<empty>" }))
                    if (bNode.type == BlockType.IF || bNode.type == BlockType.WHILE_LOOP || bNode.type == BlockType.SWITCH) {
                        condChanges.add("${tNode.label} [$k]: \"$bv\" → \"$tv\"")
                    }
                }
            }
        }

        // Variables diff
        val baseVars = base.localVariables.associateBy { it.name }
        val targetVars = target.localVariables.associateBy { it.name }
        val varChanges = mutableListOf<String>()
        targetVars.forEach { (name, tv) ->
            val bv = baseVars[name]
            if (bv == null) varChanges.add("Added variable $name = ${tv.value} (${tv.type.label})")
            else if (bv.value != tv.value || bv.type != tv.type) {
                varChanges.add("Changed $name: ${bv.value} (${bv.type.label}) → ${tv.value} (${tv.type.label})")
            }
        }
        baseVars.keys.filter { it !in targetVars }.forEach { name ->
            varChanges.add("Removed variable $name")
        }

        // Execution order diff following connections
        val leftOrder = traceOrder(base)
        val rightOrder = traceOrder(target)
        val orderChanged = leftOrder != rightOrder

        return WorkflowDiffReport(
            leftTitle = baseTitle,
            rightTitle = targetTitle,
            addedActions = added,
            removedActions = removed,
            modifiedParameters = paramChanges,
            changedConditions = condChanges,
            changedVariables = varChanges,
            executionOrderChanged = orderChanged,
            leftOrder = leftOrder,
            rightOrder = rightOrder
        )
    }

    private fun traceOrder(wf: WorkflowDefinition): List<String> {
        val map = wf.nodes.associateBy { it.id }
        val start = wf.nodes.firstOrNull { it.type == BlockType.START } ?: return wf.nodes.map { it.label }
        val order = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        var curr: com.example.workflow.model.WorkflowNode? = start
        while (curr != null && curr.id !in seen) {
            seen.add(curr.id)
            order.add(curr.label)
            val edge = wf.connections.firstOrNull { it.fromNodeId == curr!!.id }
            curr = edge?.let { map[it.toNodeId] }
        }
        return order
    }
}
