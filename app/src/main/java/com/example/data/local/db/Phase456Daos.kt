package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceCalibrationDao {
    @Query("SELECT * FROM device_calibrations ORDER BY isActive DESC, updatedAt DESC")
    fun observeAll(): Flow<List<DeviceCalibrationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: DeviceCalibrationEntity): Long

    @Query("UPDATE device_calibrations SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setActive(id: Long)

    @Query("DELETE FROM device_calibrations WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RecordedSessionDao {
    @Query("SELECT * FROM recorded_sessions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RecordedSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecordedSessionEntity): Long

    @Query("DELETE FROM recorded_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM recorded_sessions")
    suspend fun deleteAll()
}

@Dao
interface ExecutionReplayDao {
    @Query("SELECT * FROM execution_replays ORDER BY startedAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<ExecutionReplayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ExecutionReplayEntity): Long

    @Query("DELETE FROM execution_replays WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM execution_replays")
    suspend fun deleteAll()
}

@Dao
interface RecoveryHistoryDao {
    @Query("SELECT * FROM recovery_history ORDER BY createdAt DESC LIMIT 50")
    fun observeRecent(): Flow<List<RecoveryHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecoveryHistoryEntity): Long

    @Query("DELETE FROM recovery_history")
    suspend fun deleteAll()
}

@Dao
interface InstalledPluginDao {
    @Query("SELECT * FROM installed_plugins ORDER BY isEnabled DESC, name ASC")
    fun observeAll(): Flow<List<InstalledPluginEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: InstalledPluginEntity)

    @Query("UPDATE installed_plugins SET isEnabled = :enabled WHERE pluginId = :pluginId")
    suspend fun setEnabled(pluginId: String, enabled: Boolean)

    @Query("DELETE FROM installed_plugins WHERE pluginId = :pluginId")
    suspend fun deleteById(pluginId: String)
}

@Dao
interface CustomShortcutDao {
    @Query("SELECT * FROM custom_shortcuts ORDER BY isFavorite DESC, usageCount DESC, label ASC")
    fun observeAll(): Flow<List<CustomShortcutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomShortcutEntity): Long

    @Query("UPDATE custom_shortcuts SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("UPDATE custom_shortcuts SET usageCount = usageCount + 1, lastUsedAt = :ts WHERE id = :id")
    suspend fun recordUse(id: Long, ts: Long)

    @Query("DELETE FROM custom_shortcuts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PrivacyAuditLogDao {
    @Query("SELECT * FROM privacy_audit_logs ORDER BY createdAt DESC LIMIT 100")
    fun observeRecent(): Flow<List<PrivacyAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PrivacyAuditLogEntity): Long

    @Query("DELETE FROM privacy_audit_logs")
    suspend fun deleteAll()
}
