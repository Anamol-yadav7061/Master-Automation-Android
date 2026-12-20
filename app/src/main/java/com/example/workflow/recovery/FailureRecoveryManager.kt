package com.example.workflow.recovery

enum class RecoveryStrategy(val label: String) {
    RETRY_LIMITED("Bounded Retry"),
    FALLBACK_ACTION("Fallback Action"),
    SKIP_NON_CRITICAL("Skip Node"),
    SAFE_TERMINATE("Safe Termination"),
    MANUAL_CHECKPOINT("Manual Recovery Checkpoint")
}

data class RecoveryPolicy(
    val maxRetries: Int = 2,
    val retryDelayMs: Long = 500L,
    val timeoutMs: Long = 10_000L,
    val strategy: RecoveryStrategy = RecoveryStrategy.RETRY_LIMITED,
    val isConsequentialAction: Boolean = false
)

data class RecoveryRecord(
    val workflowName: String,
    val nodeId: String,
    val errorCode: String,
    val strategy: RecoveryStrategy,
    val attemptsUsed: Int,
    val outcome: String,
    val message: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class RecoveryDecision(
    val shouldRetry: Boolean,
    val nextAttempt: Int,
    val strategyApplied: RecoveryStrategy,
    val message: String
)

/**
 * Phase 5 Feature 21 — Bounded Failure Recovery Manager.
 * Never retries consequential actions indefinitely; always enforces Safety Guard retry caps.
 */
object FailureRecoveryManager {

    const val ABSOLUTE_MAX_RETRIES = 5

    fun decide(
        policy: RecoveryPolicy,
        attemptsSoFar: Int,
        safetyMaxRetries: Int,
        isStopped: Boolean
    ): RecoveryDecision {
        if (isStopped) {
            return RecoveryDecision(false, attemptsSoFar, RecoveryStrategy.SAFE_TERMINATE, "Stopped by user / Emergency Stop.")
        }
        val cap = minOf(policy.maxRetries.coerceAtLeast(0), safetyMaxRetries.coerceAtLeast(0), ABSOLUTE_MAX_RETRIES)
        if (policy.isConsequentialAction && policy.strategy == RecoveryStrategy.RETRY_LIMITED) {
            return RecoveryDecision(
                shouldRetry = false,
                nextAttempt = attemptsSoFar,
                strategyApplied = RecoveryStrategy.MANUAL_CHECKPOINT,
                message = "Consequential action paused at checkpoint — manual review required instead of automatic retry."
            )
        }
        return when (policy.strategy) {
            RecoveryStrategy.RETRY_LIMITED -> {
                if (attemptsSoFar < cap) {
                    RecoveryDecision(
                        shouldRetry = true,
                        nextAttempt = attemptsSoFar + 1,
                        strategyApplied = RecoveryStrategy.RETRY_LIMITED,
                        message = "Retry ${attemptsSoFar + 1}/$cap scheduled."
                    )
                } else {
                    RecoveryDecision(
                        shouldRetry = false,
                        nextAttempt = attemptsSoFar,
                        strategyApplied = RecoveryStrategy.SAFE_TERMINATE,
                        message = "Retry cap ($cap) reached — terminating safely."
                    )
                }
            }
            RecoveryStrategy.FALLBACK_ACTION -> RecoveryDecision(
                shouldRetry = false,
                nextAttempt = attemptsSoFar,
                strategyApplied = RecoveryStrategy.FALLBACK_ACTION,
                message = "Switching to configured fallback branch."
            )
            RecoveryStrategy.SKIP_NON_CRITICAL -> RecoveryDecision(
                shouldRetry = false,
                nextAttempt = attemptsSoFar,
                strategyApplied = RecoveryStrategy.SKIP_NON_CRITICAL,
                message = "Skipped non-critical failed node."
            )
            RecoveryStrategy.SAFE_TERMINATE -> RecoveryDecision(
                shouldRetry = false,
                nextAttempt = attemptsSoFar,
                strategyApplied = RecoveryStrategy.SAFE_TERMINATE,
                message = "Workflow terminated safely after error."
            )
            RecoveryStrategy.MANUAL_CHECKPOINT -> RecoveryDecision(
                shouldRetry = false,
                nextAttempt = attemptsSoFar,
                strategyApplied = RecoveryStrategy.MANUAL_CHECKPOINT,
                message = "Checkpoint saved for manual review and recovery."
            )
        }
    }
}
