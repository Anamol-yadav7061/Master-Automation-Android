package com.example.data.repository

import com.example.data.local.db.CustomShortcutDao
import com.example.data.local.db.CustomShortcutEntity
import com.example.data.local.db.DeviceCalibrationDao
import com.example.data.local.db.DeviceCalibrationEntity
import com.example.data.local.db.ExecutionReplayDao
import com.example.data.local.db.ExecutionReplayEntity
import com.example.data.local.db.InstalledPluginDao
import com.example.data.local.db.InstalledPluginEntity
import com.example.data.local.db.PrivacyAuditLogDao
import com.example.data.local.db.PrivacyAuditLogEntity
import com.example.data.local.db.RecordedSessionDao
import com.example.data.local.db.RecordedSessionEntity
import com.example.data.local.db.RecoveryHistoryDao
import com.example.data.local.db.RecoveryHistoryEntity
import com.example.ecosystem.plugin.InstalledPlugin
import com.example.ecosystem.plugin.PluginCapability
import com.example.ecosystem.plugin.PluginManifest
import com.example.ecosystem.plugin.PluginSdk
import com.example.monitoring.ExecutionReplaySummary
import com.example.monitoring.ReplayEvent
import com.example.workflow.recorder.RecordedAction
import com.example.workflow.recorder.WorkflowRecorder
import com.example.workflow.recovery.RecoveryRecord
import com.example.workflow.recovery.RecoveryStrategy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class EcosystemRepository(
    private val calibrationDao: DeviceCalibrationDao,
    private val recordedSessionDao: RecordedSessionDao,
    private val replayDao: ExecutionReplayDao,
    private val recoveryDao: RecoveryHistoryDao,
    private val pluginDao: InstalledPluginDao,
    private val shortcutDao: CustomShortcutDao,
    private val privacyAuditDao: PrivacyAuditLogDao
) {
    // Calibrations
    val calibrations: Flow<List<DeviceCalibrationEntity>> = calibrationDao.observeAll()
    suspend fun saveCalibration(entity: DeviceCalibrationEntity): Long {
        val id = calibrationDao.insert(entity)
        if (entity.isActive) calibrationDao.setActive(id)
        return id
    }
    suspend fun setActiveCalibration(id: Long) = calibrationDao.setActive(id)
    suspend fun deleteCalibration(id: Long) = calibrationDao.deleteById(id)

    // Recordings
    val recordings: Flow<List<RecordedSessionEntity>> = recordedSessionDao.observeAll()
    suspend fun saveRecording(name: String, actions: List<RecordedAction>, w: Int, h: Int): Long {
        val totalMs = actions.sumOf { it.delayBeforeMs + it.durationMs }
        val id = recordedSessionDao.insert(
            RecordedSessionEntity(
                name = name.trim().ifBlank { "Recorded Workflow" },
                actionsJson = WorkflowRecorder.encodeActions(actions),
                screenWidthPx = w,
                screenHeightPx = h,
                actionCount = actions.size,
                totalDurationMs = totalMs,
                createdAt = System.currentTimeMillis()
            )
        )
        logPrivacyEvent("Recording", "Saved recording", "\"$name\" (${actions.size} gestures)")
        return id
    }
    suspend fun deleteRecording(id: Long) = recordedSessionDao.deleteById(id)
    suspend fun clearRecordings() {
        recordedSessionDao.deleteAll()
        logPrivacyEvent("Privacy", "Deleted all recordings", "User cleared local gesture recordings.")
    }

    // Execution Replays
    val replays: Flow<List<ExecutionReplaySummary>> = replayDao.observeRecent().map { list ->
        list.map { e ->
            ExecutionReplaySummary(
                id = e.id,
                workflowId = e.workflowId,
                workflowName = e.workflowName,
                status = e.status,
                modeLabel = e.modeLabel,
                startedAt = e.startedAt,
                endedAt = e.endedAt,
                totalDurationMs = e.totalDurationMs,
                actionsCompleted = e.actionsCompleted,
                actionsFailed = e.actionsFailed,
                events = decodeReplayEvents(e.eventsJson),
                diagnosticsSummary = e.diagnosticsSummary
            )
        }
    }

    suspend fun saveReplay(summary: ExecutionReplaySummary): Long = replayDao.insert(
        ExecutionReplayEntity(
            workflowId = summary.workflowId,
            workflowName = summary.workflowName,
            status = summary.status,
            modeLabel = summary.modeLabel,
            startedAt = summary.startedAt,
            endedAt = summary.endedAt,
            totalDurationMs = summary.totalDurationMs,
            actionsCompleted = summary.actionsCompleted,
            actionsFailed = summary.actionsFailed,
            eventsJson = encodeReplayEvents(summary.events),
            diagnosticsSummary = summary.diagnosticsSummary
        )
    )
    suspend fun clearReplays() = replayDao.deleteAll()

    // Recovery History
    val recoveryHistory: Flow<List<RecoveryRecord>> = recoveryDao.observeRecent().map { list ->
        list.map {
            RecoveryRecord(
                workflowName = it.workflowName,
                nodeId = it.nodeId,
                errorCode = it.errorCode,
                strategy = runCatching { RecoveryStrategy.valueOf(it.strategy) }.getOrDefault(RecoveryStrategy.SAFE_TERMINATE),
                attemptsUsed = it.attemptsUsed,
                outcome = it.outcome,
                message = it.message,
                createdAt = it.createdAt
            )
        }
    }
    suspend fun recordRecovery(rec: RecoveryRecord): Long = recoveryDao.insert(
        RecoveryHistoryEntity(
            workflowName = rec.workflowName,
            nodeId = rec.nodeId,
            errorCode = rec.errorCode,
            strategy = rec.strategy.name,
            attemptsUsed = rec.attemptsUsed,
            outcome = rec.outcome,
            message = rec.message,
            createdAt = rec.createdAt
        )
    )
    suspend fun clearRecoveryHistory() = recoveryDao.deleteAll()

    // Plugins
    val plugins: Flow<List<InstalledPlugin>> = pluginDao.observeAll().map { list ->
        list.map { e ->
            InstalledPlugin(
                manifest = PluginManifest(
                    pluginId = e.pluginId,
                    name = e.name,
                    version = e.version,
                    author = e.author,
                    description = e.description,
                    minAndroidApi = e.minApiLevel,
                    maxAndroidApi = e.maxApiLevel,
                    declaredCapabilities = PluginSdk.decodeCapabilities(e.declaredCapabilitiesJson)
                ),
                approvedCapabilities = PluginSdk.decodeCapabilities(e.approvedCapabilitiesJson),
                isEnabled = e.isEnabled,
                installedAt = e.installedAt
            )
        }
    }
    suspend fun installPlugin(manifest: PluginManifest, approved: Set<PluginCapability>) {
        pluginDao.upsert(
            InstalledPluginEntity(
                pluginId = manifest.pluginId,
                name = manifest.name,
                version = manifest.version,
                author = manifest.author,
                description = manifest.description,
                minApiLevel = manifest.minAndroidApi,
                maxApiLevel = manifest.maxAndroidApi,
                declaredCapabilitiesJson = PluginSdk.encodeCapabilities(manifest.declaredCapabilities),
                approvedCapabilitiesJson = PluginSdk.encodeCapabilities(approved),
                isEnabled = true,
                installedAt = System.currentTimeMillis()
            )
        )
        logPrivacyEvent("Plugin", "Installed plugin", "${manifest.name} v${manifest.version} (${approved.size} caps)")
    }
    suspend fun setPluginEnabled(pluginId: String, enabled: Boolean) = pluginDao.setEnabled(pluginId, enabled)
    suspend fun removePlugin(pluginId: String) {
        pluginDao.deleteById(pluginId)
        logPrivacyEvent("Plugin", "Removed plugin", pluginId)
    }

    // Shortcuts
    val shortcuts: Flow<List<CustomShortcutEntity>> = shortcutDao.observeAll()
    suspend fun saveShortcut(label: String, commandKey: String, route: String): Long =
        shortcutDao.insert(
            CustomShortcutEntity(
                label = label.trim(),
                commandKey = commandKey,
                targetRoute = route,
                iconName = "shortcut",
                isFavorite = true,
                usageCount = 0,
                lastUsedAt = System.currentTimeMillis()
            )
        )
    suspend fun toggleShortcutFavorite(id: Long, fav: Boolean) = shortcutDao.setFavorite(id, fav)
    suspend fun recordShortcutUse(id: Long) = shortcutDao.recordUse(id, System.currentTimeMillis())
    suspend fun deleteShortcut(id: Long) = shortcutDao.deleteById(id)

    // Privacy Audit Logs
    val privacyAuditLogs: Flow<List<PrivacyAuditLogEntity>> = privacyAuditDao.observeRecent()
    suspend fun logPrivacyEvent(category: String, action: String, detail: String) {
        privacyAuditDao.insert(
            PrivacyAuditLogEntity(
                category = category,
                action = action,
                detail = detail,
                createdAt = System.currentTimeMillis()
            )
        )
    }
    suspend fun clearPrivacyAuditLogs() = privacyAuditDao.deleteAll()

    private fun encodeReplayEvents(events: List<ReplayEvent>): String {
        val arr = JSONArray()
        events.forEach { ev ->
            arr.put(
                JSONObject()
                    .put("ts", ev.timestampMs)
                    .put("nodeId", ev.nodeId)
                    .put("label", ev.label)
                    .put("status", ev.status)
                    .put("detail", ev.detail)
                    .put("uri", ev.authorizedScreenshotUri.orEmpty())
            )
        }
        return arr.toString()
    }

    private fun decodeReplayEvents(raw: String): List<ReplayEvent> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            ReplayEvent(
                timestampMs = o.optLong("ts"),
                nodeId = o.optString("nodeId"),
                label = o.optString("label"),
                status = o.optString("status"),
                detail = o.optString("detail"),
                authorizedScreenshotUri = o.optString("uri").ifBlank { null }
            )
        }
    }.getOrDefault(emptyList())
}
