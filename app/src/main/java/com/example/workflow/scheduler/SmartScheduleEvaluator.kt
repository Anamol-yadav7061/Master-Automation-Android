package com.example.workflow.scheduler

import com.example.domain.model.PermissionSnapshot
import com.example.workflow.model.ScheduledTask

data class ScheduleConditionEvaluation(
    val canTriggerNow: Boolean,
    val nextRunEpochMs: Long,
    val blockingReasons: List<String>,
    val systemCaveat: String = "Android Doze, OEM battery savers, and background limits may delay or defer scheduled tasks."
)

/**
 * Phase 5 Feature 15 — Smart Scheduling evaluator for start/end conditions,
 * duplicate prevention, next execution calculation, and permission validation.
 */
object SmartScheduleEvaluator {

    fun computeNextExecutionMs(task: ScheduledTask, nowMs: Long = System.currentTimeMillis()): Long {
        if (!task.isEnabled) return 0L
        if (task.triggerEpochMs > nowMs) return task.triggerEpochMs
        val repeatMs = task.repeatIntervalMinutes * 60_000L
        if (repeatMs <= 0L) return 0L
        val elapsed = nowMs - task.triggerEpochMs
        val periods = (elapsed / repeatMs) + 1L
        return task.triggerEpochMs + periods * repeatMs
    }

    fun evaluateReadiness(
        task: ScheduledTask,
        permissions: PermissionSnapshot,
        batteryPercent: Int,
        minBatteryPercent: Int = 15,
        isNetworkAvailable: Boolean = true,
        requireNetwork: Boolean = false
    ): ScheduleConditionEvaluation {
        val reasons = mutableListOf<String>()
        if (!task.isEnabled) reasons.add("Schedule is disabled.")
        if (task.requireAccessibility && !permissions.canExecuteGestures) {
            reasons.add("Accessibility Service is required but not connected.")
        }
        if (task.requireOverlay && !permissions.isOverlayPermissionGranted) {
            reasons.add("Overlay permission is required but not granted.")
        }
        if (batteryPercent < minBatteryPercent) {
            reasons.add("Battery ($batteryPercent%) is below minimum threshold ($minBatteryPercent%).")
        }
        if (requireNetwork && !isNetworkAvailable) {
            reasons.add("Network connection is required but unavailable.")
        }
        return ScheduleConditionEvaluation(
            canTriggerNow = reasons.isEmpty(),
            nextRunEpochMs = computeNextExecutionMs(task),
            blockingReasons = reasons
        )
    }

    fun findDuplicate(candidate: ScheduledTask, existing: List<ScheduledTask>): ScheduledTask? {
        return existing.firstOrNull { other ->
            other.id != candidate.id &&
                other.isEnabled &&
                other.workflowId == candidate.workflowId &&
                kotlin.math.abs(other.triggerEpochMs - candidate.triggerEpochMs) < 60_000L &&
                other.repeatIntervalMinutes == candidate.repeatIntervalMinutes
        }
    }
}
