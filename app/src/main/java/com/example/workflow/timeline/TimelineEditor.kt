package com.example.workflow.timeline

import com.example.workflow.model.BlockType
import com.example.workflow.model.PortDataType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowNode
import java.util.UUID

data class TimelineEntry(
    val nodeId: String,
    val label: String,
    val type: BlockType,
    val delayMs: Long,
    val estimatedDurationMs: Long
)

/**
 * Phase 4 Feature 8 — Synchronized Timeline Editor projection with Undo/Redo.
 * Projects a workflow graph linearly, supports reorder/delay-edit/duplicate/delete,
 * and rewrites sequential flow connections cleanly back to the WorkflowDefinition.
 */
class TimelineEditor(initialWorkflow: WorkflowDefinition) {
    private val undoStack = ArrayDeque<WorkflowDefinition>()
    private val redoStack = ArrayDeque<WorkflowDefinition>()
    private var currentWorkflow: WorkflowDefinition = initialWorkflow

    fun workflow(): WorkflowDefinition = currentWorkflow
    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun load(workflow: WorkflowDefinition) {
        undoStack.clear()
        redoStack.clear()
        currentWorkflow = workflow
    }

    fun entries(): List<TimelineEntry> {
        val nodeMap = currentWorkflow.nodes.associateBy { it.id }
        val start = currentWorkflow.nodes.firstOrNull { it.type == BlockType.START }
        val ordered = mutableListOf<WorkflowNode>()
        val visited = mutableSetOf<String>()

        var cursor = start
        while (cursor != null && cursor.id !in visited) {
            visited.add(cursor.id)
            ordered.add(cursor)
            val nextEdge = currentWorkflow.connections.firstOrNull { it.fromNodeId == cursor!!.id }
            cursor = nextEdge?.let { nodeMap[it.toNodeId] }
        }
        // Include any unlinked nodes at the end so nothing is hidden
        currentWorkflow.nodes.forEach { if (it.id !in visited) ordered.add(it) }

        return ordered.map { n ->
            val delayMs = when (n.type) {
                BlockType.WAIT, BlockType.DELAY -> n.params["ms"]?.toLongOrNull() ?: 300L
                else -> n.params["gapMs"]?.toLongOrNull() ?: n.params["delayMs"]?.toLongOrNull() ?: 0L
            }
            val estDur = when (n.type) {
                BlockType.CLICK, BlockType.RECORDED_TAP -> n.params["holdMs"]?.toLongOrNull() ?: 60L
                BlockType.DOUBLE_TAP -> 180L
                BlockType.LONG_PRESS -> n.params["holdMs"]?.toLongOrNull() ?: 650L
                BlockType.SWIPE, BlockType.RECORDED_SWIPE -> n.params["durationMs"]?.toLongOrNull() ?: 350L
                BlockType.WAIT, BlockType.DELAY -> delayMs
                else -> 15L
            }
            TimelineEntry(
                nodeId = n.id,
                label = n.label,
                type = n.type,
                delayMs = delayMs,
                estimatedDurationMs = estDur
            )
        }
    }

    fun totalEstimatedDurationMs(): Long = entries().sumOf { it.estimatedDurationMs }

    fun reorder(fromIndex: Int, toIndex: Int): WorkflowDefinition {
        val list = entries().map { it.nodeId }.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return currentWorkflow
        val nodeMap = currentWorkflow.nodes.associateBy { it.id }
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        return commitLinearGraph(list.mapNotNull { nodeMap[it] })
    }

    fun updateDelay(nodeId: String, newDelayMs: Long): WorkflowDefinition {
        val safeMs = newDelayMs.coerceIn(0L, 60_000L)
        return mutate { wf ->
            wf.copy(
                nodes = wf.nodes.map { n ->
                    if (n.id == nodeId) {
                        val key = if (n.type == BlockType.WAIT || n.type == BlockType.DELAY) "ms" else "delayMs"
                        val nextParams = n.params.toMutableMap().apply { put(key, safeMs.toString()) }
                        val nextLabel = if (n.type == BlockType.WAIT || n.type == BlockType.DELAY) "Wait ${safeMs}ms" else n.label
                        n.copy(label = nextLabel, params = nextParams)
                    } else n
                }
            )
        }
    }

    fun duplicate(nodeId: String): WorkflowDefinition {
        val list = entries().map { it.nodeId }.toMutableList()
        val idx = list.indexOf(nodeId)
        val nodeMap = currentWorkflow.nodes.associateBy { it.id }
        val orig = nodeMap[nodeId] ?: return currentWorkflow
        if (orig.type == BlockType.START || orig.type == BlockType.END) return currentWorkflow
        val copy = orig.copy(
            id = "n_${UUID.randomUUID().toString().take(8)}",
            label = "${orig.label} (Copy)",
            x = orig.x + 80f,
            y = orig.y + 80f
        )
        val orderedNodes = list.mapNotNull { nodeMap[it] }.toMutableList()
        orderedNodes.add((idx + 1).coerceIn(0, orderedNodes.size), copy)
        return commitLinearGraph(orderedNodes)
    }

    fun delete(nodeId: String): WorkflowDefinition {
        val node = currentWorkflow.nodes.firstOrNull { it.id == nodeId } ?: return currentWorkflow
        if (node.type == BlockType.START || node.type == BlockType.END) return currentWorkflow
        val orderedNodes = entries().mapNotNull { e ->
            if (e.nodeId == nodeId) null else currentWorkflow.nodes.firstOrNull { it.id == e.nodeId }
        }
        return commitLinearGraph(orderedNodes)
    }

    fun undo(): WorkflowDefinition {
        if (undoStack.isEmpty()) return currentWorkflow
        redoStack.addLast(currentWorkflow)
        currentWorkflow = undoStack.removeLast()
        return currentWorkflow
    }

    fun redo(): WorkflowDefinition {
        if (redoStack.isEmpty()) return currentWorkflow
        undoStack.addLast(currentWorkflow)
        currentWorkflow = redoStack.removeLast()
        return currentWorkflow
    }

    private fun commitLinearGraph(ordered: List<WorkflowNode>): WorkflowDefinition {
        val reconnections = mutableListOf<WorkflowConnection>()
        for (i in 0 until ordered.lastIndex) {
            val from = ordered[i]
            val to = ordered[i + 1]
            val outPort = from.outputPorts.firstOrNull()?.id ?: "out_flow"
            val inPort = to.inputPorts.firstOrNull()?.id ?: "in_flow"
            reconnections.add(
                WorkflowConnection(
                    id = "tl_${i}_${from.id.take(4)}",
                    fromNodeId = from.id,
                    fromPortId = outPort,
                    toNodeId = to.id,
                    toPortId = inPort,
                    dataType = PortDataType.FLOW
                )
            )
        }
        return mutate { wf ->
            wf.copy(nodes = ordered, connections = reconnections)
        }
    }

    private fun mutate(transform: (WorkflowDefinition) -> WorkflowDefinition): WorkflowDefinition {
        val next = transform(currentWorkflow)
        if (next != currentWorkflow) {
            undoStack.addLast(currentWorkflow)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
            currentWorkflow = next
        }
        return currentWorkflow
    }
}
