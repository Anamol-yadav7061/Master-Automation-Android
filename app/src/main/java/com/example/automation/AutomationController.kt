package com.example.automation

import com.example.automation.clickengine.ClickEngine
import com.example.automation.swipeengine.SwipeEngine
import com.example.core.model.AutomationStatus
import com.example.core.model.ProfileType
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SessionCompletionStatus
import com.example.domain.model.ActiveSessionTelemetry
import com.example.domain.model.ClickConfig
import com.example.domain.model.SessionHistoryRecord
import com.example.domain.model.SwipeConfig
import com.example.domain.repository.HistoryRepository
import com.example.safety.SafetyCheckResult
import com.example.safety.SafetyGuard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class AutomationController(
    private val historyRepository: HistoryRepository,
    private val dispatcherProvider: () -> GestureDispatcher?,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val _telemetry = MutableStateFlow(ActiveSessionTelemetry())
    val telemetry: StateFlow<ActiveSessionTelemetry> = _telemetry.asStateFlow()

    private val isPaused = AtomicBoolean(false)
    private val isStopped = AtomicBoolean(false)
    private val isEmergencyStopped = AtomicBoolean(false)

    private var activeJob: Job? = null

    fun startClickSession(
        title: String,
        config: ClickConfig,
        safetyLimits: SafetyLimitsConfig
    ): SafetyCheckResult {
        val guard = SafetyGuard(safetyLimits)
        val runningNow = activeJob?.isActive == true
        val startCheck = guard.canStartSession(runningNow)
        if (startCheck is SafetyCheckResult.Blocked) {
            updateError(startCheck.reason)
            return startCheck
        }

        val dispatcher = dispatcherProvider()
        if (dispatcher == null || !dispatcher.isReady) {
            val msg = "Enable MASTER AUTOMATION Accessibility Service in Permission Center before starting."
            updateError(msg)
            return SafetyCheckResult.Blocked(msg)
        }

        resetFlags()
        val startedAt = System.currentTimeMillis()
        activeJob = scope.launch {
            try {
                runCountdown(
                    seconds = config.countdownSeconds,
                    type = ProfileType.CLICK,
                    title = title
                )
                if (isStopped.get() || isEmergencyStopped.get()) {
                    recordEnd(
                        title,
                        ProfileType.CLICK,
                        config.mode.label,
                        startedAt,
                        0,
                        if (isEmergencyStopped.get()) SessionCompletionStatus.EMERGENCY_STOPPED
                        else SessionCompletionStatus.STOPPED_BY_USER,
                        null
                    )
                    return@launch
                }

                _telemetry.value = ActiveSessionTelemetry(
                    status = AutomationStatus.RUNNING,
                    activeType = ProfileType.CLICK,
                    sessionTitle = title,
                    targetRepetitions = guard.effectiveRepetitionCount(config.repetitionCount, config.infiniteLoop),
                    isInfinite = config.infiniteLoop,
                    statusMessage = "Executing ${config.mode.label}…"
                )

                val engine = ClickEngine(dispatcher, guard)
                val summary = engine.run(
                    config = config,
                    isPaused = { isPaused.get() },
                    isStopped = { isStopped.get() },
                    isEmergencyStopped = { isEmergencyStopped.get() },
                    onProgress = { progress ->
                        if (!isPaused.get() && !isStopped.get() && !isEmergencyStopped.get()) {
                            _telemetry.value = _telemetry.value.copy(
                                status = AutomationStatus.RUNNING,
                                actionsExecuted = progress.actionsExecuted,
                                currentRepetition = progress.currentRepetition,
                                targetRepetitions = progress.targetRepetitions,
                                isInfinite = progress.isInfinite,
                                elapsedMs = progress.elapsedMs,
                                activePointIndex = progress.activePointIndex,
                                statusMessage = progress.statusMessage
                            )
                        }
                    }
                )

                recordEnd(
                    title = title,
                    type = ProfileType.CLICK,
                    modeLabel = config.mode.label,
                    startedAt = startedAt,
                    actions = summary.actionsExecuted,
                    status = summary.completionStatus,
                    error = summary.errorMessage
                )
            } catch (_: CancellationException) {
                recordEnd(
                    title = title,
                    type = ProfileType.CLICK,
                    modeLabel = config.mode.label,
                    startedAt = startedAt,
                    actions = _telemetry.value.actionsExecuted,
                    status = if (isEmergencyStopped.get()) SessionCompletionStatus.EMERGENCY_STOPPED
                    else SessionCompletionStatus.STOPPED_BY_USER,
                    error = null
                )
            }
        }
        return SafetyCheckResult.Allowed
    }

    fun startSwipeSession(
        title: String,
        config: SwipeConfig,
        safetyLimits: SafetyLimitsConfig
    ): SafetyCheckResult {
        val guard = SafetyGuard(safetyLimits)
        val runningNow = activeJob?.isActive == true
        val startCheck = guard.canStartSession(runningNow)
        if (startCheck is SafetyCheckResult.Blocked) {
            updateError(startCheck.reason)
            return startCheck
        }

        val dispatcher = dispatcherProvider()
        if (dispatcher == null || !dispatcher.isReady) {
            val msg = "Enable MASTER AUTOMATION Accessibility Service in Permission Center before starting."
            updateError(msg)
            return SafetyCheckResult.Blocked(msg)
        }

        resetFlags()
        val startedAt = System.currentTimeMillis()
        activeJob = scope.launch {
            try {
                runCountdown(
                    seconds = config.countdownSeconds,
                    type = ProfileType.SWIPE,
                    title = title
                )
                if (isStopped.get() || isEmergencyStopped.get()) {
                    recordEnd(
                        title,
                        ProfileType.SWIPE,
                        config.direction.label,
                        startedAt,
                        0,
                        if (isEmergencyStopped.get()) SessionCompletionStatus.EMERGENCY_STOPPED
                        else SessionCompletionStatus.STOPPED_BY_USER,
                        null
                    )
                    return@launch
                }

                _telemetry.value = ActiveSessionTelemetry(
                    status = AutomationStatus.RUNNING,
                    activeType = ProfileType.SWIPE,
                    sessionTitle = title,
                    targetRepetitions = guard.effectiveRepetitionCount(config.repetitionCount, config.infiniteLoop),
                    isInfinite = config.infiniteLoop,
                    statusMessage = "Executing ${config.direction.label} swipe…"
                )

                val engine = SwipeEngine(dispatcher, guard)
                val summary = engine.run(
                    config = config,
                    isPaused = { isPaused.get() },
                    isStopped = { isStopped.get() },
                    isEmergencyStopped = { isEmergencyStopped.get() },
                    onProgress = { progress ->
                        if (!isPaused.get() && !isStopped.get() && !isEmergencyStopped.get()) {
                            _telemetry.value = _telemetry.value.copy(
                                status = AutomationStatus.RUNNING,
                                actionsExecuted = progress.actionsExecuted,
                                currentRepetition = progress.currentRepetition,
                                targetRepetitions = progress.targetRepetitions,
                                isInfinite = progress.isInfinite,
                                elapsedMs = progress.elapsedMs,
                                activePointIndex = progress.activePointIndex,
                                statusMessage = progress.statusMessage
                            )
                        }
                    }
                )

                recordEnd(
                    title = title,
                    type = ProfileType.SWIPE,
                    modeLabel = config.direction.label,
                    startedAt = startedAt,
                    actions = summary.actionsExecuted,
                    status = summary.completionStatus,
                    error = summary.errorMessage
                )
            } catch (_: CancellationException) {
                recordEnd(
                    title = title,
                    type = ProfileType.SWIPE,
                    modeLabel = config.direction.label,
                    startedAt = startedAt,
                    actions = _telemetry.value.actionsExecuted,
                    status = if (isEmergencyStopped.get()) SessionCompletionStatus.EMERGENCY_STOPPED
                    else SessionCompletionStatus.STOPPED_BY_USER,
                    error = null
                )
            }
        }
        return SafetyCheckResult.Allowed
    }

    fun pause() {
        if (activeJob?.isActive == true && _telemetry.value.status == AutomationStatus.RUNNING) {
            isPaused.set(true)
            _telemetry.value = _telemetry.value.copy(
                status = AutomationStatus.PAUSED,
                statusMessage = "Paused by user"
            )
        }
    }

    fun resume() {
        if (activeJob?.isActive == true && _telemetry.value.status == AutomationStatus.PAUSED) {
            isPaused.set(false)
            _telemetry.value = _telemetry.value.copy(
                status = AutomationStatus.RUNNING,
                statusMessage = "Resumed automation…"
            )
        }
    }

    fun stop() {
        isStopped.set(true)
        isPaused.set(false)
        activeJob?.cancel()
    }

    fun emergencyStop() {
        isEmergencyStopped.set(true)
        isStopped.set(true)
        isPaused.set(false)
        activeJob?.cancel()
        _telemetry.value = _telemetry.value.copy(
            status = AutomationStatus.STOPPED,
            statusMessage = "Emergency Stop activated"
        )
    }

    fun onServiceDisconnected() {
        if (activeJob?.isActive == true) {
            isStopped.set(true)
            activeJob?.cancel()
        }
        _telemetry.value = _telemetry.value.copy(
            status = AutomationStatus.ERROR,
            lastError = "Accessibility service disconnected or revoked.",
            statusMessage = "Service disconnected"
        )
    }

    private suspend fun runCountdown(seconds: Int, type: ProfileType, title: String) {
        val safeSec = seconds.coerceIn(0, 60)
        for (remaining in safeSec downTo 1) {
            if (isStopped.get() || isEmergencyStopped.get()) return
            _telemetry.value = ActiveSessionTelemetry(
                status = AutomationStatus.COUNTDOWN,
                activeType = type,
                sessionTitle = title,
                countdownRemainingSec = remaining,
                statusMessage = "Starting in ${remaining}s…"
            )
            delay(1000L)
        }
    }

    private suspend fun recordEnd(
        title: String,
        type: ProfileType,
        modeLabel: String,
        startedAt: Long,
        actions: Int,
        status: SessionCompletionStatus,
        error: String?
    ) {
        val endedAt = System.currentTimeMillis()
        val duration = (endedAt - startedAt).coerceAtLeast(0L)
        runCatching {
            historyRepository.recordSession(
                SessionHistoryRecord(
                    profileName = title,
                    type = type,
                    modeLabel = modeLabel,
                    startedAt = startedAt,
                    endedAt = endedAt,
                    durationMs = duration,
                    actionsExecuted = actions,
                    completionStatus = status,
                    errorMessage = error
                )
            )
        }
        _telemetry.value = ActiveSessionTelemetry(
            status = when (status) {
                SessionCompletionStatus.COMPLETED -> AutomationStatus.IDLE
                SessionCompletionStatus.ERROR -> AutomationStatus.ERROR
                SessionCompletionStatus.SAFETY_LIMIT_REACHED -> AutomationStatus.STOPPED
                else -> AutomationStatus.STOPPED
            },
            activeType = type,
            sessionTitle = title,
            actionsExecuted = actions,
            elapsedMs = duration,
            lastError = error,
            statusMessage = error ?: "${status.label} ($actions actions)"
        )
    }

    private fun updateError(message: String) {
        _telemetry.value = _telemetry.value.copy(
            status = AutomationStatus.ERROR,
            lastError = message,
            statusMessage = message
        )
    }

    private fun resetFlags() {
        isPaused.set(false)
        isStopped.set(false)
        isEmergencyStopped.set(false)
    }
}
