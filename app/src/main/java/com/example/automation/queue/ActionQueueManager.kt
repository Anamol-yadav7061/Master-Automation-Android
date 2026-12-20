package com.example.automation.queue

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class QueuedActionStatus(val label: String) {
    PENDING("Pending"),
    RUNNING("Running"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

data class QueuedAction(
    val id: String = "qa_${UUID.randomUUID().toString().take(8)}",
    val workflowId: Long,
    val title: String,
    val subtitle: String = "",
    val dedupeKey: String = "${workflowId}_$title",
    val status: QueuedActionStatus = QueuedActionStatus.PENDING,
    val errorMessage: String? = null,
    val durationMs: Long = 0L,
    val enqueuedAt: Long = System.currentTimeMillis()
)

data class ActionQueueState(
    val items: List<QueuedAction> = emptyList(),
    val isPaused: Boolean = false,
    val isProcessing: Boolean = false,
    val currentActionId: String? = null,
    val maxQueueSize: Int = 50,
    val lastNotice: String? = null
) {
    val pendingCount: Int get() = items.count { it.status == QueuedActionStatus.PENDING }
    val completedCount: Int get() = items.count { it.status == QueuedActionStatus.COMPLETED }
    val failedCount: Int get() = items.count { it.status == QueuedActionStatus.FAILED }
    val totalQueueDurationMs: Long get() = items.sumOf { it.durationMs }
    val progressFraction: Float
        get() = if (items.isEmpty()) 0f else (completedCount + failedCount).toFloat() / items.size.toFloat()
}

/**
 * Phase 5 Feature 14 — Safety-bounded Action Queue Manager.
 * Supports enqueue with duplicate guard, reorder, pause, resume, cancel, and Emergency Stop clear.
 */
class ActionQueueManager(private val maxQueueLimit: Int = 50) {

    private val _state = MutableStateFlow(ActionQueueState(maxQueueSize = maxQueueLimit))
    val state: StateFlow<ActionQueueState> = _state.asStateFlow()

    fun enqueue(action: QueuedAction, preventDuplicates: Boolean = true): Result<QueuedAction> {
        val current = _state.value
        val activePending = current.items.count { it.status == QueuedActionStatus.PENDING || it.status == QueuedActionStatus.RUNNING }
        if (activePending >= maxQueueLimit) {
            val msg = "Queue safety limit reached ($maxQueueLimit pending actions)."
            _state.value = current.copy(lastNotice = msg)
            return Result.failure(IllegalStateException(msg))
        }
        if (preventDuplicates && current.items.any { it.dedupeKey == action.dedupeKey && it.status == QueuedActionStatus.PENDING }) {
            val msg = "Duplicate action \"${action.title}\" blocked."
            _state.value = current.copy(lastNotice = msg)
            return Result.failure(IllegalArgumentException(msg))
        }
        _state.value = current.copy(items = current.items + action, lastNotice = "Queued \"${action.title}\".")
        return Result.success(action)
    }

    fun reorderPending(fromId: String, moveUp: Boolean): Boolean {
        val list = _state.value.items.toMutableList()
        val idx = list.indexOfFirst { it.id == fromId }
        if (idx == -1 || list[idx].status != QueuedActionStatus.PENDING) return false
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in list.indices || list[targetIdx].status != QueuedActionStatus.PENDING) return false
        val moved = list.removeAt(idx)
        list.add(targetIdx, moved)
        _state.value = _state.value.copy(items = list)
        return true
    }

    fun pause() {
        _state.value = _state.value.copy(isPaused = true, lastNotice = "Queue paused.")
    }

    fun resume() {
        _state.value = _state.value.copy(isPaused = false, lastNotice = "Queue resumed.")
    }

    fun cancelAction(actionId: String) {
        val list = _state.value.items.map { item ->
            if (item.id == actionId && (item.status == QueuedActionStatus.PENDING || item.status == QueuedActionStatus.RUNNING)) {
                item.copy(status = QueuedActionStatus.CANCELLED)
            } else item
        }
        val currId = if (_state.value.currentActionId == actionId) null else _state.value.currentActionId
        _state.value = _state.value.copy(items = list, currentActionId = currId, lastNotice = "Cancelled queued action.")
    }

    fun emergencyCancelAll() {
        val list = _state.value.items.map { item ->
            if (item.status == QueuedActionStatus.PENDING || item.status == QueuedActionStatus.RUNNING) {
                item.copy(status = QueuedActionStatus.CANCELLED)
            } else item
        }
        _state.value = _state.value.copy(
            items = list,
            isPaused = true,
            isProcessing = false,
            currentActionId = null,
            lastNotice = "Emergency Stop cancelled all queued actions."
        )
    }

    fun clearFinished() {
        val remaining = _state.value.items.filter { it.status == QueuedActionStatus.PENDING || it.status == QueuedActionStatus.RUNNING }
        _state.value = _state.value.copy(items = remaining, lastNotice = "Cleared completed queue items.")
    }

    fun popNextPending(): QueuedAction? {
        val s = _state.value
        if (s.isPaused) return null
        val next = s.items.firstOrNull { it.status == QueuedActionStatus.PENDING } ?: return null
        val updated = s.items.map { if (it.id == next.id) it.copy(status = QueuedActionStatus.RUNNING) else it }
        _state.value = s.copy(items = updated, isProcessing = true, currentActionId = next.id)
        return next.copy(status = QueuedActionStatus.RUNNING)
    }

    fun markCompleted(actionId: String, durationMs: Long) {
        val updated = _state.value.items.map {
            if (it.id == actionId) it.copy(status = QueuedActionStatus.COMPLETED, durationMs = durationMs) else it
        }
        val stillPending = updated.any { it.status == QueuedActionStatus.PENDING }
        _state.value = _state.value.copy(
            items = updated,
            isProcessing = stillPending && !_state.value.isPaused,
            currentActionId = if (_state.value.currentActionId == actionId) null else _state.value.currentActionId
        )
    }

    fun markFailed(actionId: String, error: String, durationMs: Long = 0L) {
        val updated = _state.value.items.map {
            if (it.id == actionId) it.copy(status = QueuedActionStatus.FAILED, errorMessage = error, durationMs = durationMs) else it
        }
        _state.value = _state.value.copy(
            items = updated,
            isProcessing = false,
            currentActionId = null,
            lastNotice = "Queue action failed: $error"
        )
    }
}
