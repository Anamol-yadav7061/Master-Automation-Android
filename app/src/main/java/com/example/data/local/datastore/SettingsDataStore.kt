package com.example.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.AppSettings
import com.example.core.model.CardArrangement
import com.example.core.model.DashboardLayoutConfig
import com.example.core.model.FloatingPanelConfig
import com.example.core.model.InformationDensity
import com.example.core.model.LayoutPreset
import com.example.core.model.MotionMode
import com.example.core.model.NavigationStyle
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SafetyPreset
import com.example.core.model.ScenePack
import com.example.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.anamolPreferencesStore: DataStore<Preferences> by preferencesDataStore(
    name = "anamol_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")

        val CLICK_INTERVAL_MS = longPreferencesKey("click_interval_ms")
        val CLICK_INITIAL_DELAY_MS = longPreferencesKey("click_initial_delay_ms")
        val CLICK_LONG_PRESS_MS = longPreferencesKey("click_long_press_ms")
        val CLICK_COUNTDOWN_SEC = intPreferencesKey("click_countdown_sec")

        val SWIPE_DURATION_MS = longPreferencesKey("swipe_duration_ms")
        val SWIPE_DELAY_MS = longPreferencesKey("swipe_delay_ms")
        val SWIPE_REPETITIONS = intPreferencesKey("swipe_repetitions")

        val FP_X = intPreferencesKey("fp_x")
        val FP_Y = intPreferencesKey("fp_y")
        val FP_SCALE = floatPreferencesKey("fp_scale")
        val FP_ALPHA = floatPreferencesKey("fp_alpha")
        val FP_COMPACT = booleanPreferencesKey("fp_compact")
        val FP_SHOW_START_PAUSE = booleanPreferencesKey("fp_show_start_pause")
        val FP_SHOW_STOP = booleanPreferencesKey("fp_show_stop")
        val FP_SHOW_ADD_POINT = booleanPreferencesKey("fp_show_add_point")
        val FP_SHOW_ADD_SWIPE = booleanPreferencesKey("fp_show_add_swipe")
        val FP_SHOW_MINIMIZE = booleanPreferencesKey("fp_show_minimize")

        val LAYOUT_PRESET = stringPreferencesKey("layout_preset")
        val LAYOUT_DENSITY = stringPreferencesKey("layout_density")
        val LAYOUT_ARRANGEMENT = stringPreferencesKey("layout_arrangement")
        val LAYOUT_NAV_STYLE = stringPreferencesKey("layout_nav_style")
        val LAYOUT_COMPACT_TOOLBAR = booleanPreferencesKey("layout_compact_toolbar")
        val LAYOUT_SHOW_STATS = booleanPreferencesKey("layout_show_stats")
        val LAYOUT_SHOW_PERMS = booleanPreferencesKey("layout_show_perms")
        val LAYOUT_SHOW_QUICK = booleanPreferencesKey("layout_show_quick")
        val LAYOUT_SHOW_PROFILES = booleanPreferencesKey("layout_show_profiles")
        val LAYOUT_SHOW_ACTIVITY = booleanPreferencesKey("layout_show_activity")

        val SAFETY_PRESET = stringPreferencesKey("safety_preset")
        val SAFETY_MAX_DURATION_SEC = intPreferencesKey("safety_max_duration_sec")
        val SAFETY_MAX_ACTIONS = intPreferencesKey("safety_max_actions")
        val SAFETY_MAX_REPS = intPreferencesKey("safety_max_reps")
        val SAFETY_MIN_INTERVAL_MS = longPreferencesKey("safety_min_interval_ms")
        val SAFETY_STOP_ON_ERROR = booleanPreferencesKey("safety_stop_on_error")
        val SAFETY_PREVENT_DUPLICATES = booleanPreferencesKey("safety_prevent_duplicates")

        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val MOTION_MODE = stringPreferencesKey("motion_mode")
        val CALM_MODE = booleanPreferencesKey("calm_mode")
        val HAS_SEEN_PROMO = booleanPreferencesKey("has_seen_promo")
        val LOCAL_ACCOUNT_ENABLED = booleanPreferencesKey("local_account_enabled")
        val LOCAL_ACCOUNT_NAME = stringPreferencesKey("local_account_name")
        val ACTIVE_SCENE_PACK = stringPreferencesKey("active_scene_pack")
        val STAR_EASTER_EGG_UNLOCKED = booleanPreferencesKey("star_easter_egg_unlocked")
    }

    val settingsFlow: Flow<AppSettings> = context.anamolPreferencesStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { p ->
            val default = AppSettings()
            AppSettings(
                themeMode = parseEnum(p[Keys.THEME_MODE], default.themeMode),
                keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: default.keepScreenOn,
                hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: default.hapticFeedback,
                defaultClickIntervalMs = p[Keys.CLICK_INTERVAL_MS] ?: default.defaultClickIntervalMs,
                defaultInitialDelayMs = p[Keys.CLICK_INITIAL_DELAY_MS] ?: default.defaultInitialDelayMs,
                defaultLongPressMs = p[Keys.CLICK_LONG_PRESS_MS] ?: default.defaultLongPressMs,
                defaultCountdownSec = p[Keys.CLICK_COUNTDOWN_SEC] ?: default.defaultCountdownSec,
                defaultSwipeDurationMs = p[Keys.SWIPE_DURATION_MS] ?: default.defaultSwipeDurationMs,
                defaultSwipeDelayMs = p[Keys.SWIPE_DELAY_MS] ?: default.defaultSwipeDelayMs,
                defaultSwipeRepetitions = p[Keys.SWIPE_REPETITIONS] ?: default.defaultSwipeRepetitions,
                floatingPanel = FloatingPanelConfig(
                    xOffset = p[Keys.FP_X] ?: default.floatingPanel.xOffset,
                    yOffset = p[Keys.FP_Y] ?: default.floatingPanel.yOffset,
                    sizeScale = (p[Keys.FP_SCALE] ?: default.floatingPanel.sizeScale).coerceIn(0.75f, 1.35f),
                    alpha = (p[Keys.FP_ALPHA] ?: default.floatingPanel.alpha).coerceIn(0.45f, 1.0f),
                    compactMode = p[Keys.FP_COMPACT] ?: default.floatingPanel.compactMode,
                    showStartPause = p[Keys.FP_SHOW_START_PAUSE] ?: default.floatingPanel.showStartPause,
                    showStop = p[Keys.FP_SHOW_STOP] ?: default.floatingPanel.showStop,
                    showAddPoint = p[Keys.FP_SHOW_ADD_POINT] ?: default.floatingPanel.showAddPoint,
                    showAddSwipe = p[Keys.FP_SHOW_ADD_SWIPE] ?: default.floatingPanel.showAddSwipe,
                    showMinimize = p[Keys.FP_SHOW_MINIMIZE] ?: default.floatingPanel.showMinimize
                ),
                layout = DashboardLayoutConfig(
                    preset = parseEnum(p[Keys.LAYOUT_PRESET], default.layout.preset),
                    density = parseEnum(p[Keys.LAYOUT_DENSITY], default.layout.density),
                    arrangement = parseEnum(p[Keys.LAYOUT_ARRANGEMENT], default.layout.arrangement),
                    navigationStyle = parseEnum(p[Keys.LAYOUT_NAV_STYLE], default.layout.navigationStyle),
                    showCompactToolbar = p[Keys.LAYOUT_COMPACT_TOOLBAR] ?: default.layout.showCompactToolbar,
                    showStatsCard = p[Keys.LAYOUT_SHOW_STATS] ?: default.layout.showStatsCard,
                    showPermissionCard = p[Keys.LAYOUT_SHOW_PERMS] ?: default.layout.showPermissionCard,
                    showQuickActionsCard = p[Keys.LAYOUT_SHOW_QUICK] ?: default.layout.showQuickActionsCard,
                    showRecentProfilesCard = p[Keys.LAYOUT_SHOW_PROFILES] ?: default.layout.showRecentProfilesCard,
                    showRecentActivityCard = p[Keys.LAYOUT_SHOW_ACTIVITY] ?: default.layout.showRecentActivityCard
                ),
                safety = SafetyLimitsConfig(
                    preset = parseEnum(p[Keys.SAFETY_PRESET], default.safety.preset),
                    maxSessionDurationSec = p[Keys.SAFETY_MAX_DURATION_SEC] ?: default.safety.maxSessionDurationSec,
                    maxActionCount = p[Keys.SAFETY_MAX_ACTIONS] ?: default.safety.maxActionCount,
                    maxRepetitionCount = p[Keys.SAFETY_MAX_REPS] ?: default.safety.maxRepetitionCount,
                    minSafeIntervalMs = p[Keys.SAFETY_MIN_INTERVAL_MS] ?: default.safety.minSafeIntervalMs,
                    stopOnExecutionError = p[Keys.SAFETY_STOP_ON_ERROR] ?: default.safety.stopOnExecutionError,
                    preventDuplicateSessions = p[Keys.SAFETY_PREVENT_DUPLICATES] ?: default.safety.preventDuplicateSessions
                ),
                language = parseEnum(p[Keys.APP_LANGUAGE], default.language),
                motionMode = parseEnum(p[Keys.MOTION_MODE], default.motionMode),
                calmMode = p[Keys.CALM_MODE] ?: default.calmMode,
                hasSeenPromo = p[Keys.HAS_SEEN_PROMO] ?: default.hasSeenPromo,
                localAccountEnabled = p[Keys.LOCAL_ACCOUNT_ENABLED] ?: default.localAccountEnabled,
                localAccountName = p[Keys.LOCAL_ACCOUNT_NAME] ?: default.localAccountName,
                activeScenePack = parseEnum(p[Keys.ACTIVE_SCENE_PACK], default.activeScenePack),
                starEasterEggUnlocked = p[Keys.STAR_EASTER_EGG_UNLOCKED] ?: default.starEasterEggUnlocked
            )
        }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.anamolPreferencesStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateKeepScreenOn(enabled: Boolean) {
        context.anamolPreferencesStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun updateHapticFeedback(enabled: Boolean) {
        context.anamolPreferencesStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun updateClickDefaults(
        intervalMs: Long,
        initialDelayMs: Long,
        longPressMs: Long,
        countdownSec: Int
    ) {
        context.anamolPreferencesStore.edit {
            it[Keys.CLICK_INTERVAL_MS] = intervalMs.coerceAtLeast(25L)
            it[Keys.CLICK_INITIAL_DELAY_MS] = initialDelayMs.coerceAtLeast(0L)
            it[Keys.CLICK_LONG_PRESS_MS] = longPressMs.coerceAtLeast(100L)
            it[Keys.CLICK_COUNTDOWN_SEC] = countdownSec.coerceIn(0, 60)
        }
    }

    suspend fun updateSwipeDefaults(durationMs: Long, delayMs: Long, repetitions: Int) {
        context.anamolPreferencesStore.edit {
            it[Keys.SWIPE_DURATION_MS] = durationMs.coerceIn(50L, 10_000L)
            it[Keys.SWIPE_DELAY_MS] = delayMs.coerceAtLeast(0L)
            it[Keys.SWIPE_REPETITIONS] = repetitions.coerceIn(1, 10_000)
        }
    }

    suspend fun updateFloatingPanel(config: FloatingPanelConfig) {
        context.anamolPreferencesStore.edit {
            it[Keys.FP_X] = config.xOffset
            it[Keys.FP_Y] = config.yOffset
            it[Keys.FP_SCALE] = config.sizeScale.coerceIn(0.75f, 1.35f)
            it[Keys.FP_ALPHA] = config.alpha.coerceIn(0.45f, 1.0f)
            it[Keys.FP_COMPACT] = config.compactMode
            it[Keys.FP_SHOW_START_PAUSE] = config.showStartPause
            it[Keys.FP_SHOW_STOP] = config.showStop
            it[Keys.FP_SHOW_ADD_POINT] = config.showAddPoint
            it[Keys.FP_SHOW_ADD_SWIPE] = config.showAddSwipe
            it[Keys.FP_SHOW_MINIMIZE] = config.showMinimize
        }
    }

    suspend fun updateLayout(config: DashboardLayoutConfig) {
        context.anamolPreferencesStore.edit {
            it[Keys.LAYOUT_PRESET] = config.preset.name
            it[Keys.LAYOUT_DENSITY] = config.density.name
            it[Keys.LAYOUT_ARRANGEMENT] = config.arrangement.name
            it[Keys.LAYOUT_NAV_STYLE] = config.navigationStyle.name
            it[Keys.LAYOUT_COMPACT_TOOLBAR] = config.showCompactToolbar
            it[Keys.LAYOUT_SHOW_STATS] = config.showStatsCard
            it[Keys.LAYOUT_SHOW_PERMS] = config.showPermissionCard
            it[Keys.LAYOUT_SHOW_QUICK] = config.showQuickActionsCard
            it[Keys.LAYOUT_SHOW_PROFILES] = config.showRecentProfilesCard
            it[Keys.LAYOUT_SHOW_ACTIVITY] = config.showRecentActivityCard
        }
    }

    suspend fun updateSafety(config: SafetyLimitsConfig) {
        context.anamolPreferencesStore.edit {
            it[Keys.SAFETY_PRESET] = config.preset.name
            it[Keys.SAFETY_MAX_DURATION_SEC] = config.maxSessionDurationSec.coerceIn(10, 86_400)
            it[Keys.SAFETY_MAX_ACTIONS] = config.maxActionCount.coerceIn(10, 100_000)
            it[Keys.SAFETY_MAX_REPS] = config.maxRepetitionCount.coerceIn(1, 50_000)
            it[Keys.SAFETY_MIN_INTERVAL_MS] = config.minSafeIntervalMs.coerceIn(25L, 5_000L)
            it[Keys.SAFETY_STOP_ON_ERROR] = config.stopOnExecutionError
            it[Keys.SAFETY_PREVENT_DUPLICATES] = config.preventDuplicateSessions
        }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.anamolPreferencesStore.edit { it[Keys.APP_LANGUAGE] = language.name }
    }

    suspend fun updateMotionMode(mode: MotionMode) {
        context.anamolPreferencesStore.edit { it[Keys.MOTION_MODE] = mode.name }
    }

    suspend fun updateCalmMode(enabled: Boolean) {
        context.anamolPreferencesStore.edit { it[Keys.CALM_MODE] = enabled }
    }

    suspend fun updateHasSeenPromo(seen: Boolean) {
        context.anamolPreferencesStore.edit { it[Keys.HAS_SEEN_PROMO] = seen }
    }

    suspend fun updateLocalAccount(enabled: Boolean, name: String) {
        context.anamolPreferencesStore.edit {
            it[Keys.LOCAL_ACCOUNT_ENABLED] = enabled
            it[Keys.LOCAL_ACCOUNT_NAME] = name.trim().take(40)
        }
    }

    suspend fun updateScenePack(pack: ScenePack) {
        context.anamolPreferencesStore.edit { it[Keys.ACTIVE_SCENE_PACK] = pack.name }
    }

    suspend fun unlockStarEasterEgg() {
        context.anamolPreferencesStore.edit { it[Keys.STAR_EASTER_EGG_UNLOCKED] = true }
    }

    suspend fun resetToDefaults() {
        context.anamolPreferencesStore.edit { it.clear() }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
