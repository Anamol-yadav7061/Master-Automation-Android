package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "device_calibrations")
data class DeviceCalibrationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileName: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val densityDpi: Int,
    val orientation: String,
    val deviceModel: String,
    val isActive: Boolean,
    val updatedAt: Long
)

@Entity(tableName = "recorded_sessions")
data class RecordedSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val actionsJson: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val actionCount: Int,
    val totalDurationMs: Long,
    val createdAt: Long
)

@Entity(tableName = "execution_replays")
data class ExecutionReplayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workflowId: Long,
    val workflowName: String,
    val status: String,
    val modeLabel: String,
    val startedAt: Long,
    val endedAt: Long,
    val totalDurationMs: Long,
    val actionsCompleted: Int,
    val actionsFailed: Int,
    val eventsJson: String,
    val diagnosticsSummary: String
)

@Entity(tableName = "recovery_history")
data class RecoveryHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workflowName: String,
    val nodeId: String,
    val errorCode: String,
    val strategy: String,
    val attemptsUsed: Int,
    val outcome: String,
    val message: String,
    val createdAt: Long
)

@Entity(tableName = "installed_plugins")
data class InstalledPluginEntity(
    @PrimaryKey val pluginId: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val minApiLevel: Int,
    val maxApiLevel: Int,
    val declaredCapabilitiesJson: String,
    val approvedCapabilitiesJson: String,
    val isEnabled: Boolean,
    val installedAt: Long
)

@Entity(tableName = "custom_shortcuts")
data class CustomShortcutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val commandKey: String,
    val targetRoute: String,
    val iconName: String,
    val isFavorite: Boolean,
    val usageCount: Int,
    val lastUsedAt: Long
)

@Entity(tableName = "privacy_audit_logs")
data class PrivacyAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val action: String,
    val detail: String,
    val createdAt: Long
)
