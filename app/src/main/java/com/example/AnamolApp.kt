package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.automation.AnamolAccessibilityService
import com.example.automation.AutomationController
import com.example.data.local.datastore.SettingsDataStore
import com.example.data.local.db.AnamolDatabase
import com.example.data.repository.HistoryRepositoryImpl
import com.example.data.repository.ProfileRepositoryImpl
import com.example.data.repository.SettingsRepositoryImpl
import com.example.data.repository.StudioRepository
import com.example.domain.repository.HistoryRepository
import com.example.domain.repository.ProfileRepository
import com.example.domain.repository.SettingsRepository
import com.example.integration.root.RootIntegrationManager
import com.example.integration.shizuku.ShizukuIntegrationManager
import com.example.permissions.PermissionMonitor
import com.example.storage.StorageManager
import com.example.workflow.backup.BackupManager
import com.example.automation.queue.ActionQueueManager
import com.example.data.repository.EcosystemRepository
import com.example.workflow.recorder.WorkflowRecorder
import com.example.workflow.scheduler.AutomationScheduler

class AnamolApp : Application() {

    companion object {
        const val CONTROL_CHANNEL_ID = "anamol_automation_controls"
    }

    lateinit var database: AnamolDatabase
        private set
    lateinit var profileRepository: ProfileRepository
        private set
    lateinit var historyRepository: HistoryRepository
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var studioRepository: StudioRepository
        private set
    lateinit var permissionMonitor: PermissionMonitor
        private set
    lateinit var storageManager: StorageManager
        private set
    lateinit var automationController: AutomationController
        private set
    lateinit var automationScheduler: AutomationScheduler
        private set
    lateinit var backupManager: BackupManager
        private set
    lateinit var shizukuManager: ShizukuIntegrationManager
        private set
    lateinit var rootManager: RootIntegrationManager
        private set
    lateinit var ecosystemRepository: EcosystemRepository
        private set
    lateinit var actionQueueManager: ActionQueueManager
        private set
    lateinit var workflowRecorder: WorkflowRecorder
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        database = AnamolDatabase.getInstance(this)
        profileRepository = ProfileRepositoryImpl(database.profileDao())
        historyRepository = HistoryRepositoryImpl(database.historyDao())
        settingsRepository = SettingsRepositoryImpl(SettingsDataStore(this))
        studioRepository = StudioRepository(
            workflowDao = database.workflowDao(),
            customBlockDao = database.customBlockDao(),
            variableDao = database.variableDao(),
            versionDao = database.workflowVersionDao(),
            scheduledTaskDao = database.scheduledTaskDao(),
            checkpointDao = database.crashCheckpointDao(),
            backupRecordDao = database.backupRecordDao()
        )
        permissionMonitor = PermissionMonitor(this)
        storageManager = StorageManager(this)
        automationScheduler = AutomationScheduler(this)
        backupManager = BackupManager(this)
        shizukuManager = ShizukuIntegrationManager(this)
        rootManager = RootIntegrationManager()
        ecosystemRepository = EcosystemRepository(
            calibrationDao = database.deviceCalibrationDao(),
            recordedSessionDao = database.recordedSessionDao(),
            replayDao = database.executionReplayDao(),
            recoveryDao = database.recoveryHistoryDao(),
            pluginDao = database.installedPluginDao(),
            shortcutDao = database.customShortcutDao(),
            privacyAuditDao = database.privacyAuditLogDao()
        )
        actionQueueManager = ActionQueueManager(maxQueueLimit = 50)
        workflowRecorder = WorkflowRecorder()
        automationController = AutomationController(
            historyRepository = historyRepository,
            dispatcherProvider = { AnamolAccessibilityService.instance }
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CONTROL_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }
}
