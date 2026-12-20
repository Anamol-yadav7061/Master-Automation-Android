package com.example.domain.repository

import com.example.core.model.AppLanguage
import com.example.core.model.AppSettings
import com.example.core.model.DashboardLayoutConfig
import com.example.core.model.FloatingPanelConfig
import com.example.core.model.MotionMode
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.ScenePack
import com.example.core.model.ThemeMode
import com.example.domain.model.AutomationProfile
import com.example.domain.model.SessionHistoryRecord
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfiles(): Flow<List<AutomationProfile>>
    fun observeRecentProfiles(limit: Int): Flow<List<AutomationProfile>>
    fun observeProfileCount(): Flow<Int>
    suspend fun getProfileById(id: Long): AutomationProfile?
    suspend fun saveProfile(profile: AutomationProfile): Long
    suspend fun updateProfile(profile: AutomationProfile)
    suspend fun toggleFavorite(id: Long, isFavorite: Boolean)
    suspend fun duplicateProfile(id: Long): Long?
    suspend fun deleteProfile(id: Long)
}

interface HistoryRepository {
    fun observeHistory(): Flow<List<SessionHistoryRecord>>
    fun observeRecentHistory(limit: Int): Flow<List<SessionHistoryRecord>>
    fun observeTotalSessions(): Flow<Int>
    fun observeTotalActions(): Flow<Int>
    suspend fun recordSession(record: SessionHistoryRecord): Long
    suspend fun deleteSession(id: Long)
    suspend fun clearAllHistory()
}

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>
    suspend fun updateThemeMode(mode: ThemeMode)
    suspend fun updateKeepScreenOn(enabled: Boolean)
    suspend fun updateHapticFeedback(enabled: Boolean)
    suspend fun updateClickDefaults(
        intervalMs: Long,
        initialDelayMs: Long,
        longPressMs: Long,
        countdownSec: Int
    )
    suspend fun updateSwipeDefaults(
        durationMs: Long,
        delayMs: Long,
        repetitions: Int
    )
    suspend fun updateFloatingPanel(config: FloatingPanelConfig)
    suspend fun updateLayout(config: DashboardLayoutConfig)
    suspend fun updateSafety(config: SafetyLimitsConfig)
    suspend fun updateLanguage(language: AppLanguage)
    suspend fun updateMotionMode(mode: MotionMode)
    suspend fun updateCalmMode(enabled: Boolean)
    suspend fun updateHasSeenPromo(seen: Boolean)
    suspend fun updateLocalAccount(enabled: Boolean, name: String)
    suspend fun updateScenePack(pack: ScenePack)
    suspend fun unlockStarEasterEgg()
    suspend fun resetToDefaults()
}
