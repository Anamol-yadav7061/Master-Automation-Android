package com.example.automation.swipeengine

import com.example.automation.GestureDispatcher
import com.example.automation.GestureResult
import com.example.automation.clickengine.EngineExecutionSummary
import com.example.automation.clickengine.EngineProgress
import com.example.core.model.SessionCompletionStatus
import com.example.core.model.SwipeDirection
import com.example.core.util.CoordinateValidator
import com.example.domain.model.SwipeConfig
import com.example.domain.model.SwipeSegment
import com.example.safety.SafetyCheckResult
import com.example.safety.SafetyGuard
import kotlinx.coroutines.delay

class SwipeEngine(
    private val dispatcher: GestureDispatcher,
    private val safetyGuard: SafetyGuard,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        fun buildPresetSegment(
            id: Long,
            direction: SwipeDirection,
            screenWidth: Float,
            screenHeight: Float,
            durationMs: Long = 350L,
            delayAfterMs: Long = 450L
        ): SwipeSegment {
            val w = screenWidth.coerceAtLeast(320f)
            val h = screenHeight.coerceAtLeast(480f)
            return when (direction) {
                SwipeDirection.HORIZONTAL -> SwipeSegment(
                    id = id,
                    startX = w * 0.80f,
                    startY = h * 0.50f,
                    endX = w * 0.20f,
                    endY = h * 0.50f,
                    durationMs = durationMs,
                    delayAfterMs = delayAfterMs,
                    label = "Horizontal Sweep"
                )
                SwipeDirection.VERTICAL -> SwipeSegment(
                    id = id,
                    startX = w * 0.50f,
                    startY = h * 0.72f,
                    endX = w * 0.50f,
                    endY = h * 0.28f,
                    durationMs = durationMs,
                    delayAfterMs = delayAfterMs,
                    label = "Vertical Scroll"
                )
                SwipeDirection.DIAGONAL -> SwipeSegment(
                    id = id,
                    startX = w * 0.22f,
                    startY = h * 0.72f,
                    endX = w * 0.78f,
                    endY = h * 0.28f,
                    durationMs = durationMs,
                    delayAfterMs = delayAfterMs,
                    label = "Diagonal Gesture"
                )
                SwipeDirection.CUSTOM -> SwipeSegment(
                    id = id,
                    startX = w * 0.30f,
                    startY = h * 0.65f,
                    endX = w * 0.70f,
                    endY = h * 0.35f,
                    durationMs = durationMs,
                    delayAfterMs = delayAfterMs,
                    label = "Custom Swipe"
                )
            }
        }
    }

    suspend fun run(
        config: SwipeConfig,
        isPaused: () -> Boolean,
        isStopped: () -> Boolean,
        isEmergencyStopped: () -> Boolean,
        onProgress: (EngineProgress) -> Unit
    ): EngineExecutionSummary {
        if (config.segments.isEmpty()) {
            return EngineExecutionSummary(0, SessionCompletionStatus.ERROR, "No swipe segments configured.")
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

        for (rep in 1..maxReps) {
            if (isEmergencyStopped()) {
                return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.EMERGENCY_STOPPED)
            }
            if (isStopped()) {
                return EngineExecutionSummary(actionsExecuted, SessionCompletionStatus.STOPPED_BY_USER)
            }

            for ((index, segment) in config.segments.withIndex()) {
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

                val validation = CoordinateValidator.validateSwipe(
                    startX = segment.startX,
                    startY = segment.startY,
                    endX = segment.endX,
                    endY = segment.endY,
                    durationMs = segment.durationMs,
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

                val result = dispatcher.dispatchSwipe(
                    startX = segment.startX,
                    startY = segment.startY,
                    endX = segment.endX,
                    endY = segment.endY,
                    durationMs = segment.durationMs
                )

                when (result) {
                    is GestureResult.Dispatched -> {
                        consecutiveErrors = 0
                        actionsExecuted++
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
                        statusMessage = "${segment.label} • Rep $rep/$maxReps"
                    )
                )

                val waitMs = safetyGuard.effectiveIntervalMs(
                    if (config.segments.size > 1) segment.delayAfterMs else config.delayBetweenSwipesMs
                )
                if (waitMs > 0L && (rep < maxReps || index < config.segments.lastIndex)) {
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
