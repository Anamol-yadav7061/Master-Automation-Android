package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workflows")
data class WorkflowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val category: String,
    val isFavorite: Boolean,
    val isTemplate: Boolean,
    val version: Int,
    val nodesJson: String,
    val connectionsJson: String,
    val groupsJson: String,
    val localVariablesJson: String,
    val safetyConfigJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "custom_blocks")
data class CustomBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String,
    val iconName: String,
    val category: String,
    val version: Int,
    val isFavorite: Boolean,
    val inputPortsJson: String,
    val outputPortsJson: String,
    val parametersJson: String,
    val internalWorkflowJson: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "workflow_variables")
data class WorkflowVariableEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val type: String,
    val value: String,
    val defaultValue: String,
    val isGlobal: Boolean,
    val description: String
)

@Entity(tableName = "workflow_versions")
data class WorkflowVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workflowId: Long,
    val versionNumber: Int,
    val label: String,
    val isAutoSnapshot: Boolean,
    val nodeCount: Int,
    val connectionCount: Int,
    val workflowJson: String,
    val createdAt: Long
)

@Entity(tableName = "scheduled_tasks")
data class ScheduledTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workflowId: Long,
    val workflowName: String,
    val triggerEpochMs: Long,
    val repeatIntervalMinutes: Int,
    val requireAccessibility: Boolean,
    val requireOverlay: Boolean,
    val isEnabled: Boolean,
    val lastRunAt: Long,
    val lastStatus: String,
    val createdAt: Long
)

@Entity(tableName = "crash_checkpoints")
data class CrashCheckpointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workflowId: Long,
    val workflowName: String,
    val currentNodeId: String,
    val actionsExecuted: Int,
    val variablesJson: String,
    val status: String,
    val errorLog: String?,
    val startedAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val fileName: String,
    val isAutoBackup: Boolean,
    val itemSummary: String,
    val createdAt: Long
)
