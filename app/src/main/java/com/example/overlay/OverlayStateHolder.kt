package com.example.overlay

import com.example.core.model.ProfileType
import com.example.domain.model.ClickConfig
import com.example.domain.model.ClickPoint
import com.example.domain.model.SwipeConfig
import com.example.domain.model.SwipeSegment
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface OverlayEvent {
    data class PointAdded(val point: ClickPoint) : OverlayEvent
    data class SwipeAdded(val segment: SwipeSegment) : OverlayEvent
    data class PanelPositionChanged(val x: Int, val y: Int) : OverlayEvent
    data class StatusMessage(val message: String) : OverlayEvent
}

/**
 * Shared runtime state linking the Compose UI, AutomationController, and FloatingPanelService.
 */
object OverlayStateHolder {
    private val _isPanelRunning = MutableStateFlow(false)
    val isPanelRunning: StateFlow<Boolean> = _isPanelRunning.asStateFlow()

    private val _activeMode = MutableStateFlow(ProfileType.CLICK)
    val activeMode: StateFlow<ProfileType> = _activeMode.asStateFlow()

    private val _clickConfig = MutableStateFlow(ClickConfig())
    val clickConfig: StateFlow<ClickConfig> = _clickConfig.asStateFlow()

    private val _swipeConfig = MutableStateFlow(SwipeConfig())
    val swipeConfig: StateFlow<SwipeConfig> = _swipeConfig.asStateFlow()

    private val _events = MutableSharedFlow<OverlayEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<OverlayEvent> = _events.asSharedFlow()

    fun setPanelRunning(running: Boolean) {
        _isPanelRunning.value = running
    }

    fun setActiveMode(mode: ProfileType) {
        _activeMode.value = mode
    }

    fun updateClickConfig(config: ClickConfig) {
        _clickConfig.value = config
    }

    fun updateSwipeConfig(config: SwipeConfig) {
        _swipeConfig.value = config
    }

    fun emitPointAdded(point: ClickPoint) {
        _events.tryEmit(OverlayEvent.PointAdded(point))
    }

    fun emitSwipeAdded(segment: SwipeSegment) {
        _events.tryEmit(OverlayEvent.SwipeAdded(segment))
    }

    fun emitPositionChanged(x: Int, y: Int) {
        _events.tryEmit(OverlayEvent.PanelPositionChanged(x, y))
    }

    fun emitStatus(message: String) {
        _events.tryEmit(OverlayEvent.StatusMessage(message))
    }
}
