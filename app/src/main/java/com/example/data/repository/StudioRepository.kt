package com.example.data.repository

import com.example.data.local.db.BackupRecordDao
import com.example.data.local.db.CrashCheckpointDao
import com.example.data.local.db.CustomBlockDao
import com.example.data.local.db.ScheduledTaskDao
import com.example.data.local.db.VariableDao
import com.example.data.local.db.WorkflowDao
import com.example.data.local.db.WorkflowVersionDao
import com.example.data.local.db.toDomain
import com.example.data.local.db.toEntity
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.model.BackupRecord
import com.example.workflow.model.CrashCheckpoint
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVariable
import com.example.workflow.model.WorkflowVersionSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class StudioRepository(
    private val workflowDao: WorkflowDao,
    private val customBlockDao: CustomBlockDao,
    private val variableDao: VariableDao,
    private val versionDao: WorkflowVersionDao,
    private val scheduledTaskDao: ScheduledTaskDao,
    private val checkpointDao: CrashCheckpointDao,
    private val backupRecordDao: BackupRecordDao
) {
    // Workflows
    val workflows: Flow<List<WorkflowDefinition>> =
        workflowDao.observeAll().map { it.map { e -> e.toDomain() } }
    val recentWorkflows: Flow<List<WorkflowDefinition>> =
        workflowDao.observeRecent(4).map { it.map { e -> e.toDomain() } }
    val favoriteWorkflows: Flow<List<WorkflowDefinition>> =
        workflowDao.observeFavorites().map { it.map { e -> e.toDomain() } }

    suspend fun getWorkflowById(id: Long): WorkflowDefinition? = workflowDao.getById(id)?.toDomain()

    suspend fun saveWorkflow(workflow: WorkflowDefinition, createAutoSnapshot: Boolean = true): Long {
        val now = System.currentTimeMillis()
        val isNew = workflow.id == 0L
        val nextVersion = if (isNew) 1 else workflow.version + 1
        val savedEntity = workflow.copy(
            version = nextVersion,
            createdAt = if (isNew) now else workflow.createdAt,
            updatedAt = now
        )
        val id = workflowDao.insert(savedEntity.toEntity())
        if (createAutoSnapshot) {
            saveVersionSnapshot(
                workflowId = id,
                workflow = savedEntity.copy(id = id),
                label = if (isNew) "Initial v1" else "Auto Save v$nextVersion",
                isAuto = true
            )
        }
        return id
    }

    suspend fun toggleWorkflowFavorite(id: Long, fav: Boolean) =
        workflowDao.setFavorite(id, fav, System.currentTimeMillis())

    suspend fun duplicateWorkflow(wf: WorkflowDefinition): Long {
        val now = System.currentTimeMillis()
        return saveWorkflow(
            wf.copy(
                id = 0L,
                name = "${wf.name} (Copy)",
                isFavorite = false,
                isTemplate = false,
                version = 1,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun deleteWorkflow(id: Long) = workflowDao.deleteById(id)

    // Versions
    fun observeVersions(workflowId: Long): Flow<List<WorkflowVersionSnapshot>> =
        versionDao.observeForWorkflow(workflowId).map { it.map { e -> e.toDomain() } }

    val recentVersions: Flow<List<WorkflowVersionSnapshot>> =
        versionDao.observeRecent().map { it.map { e -> e.toDomain() } }

    suspend fun saveVersionSnapshot(
        workflowId: Long,
        workflow: WorkflowDefinition,
        label: String,
        isAuto: Boolean
    ): Long {
        val snapshot = WorkflowVersionSnapshot(
            workflowId = workflowId,
            versionNumber = workflow.version,
            label = label,
            isAutoSnapshot = isAuto,
            nodeCount = workflow.nodes.size,
            connectionCount = workflow.connections.size,
            workflowJson = WorkflowJsonCodec.encodeWorkflow(workflow),
            createdAt = System.currentTimeMillis()
        )
        return versionDao.insert(snapshot.toEntity())
    }

    suspend fun renameVersion(id: Long, label: String) = versionDao.rename(id, label)
    suspend fun deleteVersion(id: Long) = versionDao.deleteById(id)

    // Custom Blocks
    val customBlocks: Flow<List<CustomBlockDefinition>> =
        customBlockDao.observeAll().map { it.map { e -> e.toDomain() } }

    suspend fun saveCustomBlock(block: CustomBlockDefinition): Long {
        val now = System.currentTimeMillis()
        val isNew = block.id == 0L
        return customBlockDao.insert(
            block.copy(
                version = if (isNew) 1 else block.version + 1,
                createdAt = if (isNew) now else block.createdAt,
                updatedAt = now
            ).toEntity()
        )
    }

    suspend fun toggleCustomBlockFavorite(id: Long, fav: Boolean) =
        customBlockDao.setFavorite(id, fav, System.currentTimeMillis())

    suspend fun duplicateCustomBlock(block: CustomBlockDefinition): Long =
        saveCustomBlock(block.copy(id = 0L, name = "${block.name} (Copy)", isFavorite = false, version = 1))

    suspend fun deleteCustomBlock(id: Long) = customBlockDao.deleteById(id)

    // Variables
    val variables: Flow<List<WorkflowVariable>> =
        variableDao.observeAll().map { it.map { e -> e.toDomain() } }

    suspend fun saveVariable(variable: WorkflowVariable): Long =
        variableDao.insert(variable.toEntity())

    suspend fun deleteVariable(id: Long) = variableDao.deleteById(id)

    // Scheduled Tasks
    val scheduledTasks: Flow<List<ScheduledTask>> =
        scheduledTaskDao.observeAll().map { it.map { e -> e.toDomain() } }

    suspend fun getScheduledTask(id: Long): ScheduledTask? = scheduledTaskDao.getById(id)?.toDomain()

    suspend fun saveScheduledTask(task: ScheduledTask): Long =
        scheduledTaskDao.insert(task.toEntity())

    suspend fun setScheduledTaskEnabled(id: Long, enabled: Boolean) =
        scheduledTaskDao.setEnabled(id, enabled)

    suspend fun recordScheduledRun(id: Long, status: String) =
        scheduledTaskDao.recordRun(id, System.currentTimeMillis(), status)

    suspend fun deleteScheduledTask(id: Long) = scheduledTaskDao.deleteById(id)

    // Crash Checkpoints
    val incompleteCheckpoint: Flow<CrashCheckpoint?> =
        checkpointDao.observeIncomplete().map { it?.toDomain() }

    val recentCheckpoints: Flow<List<CrashCheckpoint>> =
        checkpointDao.observeRecent().map { it.map { e -> e.toDomain() } }

    suspend fun saveCheckpoint(checkpoint: CrashCheckpoint): Long =
        checkpointDao.insert(checkpoint.toEntity())

    suspend fun markCheckpointStatus(id: Long, status: String) =
        checkpointDao.updateStatus(id, status, System.currentTimeMillis())

    suspend fun clearIncompleteCheckpoints() = checkpointDao.clearIncomplete()

    // Backup History
    val backupRecords: Flow<List<BackupRecord>> =
        backupRecordDao.observeAll().map { it.map { e -> e.toDomain() } }

    suspend fun recordBackup(record: BackupRecord): Long =
        backupRecordDao.insert(record.toEntity())

    suspend fun deleteBackupRecord(id: Long) = backupRecordDao.deleteById(id)
}
