package com.example.core.model

data class FloatingPanelConfig(
    val xOffset: Int = 24,
    val yOffset: Int = 260,
    val sizeScale: Float = 1.0f,
    val alpha: Float = 0.94f,
    val compactMode: Boolean = false,
    val showStartPause: Boolean = true,
    val showStop: Boolean = true,
    val showAddPoint: Boolean = true,
    val showAddSwipe: Boolean = true,
    val showMinimize: Boolean = true
)

data class DashboardLayoutConfig(
    val preset: LayoutPreset = LayoutPreset.DEFAULT_PREMIUM,
    val density: InformationDensity = InformationDensity.STANDARD,
    val arrangement: CardArrangement = CardArrangement.STATUS_FIRST,
    val navigationStyle: NavigationStyle = NavigationStyle.LABELS_AND_ICONS,
    val showCompactToolbar: Boolean = false,
    val showStatsCard: Boolean = true,
    val showPermissionCard: Boolean = true,
    val showQuickActionsCard: Boolean = true,
    val showRecentProfilesCard: Boolean = true,
    val showRecentActivityCard: Boolean = true
)

data class SafetyLimitsConfig(
    val preset: SafetyPreset = SafetyPreset.BALANCED,
    val maxSessionDurationSec: Int = SafetyPreset.BALANCED.maxSessionDurationSec,
    val maxActionCount: Int = SafetyPreset.BALANCED.maxActionCount,
    val maxRepetitionCount: Int = SafetyPreset.BALANCED.maxRepetitionCount,
    val minSafeIntervalMs: Long = SafetyPreset.BALANCED.minSafeIntervalMs,
    val stopOnExecutionError: Boolean = SafetyPreset.BALANCED.stopOnExecutionError,
    val preventDuplicateSessions: Boolean = true
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val keepScreenOn: Boolean = false,
    val hapticFeedback: Boolean = true,
    val defaultClickIntervalMs: Long = 300L,
    val defaultInitialDelayMs: Long = 500L,
    val defaultLongPressMs: Long = 600L,
    val defaultCountdownSec: Int = 3,
    val defaultSwipeDurationMs: Long = 350L,
    val defaultSwipeDelayMs: Long = 400L,
    val defaultSwipeRepetitions: Int = 5,
    val floatingPanel: FloatingPanelConfig = FloatingPanelConfig(),
    val layout: DashboardLayoutConfig = DashboardLayoutConfig(),
    val safety: SafetyLimitsConfig = SafetyLimitsConfig(),
    val language: AppLanguage = AppLanguage.ENGLISH,
    val motionMode: MotionMode = MotionMode.BALANCED,
    val calmMode: Boolean = false,
    val hasSeenPromo: Boolean = false,
    val localAccountEnabled: Boolean = false,
    val localAccountName: String = "",
    val activeScenePack: ScenePack = ScenePack.MORNING,
    val starEasterEggUnlocked: Boolean = false
)

