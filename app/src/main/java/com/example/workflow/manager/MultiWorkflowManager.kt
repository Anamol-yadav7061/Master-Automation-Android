package com.example.workflow.manager

import com.example.workflow.model.BlockType
import com.example.workflow.model.WorkflowDefinition

enum class ManagedWorkflowStatus(val label: String) {
    IDLE("Idle"),
    RUNNING("Running"),
    PAUSED("Paused"),
    QUEUED("Queued"),
    ERROR("Error")
}

data class ManagedWorkflowEntry(
    val workflow: WorkflowDefinition,
    val status: ManagedWorkflowStatus = ManagedWorkflowStatus.IDLE,
    val tags: List<String> = emptyList(),
    val lastRunAt: Long = 0L
)

data class MultiWorkflowConflict(
    val workflowA: String,
    val workflowB: String,
    val reason: String
)

/**
 * Phase 5 Feature 13 — Multi-Workflow Manager with categories, favorites, search, tags,
 * duplicate-execution prevention, and conflict detection.
 */
object MultiWorkflowManager {

    fun filter(
        entries: List<ManagedWorkflowEntry>,
        query: String = "",
        category: String = "All",
        favoritesOnly: Boolean = false,
        tag: String = ""
    ): List<ManagedWorkflowEntry> {
        val q = query.trim().lowercase()
        val t = tag.trim().lowercase()
        return entries.filter { e ->
            if (favoritesOnly && !e.workflow.isFavorite) return@filter false
            if (category != "All" && !e.workflow.category.equals(category, ignoreCase = true)) return@filter false
            if (t.isNotEmpty() && e.tags.none { it.equals(t, ignoreCase = true) }) return@filter false
            if (q.isNotEmpty()) {
                val hay = "${e.workflow.name} ${e.workflow.description} ${e.workflow.category} ${e.tags.joinToString(" ")}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }.sortedWith(
            compareByDescending<ManagedWorkflowEntry> { it.workflow.isFavorite }
                .thenByDescending { it.lastRunAt }
                .thenBy { it.workflow.name.lowercase() }
        )
    }

    fun categories(entries: List<ManagedWorkflowEntry>): List<String> =
        listOf("All") + entries.map { it.workflow.category }.distinct().sorted()

    fun extractTags(workflow: WorkflowDefinition): List<String> {
        val tags = mutableSetOf<String>()
        if (workflow.isFavorite) tags.add("favorite")
        if (workflow.nodes.any { it.type == BlockType.SWIPE || it.type == BlockType.RECORDED_SWIPE }) tags.add("swipe")
        if (workflow.nodes.any { it.type == BlockType.CLICK || it.type == BlockType.RECORDED_TAP }) tags.add("click")
        if (workflow.nodes.any { it.type == BlockType.IF }) tags.add("smart-if")
        if (workflow.nodes.any { it.type == BlockType.FOR_LOOP || it.type == BlockType.WHILE_LOOP || it.type == BlockType.REPEAT }) tags.add("loop")
        if (workflow.nodes.any { it.type == BlockType.CUSTOM_BLOCK }) tags.add("component")
        return tags.toList().sorted()
    }

    /**
     * Prevents duplicate execution or simultaneous gesture-dispatching workflows.
     */
    fun detectStartConflict(
        candidate: WorkflowDefinition,
        runningWorkflows: List<WorkflowDefinition>,
        maxConcurrent: Int = 1
    ): MultiWorkflowConflict? {
        if (runningWorkflows.any { it.id == candidate.id && candidate.id > 0L }) {
            return MultiWorkflowConflict(
                workflowA = candidate.name,
                workflowB = candidate.name,
                reason = "Duplicate execution blocked: \"${candidate.name}\" is already running."
            )
        }
        val candidateDispatchesGestures = candidate.nodes.any {
            it.type in setOf(BlockType.CLICK, BlockType.DOUBLE_TAP, BlockType.LONG_PRESS, BlockType.MULTI_CLICK, BlockType.SWIPE, BlockType.RECORDED_TAP, BlockType.RECORDED_SWIPE)
        }
        if (runningWorkflows.size >= maxConcurrent) {
            val active = runningWorkflows.first()
            return MultiWorkflowConflict(
                workflowA = active.name,
                workflowB = candidate.name,
                reason = if (candidateDispatchesGestures)
                    "Concurrent gesture limit reached ($maxConcurrent). \"${active.name}\" is already controlling touch input."
                else
                    "Concurrent workflow limit reached ($maxConcurrent)."
            )
        }
        return null
    }
}
