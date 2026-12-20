package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM automation_profiles ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeAllProfiles(): Flow<List<AutomationProfileEntity>>

    @Query("SELECT * FROM automation_profiles ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecentProfiles(limit: Int): Flow<List<AutomationProfileEntity>>

    @Query("SELECT COUNT(*) FROM automation_profiles")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM automation_profiles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AutomationProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AutomationProfileEntity): Long

    @Update
    suspend fun update(entity: AutomationProfileEntity)

    @Query("UPDATE automation_profiles SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM automation_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM session_history ORDER BY startedAt DESC")
    fun observeAllHistory(): Flow<List<SessionHistoryEntity>>

    @Query("SELECT * FROM session_history ORDER BY startedAt DESC LIMIT :limit")
    fun observeRecentHistory(limit: Int): Flow<List<SessionHistoryEntity>>

    @Query("SELECT COUNT(*) FROM session_history")
    fun observeTotalSessions(): Flow<Int>

    @Query("SELECT COALESCE(SUM(actionsExecuted), 0) FROM session_history")
    fun observeTotalActions(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SessionHistoryEntity): Long

    @Query("DELETE FROM session_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM session_history")
    suspend fun clearAll()
}
