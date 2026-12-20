package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AutomationProfileEntity::class,
        SessionHistoryEntity::class,
        WorkflowEntity::class,
        CustomBlockEntity::class,
        WorkflowVariableEntity::class,
        WorkflowVersionEntity::class,
        ScheduledTaskEntity::class,
        CrashCheckpointEntity::class,
        BackupRecordEntity::class,
        DeviceCalibrationEntity::class,
        RecordedSessionEntity::class,
        ExecutionReplayEntity::class,
        RecoveryHistoryEntity::class,
        InstalledPluginEntity::class,
        CustomShortcutEntity::class,
        PrivacyAuditLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AnamolDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun historyDao(): HistoryDao
    abstract fun workflowDao(): WorkflowDao
    abstract fun customBlockDao(): CustomBlockDao
    abstract fun variableDao(): VariableDao
    abstract fun workflowVersionDao(): WorkflowVersionDao
    abstract fun scheduledTaskDao(): ScheduledTaskDao
    abstract fun crashCheckpointDao(): CrashCheckpointDao
    abstract fun backupRecordDao(): BackupRecordDao
    abstract fun deviceCalibrationDao(): DeviceCalibrationDao
    abstract fun recordedSessionDao(): RecordedSessionDao
    abstract fun executionReplayDao(): ExecutionReplayDao
    abstract fun recoveryHistoryDao(): RecoveryHistoryDao
    abstract fun installedPluginDao(): InstalledPluginDao
    abstract fun customShortcutDao(): CustomShortcutDao
    abstract fun privacyAuditLogDao(): PrivacyAuditLogDao

    companion object {
        const val DB_NAME = "anamol_auto_clicker.db"

        /**
         * Non-destructive migration preserving all Phase 1 profiles and session history.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workflows` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `isTemplate` INTEGER NOT NULL,
                        `version` INTEGER NOT NULL,
                        `nodesJson` TEXT NOT NULL,
                        `connectionsJson` TEXT NOT NULL,
                        `groupsJson` TEXT NOT NULL,
                        `localVariablesJson` TEXT NOT NULL,
                        `safetyConfigJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_blocks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `iconName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `version` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `inputPortsJson` TEXT NOT NULL,
                        `outputPortsJson` TEXT NOT NULL,
                        `parametersJson` TEXT NOT NULL,
                        `internalWorkflowJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workflow_variables` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `value` TEXT NOT NULL,
                        `defaultValue` TEXT NOT NULL,
                        `isGlobal` INTEGER NOT NULL,
                        `description` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `workflow_versions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workflowId` INTEGER NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `isAutoSnapshot` INTEGER NOT NULL,
                        `nodeCount` INTEGER NOT NULL,
                        `connectionCount` INTEGER NOT NULL,
                        `workflowJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workflowId` INTEGER NOT NULL,
                        `workflowName` TEXT NOT NULL,
                        `triggerEpochMs` INTEGER NOT NULL,
                        `repeatIntervalMinutes` INTEGER NOT NULL,
                        `requireAccessibility` INTEGER NOT NULL,
                        `requireOverlay` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `lastRunAt` INTEGER NOT NULL,
                        `lastStatus` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `crash_checkpoints` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workflowId` INTEGER NOT NULL,
                        `workflowName` TEXT NOT NULL,
                        `currentNodeId` TEXT NOT NULL,
                        `actionsExecuted` INTEGER NOT NULL,
                        `variablesJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `errorLog` TEXT,
                        `startedAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `backup_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `isAutoBackup` INTEGER NOT NULL,
                        `itemSummary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `device_calibrations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `profileName` TEXT NOT NULL,
                        `screenWidthPx` INTEGER NOT NULL,
                        `screenHeightPx` INTEGER NOT NULL,
                        `densityDpi` INTEGER NOT NULL,
                        `orientation` TEXT NOT NULL,
                        `deviceModel` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recorded_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `actionsJson` TEXT NOT NULL,
                        `screenWidthPx` INTEGER NOT NULL,
                        `screenHeightPx` INTEGER NOT NULL,
                        `actionCount` INTEGER NOT NULL,
                        `totalDurationMs` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `execution_replays` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workflowId` INTEGER NOT NULL,
                        `workflowName` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `modeLabel` TEXT NOT NULL,
                        `startedAt` INTEGER NOT NULL,
                        `endedAt` INTEGER NOT NULL,
                        `totalDurationMs` INTEGER NOT NULL,
                        `actionsCompleted` INTEGER NOT NULL,
                        `actionsFailed` INTEGER NOT NULL,
                        `eventsJson` TEXT NOT NULL,
                        `diagnosticsSummary` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recovery_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workflowName` TEXT NOT NULL,
                        `nodeId` TEXT NOT NULL,
                        `errorCode` TEXT NOT NULL,
                        `strategy` TEXT NOT NULL,
                        `attemptsUsed` INTEGER NOT NULL,
                        `outcome` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `installed_plugins` (
                        `pluginId` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `author` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `minApiLevel` INTEGER NOT NULL,
                        `maxApiLevel` INTEGER NOT NULL,
                        `declaredCapabilitiesJson` TEXT NOT NULL,
                        `approvedCapabilitiesJson` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `installedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_shortcuts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `label` TEXT NOT NULL,
                        `commandKey` TEXT NOT NULL,
                        `targetRoute` TEXT NOT NULL,
                        `iconName` TEXT NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `usageCount` INTEGER NOT NULL,
                        `lastUsedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `privacy_audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        @Volatile
        private var instance: AnamolDatabase? = null

        fun getInstance(context: Context): AnamolDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnamolDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
