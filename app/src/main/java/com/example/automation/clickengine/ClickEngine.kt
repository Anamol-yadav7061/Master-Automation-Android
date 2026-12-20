package com.example.automation.clickengine

import com.example.automation.GestureDispatcher
import com.example.automation.GestureResult
import com.example.core.model.ClickMode
import com.example.core.model.SessionCompletionStatus
import com.example.core.util.CoordinateValidator
import com.example.domain.model.ClickConfig
import com.example.domain.model.ClickPoint
import com.example.safety.SafetyCheckResult
import com.example.safety.SafetyGuard
import kotlinx.coroutines.delay

data class EngineProgress(
    val actionsExecuted: Int,
    val currentRepetition: Int,
    val targetRepetitions: Int,
    val isInfinite: Boolean,
    val activePointIndex: Int,
    val elapsedMs: Long,
    val statusMessage: String
)

data class EngineExecutionSummary(
    val actionsExecuted: Int,
    val completionStatus: SessionCompletionStatus,
    val errorMessage: String? = null
)

class ClickEngine(
    private val dispatcher: GestureDispatcher,
    private val safetyGuard: SafetyGuard,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    /**
     * Builds the ordered execution list of points for a given ClickConfig and mode.
     */
    fun resolveExecutionPoints(config: ClickConfig): List<ClickPoint> {
        if (config.points.isEmpty()) return emptyList()
        return when (config.mode) {
            ClickMode.SINGLE, ClickMode.CONTINUOUS, ClickMode.DOUBLE_TAP, ClickMode.LONG_PRESS ->
                listOf(config.points.first())
            ClickMode.MULTI_POINT, ClickMode.SEQUENTIAL -> config.points
        }
    }

    /**
     * Computes the delay after executing a specific point respecting safety min interval.
     */
    fun computePointDelayMs(config: ClickConfig, point: ClickPoint): Long {
        val raw = when (config.mode) {
            ClickMode.SEQUENTIAL, ClickMode.MULTI_POINT -> point.delayAfterMs
            else -> config.intervalMs
        }
        return safetyGuard.effectiveIntervalMs(raw)
    }

    suspend fun run(
        config: ClickConfig,
        isPaused: () -> Boolean,
        isStopped: () -> Boolean,
        isEmergencyStopped: () -> Boolean,
        onProgress: (EngineProgress) -> Unit
    ): EngineExecutionSummary {
        val executionPoints = resolveExecutionPoints(config)
        if (executionPoints.isEmpty()) {
            return EngineExecutionSummary(0, SessionCompletionStatus.ERROR, "No target points configured.")
        }
        if (!dispatcher.isReady) {
            return EngineExecutionSummary(
                0,
                SessionCompletionStatus.ERROR,
                "Accessibility service is not connected."
            )
        }

        val maxDurationMs = safetyGuard.effectiveMaxDurationMs(config.maxDurationSeconds)
        val maxReps = safetyGuard.effectiveRepetitionCount(config.repetitionCount, config.infiniteLoop)
        val startedAt = clock()
        var actionsExecuted = 0
        var consecutiveErrors = 0
        var lastError: String? = null

        if (config.initialDelayMs > 0L) {
            delay(config.initialDelayMs)
        }

        for (rep in 1..maxReps) {
            if (isEmergencyStopped()) {
                return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.EMERGENCY_STOPPED)
            }
            if (isStopped()) {
                return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.STOPPED_BY_USER)
            }

            for ((index, point) in executionPoints.withIndex()) {
                while (isPaused()) {
                    if (isEmergencyStopped()) {
                        return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.EMERGENCY_STOPPED)
                    }
                    if (isStopped()) {
                        return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.STOPPED_BY_USER)
                    }
                    delay(80L)
                }

                if (isEmergencyStopped()) {
                    return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.EMERGENCY_STOPPED)
                }
                if (isStopped()) {
                    return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.STOPPED_BY_USER)
                }

                val elapsed = clock() - startedAt
                val check = safetyGuard.checkRuntimeLimits(
                    actionsExecuted = actionsExecuted,
                    repetitionCompleted = rep - 1,
                    elapsedMs = elapsed,
                    sessionMaxDurationMs = maxDurationMs
                )
                if (check is SafetyCheckResult.Blocked) {
                    return EngineExecutionSummary(
                        actionsExecuted,
                        SessionCompletionStatus.SAFETY_LIMIT_REACHED,
                        check.reason
                    )
                }

                val validation = CoordinateValidator.validatePoint(
                    x = point.x,
                    y = point.y,
                    maxWidth = dispatcher.screenWidth,
                    maxHeight = dispatcher.screenHeight
                )
                if (!validation.isValid) {
                    return EngineExecutionSummary(
                        actionsExecuted,
                        SessionCompletionStatus.ERROR,
                        validation.errorMessage
                    )
                }

                val result = when (config.mode) {
                    ClickMode.DOUBLE_TAP -> dispatcher.dispatchDoubleTap(point.x, point.y, config.doubleTapGapMs)
                    ClickMode.LONG_PRESS -> dispatcher.dispatchTap(
                        point.x,
                        point.y,
                        config.longPressDurationMs.coerceAtLeast(300L)
                    )
                    else -> dispatcher.dispatchTap(
                        point.x,
                        point.y,
                        point.holdDurationMs.coerceIn(20L, 5_000L)
                    )
                }

                when (result) {
                    is GestureResult.Dispatched -> {
                        consecutiveErrors = 0
                        actionsExecuted += if (config.mode == ClickMode.DOUBLE_TAP) 2 else 1
                    }
                    is GestureResult.Failed -> {
                        consecutiveErrors++
                        lastError = result.reason
                        if (safetyGuard.shouldStopOnError(consecutiveErrors)) {
                            return EngineExecutionSummary(
                                actionsExecuted,
                                SessionCompletionStatus.ERROR,
                                result.reason
                            )
                        }
                    }
                }

                onProgress(
                    EngineProgress(
                        actionsExecuted = actionsExecuted,
                        currentRepetition = rep,
                        targetRepetitions = maxReps,
                        isInfinite = config.infiniteLoop,
                        activePointIndex = index,
                        elapsedMs = clock() - startedAt,
                        statusMessage = "${config.mode.label} • Rep $rep/$maxReps"
                    )
                )

                val waitMs = computePointDelayMs(config, point)
                if (waitMs > 0L && (rep < maxReps || index < executionPoints.lastIndex)) {
                    delay(waitMs)
                }
            }
        }

        return EngineExecutionSummary(
            actionsExecuted = actionsExecuted,
            completionStatus = SessionCompletionStatus.COMPLETED,
            errorMessage = lastError
        )
    }
}
