package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.AnamolApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Standard Mode AccessibilityService for MASTER AUTOMATION.
 * Uses only GestureDescription (canPerformGestures=true, canRetrieveWindowContent=false).
 * Never reads screen text, notifications, or passwords.
 */
class AnamolAccessibilityService : AccessibilityService(), GestureDispatcher {

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        @Volatile
        var instance: AnamolAccessibilityService? = null
            private set
    }

    override val isReady: Boolean
        get() = _isConnected.value && instance != null

    override val screenWidth: Float
        get() = readRealScreenBounds().first.toFloat()

    override val screenHeight: Float
        get() = readRealScreenBounds().second.toFloat()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no-op: Phase 1 does not inspect window content or screen text.
    }

    override fun onInterrupt() {
        (application as? AnamolApp)?.automationController?.onServiceDisconnected()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        _isConnected.value = false
        instance = null
        (application as? AnamolApp)?.automationController?.onServiceDisconnected()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _isConnected.value = false
        instance = null
        (application as? AnamolApp)?.automationController?.onServiceDisconnected()
        super.onDestroy()
    }

    override suspend fun dispatchTap(x: Float, y: Float, durationMs: Long): GestureResult {
        if (!isReady) return GestureResult.Failed("Accessibility service is not connected.")
        val safeDuration = durationMs.coerceIn(20L, 60_000L)
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, safeDuration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchAwait(gesture)
    }

    override suspend fun dispatchDoubleTap(x: Float, y: Float, gapMs: Long): GestureResult {
        if (!isReady) return GestureResult.Failed("Accessibility service is not connected.")
        val safeGap = gapMs.coerceIn(40L, 400L)
        val firstPath = Path().apply { moveTo(x, y) }
        val secondPath = Path().apply { moveTo(x, y) }
        val firstStroke = GestureDescription.StrokeDescription(firstPath, 0L, 45L)
        val secondStroke = GestureDescription.StrokeDescription(secondPath, 45L + safeGap, 45L)
        val gesture = GestureDescription.Builder()
            .addStroke(firstStroke)
            .addStroke(secondStroke)
            .build()
        return dispatchAwait(gesture)
    }

    override suspend fun dispatchSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long
    ): GestureResult {
        if (!isReady) return GestureResult.Failed("Accessibility service is not connected.")
        val safeDuration = durationMs.coerceIn(50L, 15_000L)
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, safeDuration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchAwait(gesture)
    }

    private suspend fun dispatchAwait(gesture: GestureDescription): GestureResult {
        return suspendCancellableCoroutine { cont ->
            val callback = object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    if (cont.isActive) cont.resume(GestureResult.Dispatched)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    if (cont.isActive) {
                        cont.resume(
                            GestureResult.Failed("Gesture cancelled (protected screen or user touch).")
                        )
                    }
                }
            }
            val dispatched = runCatching {
                dispatchGesture(gesture, callback, null)
            }.getOrElse { ex ->
                if (cont.isActive) {
                    cont.resume(GestureResult.Failed(ex.message ?: "Gesture dispatch error."))
                }
                return@suspendCancellableCoroutine
            }

            if (!dispatched && cont.isActive) {
                cont.resume(GestureResult.Failed("System rejected gesture dispatch."))
            }
        }
    }

    private fun readRealScreenBounds(): Pair<Int, Int> {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width().coerceAtLeast(320) to bounds.height().coerceAtLeast(480)
        } else {
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            metrics.widthPixels.coerceAtLeast(320) to metrics.heightPixels.coerceAtLeast(480)
        }
    }
}
