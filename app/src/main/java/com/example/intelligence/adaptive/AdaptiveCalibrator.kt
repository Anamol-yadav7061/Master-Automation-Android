package com.example.intelligence.adaptive

import com.example.workflow.model.BlockType
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowNode

data class ScreenProfile(
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int = 440,
    val orientation: String = if (heightPx >= widthPx) "PORTRAIT" else "LANDSCAPE",
    val deviceModel: String = "Generic"
) {
    val isLandscape: Boolean get() = orientation.equals("LANDSCAPE", ignoreCase = true)
}

data class CalibrationAdjustment(
    val nodeId: String,
    val nodeLabel: String,
    val originalCoords: String,
    val adjustedCoords: String,
    val isSensitive: Boolean
)

data class RecalibrationPreview(
    val needsRecalibration: Boolean,
    val reason: String,
    val scaleX: Float,
    val scaleY: Float,
    val adjustments: List<CalibrationAdjustment>,
    val updatedWorkflow: WorkflowDefinition
) {
    val hasSensitiveChanges: Boolean get() = adjustments.any { it.isSensitive }
}

/**
 * Phase 4 Feature 5 (Adaptive Automation) + Phase 5 Feature 18 (Orientation-Aware Automation).
 * Detects screen-size/orientation changes and outdated coordinates, computes scaled previews,
 * and never silently modifies sensitive actions without user confirmation.
 */
object AdaptiveCalibrator {

    private val SENSITIVE_KEYWORDS = listOf("confirm", "pay", "delete", "send", "submit", "reset", "remove")

    fun detectDrift(saved: ScreenProfile, current: ScreenProfile): String? {
        if (saved.orientation != current.orientation) {
            return "Orientation changed from ${saved.orientation} to ${current.orientation}."
        }
        if (saved.widthPx != current.widthPx || saved.heightPx != current.heightPx) {
            return "Screen resolution changed from ${saved.widthPx}x${saved.heightPx} to ${current.widthPx}x${current.heightPx}."
        }
        if (saved.densityDpi != current.densityDpi) {
            return "Display density changed from ${saved.densityDpi}dpi to ${current.densityDpi}dpi."
        }
        return null
    }

    fun buildRecalibrationPreview(
        workflow: WorkflowDefinition,
        source: ScreenProfile,
        target: ScreenProfile
    ): RecalibrationPreview {
        val drift = detectDrift(source, target)
        if (drift == null && hasNoOutOfBoundsCoords(workflow, target)) {
            return RecalibrationPreview(
                needsRecalibration = false,
                reason = "Coordinates match current screen (${target.widthPx}x${target.heightPx}, ${target.orientation}).",
                scaleX = 1f,
                scaleY = 1f,
                adjustments = emptyList(),
                updatedWorkflow = workflow
            )
        }

        val sx = target.widthPx.toFloat() / source.widthPx.coerceAtLeast(1).toFloat()
        val sy = target.heightPx.toFloat() / source.heightPx.coerceAtLeast(1).toFloat()
        val adjustments = mutableListOf<CalibrationAdjustment>()

        val updatedNodes = workflow.nodes.map { node ->
            adjustNode(node, sx, sy, target, adjustments)
        }

        val reason = drift ?: "One or more coordinates fall outside ${target.widthPx}x${target.heightPx}."
        return RecalibrationPreview(
            needsRecalibration = adjustments.isNotEmpty() || drift != null,
            reason = reason,
            scaleX = sx,
            scaleY = sy,
            adjustments = adjustments,
            updatedWorkflow = workflow.copy(nodes = updatedNodes)
        )
    }

    private fun hasNoOutOfBoundsCoords(workflow: WorkflowDefinition, target: ScreenProfile): Boolean {
        return workflow.nodes.all { n ->
            val x = n.params["x"]?.toFloatOrNull() ?: 0f
            val y = n.params["y"]?.toFloatOrNull() ?: 0f
            val ex = n.params["endX"]?.toFloatOrNull() ?: 0f
            val ey = n.params["endY"]?.toFloatOrNull() ?: 0f
            x in 0f..target.widthPx.toFloat() &&
                y in 0f..target.heightPx.toFloat() &&
                ex in 0f..target.widthPx.toFloat() &&
                ey in 0f..target.heightPx.toFloat()
        }
    }

    private fun adjustNode(
        node: WorkflowNode,
        sx: Float,
        sy: Float,
        target: ScreenProfile,
        adjustments: MutableList<CalibrationAdjustment>
    ): WorkflowNode {
        val isCoordNode = node.type in setOf(
            BlockType.CLICK, BlockType.MULTI_CLICK, BlockType.DOUBLE_TAP,
            BlockType.LONG_PRESS, BlockType.RECORDED_TAP, BlockType.SWIPE,
            BlockType.RECORDED_SWIPE, BlockType.SWIPE_GROUP, BlockType.SET_XY,
            BlockType.SAVE_POSITION
        )
        if (!isCoordNode) return node

        val params = node.params.toMutableMap()
        val sensitive = node.type == BlockType.CONFIRM_ACTION ||
            SENSITIVE_KEYWORDS.any { node.label.contains(it, ignoreCase = true) }

        fun scaleCoord(key: String, factor: Float, maxVal: Int): Pair<String, String>? {
            val old = params[key]?.toFloatOrNull() ?: return null
            val next = (old * factor).toInt().coerceIn(0, maxVal)
            params[key] = next.toString()
            return old.toInt().toString() to next.toString()
        }

        val changes = mutableListOf<String>()
        val origParts = mutableListOf<String>()

        scaleCoord("x", sx, target.widthPx)?.let { origParts.add("x=${it.first}"); changes.add("x=${it.second}") }
        scaleCoord("y", sy, target.heightPx)?.let { origParts.add("y=${it.first}"); changes.add("y=${it.second}") }
        scaleCoord("startX", sx, target.widthPx)?.let { origParts.add("sx=${it.first}"); changes.add("sx=${it.second}") }
        scaleCoord("startY", sy, target.heightPx)?.let { origParts.add("sy=${it.first}"); changes.add("sy=${it.second}") }
        scaleCoord("endX", sx, target.widthPx)?.let { origParts.add("ex=${it.first}"); changes.add("ex=${it.second}") }
        scaleCoord("endY", sy, target.heightPx)?.let { origParts.add("ey=${it.first}"); changes.add("ey=${it.second}") }

        if (origParts.isNotEmpty() && origParts != changes) {
            adjustments.add(
                CalibrationAdjustment(
                    nodeId = node.id,
                    nodeLabel = node.label,
                    originalCoords = origParts.joinToString(", "),
                    adjustedCoords = changes.joinToString(", "),
                    isSensitive = sensitive
                )
            )
        }
        return node.copy(params = params)
    }
}

/**
 * Phase 5 Feature 18 — Manages orientation-specific workflow variants (Portrait vs. Landscape).
 */
data class OrientationCompatibilityReport(
    val currentOrientation: String,
    val compatibleWorkflowIds: List<Long>,
    val needsRecalibrationIds: List<Long>,
    val summary: String
)

object OrientationProfileManager {
    fun evaluateWorkflows(
        workflows: List<WorkflowDefinition>,
        savedOrientation: String,
        currentScreen: ScreenProfile
    ): OrientationCompatibilityReport {
        val compat = mutableListOf<Long>()
        val recal = mutableListOf<Long>()
        workflows.forEach { wf ->
            val taggedLandscape = wf.category.contains("landscape", ignoreCase = true) ||
                wf.description.contains("landscape", ignoreCase = true)
            val taggedPortrait = wf.category.contains("portrait", ignoreCase = true) ||
                wf.description.contains("portrait", ignoreCase = true)

            val mismatch = (taggedLandscape && !currentScreen.isLandscape) ||
                (taggedPortrait && currentScreen.isLandscape) ||
                (!taggedLandscape && !taggedPortrait && savedOrientation != currentScreen.orientation)

            if (mismatch) recal.add(wf.id) else compat.add(wf.id)
        }
        return OrientationCompatibilityReport(
            currentOrientation = currentScreen.orientation,
            compatibleWorkflowIds = compat,
            needsRecalibrationIds = recal,
            summary = "${compat.size} compatible, ${recal.size} need recalibration for ${currentScreen.orientation}."
        )
    }
}
