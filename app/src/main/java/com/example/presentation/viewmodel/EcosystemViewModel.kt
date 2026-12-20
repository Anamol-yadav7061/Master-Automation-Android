package com.example.presentation.viewmodel

import android.app.Application
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AnamolApp
import com.example.automation.queue.ActionQueueState
import com.example.automation.queue.QueuedAction
import com.example.data.local.db.CustomShortcutEntity
import com.example.data.local.db.DeviceCalibrationEntity
import com.example.data.local.db.PrivacyAuditLogEntity
import com.example.data.local.db.RecordedSessionEntity
import com.example.ecosystem.compatibility.CompatibilityLab
import com.example.ecosystem.compatibility.CompatibilityReport
import com.example.ecosystem.marketplace.MarketplaceTemplate
import com.example.ecosystem.marketplace.TemplateImportValidation
import com.example.ecosystem.marketplace.WorkflowMarketplace
import com.example.ecosystem.plugin.InstalledPlugin
import com.example.ecosystem.plugin.PluginCapability
import com.example.ecosystem.plugin.PluginSdk
import com.example.ecosystem.plugin.PluginValidationResult
import com.example.ecosystem.privacy.PrivacyCenterProvider
import com.example.ecosystem.privacy.PrivacyOverview
import com.example.ecosystem.shortcuts.CommandEntry
import com.example.ecosystem.shortcuts.CommandShortcutManager
import com.example.integration.AutomationMode
import com.example.intelligence.adaptive.AdaptiveCalibrator
import com.example.intelligence.adaptive.RecalibrationPreview
import com.example.intelligence.adaptive.ScreenProfile
import com.example.intelligence.ai.AiDraftUiState
import com.example.intelligence.ai.AiWorkflowAssistant
import com.example.intelligence.ocr.OcrMatchMode
import com.example.intelligence.ocr.OcrSearchConfig
import com.example.intelligence.ocr.OcrSearchOutcome
import com.example.intelligence.ocr.OcrTextCandidate
import com.example.intelligence.ocr.SmartOcrMatcher
import com.example.intelligence.suggestions.WorkflowSuggestion
import com.example.intelligence.suggestions.WorkflowSuggestionEngine
import com.example.intelligence.vision.GrayscaleImage
import com.example.intelligence.vision.VisualMatchConfig
import com.example.intelligence.vision.VisualMatchOutcome
import com.example.intelligence.vision.VisualMatcher
import com.example.monitoring.AutomationHealthMonitor
import com.example.monitoring.ExecutionReplaySummary
import com.example.monitoring.HealthCheckItem
import com.example.monitoring.PerformanceProfiler
import com.example.monitoring.PerformanceSnapshot
import com.example.monitoring.SmartErrorExplainer
import com.example.monitoring.SmartErrorExplanation
import com.example.system.BatteryMonitor
import com.example.system.BatteryPolicy
import com.example.system.BatterySnapshot
import com.example.system.NetworkMonitor
import com.example.system.NetworkSnapshot
import com.example.workflow.deps.WorkflowDependencyManager
import com.example.workflow.deps.WorkflowDependencyReport
import com.example.workflow.diff.WorkflowComparator
import com.example.workflow.diff.WorkflowDiffReport
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVariable
import com.example.workflow.model.WorkflowVersionSnapshot
import com.example.workflow.recorder.RecordingSession
import com.example.workflow.recovery.RecoveryRecord
import com.example.workflow.timeline.TimelineEditor
import com.example.workflow.timeline.TimelineEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EcosystemViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AnamolApp
    private val ecoRepo = app.ecosystemRepository
    private val studioRepo = app.studioRepository
    private val historyRepo = app.historyRepository
    private val queueManager = app.actionQueueManager
    private val recorder = app.workflowRecorder
    private val aiAssistant = AiWorkflowAssistant()

    // Persisted Room v3 Flows
    val calibrations: StateFlow<List<DeviceCalibrationEntity>> = ecoRepo.calibrations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recordings: StateFlow<List<RecordedSessionEntity>> = ecoRepo.recordings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val replays: StateFlow<List<ExecutionReplaySummary>> = ecoRepo.replays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recoveryHistory: StateFlow<List<RecoveryRecord>> = ecoRepo.recoveryHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val plugins: StateFlow<List<InstalledPlugin>> = ecoRepo.plugins
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val shortcuts: StateFlow<List<CustomShortcutEntity>> = ecoRepo.shortcuts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val privacyAuditLogs: StateFlow<List<PrivacyAuditLogEntity>> = ecoRepo.privacyAuditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Phase 4: AI Assistant
    private val _aiConsentGranted = MutableStateFlow(false)
    val aiConsentGranted: StateFlow<Boolean> = _aiConsentGranted.asStateFlow()
    private val _aiState = MutableStateFlow<AiDraftUiState>(AiDraftUiState.Idle)
    val aiState: StateFlow<AiDraftUiState> = _aiState.asStateFlow()

    // Phase 4: OCR & Visual Matching
    private val _ocrOutcome = MutableStateFlow<OcrSearchOutcome?>(null)
    val ocrOutcome: StateFlow<OcrSearchOutcome?> = _ocrOutcome.asStateFlow()
    private val _visualOutcome = MutableStateFlow<VisualMatchOutcome?>(null)
    val visualOutcome: StateFlow<VisualMatchOutcome?> = _visualOutcome.asStateFlow()
    private val _selectedRefImageLabel = MutableStateFlow("No reference image selected")
    val selectedRefImageLabel: StateFlow<String> = _selectedRefImageLabel.asStateFlow()
    private var loadedTemplateGray: GrayscaleImage? = null

    // Phase 4: Adaptive & Suggestions
    private val _recalibrationPreview = MutableStateFlow<RecalibrationPreview?>(null)
    val recalibrationPreview: StateFlow<RecalibrationPreview?> = _recalibrationPreview.asStateFlow()
    private val _suggestions = MutableStateFlow<List<WorkflowSuggestion>>(emptyList())
    val suggestions: StateFlow<List<WorkflowSuggestion>> = _suggestions.asStateFlow()

    // Phase 4: Recorder & Timeline
    private val _recordingSession = MutableStateFlow(recorder.currentSession())
    val recordingSession: StateFlow<RecordingSession> = _recordingSession.asStateFlow()
    private var timelineEditor = TimelineEditor(WorkflowDefinition())
    private val _timelineEntries = MutableStateFlow<List<TimelineEntry>>(emptyList())
    val timelineEntries: StateFlow<List<TimelineEntry>> = _timelineEntries.asStateFlow()
    private val _timelineDurationMs = MutableStateFlow(0L)
    val timelineDurationMs: StateFlow<Long> = _timelineDurationMs.asStateFlow()

    // Phase 4: Version Diff & Dependencies
    private val _diffReport = MutableStateFlow<WorkflowDiffReport?>(null)
    val diffReport: StateFlow<WorkflowDiffReport?> = _diffReport.asStateFlow()
    private val _dependencyReport = MutableStateFlow<WorkflowDependencyReport?>(null)
    val dependencyReport: StateFlow<WorkflowDependencyReport?> = _dependencyReport.asStateFlow()

    // Phase 5: Queue, Battery, Network, Health, Profiler, Smart Error
    val queueState: StateFlow<ActionQueueState> = queueManager.state
    private val _battery = MutableStateFlow(BatterySnapshot())
    val battery: StateFlow<BatterySnapshot> = _battery.asStateFlow()
    private val _batteryThreshold = MutableStateFlow(20)
    val batteryThreshold: StateFlow<Int> = _batteryThreshold.asStateFlow()
    private val _batteryPolicy = MutableStateFlow(BatteryPolicy.WARN)
    val batteryPolicy: StateFlow<BatteryPolicy> = _batteryPolicy.asStateFlow()
    private val _network = MutableStateFlow(NetworkSnapshot())
    val network: StateFlow<NetworkSnapshot> = _network.asStateFlow()
    private val _healthItems = MutableStateFlow<List<HealthCheckItem>>(emptyList())
    val healthItems: StateFlow<List<HealthCheckItem>> = _healthItems.asStateFlow()
    private val _perfSnapshot = MutableStateFlow(PerformanceSnapshot())
    val perfSnapshot: StateFlow<PerformanceSnapshot> = _perfSnapshot.asStateFlow()
    private val _lastErrorExplanation = MutableStateFlow<SmartErrorExplanation?>(null)
    val lastErrorExplanation: StateFlow<SmartErrorExplanation?> = _lastErrorExplanation.asStateFlow()

    // Phase 6: Marketplace, Plugins, Privacy, Compatibility
    val marketplaceTemplates: List<MarketplaceTemplate> = WorkflowMarketplace.builtInCatalog()
    private val _importPreview = MutableStateFlow<TemplateImportValidation?>(null)
    val importPreview: StateFlow<TemplateImportValidation?> = _importPreview.asStateFlow()
    private val _pluginPreview = MutableStateFlow<PluginValidationResult?>(null)
    val pluginPreview: StateFlow<PluginValidationResult?> = _pluginPreview.asStateFlow()
    private val _privacyOverview = MutableStateFlow<PrivacyOverview?>(null)
    val privacyOverview: StateFlow<PrivacyOverview?> = _privacyOverview.asStateFlow()
    private val _compatReport = MutableStateFlow<CompatibilityReport?>(null)
    val compatReport: StateFlow<CompatibilityReport?> = _compatReport.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()
    fun clearNotice() { _notice.value = null }
    private fun notify(msg: String) { _notice.value = msg }

    // ---- AI Workflow Assistant ----
    fun setAiConsent(granted: Boolean) {
        _aiConsentGranted.value = granted
        viewModelScope.launch {
            ecoRepo.logPrivacyEvent(
                "AI Assistant",
                if (granted) "Consent enabled" else "Consent revoked",
                "User toggled cloud prompt consent."
            )
        }
    }

    fun generateAiDraft(instruction: String) {
        viewModelScope.launch {
            if (!_aiConsentGranted.value) {
                val msg = "Enable explicit consent before sending instructions to Firebase AI."
                _aiState.value = AiDraftUiState.Error(msg)
                _lastErrorExplanation.value = SmartErrorExplainer.explain(msg, "AI Workflow Assistant")
                return@launch
            }
            _aiState.value = AiDraftUiState.Generating
            ecoRepo.logPrivacyEvent("AI Assistant", "Prompt sent", "User submitted workflow draft prompt (${instruction.length} chars).")
            val result = aiAssistant.generateDraft(
                instruction = instruction,
                consentGranted = true,
                onProgressChars = { count -> _aiState.value = AiDraftUiState.Streaming(count) }
            )
            result.onSuccess { draft ->
                _aiState.value = AiDraftUiState.Success(draft)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "AI generation failed."
                _aiState.value = AiDraftUiState.Error(msg)
                _lastErrorExplanation.value = SmartErrorExplainer.explain(msg, "AI Workflow Assistant")
            }
        }
    }

    fun resetAiState() { _aiState.value = AiDraftUiState.Idle }

    // ---- OCR & Visual Matcher ----
    fun runOcrTest(targetText: String, sampleLines: String, matchMode: OcrMatchMode, timeoutMs: Long, isSecure: Boolean) {
        viewModelScope.launch {
            val candidates = sampleLines.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapIndexed { idx, line ->
                    OcrTextCandidate(text = line, confidence = 0.94f, left = 40, top = 120 + idx * 90, right = 700, bottom = 180 + idx * 90, source = "Permitted Preview")
                }
            _ocrOutcome.value = SmartOcrMatcher.findText(
                config = OcrSearchConfig(targetText = targetText, matchMode = matchMode, timeoutMs = timeoutMs),
                sourceProvider = { Result.success(candidates) },
                isSecureScreen = isSecure
            )
        }
    }

    fun loadReferenceImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
                        val w = bmp.width.coerceAtMost(240)
                        val h = bmp.height.coerceAtMost(240)
                        val scaled = android.graphics.Bitmap.createScaledBitmap(bmp, w, h, true)
                        val pixels = IntArray(w * h)
                        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
                        VisualMatcher.rgbToGrayscale(pixels, w, h)
                    }
                }.getOrNull()
            }
            if (loaded != null) {
                loadedTemplateGray = loaded
                _selectedRefImageLabel.value = "Loaded reference (${loaded.width}x${loaded.height}px)"
                notify("Reference image loaded via Photo Picker.")
            } else {
                notify("Could not decode selected reference image.")
            }
        }
    }

    fun runVisualMatchSelfTest(threshold: Float, isSecure: Boolean) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                val tpl = loadedTemplateGray ?: run {
                    // Built-in synthetic pattern so users can test the real NCC matcher offline immediately.
                    val arr = IntArray(16 * 16) { i ->
                        val x = i % 16; val y = i / 16
                        if (x in 4..11 && y in 4..11) 230 else 40
                    }
                    GrayscaleImage(16, 16, arr)
                }
                val sw = (tpl.width * 3).coerceAtLeast(64)
                val sh = (tpl.height * 3).coerceAtLeast(64)
                val sceneArr = IntArray(sw * sh) { 35 }
                // Place target copy at (sw/3, sh/3)
                val ox = sw / 3; val oy = sh / 3
                for (y in 0 until tpl.height) {
                    for (x in 0 until tpl.width) {
                        sceneArr[(oy + y) * sw + (ox + x)] = tpl.pixels[y * tpl.width + x]
                    }
                }
                VisualMatcher.findTemplate(
                    scene = GrayscaleImage(sw, sh, sceneArr),
                    template = tpl,
                    config = VisualMatchConfig(threshold = threshold, downsampleFactor = 1, stride = 2),
                    isSecureScreen = isSecure
                )
            }
            _visualOutcome.value = outcome
        }
    }

    // ---- Adaptive & Suggestions ----
    fun runAdaptivePreview(workflow: WorkflowDefinition, savedWidth: Int, savedHeight: Int) {
        val current = CompatibilityLab.currentScreenProfile(app)
        val saved = ScreenProfile(savedWidth.coerceAtLeast(320), savedHeight.coerceAtLeast(320), current.densityDpi)
        _recalibrationPreview.value = AdaptiveCalibrator.buildRecalibrationPreview(workflow, saved, current)
    }

    fun saveCurrentCalibration(label: String) = viewModelScope.launch {
        val cur = CompatibilityLab.currentScreenProfile(app)
        ecoRepo.saveCalibration(
            DeviceCalibrationEntity(
                profileName = label.ifBlank { "${cur.widthPx}x${cur.heightPx} ${cur.orientation}" },
                screenWidthPx = cur.widthPx,
                screenHeightPx = cur.heightPx,
                densityDpi = cur.densityDpi,
                orientation = cur.orientation,
                deviceModel = cur.deviceModel,
                isActive = true,
                updatedAt = System.currentTimeMillis()
            )
        )
        notify("Saved device calibration profile.")
    }

    fun analyzeSuggestions(
        workflow: WorkflowDefinition,
        allWorkflows: Map<Long, WorkflowDefinition>,
        allCustomBlocks: Map<Long, CustomBlockDefinition>
    ) {
        _suggestions.value = WorkflowSuggestionEngine.analyze(workflow, allWorkflows, allCustomBlocks)
    }

    // ---- Recorder & Timeline ----
    fun startRecording(name: String) {
        val screen = CompatibilityLab.currentScreenProfile(app)
        _recordingSession.value = recorder.startRecording(name, screen.widthPx, screen.heightPx)
        notify("Recording started (explicit user session; passwords excluded).")
    }

    fun stopRecording() {
        _recordingSession.value = recorder.stopRecording()
        notify("Recording stopped.")
    }

    fun recordTapSample(x: Int, y: Int, label: String = "Tap") {
        _recordingSession.value = recorder.recordTap(x, y, label)
    }

    fun recordSwipeSample(sx: Int, sy: Int, ex: Int, ey: Int, dur: Long = 350L) {
        _recordingSession.value = recorder.recordSwipe(sx, sy, ex, ey, dur)
    }

    fun deleteRecordedAction(id: String) {
        _recordingSession.value = recorder.removeAction(id)
    }

    fun saveRecordingAsWorkflow(onSaved: (WorkflowDefinition) -> Unit) {
        val s = recorder.currentSession()
        if (s.actions.isEmpty()) {
            notify("Record at least one tap or swipe before saving.")
            return
        }
        val wf = recorder.toWorkflow(s.name)
        viewModelScope.launch {
            ecoRepo.saveRecording(s.name, s.actions, s.screenWidthPx, s.screenHeightPx)
            val id = studioRepo.saveWorkflow(wf)
            onSaved(wf.copy(id = id))
            notify("Saved recording as workflow \"${s.name}\".")
        }
    }

    fun saveRecordingAsCustomBlock() {
        val s = recorder.currentSession()
        if (s.actions.isEmpty()) {
            notify("Record at least one action first.")
            return
        }
        viewModelScope.launch {
            studioRepo.saveCustomBlock(recorder.toCustomBlock("${s.name} Block"))
            notify("Converted recording into reusable Custom Block.")
        }
    }

    fun loadTimeline(wf: WorkflowDefinition) {
        timelineEditor.load(wf)
        syncTimelineState()
    }

    fun timelineMove(idx: Int, moveUp: Boolean) {
        val target = if (moveUp) idx - 1 else idx + 1
        timelineEditor.reorder(idx, target)
        syncTimelineState()
    }

    fun timelineUpdateDelay(nodeId: String, ms: Long) {
        timelineEditor.updateDelay(nodeId, ms)
        syncTimelineState()
    }

    fun timelineDuplicate(nodeId: String) {
        timelineEditor.duplicate(nodeId)
        syncTimelineState()
    }

    fun timelineDelete(nodeId: String) {
        timelineEditor.delete(nodeId)
        syncTimelineState()
    }

    fun timelineUndo() { timelineEditor.undo(); syncTimelineState() }
    fun timelineRedo() { timelineEditor.redo(); syncTimelineState() }
    fun timelineWorkflow(): WorkflowDefinition = timelineEditor.workflow()
    fun timelineCanUndo(): Boolean = timelineEditor.canUndo()
    fun timelineCanRedo(): Boolean = timelineEditor.canRedo()

    private fun syncTimelineState() {
        _timelineEntries.value = timelineEditor.entries()
        _timelineDurationMs.value = timelineEditor.totalEstimatedDurationMs()
    }

    // ---- Version Compare & Dependency Manager ----
    fun compareVersions(left: WorkflowVersionSnapshot, right: WorkflowVersionSnapshot) {
        val a = com.example.workflow.codec.WorkflowJsonCodec.decodeWorkflow(left.workflowJson)
        val b = com.example.workflow.codec.WorkflowJsonCodec.decodeWorkflow(right.workflowJson)
        if (a == null || b == null) {
            notify("Could not decode selected versions.")
            return
        }
        _diffReport.value = WorkflowComparator.compare(a, b, left.label, right.label)
    }

    fun runDependencyCheck(
        workflow: WorkflowDefinition,
        globalVars: List<WorkflowVariable>,
        allWorkflows: Map<Long, WorkflowDefinition>,
        allCustomBlocks: Map<Long, CustomBlockDefinition>,
        activeMode: AutomationMode
    ) {
        val perms = app.permissionMonitor.snapshot()
        _dependencyReport.value = WorkflowDependencyManager.inspect(
            workflow = workflow,
            permissions = perms,
            globalVariables = globalVars,
            allWorkflows = allWorkflows,
            allCustomBlocks = allCustomBlocks,
            activeMode = activeMode,
            shizuku = app.shizukuManager.snapshot.value,
            root = app.rootManager.snapshot.value
        )
    }

    // ---- Action Queue ----
    fun enqueueWorkflow(wf: WorkflowDefinition) {
        val res = queueManager.enqueue(
            QueuedAction(workflowId = wf.id, title = wf.name, subtitle = "${wf.nodes.size} blocks • ${wf.category}")
        )
        res.onSuccess { notify("Added \"${wf.name}\" to Action Queue.") }
            .onFailure { notify(it.message ?: "Could not enqueue.") }
    }
    fun queueReorder(id: String, moveUp: Boolean) = queueManager.reorderPending(id, moveUp)
    fun queuePause() = queueManager.pause()
    fun queueResume() = queueManager.resume()
    fun queueCancel(id: String) = queueManager.cancelAction(id)
    fun queueEmergencyStop() = queueManager.emergencyCancelAll()
    fun queueClearFinished() = queueManager.clearFinished()

    // ---- Battery, Network, Health, Profiler ----
    fun setBatteryThreshold(pct: Int) { _batteryThreshold.value = pct.coerceIn(5, 80) }
    fun setBatteryPolicy(policy: BatteryPolicy) { _batteryPolicy.value = policy }

    fun refreshSystemMonitors(activeMode: AutomationMode, isOverlayRunning: Boolean) {
        viewModelScope.launch {
            val bat = BatteryMonitor.snapshot(app)
            val net = NetworkMonitor.snapshot(app)
            val perms = app.permissionMonitor.snapshot()
            val storage = app.storageManager.calculateSummary()
            val freeMb = (app.filesDir.usableSpace / (1024L * 1024L))
            _battery.value = bat
            _network.value = net
            _healthItems.value = AutomationHealthMonitor.checkAll(
                permissions = perms,
                shizuku = app.shizukuManager.snapshot.value,
                root = app.rootManager.snapshot.value,
                isOverlayRunning = isOverlayRunning,
                databaseReady = true,
                storageFreeMb = freeMb
            )
            _perfSnapshot.value = PerformanceProfiler.capture(
                workflowDurationMs = queueManager.state.value.totalQueueDurationMs,
                actionCount = queueManager.state.value.completedCount,
                failedActions = queueManager.state.value.failedCount,
                queueDurationMs = queueManager.state.value.totalQueueDurationMs,
                activeEngine = activeMode.label,
                battery = bat
            )
            _privacyOverview.value = PrivacyCenterProvider.buildOverview(
                permissions = perms,
                storage = storage,
                network = net,
                recordingActive = recorder.currentSession().isRecording,
                plugins = plugins.value
            )
        }
    }

    fun explainError(raw: String, module: String = "Automation") {
        _lastErrorExplanation.value = SmartErrorExplainer.explain(raw, module)
    }

    // ---- Marketplace ----
    fun previewImportTemplate(rawJson: String) {
        _importPreview.value = WorkflowMarketplace.validateImportJson(rawJson)
    }
    fun clearImportPreview() { _importPreview.value = null }
    fun saveValidatedImport(wf: WorkflowDefinition, onSaved: (WorkflowDefinition) -> Unit) = viewModelScope.launch {
        val id = studioRepo.saveWorkflow(wf.copy(id = 0L, isTemplate = false))
        ecoRepo.logPrivacyEvent("Import", "Imported template", "\"${wf.name}\" (validated, not auto-run)")
        _importPreview.value = null
        onSaved(wf.copy(id = id))
        notify("Imported \"${wf.name}\" safely (will not auto-execute).")
    }
    fun logTemplateExport(title: String) = viewModelScope.launch {
        ecoRepo.logPrivacyEvent("Export", "Exported template", "Copied JSON for \"$title\" to clipboard.")
        notify("Copied \"$title\" JSON to clipboard.")
    }

    // ---- Plugin SDK ----
    fun validatePluginManifest(rawJson: String) {
        _pluginPreview.value = PluginSdk.parseAndValidateManifest(rawJson)
    }
    fun installValidatedPlugin(result: PluginValidationResult, approved: Set<PluginCapability>) = viewModelScope.launch {
        val manifest = result.manifest ?: return@launch
        ecoRepo.installPlugin(manifest, approved)
        _pluginPreview.value = null
        notify("Installed sandboxed plugin \"${manifest.name}\".")
    }
    fun setPluginEnabled(pluginId: String, enabled: Boolean) = viewModelScope.launch {
        ecoRepo.setPluginEnabled(pluginId, enabled)
    }
    fun removePlugin(pluginId: String) = viewModelScope.launch {
        ecoRepo.removePlugin(pluginId)
        notify("Removed plugin.")
    }

    // ---- Shortcuts ----
    fun addShortcut(label: String, command: CommandEntry) = viewModelScope.launch {
        ecoRepo.saveShortcut(label.ifBlank { command.title }, command.id, command.route)
        notify("Saved custom shortcut.")
    }
    fun toggleShortcutFavorite(id: Long, fav: Boolean) = viewModelScope.launch {
        ecoRepo.toggleShortcutFavorite(id, fav)
    }
    fun recordShortcutUse(id: Long) = viewModelScope.launch {
        ecoRepo.recordShortcutUse(id)
    }
    fun deleteShortcut(id: Long) = viewModelScope.launch {
        ecoRepo.deleteShortcut(id)
    }
    fun pinShortcutToHome(command: CommandEntry) {
        val ok = CommandShortcutManager.pinHomeScreenShortcut(app, command)
        notify(if (ok) "Home-screen shortcut prompt sent." else "Launcher does not support pinned shortcuts.")
    }

    // ---- Privacy Deletion Controls ----
    fun deleteAllRecordings() = viewModelScope.launch { ecoRepo.clearRecordings(); notify("Deleted local recordings.") }
    fun deleteAllReplays() = viewModelScope.launch { ecoRepo.clearReplays(); notify("Cleared replay history.") }
    fun deleteAllRecoveryHistory() = viewModelScope.launch { ecoRepo.clearRecoveryHistory(); notify("Cleared recovery history.") }
    fun clearAuditLogs() = viewModelScope.launch { ecoRepo.clearPrivacyAuditLogs(); notify("Cleared privacy audit log.") }
    fun clearAllHistory() = viewModelScope.launch {
        historyRepo.clearAllHistory()
        ecoRepo.logPrivacyEvent("Privacy", "Cleared history", "Deleted all session history records.")
        notify("Session history cleared.")
    }

    // ---- Compatibility Lab ----
    fun runCompatibilityCheck(
        workflow: WorkflowDefinition?,
        globalVars: List<WorkflowVariable>,
        allWorkflows: Map<Long, WorkflowDefinition>,
        allCustomBlocks: Map<Long, CustomBlockDefinition>,
        activeMode: AutomationMode
    ) {
        val screen = CompatibilityLab.currentScreenProfile(app)
        val savedCal = calibrations.value.firstOrNull { it.isActive }?.let {
            ScreenProfile(it.screenWidthPx, it.screenHeightPx, it.densityDpi, it.orientation, it.deviceModel)
        }
        _compatReport.value = CompatibilityLab.inspectWorkflow(
            workflow = workflow,
            screen = screen,
            savedCalibration = savedCal,
            permissions = app.permissionMonitor.snapshot(),
            activeMode = activeMode,
            shizuku = app.shizukuManager.snapshot.value,
            root = app.rootManager.snapshot.value,
            globalVariables = globalVars,
            allWorkflows = allWorkflows,
            allCustomBlocks = allCustomBlocks
        )
    }
}
