package com.example.data.repository

import com.example.core.model.AppLanguage
import com.example.core.model.AppSettings
import com.example.core.model.DashboardLayoutConfig
import com.example.core.model.FloatingPanelConfig
import com.example.core.model.MotionMode
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.ScenePack
import com.example.core.model.ThemeMode
import com.example.data.local.datastore.SettingsDataStore
import com.example.data.local.db.HistoryDao
import com.example.data.local.db.ProfileDao
import com.example.data.local.db.toDomain
import com.example.data.local.db.toEntity
import com.example.domain.model.AutomationProfile
import com.example.domain.model.SessionHistoryRecord
import com.example.domain.repository.HistoryRepository
import com.example.domain.repository.ProfileRepository
import com.example.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProfileRepositoryImpl(
    private val profileDao: ProfileDao
) : ProfileRepository {
    override fun observeProfiles(): Flow<List<AutomationProfile>> =
        profileDao.observeAllProfiles().map { list -> list.map { it.toDomain() } }

    override fun observeRecentProfiles(limit: Int): Flow<List<AutomationProfile>> =
        profileDao.observeRecentProfiles(limit).map { list -> list.map { it.toDomain() } }

    override fun observeProfileCount(): Flow<Int> = profileDao.observeCount()

    override suspend fun getProfileById(id: Long): AutomationProfile? =
        profileDao.getById(id)?.toDomain()

    override suspend fun saveProfile(profile: AutomationProfile): Long {
        val now = System.currentTimeMillis()
        val toSave = profile.copy(
            createdAt = if (profile.id == 0L) now else profile.createdAt,
            updatedAt = now
        )
        return profileDao.insert(toSave.toEntity())
    }

    override suspend fun updateProfile(profile: AutomationProfile) {
        profileDao.update(profile.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    override suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        profileDao.setFavorite(id, isFavorite, System.currentTimeMillis())
    }

    override suspend fun duplicateProfile(id: Long): Long? {
        val existing = profileDao.getById(id) ?: return null
        val now = System.currentTimeMillis()
        val copy = existing.copy(
            id = 0L,
            name = "${existing.name} (Copy)",
            isFavorite = false,
            createdAt = now,
            updatedAt = now
        )
        return profileDao.insert(copy)
    }

    override suspend fun deleteProfile(id: Long) {
        profileDao.deleteById(id)
    }
}

class HistoryRepositoryImpl(
    private val historyDao: HistoryDao
) : HistoryRepository {
    override fun observeHistory(): Flow<List<SessionHistoryRecord>> =
        historyDao.observeAllHistory().map { list -> list.map { it.toDomain() } }

    override fun observeRecentHistory(limit: Int): Flow<List<SessionHistoryRecord>> =
        historyDao.observeRecentHistory(limit).map { list -> list.map { it.toDomain() } }

    override fun observeTotalSessions(): Flow<Int> = historyDao.observeTotalSessions()

    override fun observeTotalActions(): Flow<Int> = historyDao.observeTotalActions()

    override suspend fun recordSession(record: SessionHistoryRecord): Long =
        historyDao.insert(record.toEntity())

    override suspend fun deleteSession(id: Long) {
        historyDao.deleteById(id)
    }

    override suspend fun clearAllHistory() {
        historyDao.clearAll()
    }
}

class SettingsRepositoryImpl(
    private val dataStore: SettingsDataStore
) : SettingsRepository {
    override val settingsFlow: Flow<AppSettings> = dataStore.settingsFlow

    override suspend fun updateThemeMode(mode: ThemeMode) = dataStore.updateThemeMode(mode)

    override suspend fun updateKeepScreenOn(enabled: Boolean) = dataStore.updateKeepScreenOn(enabled)

    override suspend fun updateHapticFeedback(enabled: Boolean) = dataStore.updateHapticFeedback(enabled)

    override suspend fun updateClickDefaults(
        intervalMs: Long,
        initialDelayMs: Long,
        longPressMs: Long,
        countdownSec: Int
    ) = dataStore.updateClickDefaults(intervalMs, initialDelayMs, longPressMs, countdownSec)

    override suspend fun updateSwipeDefaults(durationMs: Long, delayMs: Long, repetitions: Int) =
        dataStore.updateSwipeDefaults(durationMs, delayMs, repetitions)

    override suspend fun updateFloatingPanel(config: FloatingPanelConfig) =
        dataStore.updateFloatingPanel(config)

    override suspend fun updateLayout(config: DashboardLayoutConfig) =
        dataStore.updateLayout(config)

    override suspend fun updateSafety(config: SafetyLimitsConfig) =
        dataStore.updateSafety(config)

    override suspend fun updateLanguage(language: AppLanguage) =
        dataStore.updateLanguage(language)

    override suspend fun updateMotionMode(mode: MotionMode) =
        dataStore.updateMotionMode(mode)

    override suspend fun updateCalmMode(enabled: Boolean) =
        dataStore.updateCalmMode(enabled)

    override suspend fun updateHasSeenPromo(seen: Boolean) =
        dataStore.updateHasSeenPromo(seen)

    override suspend fun updateLocalAccount(enabled: Boolean, name: String) =
        dataStore.updateLocalAccount(enabled, name)

    override suspend fun updateScenePack(pack: ScenePack) =
        dataStore.updateScenePack(pack)

    override suspend fun unlockStarEasterEgg() =
        dataStore.unlockStarEasterEgg()

    override suspend fun resetToDefaults() = dataStore.resetToDefaults()
}
