package com.example.presentation.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AnamolApp
import com.example.automation.AnamolAccessibilityService
import com.example.core.model.AppSettings
import com.example.core.model.ClickMode
import com.example.core.model.ProfileType
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SessionCompletionStatus
import com.example.core.model.SwipeDirection
import com.example.core.util.PointCodec
import com.example.diagnostics.DiagnosticReport
import com.example.diagnostics.DiagnosticsCenter
import com.example.domain.model.AutomationProfile
import com.example.domain.model.PermissionSnapshot
import com.example.domain.model.SessionHistoryRecord
import com.example.integration.AutomationMode
import com.example.integration.CapabilityMatrixProvider
import com.example.integration.CapabilityRow
import com.example.workflow.backup.BackupValidationResult
import com.example.workflow.catalog.BlockCatalog
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.engine.AutomationConflict
import com.example.workflow.engine.ConflictDetector
import com.example.workflow.engine.VariableEngine
import com.example.workflow.engine.WorkflowDebugSnapshot
import com.example.workflow.engine.WorkflowExecutionEngine
import com.example.workflow.engine.WorkflowValidationReport
import com.example.workflow.engine.WorkflowValidator
import com.example.workflow.model.BackupRecord
import com.example.workflow.model.BlockType
import com.example.workflow.model.CrashCheckpoint
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.PortDataType
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowGroup
import com.example.workflow.model.WorkflowNode
import com.example.workflow.model.WorkflowVariable
import com.example.workflow.model.WorkflowVersionSnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AnamolApp
    private val studioRepo = app.studioRepository
    private val profileRepo = app.profileRepository
    private val historyRepo = app.historyRepository
    private val settingsRepo = app.settingsRepository
    private val scheduler = app.automationScheduler
    private val backupManager = app.backupManager
    val shizukuManager = app.shizukuManager
    val rootManager = app.rootManager

    // Persisted Flows
    val workflows: StateFlow<List<WorkflowDefinition>> = studioRepo.workflows
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val customBlocks: StateFlow<List<CustomBlockDefinition>> = studioRepo.customBlocks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val variables: StateFlow<List<WorkflowVariable>> = studioRepo.variables
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentVersions: StateFlow<List<WorkflowVersionSnapshot>> = studioRepo.recentVersions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val scheduledTasks: StateFlow<List<ScheduledTask>> = studioRepo.scheduledTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val incompleteCheckpoint: StateFlow<CrashCheckpoint?> = studioRepo.incompleteCheckpoint
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val backupRecords: StateFlow<List<BackupRecord>> = studioRepo.backupRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Editor state + Undo/Redo stacks
    private val _editorWorkflow = MutableStateFlow(createStarterWorkflow())
    val editorWorkflow: StateFlow<WorkflowDefinition> = _editorWorkflow.asStateFlow()

    private val _selectedNodeIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedNodeIds: StateFlow<Set<String>> = _selectedNodeIds.asStateFlow()

    private val _pendingFromPort = MutableStateFlow<Pair<String, String>?>(null)
    val pendingFromPort: StateFlow<Pair<String, String>?> = _pendingFromPort.asStateFlow()

    private val undoStack = ArrayDeque<WorkflowDefinition>()
    private val redoStack = ArrayDeque<WorkflowDefinition>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    // Execution, Debugger, Validation, Conflicts
    private val _debugSnapshot = MutableStateFlow(WorkflowDebugSnapshot())
    val debugSnapshot: StateFlow<WorkflowDebugSnapshot> = _debugSnapshot.asStateFlow()

    private val _validationReport = MutableStateFlow(WorkflowValidationReport())
    val validationReport: StateFlow<WorkflowValidationReport> = _validationReport.asStateFlow()

    private val _activeConflicts = MutableStateFlow<List<AutomationConflict>>(emptyList())
    val activeConflicts: StateFlow<List<AutomationConflict>> = _activeConflicts.asStateFlow()

    private var workflowJob: Job? = null
    private var stepGate: CompletableDeferred<Unit>? = null
    @Volatile
    private var stopRequested = false

    // Phase 3 Mode, Capability Matrix & Diagnostics
    private val _activeMode = MutableStateFlow(AutomationMode.STANDARD)
    val activeMode: StateFlow<AutomationMode> = _activeMode.asStateFlow()

    private val _capabilityMatrix = MutableStateFlow<List<CapabilityRow>>(emptyList())
    val capabilityMatrix: StateFlow<List<CapabilityRow>> = _capabilityMatrix.asStateFlow()

    private val _latestDiagnosticReport = MutableStateFlow<DiagnosticReport?>(null)
    val latestDiagnosticReport: StateFlow<DiagnosticReport?> = _latestDiagnosticReport.asStateFlow()

    private val _diagnosticHistory = MutableStateFlow<List<DiagnosticReport>>(emptyList())
    val diagnosticHistory: StateFlow<List<DiagnosticReport>> = _diagnosticHistory.asStateFlow()

    private val _pendingRestore = MutableStateFlow<BackupValidationResult?>(null)
    val pendingRestore: StateFlow<BackupValidationResult?> = _pendingRestore.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    init {
        viewModelScope.launch {
            shizukuManager.refreshStatus()
            rootManager.probeCapability()
            refreshDiagnosticsAndMatrix()
        }
        validateCurrentWorkflow()
    }

    fun clearNotice() { _notice.value = null }
    private fun notify(msg: String) { _notice.value = msg }

    // ---- Three-Mode System (never auto-escalates) ----
    fun selectMode(mode: AutomationMode) {
        when (mode) {
            AutomationMode.STANDARD -> {
                _activeMode.value = AutomationMode.STANDARD
                notify("Switched to Standard Mode (Accessibility).")
            }
            AutomationMode.SHIZUKU -> {
                val snap = shizukuManager.refreshStatus()
                _activeMode.value = AutomationMode.SHIZUKU
                notify("Shizuku Mode selected (${snap.status.label}).")
            }
            AutomationMode.ROOT -> {
                val snap = rootManager.detectBinary()
                _activeMode.value = AutomationMode.ROOT
                notify("Root Mode selected (${snap.status.label}).")
            }
        }
        refreshDiagnosticsAndMatrix()
    }

    fun refreshDiagnosticsAndMatrix() {
        viewModelScope.launch {
            val perms = app.permissionMonitor.snapshot()
            val shz = shizukuManager.refreshStatus()
            val rt = rootManager.detectBinary()
            val storage = app.storageManager.calculateSummary()
            val wfCount = workflows.value.size
            val profileCount = runCatching { profileRepo.observeProfileCount().first() }.getOrDefault(0)
            val dbOk = runCatching { studioRepo.workflows.first(); true }.getOrDefault(false)

            _capabilityMatrix.value = CapabilityMatrixProvider.build(perms, shz, rt, _activeMode.value)
            val report = DiagnosticsCenter.runDiagnostics(
                activeMode = _activeMode.value,
                permissions = perms,
                shizuku = shz,
                root = rt,
                storage = storage,
                workflowCount = wfCount,
                profileCount = profileCount,
                isDatabaseAccessible = dbOk
            )
            _latestDiagnosticReport.value = report
            _diagnosticHistory.update { (listOf(report) + it).take(15) }
        }
    }

    fun clearDiagnosticHistory() {
        _diagnosticHistory.value = emptyList()
        notify("Diagnostic history cleared.")
    }

    fun requestShizukuAuth() {
        val ok = shizukuManager.requestAuthorization()
        notify(if (ok) "Authorization prompt requested." else "Shizuku API client unavailable or service stopped.")
        refreshDiagnosticsAndMatrix()
    }

    fun openShizukuApp() {
        if (!shizukuManager.openShizukuApp()) {
            notify("Shizuku app is not installed on this device.")
        }
    }

    fun toggleRootMode(enabled: Boolean) {
        rootManager.setRootModeEnabled(enabled)
        refreshDiagnosticsAndMatrix()
    }

    fun requestRootAuth() {
        viewModelScope.launch {
            val ok = rootManager.requestUserAuthorizedCheck()
            notify(if (ok) "Root check authorized." else "Root check denied or unavailable.")
            refreshDiagnosticsAndMatrix()
        }
    }

    fun revokeRootAuth() {
        rootManager.revokeSessionAuthorization()
        notify("Cleared in-app Root authorization.")
        refreshDiagnosticsAndMatrix()
    }

    // ---- Editor Mutations with Undo/Redo ----
    private fun mutateEditor(recordUndo: Boolean = true, transform: (WorkflowDefinition) -> WorkflowDefinition) {
        val current = _editorWorkflow.value
        val next = transform(current)
        if (recordUndo && next != current) {
            undoStack.addLast(current)
            if (undoStack.size > 40) undoStack.removeFirst()
            redoStack.clear()
            updateUndoRedoFlags()
        }
        _editorWorkflow.value = next
        validateCurrentWorkflow()
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_editorWorkflow.value)
        _editorWorkflow.value = undoStack.removeLast()
        updateUndoRedoFlags()
        validateCurrentWorkflow()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_editorWorkflow.value)
        _editorWorkflow.value = redoStack.removeLast()
        updateUndoRedoFlags()
        validateCurrentWorkflow()
    }

    private fun updateUndoRedoFlags() {
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun openWorkflowInEditor(workflow: WorkflowDefinition) {
        undoStack.clear()
        redoStack.clear()
        updateUndoRedoFlags()
        _editorWorkflow.value = workflow
        _selectedNodeIds.value = emptySet()
        _pendingFromPort.value = null
        validateCurrentWorkflow()
    }

    fun createNewWorkflow() {
        openWorkflowInEditor(createStarterWorkflow())
        notify("Created new workflow canvas.")
    }

    fun renameEditorWorkflow(name: String, description: String = _editorWorkflow.value.description, category: String = _editorWorkflow.value.category) {
        mutateEditor { it.copy(name = name, description = description, category = category) }
    }

    fun addBlockToEditor(type: BlockType) {
        val count = _editorWorkflow.value.nodes.size
        val col = count % 3
        val row = count / 3
        val node = BlockCatalog.createNode(
            type = type,
            x = 80f + col * 240f,
            y = 100f + row * 170f
        )
        mutateEditor { it.copy(nodes = it.nodes + node) }
        _selectedNodeIds.value = setOf(node.id)
    }

    fun addCustomBlockToEditor(block: CustomBlockDefinition) {
        val node = BlockCatalog.createCustomBlockNode(block, 200f, 200f)
        mutateEditor { it.copy(nodes = it.nodes + node) }
        _selectedNodeIds.value = setOf(node.id)
    }

    fun moveNode(nodeId: String, dx: Float, dy: Float) {
        mutateEditor(recordUndo = false) { wf ->
            wf.copy(
                nodes = wf.nodes.map { n ->
                    if (n.id == nodeId) n.copy(
                        x = (n.x + dx).coerceIn(0f, 3200f),
                        y = (n.y + dy).coerceIn(0f, 2400f)
                    ) else n
                }
            )
        }
    }

    fun toggleSelectNode(nodeId: String, multiSelect: Boolean = false) {
        _selectedNodeIds.update { curr ->
            if (multiSelect) {
                if (nodeId in curr) curr - nodeId else curr + nodeId
            } else {
                setOf(nodeId)
            }
        }
    }

    fun clearSelection() {
        _selectedNodeIds.value = emptySet()
        _pendingFromPort.value = null
    }

    fun startOrFinishConnection(nodeId: String, portId: String, isInput: Boolean) {
        val pending = _pendingFromPort.value
        if (!isInput) {
            _pendingFromPort.value = nodeId to portId
            notify("Select an input port on target block to connect.")
            return
        }
        if (pending == null) {
            notify("Tap an output port (right side) first to start a link.")
            return
        }
        val (fromId, fromPort) = pending
        if (fromId == nodeId) {
            _pendingFromPort.value = null
            notify("Cannot connect a block to itself.")
            return
        }
        val newConn = WorkflowConnection(
            id = "c_${UUID.randomUUID().toString().take(8)}",
            fromNodeId = fromId,
            fromPortId = fromPort,
            toNodeId = nodeId,
            toPortId = portId,
            dataType = PortDataType.FLOW
        )
        mutateEditor { wf ->
            val exists = wf.connections.any {
                it.fromNodeId == fromId && it.fromPortId == fromPort && it.toNodeId == nodeId && it.toPortId == portId
            }
            if (exists) wf else wf.copy(connections = wf.connections + newConn)
        }
        _pendingFromPort.value = null
        notify("Connected blocks.")
    }

    fun deleteConnection(connectionId: String) {
        mutateEditor { wf -> wf.copy(connections = wf.connections.filterNot { it.id == connectionId }) }
    }

    fun updateNodeParams(nodeId: String, newLabel: String, params: Map<String, String>) {
        mutateEditor { wf ->
            wf.copy(nodes = wf.nodes.map { if (it.id == nodeId) it.copy(label = newLabel, params = params) else it })
        }
    }

    fun toggleNodeBreakpoint(nodeId: String) {
        mutateEditor { wf ->
            wf.copy(nodes = wf.nodes.map { if (it.id == nodeId) it.copy(isBreakpoint = !it.isBreakpoint) else it })
        }
    }

    fun duplicateSelectedNodes() {
        val sel = _selectedNodeIds.value
        if (sel.isEmpty()) return
        mutateEditor { wf ->
            val copies = wf.nodes.filter { it.id in sel }.map { orig ->
                orig.copy(
                    id = "n_${UUID.randomUUID().toString().take(8)}",
                    label = "${orig.label}*",
                    x = orig.x + 60f,
                    y = orig.y + 60f
                )
            }
            _selectedNodeIds.value = copies.map { it.id }.toSet()
            wf.copy(nodes = wf.nodes + copies)
        }
    }

    fun deleteSelectedNodes() {
        val sel = _selectedNodeIds.value
        if (sel.isEmpty()) return
        mutateEditor { wf ->
            wf.copy(
                nodes = wf.nodes.filterNot { it.id in sel },
                connections = wf.connections.filterNot { it.fromNodeId in sel || it.toNodeId in sel },
                groups = wf.groups.map { g -> g.copy(nodeIds = g.nodeIds.filterNot { it in sel }) }
                    .filter { it.nodeIds.isNotEmpty() }
            )
        }
        _selectedNodeIds.value = emptySet()
    }

    fun groupSelectedNodes(groupName: String = "Action Group") {
        val sel = _selectedNodeIds.value
        if (sel.size < 2) {
            notify("Select at least 2 blocks (long-press or toggle multi-select) to group.")
            return
        }
        val groupId = "g_${UUID.randomUUID().toString().take(6)}"
        val group = WorkflowGroup(id = groupId, name = groupName, isCollapsed = false, nodeIds = sel.toList())
        mutateEditor { wf ->
            wf.copy(
                groups = wf.groups + group,
                nodes = wf.nodes.map { if (it.id in sel) it.copy(groupId = groupId) else it }
            )
        }
        notify("Grouped ${sel.size} blocks.")
    }

    fun toggleGroupCollapsed(groupId: String) {
        mutateEditor { wf ->
            wf.copy(groups = wf.groups.map { if (it.id == groupId) it.copy(isCollapsed = !it.isCollapsed) else it })
        }
    }

    fun autoArrangeNodes() {
        mutateEditor { wf ->
            val sorted = wf.nodes.sortedBy { n ->
                when (n.type) {
                    BlockType.START -> 0
                    BlockType.END, BlockType.STOP -> 2
                    else -> 1
                }
            }
            val arranged = sorted.mapIndexed { idx, n ->
                val col = idx % 3
                val row = idx / 3
                n.copy(x = 50f + col * 240f, y = 70f + row * 170f)
            }
            wf.copy(nodes = arranged)
        }
        notify("Auto-arranged blocks cleanly.")
    }

    fun updateEditorSafety(config: com.example.workflow.model.WorkflowSafetyConfig) {
        mutateEditor { it.copy(safetyConfig = config) }
    }

    fun validateCurrentWorkflow() {
        viewModelScope.launch {
            val globalSafety = runCatching { settingsRepo.settingsFlow.first().safety }.getOrDefault(SafetyLimitsConfig())
            val report = WorkflowValidator.validate(
                workflow = _editorWorkflow.value,
                globalSafety = globalSafety,
                allWorkflows = workflows.value.associateBy { it.id },
                allCustomBlocks = customBlocks.value.associateBy { it.id }
            )
            _validationReport.value = report
        }
    }

    fun saveCurrentWorkflow(manualSnapshotLabel: String? = null) {
        viewModelScope.launch {
            val wf = _editorWorkflow.value
            val id = studioRepo.saveWorkflow(wf, createAutoSnapshot = manualSnapshotLabel == null)
            val updated = wf.copy(id = id, version = if (wf.id == 0L) 1 else wf.version + 1)
            _editorWorkflow.value = updated
            if (!manualSnapshotLabel.isNullOrBlank()) {
                studioRepo.saveVersionSnapshot(id, updated, manualSnapshotLabel, isAuto = false)
            }
            notify("Saved \"${updated.name}\" (v${updated.version}).")
        }
    }

    fun saveManualSnapshot(label: String) {
        val wf = _editorWorkflow.value
        if (wf.id <= 0L) {
            saveCurrentWorkflow(manualSnapshotLabel = label.ifBlank { "Manual Snapshot" })
            return
        }
        viewModelScope.launch {
            studioRepo.saveVersionSnapshot(wf.id, wf, label.ifBlank { "Manual Snapshot" }, isAuto = false)
            notify("Created snapshot \"$label\".")
        }
    }

    fun restoreVersion(snapshot: WorkflowVersionSnapshot) {
        val decoded = WorkflowJsonCodec.decodeWorkflow(snapshot.workflowJson) ?: run {
            notify("Snapshot data could not be decoded.")
            return
        }
        openWorkflowInEditor(decoded.copy(id = snapshot.workflowId))
        notify("Loaded version \"${snapshot.label}\" into editor.")
    }

    fun renameVersion(id: Long, label: String) = viewModelScope.launch {
        studioRepo.renameVersion(id, label)
    }

    fun deleteVersion(id: Long) = viewModelScope.launch {
        studioRepo.deleteVersion(id)
    }

    fun toggleWorkflowFavorite(wf: WorkflowDefinition) = viewModelScope.launch {
        studioRepo.toggleWorkflowFavorite(wf.id, !wf.isFavorite)
    }

    fun duplicateWorkflow(wf: WorkflowDefinition) = viewModelScope.launch {
        studioRepo.duplicateWorkflow(wf)
        notify("Duplicated \"${wf.name}\".")
    }

    fun deleteWorkflow(wf: WorkflowDefinition) = viewModelScope.launch {
        studioRepo.deleteWorkflow(wf.id)
        notify("Deleted \"${wf.name}\".")
    }

    fun useTemplate(template: WorkflowDefinition) = viewModelScope.launch {
        val copy = template.copy(id = 0L, isTemplate = false, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
        val newId = studioRepo.saveWorkflow(copy)
        openWorkflowInEditor(copy.copy(id = newId))
        notify("Imported template \"${template.name}\".")
    }

    // ---- Execution / Safe Test Run / Debugger ----
    fun runWorkflow(
        workflow: WorkflowDefinition = _editorWorkflow.value,
        isSimulation: Boolean,
        stepMode: Boolean = false,
        resumeFromNodeId: String? = null,
        initialActions: Int = 0
    ) {
        viewModelScope.launch {
            val globalSafety = runCatching { settingsRepo.settingsFlow.first().safety }.getOrDefault(SafetyLimitsConfig())
            val perms = app.permissionMonitor.snapshot()
            val conflicts = ConflictDetector.detectForExecution(
                workflow = workflow,
                isAnotherSessionActive = (workflowJob?.isActive == true) ||
                    (app.automationController.telemetry.value.status == com.example.core.model.AutomationStatus.RUNNING),
                permissions = perms,
                globalSafety = globalSafety,
                allWorkflows = workflows.value.associateBy { it.id },
                allCustomBlocks = customBlocks.value.associateBy { it.id },
                isSimulation = isSimulation,
                activeMode = _activeMode.value,
                shizukuSnapshot = shizukuManager.snapshot.value,
                rootSnapshot = rootManager.snapshot.value
            )
            _activeConflicts.value = conflicts
            val blocking = conflicts.firstOrNull { it.severity == com.example.workflow.engine.ConflictSeverity.BLOCKING }
            if (blocking != null) {
                notify(blocking.title)
                return@launch
            }
            conflicts.firstOrNull { it.severity == com.example.workflow.engine.ConflictSeverity.WARNING }?.let { warn ->
                notify("${warn.title} — continuing with active guardrails.")
            }

            stopRequested = false
            val dispatcher = if (isSimulation) null else AnamolAccessibilityService.instance
            val startedAt = System.currentTimeMillis()
            val engine = WorkflowExecutionEngine(
                dispatcher = dispatcher,
                globalSafety = globalSafety,
                globalVariables = variables.value.filter { it.isGlobal },
                allWorkflows = workflows.value.associateBy { it.id },
                allCustomBlocks = customBlocks.value.associateBy { it.id },
                onCheckpoint = { cp -> studioRepo.saveCheckpoint(cp) }
            )

            workflowJob = launch(Dispatchers.Default) {
                val finalSnap = engine.execute(
                    workflow = workflow,
                    isSimulation = isSimulation,
                    stepMode = stepMode,
                    resumeFromNodeId = resumeFromNodeId,
                    initialActionsCount = initialActions,
                    isStopped = { stopRequested },
                    waitForStep = {
                        val gate = CompletableDeferred<Unit>()
                        stepGate = gate
                        gate.await()
                    },
                    onSnapshot = { snap -> _debugSnapshot.value = snap }
                )

                if (!isSimulation) {
                    studioRepo.clearIncompleteCheckpoints()
                    historyRepo.recordSession(
                        SessionHistoryRecord(
                            profileName = workflow.name,
                            type = ProfileType.CLICK,
                            modeLabel = "Workflow (${_activeMode.value.label})",
                            startedAt = startedAt,
                            endedAt = System.currentTimeMillis(),
                            durationMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L),
                            actionsExecuted = finalSnap.actionsExecuted,
                            completionStatus = finalSnap.status ?: SessionCompletionStatus.COMPLETED,
                            errorMessage = finalSnap.errorMessage
                        )
                    )
                }
            }
        }
    }

    fun stepDebuggerNext() {
        stepGate?.complete(Unit)
        stepGate = null
    }

    fun stopWorkflow() {
        stopRequested = true
        stepGate?.complete(Unit)
        workflowJob?.cancel()
        notify("Workflow stopped.")
    }

    fun clearConflicts() { _activeConflicts.value = emptyList() }

    // ---- Crash Recovery ----
    fun discardCrashCheckpoint() = viewModelScope.launch {
        studioRepo.clearIncompleteCheckpoints()
        notify("Incomplete session checkpoint discarded.")
    }

    fun resumeFromCheckpoint(checkpoint: CrashCheckpoint) = viewModelScope.launch {
        val wf = studioRepo.getWorkflowById(checkpoint.workflowId) ?: run {
            notify("Original workflow not found. Checkpoint discarded.")
            studioRepo.clearIncompleteCheckpoints()
            return@launch
        }
        studioRepo.markCheckpointStatus(checkpoint.id, "RESUMED")
        openWorkflowInEditor(wf)
        runWorkflow(wf, isSimulation = false, resumeFromNodeId = checkpoint.currentNodeId, initialActions = checkpoint.actionsExecuted)
    }

    // ---- Custom Blocks ----
    fun saveCustomBlock(block: CustomBlockDefinition) = viewModelScope.launch {
        val allMap = customBlocks.value.associateBy { it.id } + (block.id to block)
        if (block.id > 0L && WorkflowValidator.hasCustomBlockCycle(block.id, allMap, mutableSetOf())) {
            notify("Blocked: recursive custom block dependency detected.")
            return@launch
        }
        studioRepo.saveCustomBlock(block)
        notify("Saved custom block \"${block.name}\".")
    }

    fun toggleCustomBlockFavorite(block: CustomBlockDefinition) = viewModelScope.launch {
        studioRepo.toggleCustomBlockFavorite(block.id, !block.isFavorite)
    }

    fun duplicateCustomBlock(block: CustomBlockDefinition) = viewModelScope.launch {
        studioRepo.duplicateCustomBlock(block)
    }

    fun deleteCustomBlock(block: CustomBlockDefinition) = viewModelScope.launch {
        studioRepo.deleteCustomBlock(block.id)
    }

    // ---- Variables ----
    fun saveVariable(variable: WorkflowVariable) = viewModelScope.launch {
        val err = VariableEngine.validateValue(variable.type, variable.value)
        if (err != null) {
            notify(err)
            return@launch
        }
        studioRepo.saveVariable(variable)
        notify("Saved variable \"${variable.name}\".")
    }

    fun deleteVariable(id: Long) = viewModelScope.launch { studioRepo.deleteVariable(id) }

    // ---- Scheduler ----
    fun saveScheduledTask(task: ScheduledTask) = viewModelScope.launch {
        val collisions = ConflictDetector.detectDuplicateSchedule(task, scheduledTasks.value)
        val id = studioRepo.saveScheduledTask(task)
        val stored = task.copy(id = id)
        if (stored.isEnabled) scheduler.schedule(stored) else scheduler.cancel(id)
        if (collisions.isNotEmpty()) {
            notify("Scheduled with warning: ${collisions.first().detail}")
        } else {
            notify("Scheduled \"${task.workflowName}\".")
        }
    }

    fun toggleScheduledTask(task: ScheduledTask, enabled: Boolean) = viewModelScope.launch {
        studioRepo.setScheduledTaskEnabled(task.id, enabled)
        if (enabled) scheduler.schedule(task.copy(isEnabled = true)) else scheduler.cancel(task.id)
    }

    fun deleteScheduledTask(task: ScheduledTask) = viewModelScope.launch {
        scheduler.cancel(task.id)
        studioRepo.deleteScheduledTask(task.id)
    }

    // ---- SAF Backup & Restore ----
    fun exportBackupToUri(uri: Uri) = viewModelScope.launch {
        val profiles = runCatching { profileRepo.observeProfiles().first() }.getOrDefault(emptyList())
        val settings = runCatching { settingsRepo.settingsFlow.first() }.getOrDefault(AppSettings())
        val json = backupManager.buildBackupJson(workflows.value, customBlocks.value, variables.value, profiles, settings)
        backupManager.writeToSafUri(uri, json)
            .onSuccess {
                studioRepo.recordBackup(
                    BackupRecord(
                        label = "Manual SAF Export",
                        fileName = uri.lastPathSegment ?: "backup.json",
                        isAutoBackup = false,
                        itemSummary = "${workflows.value.size} workflows, ${customBlocks.value.size} blocks, ${profiles.size} profiles"
                    )
                )
                notify("Backup exported successfully.")
            }
            .onFailure { notify("Export failed: ${it.message}") }
    }

    fun createAutoLocalBackup() = viewModelScope.launch {
        val profiles = runCatching { profileRepo.observeProfiles().first() }.getOrDefault(emptyList())
        val settings = runCatching { settingsRepo.settingsFlow.first() }.getOrDefault(AppSettings())
        val json = backupManager.buildBackupJson(workflows.value, customBlocks.value, variables.value, profiles, settings)
        backupManager.saveAutoLocalBackup(json)
            .onSuccess { fileName ->
                studioRepo.recordBackup(
                    BackupRecord(
                        label = "Auto Local Snapshot",
                        fileName = fileName,
                        isAutoBackup = true,
                        itemSummary = "${workflows.value.size} workflows, ${variables.value.size} vars, ${profiles.size} profiles"
                    )
                )
                notify("Local backup saved ($fileName).")
            }
            .onFailure { notify("Auto backup failed: ${it.message}") }
    }

    fun previewRestoreFromUri(uri: Uri) = viewModelScope.launch {
        backupManager.readFromSafUri(uri)
            .onSuccess { raw ->
                val result = backupManager.validateBackupJson(raw)
                if (result.isValid) {
                    _pendingRestore.value = result
                } else {
                    notify(result.errorMessage ?: "Backup validation failed.")
                }
            }
            .onFailure { notify("Read failed: ${it.message}") }
    }

    fun cancelPendingRestore() { _pendingRestore.value = null }

    fun confirmRestorePendingBackup() = viewModelScope.launch {
        val bundle = _pendingRestore.value?.bundle ?: return@launch
        bundle.workflows.forEach { wf ->
            studioRepo.saveWorkflow(wf.copy(id = 0L), createAutoSnapshot = true)
        }
        bundle.customBlocks.forEach { cb ->
            studioRepo.saveCustomBlock(cb.copy(id = 0L))
        }
        bundle.variables.forEach { v ->
            studioRepo.saveVariable(v.copy(id = 0L))
        }
        bundle.profiles.forEach { map ->
            val name = map["name"]?.toString() ?: return@forEach
            val type = runCatching { ProfileType.valueOf(map["type"]?.toString().orEmpty()) }.getOrDefault(ProfileType.CLICK)
            profileRepo.saveProfile(
                AutomationProfile(
                    name = name,
                    type = type,
                    description = map["description"]?.toString().orEmpty(),
                    isFavorite = map["isFavorite"] as? Boolean ?: false,
                    clickMode = runCatching { ClickMode.valueOf(map["clickMode"]?.toString().orEmpty()) }.getOrDefault(ClickMode.SINGLE),
                    clickPoints = PointCodec.decodeClickPoints(map["clickPoints"]?.toString().orEmpty()),
                    swipeDirection = runCatching { SwipeDirection.valueOf(map["swipeDirection"]?.toString().orEmpty()) }.getOrDefault(SwipeDirection.VERTICAL),
                    swipeSegments = PointCodec.decodeSwipeSegments(map["swipeSegments"]?.toString().orEmpty()),
                    intervalMs = (map["intervalMs"] as? Number)?.toLong() ?: 300L,
                    repetitionCount = (map["repetitionCount"] as? Number)?.toInt() ?: 10
                )
            )
        }
        _pendingRestore.value = null
        notify("Merged ${bundle.workflows.size} workflows, ${bundle.customBlocks.size} blocks, ${bundle.profiles.size} profiles safely.")
    }

    fun suggestedBackupFileName(): String = backupManager.suggestedFileName()

    private fun createStarterWorkflow(): WorkflowDefinition {
        val start = BlockCatalog.createNode(BlockType.START, 60f, 140f)
        val click = BlockCatalog.createNode(BlockType.CLICK, 310f, 140f)
        val end = BlockCatalog.createNode(BlockType.END, 560f, 140f)
        return WorkflowDefinition(
            name = "New Workflow",
            nodes = listOf(start, click, end),
            connections = listOf(
                WorkflowConnection("c1", start.id, "out_flow", click.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c2", click.id, "out_flow", end.id, "in_flow", PortDataType.FLOW)
            )
        )
    }
}
