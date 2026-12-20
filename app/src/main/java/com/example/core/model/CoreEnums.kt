package com.example.core.model

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("Follow System")
}

enum class LayoutPreset(val label: String, val subtitle: String) {
    DEFAULT_PREMIUM("Default Premium", "Balanced spacing and full status hierarchy"),
    COMPACT("Compact", "Tighter vertical density for power users"),
    COMFORTABLE("Comfortable", "Generous padding and larger touch blocks"),
    DASHBOARD("Dashboard", "Metrics-first layout with quick launchers"),
    MINIMAL("Minimal", "Focused controls with reduced card clutter")
}

enum class InformationDensity(val label: String) {
    COMPACT("Compact"),
    STANDARD("Standard"),
    RELAXED("Relaxed")
}

enum class CardArrangement(val label: String) {
    STATUS_FIRST("Status First"),
    METRICS_FIRST("Metrics First"),
    PROFILES_FIRST("Profiles First")
}

enum class NavigationStyle(val label: String) {
    LABELS_AND_ICONS("Icons + Labels"),
    ICONS_ONLY("Compact Icons")
}

enum class SafetyPreset(
    val label: String,
    val description: String,
    val maxSessionDurationSec: Int,
    val maxActionCount: Int,
    val maxRepetitionCount: Int,
    val minSafeIntervalMs: Long,
    val stopOnExecutionError: Boolean
) {
    CONSERVATIVE(
        label = "Conservative",
        description = "Strict caps for cautious testing and battery protection",
        maxSessionDurationSec = 180,
        maxActionCount = 500,
        maxRepetitionCount = 200,
        minSafeIntervalMs = 100L,
        stopOnExecutionError = true
    ),
    BALANCED(
        label = "Balanced",
        description = "Recommended safety limits for daily automation workflows",
        maxSessionDurationSec = 900,
        maxActionCount = 5_000,
        maxRepetitionCount = 2_000,
        minSafeIntervalMs = 50L,
        stopOnExecutionError = true
    ),
    EXTENDED(
        label = "Extended",
        description = "Higher limits for longer user-supervised sessions",
        maxSessionDurationSec = 3_600,
        maxActionCount = 25_000,
        maxRepetitionCount = 10_000,
        minSafeIntervalMs = 25L,
        stopOnExecutionError = true
    )
}

enum class ClickMode(val label: String, val shortDesc: String) {
    SINGLE("Single Click", "Repeatedly tap one target coordinate"),
    MULTI_POINT("Multi-Point", "Cycle through multiple saved coordinates"),
    SEQUENTIAL("Sequential", "Execute ordered sequence with per-point delays"),
    CONTINUOUS("Continuous", "Steady stream at configured interval"),
    DOUBLE_TAP("Double Tap", "Two rapid taps per target cycle"),
    LONG_PRESS("Long Press", "Press and hold at target coordinate")
}

enum class SwipeDirection(val label: String) {
    HORIZONTAL("Horizontal"),
    VERTICAL("Vertical"),
    DIAGONAL("Diagonal"),
    CUSTOM("Custom")
}

enum class AutomationStatus(val label: String) {
    IDLE("Ready"),
    COUNTDOWN("Countdown"),
    RUNNING("Running"),
    PAUSED("Paused"),
    STOPPED("Stopped"),
    ERROR("Attention")
}

enum class SessionCompletionStatus(val label: String) {
    COMPLETED("Completed"),
    STOPPED_BY_USER("Stopped"),
    EMERGENCY_STOPPED("Emergency Stop"),
    SAFETY_LIMIT_REACHED("Safety Limit"),
    ERROR("Error")
}

enum class ProfileType(val label: String) {
    CLICK("Click"),
    SWIPE("Swipe")
}

enum class AppLanguage(val code: String, val label: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिंदी (Hindi)")
}

enum class MotionMode(val label: String, val subtitle: String) {
    CINEMATIC("Cinematic", "Full springs, particles & Star Plaster transitions"),
    BALANCED("Balanced", "Smooth micro-interactions with low battery cost"),
    OFF("Off", "Instant state changes (Reduce Motion safe)")
}

enum class ScenePack(val label: String, val subtitle: String, val accentHex: Long) {
    MORNING("Morning", "Calm sage readiness & routine launch", 0xFF8BA99A),
    GAMING("Gaming", "High-contrast slate timing precision", 0xFF788FA5),
    FOCUS("Focus", "Minimal monochrome distraction-free mode", 0xFF9AA4AF),
    TRAVEL("Travel", "Warm brass geo & Wi-Fi handoff alerts", 0xFFC49A62),
    STAR_NIGHT("Star Night", "Deep graphite Star Plaster cinema mood", 0xFFA5B4FC)
}

