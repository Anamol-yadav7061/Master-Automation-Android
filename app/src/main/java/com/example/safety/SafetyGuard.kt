package com.example.safety

import com.example.core.model.SafetyLimitsConfig

sealed interface SafetyCheckResult {
    data object Allowed : SafetyCheckResult
    data class Blocked(val reason: String) : SafetyCheckResult
}

/**
 * Pure-Kotlin safety guard enforcing user-configurable limits before and during
 * every automation session. Never silently disables limits.
 */
class SafetyGuard(private val limits: SafetyLimitsConfig) {

    fun effectiveIntervalMs(requestedMs: Long): Long =
        requestedMs.coerceAtLeast(limits.minSafeIntervalMs.coerceAtLeast(25L))

    fun effectiveRepetitionCount(requestedCount: Int, isInfinite: Boolean): Int {
        if (isInfinite) return limits.maxRepetitionCount.coerceAtLeast(1)
        return requestedCount.coerceIn(1, limits.maxRepetitionCount.coerceAtLeast(1))
    }

    fun effectiveMaxDurationMs(requestedDurationSec: Int): Long {
        val safetyCapMs = limits.maxSessionDurationSec.coerceAtLeast(10) * 1000L
        return if (requestedDurationSec <= 0) {
            safetyCapMs
        } else {
            minOf(requestedDurationSec * 1000L, safetyCapMs)
        }
    }

    fun canStartSession(isAlreadyRunning: Boolean): SafetyCheckResult {
        if (limits.preventDuplicateSessions && isAlreadyRunning) {
            return SafetyCheckResult.Blocked("Another automation session is already active.")
        }
        return SafetyCheckResult.Allowed
    }

    fun checkRuntimeLimits(
        actionsExecuted: Int,
        repetitionCompleted: Int,
        elapsedMs: Long,
        sessionMaxDurationMs: Long
    ): SafetyCheckResult {
        if (actionsExecuted >= limits.maxActionCount) {
            return SafetyCheckResult.Blocked(
                "Maximum action safety limit reached (${limits.maxActionCount})."
            )
        }
        if (repetitionCompleted >= limits.maxRepetitionCount) {
            return SafetyCheckResult.Blocked(
                "Maximum repetition safety limit reached (${limits.maxRepetitionCount})."
            )
        }
        if (elapsedMs >= sessionMaxDurationMs) {
            return SafetyCheckResult.Blocked(
                "Maximum session duration reached (${sessionMaxDurationMs / 1000L}s)."
            )
        }
        return SafetyCheckResult.Allowed
    }

    fun shouldStopOnError(consecutiveErrors: Int): Boolean =
        limits.stopOnExecutionError && consecutiveErrors >= 1
}
