package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkflowDao {
    @Query("SELECT * FROM workflows ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<WorkflowEntity>>

    @Query("SELECT * FROM workflows ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<WorkflowEntity>>

    @Query("SELECT * FROM workflows WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavorites(): Flow<List<WorkflowEntity>>

    @Query("SELECT * FROM workflows WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): WorkflowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WorkflowEntity): Long

    @Update
    suspend fun update(entity: WorkflowEntity)

    @Query("UPDATE workflows SET isFavorite = :fav, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean, updatedAt: Long)

    @Query("DELETE FROM workflows WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CustomBlockDao {
    @Query("SELECT * FROM custom_blocks ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAll(): Flow<List<CustomBlockEntity>>

    @Query("SELECT * FROM custom_blocks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CustomBlockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomBlockEntity): Long

    @Update
    suspend fun update(entity: CustomBlockEntity)

    @Query("UPDATE custom_blocks SET isFavorite = :fav, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean, updatedAt: Long)

    @Query("DELETE FROM custom_blocks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface VariableDao {
    @Query("SELECT * FROM workflow_variables ORDER BY isGlobal DESC, name ASC")
    fun observeAll(): Flow<List<WorkflowVariableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WorkflowVariableEntity): Long

    @Update
    suspend fun update(entity: WorkflowVariableEntity)

    @Query("DELETE FROM workflow_variables WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface WorkflowVersionDao {
    @Query("SELECT * FROM workflow_versions WHERE workflowId = :workflowId ORDER BY versionNumber DESC, createdAt DESC")
    fun observeForWorkflow(workflowId: Long): Flow<List<WorkflowVersionEntity>>

    @Query("SELECT * FROM workflow_versions ORDER BY createdAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<WorkflowVersionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: WorkflowVersionEntity): Long

    @Query("UPDATE workflow_versions SET label = :label WHERE id = :id")
    suspend fun rename(id: Long, label: String)

    @Query("DELETE FROM workflow_versions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ScheduledTaskDao {
    @Query("SELECT * FROM scheduled_tasks ORDER BY triggerEpochMs ASC")
    fun observeAll(): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ScheduledTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScheduledTaskEntity): Long

    @Update
    suspend fun update(entity: ScheduledTaskEntity)

    @Query("UPDATE scheduled_tasks SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE scheduled_tasks SET lastRunAt = :runAt, lastStatus = :status WHERE id = :id")
    suspend fun recordRun(id: Long, runAt: Long, status: String)

    @Query("DELETE FROM scheduled_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CrashCheckpointDao {
    @Query("SELECT * FROM crash_checkpoints WHERE status = 'IN_PROGRESS' ORDER BY updatedAt DESC LIMIT 1")
    fun observeIncomplete(): Flow<CrashCheckpointEntity?>

    @Query("SELECT * FROM crash_checkpoints ORDER BY updatedAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<CrashCheckpointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CrashCheckpointEntity): Long

    @Query("UPDATE crash_checkpoints SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAt: Long)

    @Query("DELETE FROM crash_checkpoints WHERE status = 'IN_PROGRESS'")
    suspend fun clearIncomplete()

    @Query("DELETE FROM crash_checkpoints WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BackupRecordDao {
    @Query("SELECT * FROM backup_records ORDER BY createdAt DESC LIMIT 30")
    fun observeAll(): Flow<List<BackupRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BackupRecordEntity): Long

    @Query("DELETE FROM backup_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}
