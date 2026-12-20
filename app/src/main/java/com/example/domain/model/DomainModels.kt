package com.example.domain.model

import com.example.core.model.ClickMode
import com.example.core.model.ProfileType
import com.example.core.model.SessionCompletionStatus
import com.example.core.model.SwipeDirection

data class ClickPoint(
    val id: Long,
    val x: Float,
    val y: Float,
    val delayAfterMs: Long = 300L,
    val holdDurationMs: Long = 50L,
    val label: String = "Point"
)

data class ClickConfig(
    val mode: ClickMode = ClickMode.SINGLE,
    val points: List<ClickPoint> = listOf(
        ClickPoint(id = 1L, x = 540f, y = 1230f, delayAfterMs = 300L, holdDurationMs = 50L, label = "Target 1")
    ),
    val intervalMs: Long = 300L,
    val initialDelayMs: Long = 500L,
    val longPressDurationMs: Long = 600L,
    val doubleTapGapMs: Long = 90L,
    val repetitionCount: Int = 10,
    val infiniteLoop: Boolean = false,
    val countdownSeconds: Int = 3,
    val maxDurationSeconds: Int = 0
)

data class SwipeSegment(
    val id: Long,
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val durationMs: Long = 350L,
    val delayAfterMs: Long = 400L,
    val label: String = "Swipe"
)

data class SwipeConfig(
    val direction: SwipeDirection = SwipeDirection.VERTICAL,
    val segments: List<SwipeSegment> = listOf(
        SwipeSegment(
            id = 1L,
            startX = 540f,
            startY = 1750f,
            endX = 540f,
            endY = 650f,
            durationMs = 350L,
            delayAfterMs = 450L,
            label = "Swipe Up"
        )
    ),
    val delayBetweenSwipesMs: Long = 450L,
    val repetitionCount: Int = 5,
    val infiniteLoop: Boolean = false,
    val countdownSeconds: Int = 3,
    val maxDurationSeconds: Int = 0
)

data class AutomationProfile(
    val id: Long = 0L,
    val name: String,
    val type: ProfileType,
    val description: String = "",
    val isFavorite: Boolean = false,
    val clickMode: ClickMode = ClickMode.SINGLE,
    val clickPoints: List<ClickPoint> = emptyList(),
    val swipeDirection: SwipeDirection = SwipeDirection.VERTICAL,
    val swipeSegments: List<SwipeSegment> = emptyList(),
    val intervalMs: Long = 300L,
    val initialDelayMs: Long = 500L,
    val longPressDurationMs: Long = 600L,
    val repetitionCount: Int = 10,
    val infiniteLoop: Boolean = false,
    val countdownSeconds: Int = 3,
    val maxDurationSeconds: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class SessionHistoryRecord(
    val id: Long = 0L,
    val profileName: String,
    val type: ProfileType,
    val modeLabel: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationMs: Long,
    val actionsExecuted: Int,
    val completionStatus: SessionCompletionStatus,
    val errorMessage: String? = null
)

data class PermissionSnapshot(
    val isAccessibilityEnabledInSettings: Boolean = false,
    val isAccessibilityServiceConnected: Boolean = false,
    val isOverlayPermissionGranted: Boolean = false,
    val isNotificationPermissionGranted: Boolean = false,
    val isForegroundServiceReady: Boolean = true,
    val isBatteryOptimizationIgnored: Boolean = false,
    val screenWidthPx: Int = 1080,
    val screenHeightPx: Int = 2460,
    val screenDensityDpi: Int = 420
) {
    val readyCount: Int
        get() = listOf(
            isAccessibilityServiceConnected,
            isOverlayPermissionGranted,
            isNotificationPermissionGranted,
            isForegroundServiceReady,
            isBatteryOptimizationIgnored
        ).count { it }

    val totalChecks: Int = 5
    val canExecuteGestures: Boolean get() = isAccessibilityServiceConnected
}

data class DashboardStats(
    val totalSessions: Int = 0,
    val totalExecutedActions: Int = 0,
    val totalProfiles: Int = 0
)

data class ActiveSessionTelemetry(
    val status: com.example.core.model.AutomationStatus = com.example.core.model.AutomationStatus.IDLE,
    val activeType: ProfileType? = null,
    val sessionTitle: String = "",
    val countdownRemainingSec: Int = 0,
    val actionsExecuted: Int = 0,
    val currentRepetition: Int = 0,
    val targetRepetitions: Int = 0,
    val isInfinite: Boolean = false,
    val elapsedMs: Long = 0L,
    val activePointIndex: Int = -1,
    val lastError: String? = null,
    val statusMessage: String = "Ready for automation"
)
