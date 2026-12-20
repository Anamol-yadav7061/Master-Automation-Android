package com.example.automation

/**
 * Result of dispatching a single gesture through the active automation backend
 * (Phase 1: Android AccessibilityService GestureDescription API).
 */
sealed interface GestureResult {
    data object Dispatched : GestureResult
    data class Failed(val reason: String) : GestureResult
}

/**
 * Abstraction over gesture injection so Phase 1 AccessibilityService, unit test
 * fakes, and future Phase 2/3 backends (Shizuku/Root) can plug in cleanly.
 */
interface GestureDispatcher {
    val isReady: Boolean
    val screenWidth: Float
    val screenHeight: Float

    suspend fun dispatchTap(x: Float, y: Float, durationMs: Long = 50L): GestureResult
    suspend fun dispatchDoubleTap(x: Float, y: Float, gapMs: Long = 90L): GestureResult
    suspend fun dispatchSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long
    ): GestureResult
}
