package com.example.data.local.db

import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.model.BackupRecord
import com.example.workflow.model.CrashCheckpoint
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVariable
import com.example.workflow.model.WorkflowVersionSnapshot

fun WorkflowEntity.toDomain(): WorkflowDefinition = WorkflowDefinition(
    id = id,
    name = name,
    description = description,
    category = category,
    isFavorite = isFavorite,
    isTemplate = isTemplate,
    version = version,
    nodes = WorkflowJsonCodec.decodeNodes(nodesJson),
    connections = WorkflowJsonCodec.decodeConnections(connectionsJson),
    groups = WorkflowJsonCodec.decodeGroups(groupsJson),
    localVariables = WorkflowJsonCodec.decodeVariables(localVariablesJson),
    safetyConfig = WorkflowJsonCodec.decodeSafety(safetyConfigJson),
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun WorkflowDefinition.toEntity(): WorkflowEntity = WorkflowEntity(
    id = id,
    name = name.trim().ifBlank { "Untitled Workflow" },
    description = description.trim(),
    category = category.trim().ifBlank { "General" },
    isFavorite = isFavorite,
    isTemplate = isTemplate,
    version = version.coerceAtLeast(1),
    nodesJson = WorkflowJsonCodec.encodeNodes(nodes),
    connectionsJson = WorkflowJsonCodec.encodeConnections(connections),
    groupsJson = WorkflowJsonCodec.encodeGroups(groups),
    localVariablesJson = WorkflowJsonCodec.encodeVariables(localVariables),
    safetyConfigJson = WorkflowJsonCodec.encodeSafety(safetyConfig),
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CustomBlockEntity.toDomain(): CustomBlockDefinition = CustomBlockDefinition(
    id = id,
    name = name,
    description = description,
    iconName = iconName,
    category = category,
    version = version,
    isFavorite = isFavorite,
    inputPorts = WorkflowJsonCodec.decodePorts(inputPortsJson),
    outputPorts = WorkflowJsonCodec.decodePorts(outputPortsJson),
    parameters = WorkflowJsonCodec.decodeCustomParams(parametersJson),
    internalWorkflowJson = internalWorkflowJson,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun CustomBlockDefinition.toEntity(): CustomBlockEntity = CustomBlockEntity(
    id = id,
    name = name.trim().ifBlank { "Custom Block" },
    description = description.trim(),
    iconName = iconName.ifBlank { "extension" },
    category = category.ifBlank { "General" },
    version = version.coerceAtLeast(1),
    isFavorite = isFavorite,
    inputPortsJson = WorkflowJsonCodec.encodePorts(inputPorts),
    outputPortsJson = WorkflowJsonCodec.encodePorts(outputPorts),
    parametersJson = WorkflowJsonCodec.encodeCustomParams(parameters),
    internalWorkflowJson = internalWorkflowJson,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun WorkflowVariableEntity.toDomain(): WorkflowVariable = WorkflowVariable(
    id = id,
    name = name,
    type = runCatching { VariableType.valueOf(type) }.getOrDefault(VariableType.STRING),
    value = value,
    defaultValue = defaultValue,
    isGlobal = isGlobal,
    description = description
)

fun WorkflowVariable.toEntity(): WorkflowVariableEntity = WorkflowVariableEntity(
    id = id,
    name = name.trim(),
    type = type.name,
    value = value,
    defaultValue = defaultValue,
    isGlobal = isGlobal,
    description = description.trim()
)

fun WorkflowVersionEntity.toDomain(): WorkflowVersionSnapshot = WorkflowVersionSnapshot(
    id = id,
    workflowId = workflowId,
    versionNumber = versionNumber,
    label = label,
    isAutoSnapshot = isAutoSnapshot,
    nodeCount = nodeCount,
    connectionCount = connectionCount,
    workflowJson = workflowJson,
    createdAt = createdAt
)

fun WorkflowVersionSnapshot.toEntity(): WorkflowVersionEntity = WorkflowVersionEntity(
    id = id,
    workflowId = workflowId,
    versionNumber = versionNumber,
    label = label.trim().ifBlank { "Snapshot v$versionNumber" },
    isAutoSnapshot = isAutoSnapshot,
    nodeCount = nodeCount,
    connectionCount = connectionCount,
    workflowJson = workflowJson,
    createdAt = createdAt
)

fun ScheduledTaskEntity.toDomain(): ScheduledTask = ScheduledTask(
    id = id,
    workflowId = workflowId,
    workflowName = workflowName,
    triggerEpochMs = triggerEpochMs,
    repeatIntervalMinutes = repeatIntervalMinutes,
    requireAccessibility = requireAccessibility,
    requireOverlay = requireOverlay,
    isEnabled = isEnabled,
    lastRunAt = lastRunAt,
    lastStatus = lastStatus,
    createdAt = createdAt
)

fun ScheduledTask.toEntity(): ScheduledTaskEntity = ScheduledTaskEntity(
    id = id,
    workflowId = workflowId,
    workflowName = workflowName,
    triggerEpochMs = triggerEpochMs,
    repeatIntervalMinutes = repeatIntervalMinutes.coerceAtLeast(0),
    requireAccessibility = requireAccessibility,
    requireOverlay = requireOverlay,
    isEnabled = isEnabled,
    lastRunAt = lastRunAt,
    lastStatus = lastStatus,
    createdAt = createdAt
)

fun CrashCheckpointEntity.toDomain(): CrashCheckpoint = CrashCheckpoint(
    id = id,
    workflowId = workflowId,
    workflowName = workflowName,
    currentNodeId = currentNodeId,
    actionsExecuted = actionsExecuted,
    variablesJson = variablesJson,
    status = status,
    errorLog = errorLog,
    startedAt = startedAt,
    updatedAt = updatedAt
)

fun CrashCheckpoint.toEntity(): CrashCheckpointEntity = CrashCheckpointEntity(
    id = id,
    workflowId = workflowId,
    workflowName = workflowName,
    currentNodeId = currentNodeId,
    actionsExecuted = actionsExecuted,
    variablesJson = variablesJson,
    status = status,
    errorLog = errorLog,
    startedAt = startedAt,
    updatedAt = updatedAt
)

fun BackupRecordEntity.toDomain(): BackupRecord = BackupRecord(
    id = id,
    label = label,
    fileName = fileName,
    isAutoBackup = isAutoBackup,
    itemSummary = itemSummary,
    createdAt = createdAt
)

fun BackupRecord.toEntity(): BackupRecordEntity = BackupRecordEntity(
    id = id,
    label = label,
    fileName = fileName,
    isAutoBackup = isAutoBackup,
    itemSummary = itemSummary,
    createdAt = createdAt
)
