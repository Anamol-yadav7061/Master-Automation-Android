package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ClickMode
import com.example.core.model.ProfileType
import com.example.core.model.SessionCompletionStatus
import com.example.core.model.ThemeMode
import com.example.data.local.datastore.SettingsDataStore
import com.example.data.local.db.AnamolDatabase
import com.example.data.repository.HistoryRepositoryImpl
import com.example.data.repository.ProfileRepositoryImpl
import com.example.domain.model.AutomationProfile
import com.example.domain.model.ClickPoint
import com.example.domain.model.SessionHistoryRecord
import com.example.permissions.PermissionMonitor
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import com.example.core.model.AppSettings
import com.example.data.repository.StudioRepository
import com.example.integration.IntegrationStatus
import com.example.integration.root.RootIntegrationManager
import com.example.integration.shizuku.ShizukuIntegrationManager
import com.example.workflow.backup.BackupManager
import com.example.workflow.catalog.WorkflowTemplateGallery
import com.example.workflow.model.BackupRecord
import com.example.workflow.model.CrashCheckpoint
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowVariable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AnamolDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnamolDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches MASTER AUTOMATION`() {
        assertEquals("MASTER AUTOMATION", context.getString(R.string.app_name))
    }

    @Test
    fun `profile repository supports save duplicate favorite and delete`() = runBlocking {
        val repo = ProfileRepositoryImpl(db.profileDao())
        val savedId = repo.saveProfile(
            AutomationProfile(
                name = "Farm Loop",
                type = ProfileType.CLICK,
                clickMode = ClickMode.MULTI_POINT,
                clickPoints = listOf(ClickPoint(1L, 540f, 1200f, 250L, 50L, "Start")),
                repetitionCount = 15
            )
        )
        assertTrue(savedId > 0L)

        repo.toggleFavorite(savedId, true)
        val loaded = repo.getProfileById(savedId)
        assertNotNull(loaded)
        assertTrue(loaded!!.isFavorite)

        val copyId = repo.duplicateProfile(savedId)
        assertNotNull(copyId)
        assertEquals(2, repo.observeProfileCount().first())

        repo.deleteProfile(savedId)
        assertNull(repo.getProfileById(savedId))
        assertEquals(1, repo.observeProfileCount().first())
    }

    @Test
    fun `history repository records sessions aggregates totals and clears cleanly`() = runBlocking {
        val repo = HistoryRepositoryImpl(db.historyDao())
        repo.recordSession(
            SessionHistoryRecord(
                profileName = "Test Click",
                type = ProfileType.CLICK,
                modeLabel = "Single Click",
                startedAt = 1000L,
                endedAt = 4000L,
                durationMs = 3000L,
                actionsExecuted = 12,
                completionStatus = SessionCompletionStatus.COMPLETED
            )
        )
        repo.recordSession(
            SessionHistoryRecord(
                profileName = "Test Swipe",
                type = ProfileType.SWIPE,
                modeLabel = "Vertical",
                startedAt = 5000L,
                endedAt = 7000L,
                durationMs = 2000L,
                actionsExecuted = 5,
                completionStatus = SessionCompletionStatus.STOPPED_BY_USER
            )
        )

        assertEquals(2, repo.observeTotalSessions().first())
        assertEquals(17, repo.observeTotalActions().first())

        repo.clearAllHistory()
        assertEquals(0, repo.observeTotalSessions().first())
        assertEquals(0, repo.observeTotalActions().first())
    }

    @Test
    fun `settings datastore persists theme mode and resets cleanly`() = runBlocking {
        val store = SettingsDataStore(context)
        store.updateThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, store.settingsFlow.first().themeMode)

        store.resetToDefaults()
        assertEquals(ThemeMode.DARK, store.settingsFlow.first().themeMode)
    }

    @Test
    fun `permission monitor returns non-crashing snapshot`() {
        val monitor = PermissionMonitor(context)
        val snap = monitor.snapshot()
        assertEquals(5, snap.totalChecks)
        assertTrue(snap.screenWidthPx >= 320)
        assertTrue(snap.screenHeightPx >= 480)
    }

    @Test
    fun `StudioRepository persists workflows, versions, custom blocks, variables, schedules, checkpoints, and backups`() = runBlocking {
        val repo = StudioRepository(
            workflowDao = db.workflowDao(),
            customBlockDao = db.customBlockDao(),
            variableDao = db.variableDao(),
            versionDao = db.workflowVersionDao(),
            scheduledTaskDao = db.scheduledTaskDao(),
            checkpointDao = db.crashCheckpointDao(),
            backupRecordDao = db.backupRecordDao()
        )
        val wf = WorkflowTemplateGallery.builtInTemplates().first().copy(id = 0L, isTemplate = false)
        val wfId = repo.saveWorkflow(wf, createAutoSnapshot = true)
        assertTrue(wfId > 0L)
        assertEquals(1, repo.workflows.first().size)
        assertEquals(1, repo.recentVersions.first().size)

        val cbId = repo.saveCustomBlock(CustomBlockDefinition(name = "Safe Tap Block"))
        assertTrue(cbId > 0L)
        assertEquals(1, repo.customBlocks.first().size)

        repo.saveVariable(WorkflowVariable(name = "loops", type = VariableType.NUMBER, value = "5", isGlobal = true))
        assertEquals(1, repo.variables.first().size)

        val taskId = repo.saveScheduledTask(
            ScheduledTask(workflowId = wfId, workflowName = wf.name, triggerEpochMs = System.currentTimeMillis() + 60_000L)
        )
        assertTrue(taskId > 0L)
        assertEquals(1, repo.scheduledTasks.first().size)

        repo.saveCheckpoint(
            CrashCheckpoint(
                workflowId = wfId,
                workflowName = wf.name,
                currentNodeId = "n1",
                actionsExecuted = 4,
                variablesJson = "{}"
            )
        )
        assertNotNull(repo.incompleteCheckpoint.first())
        repo.clearIncompleteCheckpoints()
        assertNull(repo.incompleteCheckpoint.first())

        repo.recordBackup(BackupRecord(label = "Export", fileName = "backup.json", isAutoBackup = false, itemSummary = "1 wf"))
        assertEquals(1, repo.backupRecords.first().size)
    }

    @Test
    fun `BackupManager builds and validates JSON backup and rejects invalid payloads`() {
        val bm = BackupManager(context)
        val wf = WorkflowTemplateGallery.builtInTemplates().first()
        val json = bm.buildBackupJson(
            workflows = listOf(wf),
            customBlocks = emptyList(),
            variables = listOf(WorkflowVariable(name = "flag", type = VariableType.BOOLEAN, value = "true")),
            profiles = listOf(AutomationProfile(name = "P1", type = ProfileType.CLICK)),
            settings = AppSettings()
        )
        val valid = bm.validateBackupJson(json)
        assertTrue(valid.isValid)
        assertEquals(1, valid.workflowCount)
        assertEquals(1, valid.variableCount)
        assertEquals(1, valid.profileCount)

        assertTrue(!bm.validateBackupJson("{not-json}").isValid)
        assertTrue(!bm.validateBackupJson("{\"app\":\"OTHER\",\"schemaVersion\":1}").isValid)
    }

    @Test
    fun `Shizuku and Root managers fail safely and honestly in non-privileged test environment`() = runBlocking {
        val shizuku = ShizukuIntegrationManager(context)
        val sSnap = shizuku.refreshStatus()
        assertTrue(sSnap.status in setOf(IntegrationStatus.UNSUPPORTED, IntegrationStatus.RESTRICTED, IntegrationStatus.SERVICE_DISCONNECTED))
        assertTrue(!shizuku.isAvailable)

        val root = RootIntegrationManager()
        val rSnap = root.detectBinary()
        assertTrue(rSnap.status in setOf(IntegrationStatus.UNSUPPORTED, IntegrationStatus.RESTRICTED))
        assertTrue(!rSnap.isAuthorized)
    }

    @Test
    fun `MIGRATION_1_2 preserves Phase 1 profiles and session history tables non-destructively`() = runBlocking {
        val dbName = "migration_test_v1_to_v2.db"
        context.deleteDatabase(dbName)

        // Create a real v1 SQLite database containing Phase 1 rows
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `automation_profiles` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `name` TEXT NOT NULL,
                            `type` TEXT NOT NULL,
                            `description` TEXT NOT NULL,
                            `isFavorite` INTEGER NOT NULL,
                            `clickMode` TEXT NOT NULL,
                            `clickPointsEncoded` TEXT NOT NULL,
                            `swipeDirection` TEXT NOT NULL,
                            `swipeSegmentsEncoded` TEXT NOT NULL,
                            `intervalMs` INTEGER NOT NULL,
                            `initialDelayMs` INTEGER NOT NULL,
                            `longPressDurationMs` INTEGER NOT NULL,
                            `repetitionCount` INTEGER NOT NULL,
                            `infiniteLoop` INTEGER NOT NULL,
                            `countdownSeconds` INTEGER NOT NULL,
                            `maxDurationSeconds` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL,
                            `updatedAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `session_history` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `profileName` TEXT NOT NULL,
                            `type` TEXT NOT NULL,
                            `modeLabel` TEXT NOT NULL,
                            `startedAt` INTEGER NOT NULL,
                            `endedAt` INTEGER NOT NULL,
                            `durationMs` INTEGER NOT NULL,
                            `actionsExecuted` INTEGER NOT NULL,
                            `completionStatus` TEXT NOT NULL,
                            `errorMessage` TEXT
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `automation_profiles` (
                            name, type, description, isFavorite, clickMode, clickPointsEncoded,
                            swipeDirection, swipeSegmentsEncoded, intervalMs, initialDelayMs,
                            longPressDurationMs, repetitionCount, infiniteLoop,
                            countdownSeconds, maxDurationSeconds, createdAt, updatedAt
                        ) VALUES (
                            'Legacy Profile', 'CLICK', 'From v1', 1, 'SINGLE', '',
                            'VERTICAL', '', 250, 0, 600, 10, 0, 3, 600, 1000, 1000
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `session_history` (
                            profileName, type, modeLabel, startedAt, endedAt,
                            durationMs, actionsExecuted, completionStatus, errorMessage
                        ) VALUES (
                            'Legacy Run', 'CLICK', 'Single Click', 1000, 3000, 2000, 10, 'COMPLETED', NULL
                        )
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase.close()

        // Reopen with Room v2 + MIGRATION_1_2
        val migrated = Room.databaseBuilder(context, AnamolDatabase::class.java, dbName)
            .addMigrations(*AnamolDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val profiles = ProfileRepositoryImpl(migrated.profileDao()).observeProfiles().first()
            assertEquals(1, profiles.size)
            assertEquals("Legacy Profile", profiles.first().name)
            assertTrue(profiles.first().isFavorite)

            val historyRepo = HistoryRepositoryImpl(migrated.historyDao())
            assertEquals(1, historyRepo.observeTotalSessions().first())
            assertEquals(10, historyRepo.observeTotalActions().first())

            // Verify new Phase 2 tables exist and work cleanly
            val wfId = migrated.workflowDao().insert(
                com.example.data.local.db.WorkflowEntity(
                    name = "Post-Migration Workflow",
                    description = "",
                    category = "General",
                    isFavorite = false,
                    isTemplate = false,
                    version = 1,
                    nodesJson = "[]",
                    connectionsJson = "[]",
                    groupsJson = "[]",
                    localVariablesJson = "[]",
                    safetyConfigJson = "{}",
                    createdAt = 1000L,
                    updatedAt = 1000L
                )
            )
            assertTrue(wfId > 0L)
        } finally {
            migrated.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `EcosystemRepository persists v3 tables and PrivacyCenterProvider builds overview`() = runBlocking {
        val eco = com.example.data.repository.EcosystemRepository(
            calibrationDao = db.deviceCalibrationDao(),
            recordedSessionDao = db.recordedSessionDao(),
            replayDao = db.executionReplayDao(),
            recoveryDao = db.recoveryHistoryDao(),
            pluginDao = db.installedPluginDao(),
            shortcutDao = db.customShortcutDao(),
            privacyAuditDao = db.privacyAuditLogDao()
        )

        val calId = eco.saveCalibration(
            com.example.data.local.db.DeviceCalibrationEntity(
                profileName = "Redmi 12 5G Portrait",
                screenWidthPx = 1080,
                screenHeightPx = 2460,
                densityDpi = 440,
                orientation = "PORTRAIT",
                deviceModel = "Redmi 12 5G",
                isActive = true,
                updatedAt = 1000L
            )
        )
        assertTrue(calId > 0L)
        assertEquals(1, eco.calibrations.first().size)

        val recId = eco.saveRecording(
            "Sample Tap",
            listOf(
                com.example.workflow.recorder.RecordedAction(
                    id = "a1",
                    type = com.example.workflow.recorder.RecordedActionType.TAP,
                    label = "Tap Center",
                    x = 540,
                    y = 1200,
                    delayBeforeMs = 200L,
                    durationMs = 50L
                )
            ),
            1080,
            2460
        )
        assertTrue(recId > 0L)
        assertEquals(1, eco.recordings.first().size)

        val validPlugin = com.example.ecosystem.plugin.PluginSdk.parseAndValidateManifest(
            com.example.ecosystem.plugin.PluginSdk.sampleManifestJson(),
            deviceApiLevel = 35
        )
        assertTrue(validPlugin.isValid)
        val manifest = requireNotNull(validPlugin.manifest)
        eco.installPlugin(manifest, manifest.declaredCapabilities)
        assertEquals(1, eco.plugins.first().size)

        val scId = eco.saveShortcut("Open Studio", "open_studio", "studio_hub")
        assertTrue(scId > 0L)
        assertEquals(1, eco.shortcuts.first().size)
        assertTrue(eco.privacyAuditLogs.first().isNotEmpty())

        val perms = PermissionMonitor(context).snapshot()
        val net = com.example.system.NetworkMonitor.snapshot(context)
        val bat = com.example.system.BatteryMonitor.snapshot(context)
        assertTrue(bat.percent in 0..100)

        val overview = com.example.ecosystem.privacy.PrivacyCenterProvider.buildOverview(
            permissions = perms,
            storage = com.example.storage.StorageSummary(1024L, 2048L),
            network = net,
            recordingActive = false,
            plugins = eco.plugins.first()
        )
        assertEquals(7, overview.permissions.size)
        assertTrue(overview.zeroTelemetryStatement.isNotBlank())

        val report = com.example.ecosystem.compatibility.CompatibilityLab.inspectWorkflow(
            workflow = WorkflowTemplateGallery.builtInTemplates().first(),
            screen = com.example.ecosystem.compatibility.CompatibilityLab.currentScreenProfile(context),
            savedCalibration = null,
            permissions = perms,
            activeMode = com.example.integration.AutomationMode.STANDARD,
            shizuku = ShizukuIntegrationManager(context).refreshStatus(),
            root = RootIntegrationManager().detectBinary(),
            globalVariables = emptyList(),
            allWorkflows = emptyMap(),
            allCustomBlocks = emptyMap(),
            sdkInt = 35,
            releaseVersion = "15"
        )
        assertTrue(report.details.size >= 8)
        assertTrue(report.restrictions.isNotEmpty())
    }
}
