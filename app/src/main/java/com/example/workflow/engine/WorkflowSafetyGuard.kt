package com.example.workflow.engine

import com.example.core.model.SafetyLimitsConfig
import com.example.safety.SafetyCheckResult
import com.example.workflow.model.WorkflowSafetyConfig

/**
 * Per-workflow safety guard layered strictly BELOW global safety policy.
 * Always computes min(workflowLimit, globalLimit) so workflows never silently
 * bypass user-configured global restrictions.
 */
class WorkflowSafetyGuard(
    globalLimits: SafetyLimitsConfig,
    workflowLimits: WorkflowSafetyConfig
) {
    val effectiveMaxDurationSec: Int =
        minOf(workflowLimits.maxDurationSec.coerceAtLeast(10), globalLimits.maxSessionDurationSec.coerceAtLeast(10))
    val effectiveMaxTotalActions: Int =
        minOf(workflowLimits.maxTotalActions.coerceAtLeast(1), globalLimits.maxActionCount.coerceAtLeast(1))
    val effectiveMaxClicks: Int =
        minOf(workflowLimits.maxClicks.coerceAtLeast(1), effectiveMaxTotalActions)
    val effectiveMaxSwipes: Int =
        minOf(workflowLimits.maxSwipes.coerceAtLeast(1), effectiveMaxTotalActions)
    val effectiveMaxLoopIterations: Int =
        minOf(workflowLimits.maxLoopIterations.coerceAtLeast(1), globalLimits.maxRepetitionCount.coerceAtLeast(1))
    val effectiveMaxRepetitions: Int =
        minOf(workflowLimits.maxRepetitions.coerceAtLeast(1), globalLimits.maxRepetitionCount.coerceAtLeast(1))
    val effectiveMaxNestedLoops: Int = workflowLimits.maxNestedLoops.coerceIn(1, 5)
    val effectiveMaxRetries: Int = workflowLimits.maxRetryCount.coerceIn(0, 10)
    val effectiveMaxCustomBlockExecutions: Int = workflowLimits.maxCustomBlockExecutions.coerceIn(1, 1000)
    val stopOnError: Boolean = workflowLimits.stopOnError || globalLimits.stopOnExecutionError

    fun checkAction(totalActions: Int, clicks: Int, swipes: Int, elapsedMs: Long): SafetyCheckResult {
        if (elapsedMs >= effectiveMaxDurationSec * 1000L) {
            return SafetyCheckResult.Blocked("Workflow duration limit reached (${effectiveMaxDurationSec}s).")
        }
        if (totalActions >= effectiveMaxTotalActions) {
            return SafetyCheckResult.Blocked("Total action cap reached ($effectiveMaxTotalActions).")
        }
        if (clicks > effectiveMaxClicks) {
            return SafetyCheckResult.Blocked("Click safety cap reached ($effectiveMaxClicks).")
        }
        if (swipes > effectiveMaxSwipes) {
            return SafetyCheckResult.Blocked("Swipe safety cap reached ($effectiveMaxSwipes).")
        }
        return SafetyCheckResult.Allowed
    }

    fun checkLoop(depth: Int, iteration: Int): SafetyCheckResult {
        if (depth > effectiveMaxNestedLoops) {
            return SafetyCheckResult.Blocked("Maximum nested loop depth exceeded ($effectiveMaxNestedLoops).")
        }
        if (iteration > effectiveMaxLoopIterations) {
            return SafetyCheckResult.Blocked("Maximum loop iterations reached ($effectiveMaxLoopIterations).")
        }
        return SafetyCheckResult.Allowed
    }

    fun checkCustomBlock(executions: Int): SafetyCheckResult {
        if (executions > effectiveMaxCustomBlockExecutions) {
            return SafetyCheckResult.Blocked("Custom block execution limit reached ($effectiveMaxCustomBlockExecutions).")
        }
        return SafetyCheckResult.Allowed
    }
}
