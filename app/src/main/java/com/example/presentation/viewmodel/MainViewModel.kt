package com.example.presentation.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AnamolApp
import com.example.automation.AnamolAccessibilityService
import com.example.automation.swipeengine.SwipeEngine
import com.example.core.model.AppLanguage
import com.example.core.model.AppSettings
import com.example.core.model.CardArrangement
import com.example.core.model.ClickMode
import com.example.core.model.DashboardLayoutConfig
import com.example.core.model.FloatingPanelConfig
import com.example.core.model.InformationDensity
import com.example.core.model.LayoutPreset
import com.example.core.model.MotionMode
import com.example.core.model.NavigationStyle
import com.example.core.model.ProfileType
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SafetyPreset
import com.example.core.model.ScenePack
import com.example.core.model.SwipeDirection
import com.example.core.model.ThemeMode
import com.example.domain.model.ActiveSessionTelemetry
import com.example.domain.model.AutomationProfile
import com.example.domain.model.ClickConfig
import com.example.domain.model.ClickPoint
import com.example.domain.model.DashboardStats
import com.example.domain.model.PermissionSnapshot
import com.example.domain.model.SessionHistoryRecord
import com.example.domain.model.SwipeConfig
import com.example.domain.model.SwipeSegment
import com.example.overlay.FloatingPanelService
import com.example.overlay.OverlayEvent
import com.example.overlay.OverlayStateHolder
import com.example.safety.SafetyCheckResult
import com.example.storage.StorageSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AnamolApp
    private val profileRepo = app.profileRepository
    private val historyRepo = app.historyRepository
    private val settingsRepo = app.settingsRepository
    private val controller = app.automationController
    private val permissionMonitor = app.permissionMonitor
    private val storageManager = app.storageManager

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val profiles: StateFlow<List<AutomationProfile>> = profileRepo.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentProfiles: StateFlow<List<AutomationProfile>> = profileRepo.observeRecentProfiles(4)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val history: StateFlow<List<SessionHistoryRecord>> = historyRepo.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentHistory: StateFlow<List<SessionHistoryRecord>> = historyRepo.observeRecentHistory(5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<DashboardStats> = combine(
        historyRepo.observeTotalSessions(),
        historyRepo.observeTotalActions(),
        profileRepo.observeProfileCount()
    ) { sessions, actions, count ->
        DashboardStats(sessions, actions, count)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardStats())

    val telemetry: StateFlow<ActiveSessionTelemetry> = controller.telemetry
    val isOverlayRunning: StateFlow<Boolean> = OverlayStateHolder.isPanelRunning

    private val _permissions = MutableStateFlow(permissionMonitor.snapshot())
    val permissions: StateFlow<PermissionSnapshot> = _permissions.asStateFlow()

    private val _storageSummary = MutableStateFlow(storageManager.calculateSummary())
    val storageSummary: StateFlow<StorageSummary> = _storageSummary.asStateFlow()

    private val _clickConfig = MutableStateFlow(ClickConfig())
    val clickConfig: StateFlow<ClickConfig> = _clickConfig.asStateFlow()

    private val _swipeConfig = MutableStateFlow(SwipeConfig())
    val swipeConfig: StateFlow<SwipeConfig> = _swipeConfig.asStateFlow()

    private val _uiNotice = MutableStateFlow<String?>(null)
    val uiNotice: StateFlow<String?> = _uiNotice.asStateFlow()

    init {
        refreshPermissions()
        viewModelScope.launch {
            AnamolAccessibilityService.isConnected.collect {
                refreshPermissions()
            }
        }
        viewModelScope.launch {
            OverlayStateHolder.events.collect { event ->
                when (event) {
                    is OverlayEvent.PointAdded -> {
                        _clickConfig.update { cfg ->
                            val nextPoints = cfg.points + event.point.copy(
                                label = "Target ${cfg.points.size + 1}"
                            )
                            val updated = cfg.copy(points = nextPoints)
                            OverlayStateHolder.updateClickConfig(updated)
                            updated
                        }
                        showNotice("Added target (${event.point.x.toInt()}, ${event.point.y.toInt()})")
                    }
                    is OverlayEvent.SwipeAdded -> {
                        _swipeConfig.update { cfg ->
                            val updated = cfg.copy(segments = cfg.segments + event.segment)
                            OverlayStateHolder.updateSwipeConfig(updated)
                            updated
                        }
                        showNotice("Added swipe segment from overlay")
                    }
                    is OverlayEvent.PanelPositionChanged -> {
                        val current = settings.value.floatingPanel
                        settingsRepo.updateFloatingPanel(
                            current.copy(xOffset = event.x, yOffset = event.y)
                        )
                    }
                    is OverlayEvent.StatusMessage -> showNotice(event.message)
                }
            }
        }
        OverlayStateHolder.updateClickConfig(_clickConfig.value)
        OverlayStateHolder.updateSwipeConfig(_swipeConfig.value)
    }

    fun refreshPermissions() {
        _permissions.value = permissionMonitor.snapshot()
    }

    fun refreshStorage() {
        _storageSummary.value = storageManager.calculateSummary()
    }

    fun showNotice(message: String) {
        _uiNotice.value = message
    }

    fun clearNotice() {
        _uiNotice.value = null
    }

    // ---- Click Config Editing ----
    fun updateClickConfig(transform: (ClickConfig) -> ClickConfig) {
        _clickConfig.update { current ->
            val next = transform(current)
            OverlayStateHolder.updateClickConfig(next)
            OverlayStateHolder.setActiveMode(ProfileType.CLICK)
            next
        }
    }

    fun addClickPoint(x: Float, y: Float) {
        updateClickConfig { cfg ->
            val nextId = (cfg.points.maxOfOrNull { it.id } ?: 0L) + 1L
            val point = ClickPoint(
                id = nextId,
                x = x,
                y = y,
                delayAfterMs = cfg.intervalMs,
                holdDurationMs = 50L,
                label = "Target ${cfg.points.size + 1}"
            )
            cfg.copy(points = cfg.points + point)
        }
    }

    fun updateClickPoint(updated: ClickPoint) {
        updateClickConfig { cfg ->
            cfg.copy(points = cfg.points.map { if (it.id == updated.id) updated else it })
        }
    }

    fun removeClickPoint(id: Long) {
        updateClickConfig { cfg ->
            cfg.copy(points = cfg.points.filterNot { it.id == id })
        }
    }

    fun moveClickPoint(index: Int, delta: Int) {
        updateClickConfig { cfg ->
            val target = index + delta
            if (index !in cfg.points.indices || target !in cfg.points.indices) return@updateClickConfig cfg
            val mutable = cfg.points.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            cfg.copy(points = mutable)
        }
    }

    // ---- Swipe Config Editing ----
    fun updateSwipeConfig(transform: (SwipeConfig) -> SwipeConfig) {
        _swipeConfig.update { current ->
            val next = transform(current)
            OverlayStateHolder.updateSwipeConfig(next)
            OverlayStateHolder.setActiveMode(ProfileType.SWIPE)
            next
        }
    }

    fun applySwipeDirectionPreset(direction: SwipeDirection) {
        val snap = permissions.value
        val seg = SwipeEngine.buildPresetSegment(
            id = System.currentTimeMillis(),
            direction = direction,
            screenWidth = snap.screenWidthPx.toFloat(),
            screenHeight = snap.screenHeightPx.toFloat(),
            durationMs = settings.value.defaultSwipeDurationMs,
            delayAfterMs = settings.value.defaultSwipeDelayMs
        )
        updateSwipeConfig { cfg ->
            cfg.copy(direction = direction, segments = listOf(seg))
        }
    }

    fun addSwipeSegment(segment: SwipeSegment) {
        updateSwipeConfig { cfg ->
            cfg.copy(segments = cfg.segments + segment)
        }
    }

    fun updateSwipeSegment(updated: SwipeSegment) {
        updateSwipeConfig { cfg ->
            cfg.copy(segments = cfg.segments.map { if (it.id == updated.id) updated else it })
        }
    }

    fun removeSwipeSegment(id: Long) {
        updateSwipeConfig { cfg ->
            cfg.copy(segments = cfg.segments.filterNot { it.id == id })
        }
    }

    // ---- Automation Controls ----
    fun startClickAutomation(title: String = "Click Session") {
        OverlayStateHolder.setActiveMode(ProfileType.CLICK)
        val result = controller.startClickSession(
            title = title,
            config = _clickConfig.value,
            safetyLimits = settings.value.safety
        )
        if (result is SafetyCheckResult.Blocked) {
            showNotice(result.reason)
        }
    }

    fun startSwipeAutomation(title: String = "Swipe Session") {
        OverlayStateHolder.setActiveMode(ProfileType.SWIPE)
        val result = controller.startSwipeSession(
            title = title,
            config = _swipeConfig.value,
            safetyLimits = settings.value.safety
        )
        if (result is SafetyCheckResult.Blocked) {
            showNotice(result.reason)
        }
    }

    fun pauseAutomation() = controller.pause()
    fun resumeAutomation() = controller.resume()
    fun stopAutomation() = controller.stop()
    fun emergencyStop() = controller.emergencyStop()

    // ---- Floating Overlay ----
    fun toggleFloatingPanel() {
        if (OverlayStateHolder.isPanelRunning.value) {
            FloatingPanelService.stop(app)
            showNotice("Floating panel closed.")
        } else {
            val started = FloatingPanelService.start(app)
            if (started) {
                showNotice("Floating panel launched.")
            } else {
                showNotice("Overlay permission required. Enable in Permission Center.")
            }
        }
    }

    fun launchPointPickerOverlay() {
        val started = FloatingPanelService.start(app)
        if (!started) {
            showNotice("Grant Overlay permission first to use the on-screen point selector.")
            return
        }
        val intent = android.content.Intent(app, FloatingPanelService::class.java).apply {
            action = FloatingPanelService.ACTION_TOGGLE_PICKER
        }
        runCatching { app.startService(intent) }
        showNotice("Reticle active — drag to target, tap + POINT to save.")
    }

    // ---- Profiles CRUD ----
    fun saveCurrentClickAsProfile(name: String, description: String) {
        if (name.isBlank()) {
            showNotice("Enter a profile name.")
            return
        }
        val cfg = _clickConfig.value
        viewModelScope.launch {
            profileRepo.saveProfile(
                AutomationProfile(
                    name = name,
                    type = ProfileType.CLICK,
                    description = description,
                    clickMode = cfg.mode,
                    clickPoints = cfg.points,
                    intervalMs = cfg.intervalMs,
                    initialDelayMs = cfg.initialDelayMs,
                    longPressDurationMs = cfg.longPressDurationMs,
                    repetitionCount = cfg.repetitionCount,
                    infiniteLoop = cfg.infiniteLoop,
                    countdownSeconds = cfg.countdownSeconds,
                    maxDurationSeconds = cfg.maxDurationSeconds
                )
            )
            refreshStorage()
            showNotice("Saved click profile \"$name\".")
        }
    }

    fun saveCurrentSwipeAsProfile(name: String, description: String) {
        if (name.isBlank()) {
            showNotice("Enter a profile name.")
            return
        }
        val cfg = _swipeConfig.value
        viewModelScope.launch {
            profileRepo.saveProfile(
                AutomationProfile(
                    name = name,
                    type = ProfileType.SWIPE,
                    description = description,
                    swipeDirection = cfg.direction,
                    swipeSegments = cfg.segments,
                    intervalMs = cfg.delayBetweenSwipesMs,
                    repetitionCount = cfg.repetitionCount,
                    infiniteLoop = cfg.infiniteLoop,
                    countdownSeconds = cfg.countdownSeconds,
                    maxDurationSeconds = cfg.maxDurationSeconds
                )
            )
            refreshStorage()
            showNotice("Saved swipe profile \"$name\".")
        }
    }

    fun createEmptyProfile(name: String, description: String, type: ProfileType) {
        if (name.isBlank()) return
        val snap = permissions.value
        viewModelScope.launch {
            val profile = if (type == ProfileType.CLICK) {
                AutomationProfile(
                    name = name,
                    type = ProfileType.CLICK,
                    description = description,
                    clickMode = ClickMode.SINGLE,
                    clickPoints = listOf(
                        ClickPoint(
                            id = 1L,
                            x = snap.screenWidthPx * 0.5f,
                            y = snap.screenHeightPx * 0.5f,
                            delayAfterMs = settings.value.defaultClickIntervalMs,
                            label = "Target 1"
                        )
                    ),
                    intervalMs = settings.value.defaultClickIntervalMs,
                    initialDelayMs = settings.value.defaultInitialDelayMs,
                    longPressDurationMs = settings.value.defaultLongPressMs,
                    repetitionCount = 10,
                    countdownSeconds = settings.value.defaultCountdownSec
                )
            } else {
                AutomationProfile(
                    name = name,
                    type = ProfileType.SWIPE,
                    description = description,
                    swipeDirection = SwipeDirection.VERTICAL,
                    swipeSegments = listOf(
                        SwipeEngine.buildPresetSegment(
                            id = 1L,
                            direction = SwipeDirection.VERTICAL,
                            screenWidth = snap.screenWidthPx.toFloat(),
                            screenHeight = snap.screenHeightPx.toFloat(),
                            durationMs = settings.value.defaultSwipeDurationMs,
                            delayAfterMs = settings.value.defaultSwipeDelayMs
                        )
                    ),
                    intervalMs = settings.value.defaultSwipeDelayMs,
                    repetitionCount = settings.value.defaultSwipeRepetitions,
                    countdownSeconds = settings.value.defaultCountdownSec
                )
            }
            profileRepo.saveProfile(profile)
            refreshStorage()
            showNotice("Created profile \"$name\".")
        }
    }

    fun renameAndEditProfile(profile: AutomationProfile, newName: String, newDescription: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            profileRepo.updateProfile(profile.copy(name = newName, description = newDescription))
            showNotice("Updated profile \"$newName\".")
        }
    }

    fun toggleProfileFavorite(profile: AutomationProfile) {
        viewModelScope.launch {
            profileRepo.toggleFavorite(profile.id, !profile.isFavorite)
        }
    }

    fun duplicateProfile(profile: AutomationProfile) {
        viewModelScope.launch {
            profileRepo.duplicateProfile(profile.id)
            refreshStorage()
            showNotice("Duplicated \"${profile.name}\".")
        }
    }

    fun deleteProfile(profile: AutomationProfile) {
        viewModelScope.launch {
            profileRepo.deleteProfile(profile.id)
            refreshStorage()
            showNotice("Deleted \"${profile.name}\".")
        }
    }

    fun loadProfile(profile: AutomationProfile) {
        if (profile.type == ProfileType.CLICK) {
            updateClickConfig {
                ClickConfig(
                    mode = profile.clickMode,
                    points = profile.clickPoints.ifEmpty {
                        listOf(ClickPoint(1L, 540f, 1230f, profile.intervalMs, 50L, "Target 1"))
                    },
                    intervalMs = profile.intervalMs,
                    initialDelayMs = profile.initialDelayMs,
                    longPressDurationMs = profile.longPressDurationMs,
                    repetitionCount = profile.repetitionCount,
                    infiniteLoop = profile.infiniteLoop,
                    countdownSeconds = profile.countdownSeconds,
                    maxDurationSeconds = profile.maxDurationSeconds
                )
            }
        } else {
            updateSwipeConfig {
                SwipeConfig(
                    direction = profile.swipeDirection,
                    segments = profile.swipeSegments.ifEmpty {
                        listOf(
                            SwipeEngine.buildPresetSegment(
                                1L,
                                profile.swipeDirection,
                                permissions.value.screenWidthPx.toFloat(),
                                permissions.value.screenHeightPx.toFloat()
                            )
                        )
                    },
                    delayBetweenSwipesMs = profile.intervalMs,
                    repetitionCount = profile.repetitionCount,
                    infiniteLoop = profile.infiniteLoop,
                    countdownSeconds = profile.countdownSeconds,
                    maxDurationSeconds = profile.maxDurationSeconds
                )
            }
        }
        showNotice("Loaded \"${profile.name}\" into ${profile.type.label} Engine.")
    }

    // ---- History ----
    fun deleteHistoryRecord(id: Long) {
        viewModelScope.launch {
            historyRepo.deleteSession(id)
            refreshStorage()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            historyRepo.clearAllHistory()
            refreshStorage()
            showNotice("Local session history cleared.")
        }
    }

    // ---- Settings & Layout ----
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepo.updateThemeMode(mode) }
    fun setKeepScreenOn(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateKeepScreenOn(enabled) }
    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateHapticFeedback(enabled) }

    fun updateClickDefaults(intervalMs: Long, initialDelayMs: Long, longPressMs: Long, countdownSec: Int) {
        viewModelScope.launch {
            settingsRepo.updateClickDefaults(intervalMs, initialDelayMs, longPressMs, countdownSec)
        }
    }

    fun updateSwipeDefaults(durationMs: Long, delayMs: Long, repetitions: Int) {
        viewModelScope.launch {
            settingsRepo.updateSwipeDefaults(durationMs, delayMs, repetitions)
        }
    }

    fun updateFloatingPanelConfig(config: FloatingPanelConfig) {
        viewModelScope.launch { settingsRepo.updateFloatingPanel(config) }
    }

    fun applyLayoutPreset(preset: LayoutPreset) {
        val current = settings.value.layout
        val updated = when (preset) {
            LayoutPreset.DEFAULT_PREMIUM -> DashboardLayoutConfig(preset = preset)
            LayoutPreset.COMPACT -> current.copy(
                preset = preset,
                density = InformationDensity.COMPACT,
                showCompactToolbar = true,
                showRecentActivityCard = true
            )
            LayoutPreset.COMFORTABLE -> current.copy(
                preset = preset,
                density = InformationDensity.RELAXED,
                showCompactToolbar = false,
                showStatsCard = true,
                showRecentProfilesCard = true,
                showRecentActivityCard = true
            )
            LayoutPreset.DASHBOARD -> current.copy(
                preset = preset,
                arrangement = CardArrangement.METRICS_FIRST,
                density = InformationDensity.STANDARD,
                showStatsCard = true,
                showQuickActionsCard = true,
                showPermissionCard = true,
                showRecentProfilesCard = true,
                showRecentActivityCard = true
            )
            LayoutPreset.MINIMAL -> current.copy(
                preset = preset,
                density = InformationDensity.STANDARD,
                showCompactToolbar = true,
                showStatsCard = false,
                showRecentActivityCard = false,
                showQuickActionsCard = true,
                showPermissionCard = true,
                showRecentProfilesCard = true
            )
        }
        viewModelScope.launch { settingsRepo.updateLayout(updated) }
    }

    fun updateLayoutConfig(config: DashboardLayoutConfig) {
        viewModelScope.launch { settingsRepo.updateLayout(config) }
    }

    fun setNavigationStyle(style: NavigationStyle) {
        viewModelScope.launch {
            settingsRepo.updateLayout(settings.value.layout.copy(navigationStyle = style))
        }
    }

    fun applySafetyPreset(preset: SafetyPreset) {
        viewModelScope.launch {
            settingsRepo.updateSafety(
                SafetyLimitsConfig(
                    preset = preset,
                    maxSessionDurationSec = preset.maxSessionDurationSec,
                    maxActionCount = preset.maxActionCount,
                    maxRepetitionCount = preset.maxRepetitionCount,
                    minSafeIntervalMs = preset.minSafeIntervalMs,
                    stopOnExecutionError = preset.stopOnExecutionError,
                    preventDuplicateSessions = settings.value.safety.preventDuplicateSessions
                )
            )
            showNotice("Applied ${preset.label} safety preset.")
        }
    }

    fun updateSafetyLimits(config: SafetyLimitsConfig) {
        viewModelScope.launch { settingsRepo.updateSafety(config) }
    }

    fun clearCache() {
        storageManager.clearCache()
        refreshStorage()
        showNotice("Temporary app cache cleared.")
    }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        settingsRepo.updateLanguage(language)
        showNotice(if (language == AppLanguage.HINDI) "भाषा हिंदी में बदली गई।" else "Language switched to English.")
    }

    fun setMotionMode(mode: MotionMode) = viewModelScope.launch {
        settingsRepo.updateMotionMode(mode)
        showNotice("Motion mode: ${mode.label}")
    }

    fun setCalmMode(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateCalmMode(enabled)
        showNotice(if (enabled) "Calm Mode enabled — static posters active." else "Calm Mode disabled.")
    }

    fun markPromoSeen() = viewModelScope.launch {
        settingsRepo.updateHasSeenPromo(true)
    }

    fun enableLocalAccount(name: String) = viewModelScope.launch {
        val clean = name.trim().ifBlank { "Creator" }
        settingsRepo.updateLocalAccount(true, clean)
        showNotice("Local offline profile \"$clean\" enabled.")
    }

    fun signOutLocalAccount() = viewModelScope.launch {
        settingsRepo.updateLocalAccount(false, "")
        showNotice("Signed out of local profile. Core automation unaffected.")
    }

    fun setActiveScenePack(pack: ScenePack) = viewModelScope.launch {
        settingsRepo.updateScenePack(pack)
        showNotice("Scene Pack: ${pack.label}")
    }

    fun unlockStarEasterEgg() = viewModelScope.launch {
        settingsRepo.unlockStarEasterEgg()
        showNotice("Star constellation unlocked — Star Plaster preview ready!")
    }

    fun resetSettingsToDefault() {
        viewModelScope.launch {
            settingsRepo.resetToDefaults()
            showNotice("All settings reset to Default Premium.")
        }
    }
}
