package com.example.workflow.backup

import android.content.Context
import android.net.Uri
import com.example.core.model.AppSettings
import com.example.core.util.PointCodec
import com.example.domain.model.AutomationProfile
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.engine.WorkflowValidator
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVariable
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val workflowCount: Int = 0,
    val customBlockCount: Int = 0,
    val variableCount: Int = 0,
    val profileCount: Int = 0,
    val schemaVersion: Int = 0,
    val bundle: WorkflowJsonCodec.DecodedBackupBundle? = null
)

/**
 * Zero-permission local Backup & Restore manager using Android Storage Access Framework (SAF)
 * URIs plus app-private automatic local snapshots. Always validates before restoring.
 */
class BackupManager(private val context: Context) {

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }

    fun buildBackupJson(
        workflows: List<WorkflowDefinition>,
        customBlocks: List<CustomBlockDefinition>,
        variables: List<WorkflowVariable>,
        profiles: List<AutomationProfile>,
        settings: AppSettings
    ): String {
        val profilesMapped = profiles.map { p ->
            linkedMapOf<String, Any?>(
                "name" to p.name,
                "type" to p.type.name,
                "description" to p.description,
                "isFavorite" to p.isFavorite,
                "clickMode" to p.clickMode.name,
                "clickPoints" to PointCodec.encodeClickPoints(p.clickPoints),
                "swipeDirection" to p.swipeDirection.name,
                "swipeSegments" to PointCodec.encodeSwipeSegments(p.swipeSegments),
                "intervalMs" to p.intervalMs,
                "initialDelayMs" to p.initialDelayMs,
                "longPressDurationMs" to p.longPressDurationMs,
                "repetitionCount" to p.repetitionCount,
                "infiniteLoop" to p.infiniteLoop,
                "countdownSeconds" to p.countdownSeconds,
                "maxDurationSeconds" to p.maxDurationSeconds
            )
        }
        val settingsMapped = linkedMapOf<String, Any?>(
            "themeMode" to settings.themeMode.name,
            "layoutPreset" to settings.layout.preset.name,
            "safetyPreset" to settings.safety.preset.name,
            "defaultClickIntervalMs" to settings.defaultClickIntervalMs,
            "defaultSwipeDurationMs" to settings.defaultSwipeDurationMs
        )
        return WorkflowJsonCodec.encodeBackupBundle(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            workflows = workflows,
            customBlocks = customBlocks,
            variables = variables,
            profilesJson = profilesMapped,
            settingsMap = settingsMapped
        )
    }

    fun writeToSafUri(uri: Uri, jsonContent: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(jsonContent.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Unable to open destination file stream.")
    }

    fun readFromSafUri(uri: Uri): Result<String> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).readText()
        } ?: throw IllegalStateException("Unable to open selected backup file.")
    }

    fun saveAutoLocalBackup(jsonContent: String): Result<String> = runCatching {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "master_automation_$stamp.json"
        File(dir, fileName).writeText(jsonContent, Charsets.UTF_8)
        // Keep last 5 auto backups so local storage remains tidy
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        fileName
    }

    fun validateBackupJson(rawJson: String): BackupValidationResult {
        if (rawJson.isBlank()) {
            return BackupValidationResult(false, "Backup file is empty.")
        }
        val bundle = WorkflowJsonCodec.decodeBackupBundle(rawJson)
            ?: return BackupValidationResult(false, "Unrecognized or corrupted backup format.")
        if (bundle.schemaVersion > CURRENT_SCHEMA_VERSION) {
            return BackupValidationResult(
                false,
                "Backup schema v${bundle.schemaVersion} is newer than supported v$CURRENT_SCHEMA_VERSION."
            )
        }
        val cbMap = bundle.customBlocks.associateBy { it.id }
        bundle.customBlocks.forEach { cb ->
            if (WorkflowValidator.hasCustomBlockCycle(cb.id, cbMap, mutableSetOf())) {
                return BackupValidationResult(false, "Backup contains recursive custom block \"${cb.name}\".")
            }
        }
        return BackupValidationResult(
            isValid = true,
            workflowCount = bundle.workflows.size,
            customBlockCount = bundle.customBlocks.size,
            variableCount = bundle.variables.size,
            profileCount = bundle.profiles.size,
            schemaVersion = bundle.schemaVersion,
            bundle = bundle
        )
    }

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "master_automation_backup_$stamp.json"
    }
}
