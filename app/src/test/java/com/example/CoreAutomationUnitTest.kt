package com.example

import com.example.automation.GestureDispatcher
import com.example.automation.GestureResult
import com.example.automation.clickengine.ClickEngine
import com.example.automation.swipeengine.SwipeEngine
import com.example.core.model.ClickMode
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SafetyPreset
import com.example.core.model.SessionCompletionStatus
import com.example.core.model.SwipeDirection
import com.example.core.util.CoordinateValidator
import com.example.core.util.PointCodec
import com.example.domain.model.ClickConfig
import com.example.domain.model.ClickPoint
import com.example.domain.model.SwipeConfig
import com.example.domain.model.SwipeSegment
import com.example.safety.SafetyCheckResult
import com.example.safety.SafetyGuard
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeGestureDispatcher(
    override val isReady: Boolean = true,
    override val screenWidth: Float = 1080f,
    override val screenHeight: Float = 2460f,
    private val failAfter: Int? = null
) : GestureDispatcher {
    var tapCount = 0
    var doubleTapCount = 0
    var swipeCount = 0
    val dispatchedPoints = mutableListOf<Pair<Float, Float>>()

    override suspend fun dispatchTap(x: Float, y: Float, durationMs: Long): GestureResult {
        if (failAfter != null && tapCount >= failAfter) {
            return GestureResult.Failed("Simulated protected screen block")
        }
        tapCount++
        dispatchedPoints.add(x to y)
        return GestureResult.Dispatched
    }

    override suspend fun dispatchDoubleTap(x: Float, y: Float, gapMs: Long): GestureResult {
        doubleTapCount++
        dispatchedPoints.add(x to y)
        return GestureResult.Dispatched
    }

    override suspend fun dispatchSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long
    ): GestureResult {
        if (failAfter != null && swipeCount >= failAfter) {
            return GestureResult.Failed("Simulated gesture cancellation")
        }
        swipeCount++
        return GestureResult.Dispatched
    }
}

class CoreAutomationUnitTest {

    @Test
    fun `coordinate validator rejects negative and out-of-bounds values`() {
        assertTrue(CoordinateValidator.validatePoint(540f, 1230f, 1080f, 2460f).isValid)
        assertFalse(CoordinateValidator.validatePoint(-10f, 500f, 1080f, 2460f).isValid)
        assertFalse(CoordinateValidator.validatePoint(1200f, 500f, 1080f, 2460f).isValid)
        assertFalse(CoordinateValidator.validatePoint(Float.NaN, 100f, 1080f, 2460f).isValid)
    }

    @Test
    fun `swipe validator rejects identical endpoints and invalid durations`() {
        assertFalse(CoordinateValidator.validateSwipe(100f, 100f, 100f, 100f, 350L).isValid)
        assertFalse(CoordinateValidator.validateSwipe(100f, 100f, 500f, 500f, 20L).isValid)
        assertTrue(CoordinateValidator.validateSwipe(540f, 1800f, 540f, 600f, 350L).isValid)
    }

    @Test
    fun `point codec encodes and decodes click points and swipe segments losslessly`() {
        val points = listOf(
            ClickPoint(1L, 120.5f, 450.25f, 250L, 60L, "Btn|A;1"),
            ClickPoint(2L, 840f, 1900f, 500L, 80L, "Confirm 100%")
        )
        val decodedPoints = PointCodec.decodeClickPoints(PointCodec.encodeClickPoints(points))
        assertEquals(points, decodedPoints)

        val segments = listOf(
            SwipeSegment(1L, 200f, 1800f, 200f, 600f, 350L, 400L, "Scroll|Up;Fast")
        )
        val decodedSegments = PointCodec.decodeSwipeSegments(PointCodec.encodeSwipeSegments(segments))
        assertEquals(segments, decodedSegments)
    }

    @Test
    fun `safety guard enforces presets, min interval, duplicate lock, and action cap`() {
        val guard = SafetyGuard(
            SafetyLimitsConfig(
                preset = SafetyPreset.CONSERVATIVE,
                maxSessionDurationSec = 180,
                maxActionCount = 50,
                maxRepetitionCount = 20,
                minSafeIntervalMs = 100L,
                stopOnExecutionError = true,
                preventDuplicateSessions = true
            )
        )
        assertEquals(100L, guard.effectiveIntervalMs(10L))
        assertEquals(20, guard.effectiveRepetitionCount(500, isInfinite = false))
        assertEquals(20, guard.effectiveRepetitionCount(1, isInfinite = true))
        assertTrue(guard.canStartSession(isAlreadyRunning = true) is SafetyCheckResult.Blocked)
        assertTrue(guard.canStartSession(isAlreadyRunning = false) is SafetyCheckResult.Allowed)
        assertTrue(
            guard.checkRuntimeLimits(
                actionsExecuted = 50,
                repetitionCompleted = 5,
                elapsedMs = 1_000L,
                sessionMaxDurationMs = 180_000L
            ) is SafetyCheckResult.Blocked
        )
    }

    @Test
    fun `click engine executes multi-point sequence and respects emergency stop`() = runTest {
        val dispatcher = FakeGestureDispatcher()
        val guard = SafetyGuard(SafetyLimitsConfig(minSafeIntervalMs = 25L, maxActionCount = 20, maxRepetitionCount = 10))
        val engine = ClickEngine(dispatcher, guard) { 1000L }

        val config = ClickConfig(
            mode = ClickMode.SEQUENTIAL,
            points = listOf(
                ClickPoint(1L, 100f, 200f, delayAfterMs = 0L, label = "A"),
                ClickPoint(2L, 300f, 400f, delayAfterMs = 0L, label = "B")
            ),
            initialDelayMs = 0L,
            intervalMs = 0L,
            repetitionCount = 3
        )
        val summary = engine.run(
            config = config,
            isPaused = { false },
            isStopped = { false },
            isEmergencyStopped = { false },
            onProgress = {}
        )
        assertEquals(SessionCompletionStatus.COMPLETED, summary.completionStatus)
        assertEquals(6, summary.actionsExecuted)
        assertEquals(6, dispatcher.tapCount)

        val stoppedSummary = engine.run(
            config = config,
            isPaused = { false },
            isStopped = { false },
            isEmergencyStopped = { true },
            onProgress = {}
        )
        assertEquals(SessionCompletionStatus.EMERGENCY_STOPPED, stoppedSummary.completionStatus)
        assertEquals(0, stoppedSummary.actionsExecuted)
    }

    @Test
    fun `click engine stops on execution error when enabled`() = runTest {
        val dispatcher = FakeGestureDispatcher(failAfter = 1)
        val guard = SafetyGuard(SafetyLimitsConfig(stopOnExecutionError = true, maxActionCount = 10, maxRepetitionCount = 5))
        val engine = ClickEngine(dispatcher, guard) { 0L }

        val config = ClickConfig(
            mode = ClickMode.SINGLE,
            points = listOf(ClickPoint(1L, 400f, 800f, delayAfterMs = 0L)),
            initialDelayMs = 0L,
            intervalMs = 0L,
            repetitionCount = 4
        )
        val summary = engine.run(config, { false }, { false }, { false }) {}
        assertEquals(SessionCompletionStatus.ERROR, summary.completionStatus)
        assertEquals(1, summary.actionsExecuted)
    }

    @Test
    fun `swipe engine runs horizontal preset and double tap increments count by 2`() = runTest {
        val dispatcher = FakeGestureDispatcher()
        val guard = SafetyGuard(SafetyLimitsConfig(maxActionCount = 20, maxRepetitionCount = 10))
        val swipeEngine = SwipeEngine(dispatcher, guard) { 0L }

        val seg = SwipeEngine.buildPresetSegment(1L, SwipeDirection.HORIZONTAL, 1080f, 2460f)
        val swipeSummary = swipeEngine.run(
            config = SwipeConfig(direction = SwipeDirection.HORIZONTAL, segments = listOf(seg), repetitionCount = 2, delayBetweenSwipesMs = 0L),
            isPaused = { false },
            isStopped = { false },
            isEmergencyStopped = { false },
            onProgress = {}
        )
        assertEquals(SessionCompletionStatus.COMPLETED, swipeSummary.completionStatus)
        assertEquals(2, swipeSummary.actionsExecuted)
        assertEquals(2, dispatcher.swipeCount)

        val clickEngine = ClickEngine(dispatcher, guard) { 0L }
        val dblSummary = clickEngine.run(
            config = ClickConfig(
                mode = ClickMode.DOUBLE_TAP,
                points = listOf(ClickPoint(1L, 500f, 1000f, delayAfterMs = 0L)),
                initialDelayMs = 0L,
                intervalMs = 0L,
                repetitionCount = 2
            ),
            isPaused = { false },
            isStopped = { false },
            isEmergencyStopped = { false },
            onProgress = {}
        )
        assertEquals(4, dblSummary.actionsExecuted)
        assertEquals(2, dispatcher.doubleTapCount)
    }
}
