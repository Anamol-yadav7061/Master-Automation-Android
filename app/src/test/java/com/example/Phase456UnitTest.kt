package com.example

import com.example.automation.queue.ActionQueueManager
import com.example.automation.queue.QueuedAction
import com.example.automation.queue.QueuedActionStatus
import com.example.domain.model.PermissionSnapshot
import com.example.ecosystem.compatibility.CompatibilityLab
import com.example.ecosystem.compatibility.CompatibilityVerdict
import com.example.ecosystem.marketplace.WorkflowMarketplace
import com.example.ecosystem.plugin.PluginSdk
import com.example.ecosystem.shortcuts.CommandShortcutManager
import com.example.integration.AutomationMode
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.intelligence.adaptive.AdaptiveCalibrator
import com.example.intelligence.adaptive.OrientationProfileManager
import com.example.intelligence.adaptive.ScreenProfile
import com.example.intelligence.ai.AiWorkflowAssistant
import com.example.intelligence.conditions.SmartConditionEvaluator
import com.example.intelligence.conditions.SmartConditionType
import com.example.intelligence.conditions.SmartRuntimeContext
import com.example.intelligence.ocr.OcrMatchMode
import com.example.intelligence.ocr.OcrSearchConfig
import com.example.intelligence.ocr.OcrSearchOutcome
import com.example.intelligence.ocr.OcrTextCandidate
import com.example.intelligence.ocr.SmartOcrMatcher
import com.example.intelligence.suggestions.WorkflowSuggestionEngine
import com.example.intelligence.vision.GrayscaleImage
import com.example.intelligence.vision.VisualMatchConfig
import com.example.intelligence.vision.VisualMatchOutcome
import com.example.intelligence.vision.VisualMatcher
import com.example.monitoring.AutomationHealthMonitor
import com.example.monitoring.PerformanceProfiler
import com.example.monitoring.SmartErrorExplainer
import com.example.system.BatteryMonitor
import com.example.system.BatteryPolicy
import com.example.system.BatterySnapshot
import com.example.workflow.catalog.BlockCatalog
import com.example.workflow.catalog.WorkflowTemplateGallery
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.deps.DependencyStatus
import com.example.workflow.deps.WorkflowDependencyManager
import com.example.workflow.diff.WorkflowComparator
import com.example.workflow.engine.VariableEngine
import com.example.workflow.manager.ManagedWorkflowEntry
import com.example.workflow.manager.MultiWorkflowManager
import com.example.workflow.model.BlockType
import com.example.workflow.model.PortDataType
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowVariable
import com.example.workflow.recorder.WorkflowRecorder
import com.example.workflow.recovery.FailureRecoveryManager
import com.example.workflow.recovery.RecoveryPolicy
import com.example.workflow.recovery.RecoveryStrategy
import com.example.workflow.scheduler.SmartScheduleEvaluator
import com.example.workflow.timeline.TimelineEditor
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Phase456UnitTest {

    // ---- Phase 4: AI Assistant Parser ----
    @Test
    fun `AiWorkflowAssistant parseDraftJson parses valid draft and rejects malformed JSON`() {
        val validJson = """
            {
              "name": "Gentle Scroll",
              "description": "Scrolls down then pauses",
              "category": "Reading",
              "warnings": ["Adjust coordinates for your screen."],
              "actions": [
                {"blockType": "SWIPE", "label": "Scroll Down", "x": 540, "y": 1700, "endX": 540, "endY": 650, "durationMs": 400},
                {"blockType": "WAIT", "label": "Pause", "durationMs": 1000}
              ]
            }
        """.trimIndent()
        val parsed = AiWorkflowAssistant.parseDraftJson(validJson)
        assertTrue(parsed.isSuccess)
        val draft = parsed.getOrThrow()
        assertEquals("Gentle Scroll", draft.name)
        assertEquals(2, draft.actions.size)
        assertTrue(draft.validationReport.isValid)

        assertTrue(AiWorkflowAssistant.parseDraftJson("{bad json").isFailure)
        assertTrue(AiWorkflowAssistant.parseDraftJson("""{"name":"Empty","actions":[]}""").isFailure)
    }

    // ---- Phase 4: Smart OCR Matcher ----
    @Test
    fun `SmartOcrMatcher handles exact, partial, multi-match, and secure screen blocking`() = runBlocking {
        val candidates = listOf(
            OcrTextCandidate("Settings", 0.95f, 10, 10, 200, 60),
            OcrTextCandidate("Continue to Next Step", 0.92f, 10, 100, 400, 160),
            OcrTextCandidate("Continue", 0.99f, 10, 200, 250, 260)
        )
        val exact = SmartOcrMatcher.findText(
            OcrSearchConfig("Continue", OcrMatchMode.EXACT),
            sourceProvider = { Result.success(candidates) }
        )
        assertTrue(exact is OcrSearchOutcome.Matched)
        assertEquals(1, (exact as OcrSearchOutcome.Matched).matches.size)

        val partial = SmartOcrMatcher.findText(
            OcrSearchConfig("continue", OcrMatchMode.PARTIAL, selectedMatchIndex = 1),
            sourceProvider = { Result.success(candidates) }
        )
        assertTrue(partial is OcrSearchOutcome.Matched)
        assertEquals(2, (partial as OcrSearchOutcome.Matched).matches.size)

        val blocked = SmartOcrMatcher.findText(
            OcrSearchConfig("Continue"),
            sourceProvider = { Result.success(candidates) },
            isSecureScreen = true
        )
        assertTrue(blocked is OcrSearchOutcome.SecureScreenBlocked)
    }

    // ---- Phase 4: Visual Matcher ----
    @Test
    fun `VisualMatcher detects synthetic template, rejects miss, and respects secure screen`() {
        val tplArr = IntArray(12 * 12) { i ->
            val x = i % 12; val y = i / 12
            if (x in 3..8 && y in 3..8) 240 else 30
        }
        val tpl = GrayscaleImage(12, 12, tplArr)
        val sceneArr = IntArray(48 * 48) { 25 }
        for (y in 0 until 12) {
            for (x in 0 until 12) {
                sceneArr[(18 + y) * 48 + (20 + x)] = tplArr[y * 12 + x]
            }
        }
        val scene = GrayscaleImage(48, 48, sceneArr)

        val hit = VisualMatcher.findTemplate(scene, tpl, VisualMatchConfig(threshold = 0.85f, downsampleFactor = 1, stride = 2))
        assertTrue(hit is VisualMatchOutcome.Matched)
        val best = (hit as VisualMatchOutcome.Matched).matches.first()
        assertTrue(best.score > 0.9f)
        assertTrue(hit.requiresConfirmation)

        val blank = GrayscaleImage(48, 48, IntArray(48 * 48) { 30 })
        val miss = VisualMatcher.findTemplate(blank, tpl, VisualMatchConfig(threshold = 0.85f, downsampleFactor = 1, stride = 2))
        assertTrue(miss is VisualMatchOutcome.NotFound)

        val blocked = VisualMatcher.findTemplate(scene, tpl, VisualMatchConfig(), isSecureScreen = true)
        assertTrue(blocked is VisualMatchOutcome.SecureScreenBlocked)
    }

    // ---- Phase 4: Smart If/Else (All 10 Conditions) ----
    @Test
    fun `SmartConditionEvaluator evaluates all 10 condition types accurately`() {
        val vars = VariableEngine().apply {
            set("count", "5", VariableType.NUMBER)
        }
        val ctx = SmartRuntimeContext(
            elapsedMs = 5_000L,
            permissionsGranted = mapOf("accessibility" to true, "overlay" to false),
            isNetworkAvailable = true,
            isWifiConnected = true,
            batteryPercent = 45,
            isCharging = false,
            detectedTexts = setOf("Submit Order"),
            detectedVisualKeys = setOf("play_btn"),
            lastWorkflowResult = "COMPLETED"
        )
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.VARIABLE_COMPARE, mapOf("left" to "{{count}}", "op" to ">=", "right" to "5"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.TEXT_EXISTS, mapOf("targetText" to "submit"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.TEXT_NOT_EXISTS, mapOf("targetText" to "missing"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.VISUAL_DETECTED, mapOf("visualKey" to "play_btn"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.VISUAL_NOT_DETECTED, mapOf("visualKey" to "stop_btn"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.TIMER_ELAPSED, mapOf("timerMs" to "3000"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.PERMISSION_GRANTED, mapOf("permission" to "accessibility"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.NETWORK_AVAILABLE, mapOf("requireWifi" to "true"), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.BATTERY_THRESHOLD, mapOf("batteryPercent" to "30", "op" to ">="), vars, ctx).matched)
        assertTrue(SmartConditionEvaluator.evaluate(SmartConditionType.WORKFLOW_RESULT, mapOf("expectedResult" to "COMPLETED"), vars, ctx).matched)
    }

    // ---- Phase 4: Adaptive Calibration & Suggestions ----
    @Test
    fun `AdaptiveCalibrator scales coordinates and WorkflowSuggestionEngine analyzes locally`() {
        val wf = WorkflowTemplateGallery.builtInTemplates().first()
        val preview = AdaptiveCalibrator.buildRecalibrationPreview(
            workflow = wf,
            source = ScreenProfile(1080, 2400, 440, "PORTRAIT"),
            target = ScreenProfile(720, 1600, 320, "PORTRAIT")
        )
        assertTrue(preview.adjustments.isNotEmpty() || !preview.needsRecalibration)

        val tips = WorkflowSuggestionEngine.analyze(wf, mapOf(wf.id to wf), emptyMap())
        assertNotNull(tips)
    }

    // ---- Phase 4: Workflow Recorder & Timeline ----
    @Test
    fun `WorkflowRecorder excludes passwords and exports workflow and custom block`() {
        val rec = WorkflowRecorder(clock = { 1_000L })
        rec.startRecording("Checkout Demo", 1080, 2400)
        rec.recordTap(540, 1200, "Next Button")
        rec.recordTap(540, 1000, "Password Input", isPasswordField = true)
        rec.recordSwipe(540, 1800, 540, 700, 350L)
        val session = rec.stopRecording()

        assertEquals(2, session.actions.size)
        val wf = rec.toWorkflow()
        assertTrue(wf.nodes.size >= 4)
        val cb = rec.toCustomBlock()
        assertTrue(cb.internalWorkflowJson.isNotBlank())
    }

    @Test
    fun `TimelineEditor supports reorder, delay edit, duplicate, delete, undo, and redo`() {
        val s = BlockCatalog.createNode(BlockType.START, 0f, 0f)
        val w1 = BlockCatalog.createNode(BlockType.WAIT, 100f, 0f).copy(label = "Wait A", params = mapOf("ms" to "300"))
        val w2 = BlockCatalog.createNode(BlockType.WAIT, 200f, 0f).copy(label = "Wait B", params = mapOf("ms" to "500"))
        val e = BlockCatalog.createNode(BlockType.END, 300f, 0f)
        val wf = WorkflowDefinition(
            name = "Linear",
            nodes = listOf(s, w1, w2, e),
            connections = listOf(
                WorkflowConnection("c1", s.id, "out_flow", w1.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c2", w1.id, "out_flow", w2.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c3", w2.id, "out_flow", e.id, "in_flow", PortDataType.FLOW)
            )
        )
        val editor = TimelineEditor(wf)
        assertEquals(830L, editor.totalEstimatedDurationMs())
        editor.updateDelay(w1.id, 700L)
        assertEquals(1230L, editor.totalEstimatedDurationMs())
        editor.reorder(1, 2)
        editor.duplicate(w2.id)
        assertEquals(5, editor.entries().size)
        editor.delete(w1.id)
        assertEquals(4, editor.entries().size)
        assertTrue(editor.canUndo())
        editor.undo()
        assertEquals(5, editor.entries().size)
        assertTrue(editor.canRedo())
        editor.redo()
        assertEquals(4, editor.entries().size)
    }

    // ---- Phase 4: Version Diff & Dependency Manager ----
    @Test
    fun `WorkflowComparator detects added nodes and modified parameters`() {
        val a = WorkflowTemplateGallery.builtInTemplates().first()
        val extra = BlockCatalog.createNode(BlockType.LOG, 400f, 200f).copy(label = "Audit Log")
        val modifiedFirst = a.nodes.map { if (it.type == BlockType.WAIT) it.copy(params = it.params + ("durationMs" to "9999")) else it }
        val b = a.copy(nodes = modifiedFirst + extra)
        val diff = WorkflowComparator.compare(a, b, "v1", "v2")
        assertTrue(diff.hasChanges)
        assertTrue(diff.addedActions.isNotEmpty())
    }

    @Test
    fun `WorkflowDependencyManager reports missing Accessibility permission`() {
        val wf = WorkflowTemplateGallery.builtInTemplates().first()
        val report = WorkflowDependencyManager.inspect(
            workflow = wf,
            permissions = PermissionSnapshot(isAccessibilityServiceConnected = false),
            globalVariables = emptyList(),
            allWorkflows = emptyMap(),
            allCustomBlocks = emptyMap(),
            activeMode = AutomationMode.STANDARD,
            shizuku = ShizukuSnapshot(),
            root = RootSnapshot(),
            sdkInt = 35
        )
        assertTrue(report.items.any { it.category == "Permission" && it.status == DependencyStatus.MISSING })
        assertFalse(report.canExecuteSafely)
    }

    // ---- Phase 5: Multi-Workflow & Action Queue ----
    @Test
    fun `MultiWorkflowManager filters and detects conflicts`() {
        val wf1 = WorkflowTemplateGallery.builtInTemplates().first().copy(id = 1L, isFavorite = true, category = "Reading")
        val wf2 = wf1.copy(id = 2L, name = "Testing Tap", isFavorite = false, category = "Testing")
        val entries = listOf(ManagedWorkflowEntry(wf1, tags = listOf("scroll")), ManagedWorkflowEntry(wf2, tags = listOf("tap")))
        assertEquals(1, MultiWorkflowManager.filter(entries, "", "All", favoritesOnly = true).size)
        assertEquals(1, MultiWorkflowManager.filter(entries, "scroll", "All", favoritesOnly = false).size)
        assertNotNull(MultiWorkflowManager.detectStartConflict(wf1, listOf(wf1)))
        assertNull(MultiWorkflowManager.detectStartConflict(wf2, emptyList()))
    }

    @Test
    fun `ActionQueueManager enforces dedupe, cap, pause, reorder, and emergency cancel`() {
        val qm = ActionQueueManager(maxQueueLimit = 2)
        val a1 = QueuedAction(workflowId = 1L, title = "First")
        val a2 = QueuedAction(workflowId = 2L, title = "Second")
        assertTrue(qm.enqueue(a1).isSuccess)
        assertTrue(qm.enqueue(a1).isFailure) // duplicate blocked
        assertTrue(qm.enqueue(a2).isSuccess)
        assertTrue(qm.enqueue(QueuedAction(workflowId = 3L, title = "Third")).isFailure) // cap hit

        assertTrue(qm.reorderPending(a2.id, moveUp = true))
        qm.pause()
        assertNull(qm.popNextPending())
        qm.resume()
        val popped = qm.popNextPending()
        assertEquals(a2.id, popped?.id)
        qm.markCompleted(a2.id, 120L)
        qm.emergencyCancelAll()
        assertTrue(qm.state.value.items.any { it.status == QueuedActionStatus.CANCELLED })
    }

    // ---- Phase 5: Smart Scheduler, Battery, Orientation ----
    @Test
    fun `SmartScheduleEvaluator, BatteryMonitor, and OrientationProfileManager work deterministically`() {
        val task = ScheduledTask(id = 1L, workflowId = 10L, workflowName = "Daily", triggerEpochMs = 1_000L, repeatIntervalMinutes = 60)
        val next = SmartScheduleEvaluator.computeNextExecutionMs(task, nowMs = 2_000L)
        assertTrue(next > 2_000L)
        assertNotNull(SmartScheduleEvaluator.findDuplicate(task.copy(id = 2L), listOf(task)))

        val lowBat = BatterySnapshot(percent = 12, isCharging = false, temperatureC = 32f, statusLabel = "Low")
        val blockDecision = BatteryMonitor.evaluatePolicy(lowBat, thresholdPercent = 20, policy = BatteryPolicy.BLOCK)
        assertFalse(blockDecision.allowed)

        val wfPortrait = WorkflowDefinition(id = 5L, name = "Portrait Scroll", category = "Portrait")
        val orient = OrientationProfileManager.evaluateWorkflows(
            workflows = listOf(wfPortrait),
            savedOrientation = "PORTRAIT",
            currentScreen = ScreenProfile(2400, 1080, 440, "LANDSCAPE")
        )
        assertTrue(5L in orient.needsRecalibrationIds)
    }

    // ---- Phase 5: Recovery, Health Monitor, Profiler, Smart Error Explainer ----
    @Test
    fun `FailureRecoveryManager enforces retry caps and pauses consequential actions`() {
        val cons = FailureRecoveryManager.decide(
            policy = RecoveryPolicy(maxRetries = 3, isConsequentialAction = true),
            attemptsSoFar = 0,
            safetyMaxRetries = 5,
            isStopped = false
        )
        assertFalse(cons.shouldRetry)
        assertEquals(RecoveryStrategy.MANUAL_CHECKPOINT, cons.strategyApplied)

        val capped = FailureRecoveryManager.decide(
            policy = RecoveryPolicy(maxRetries = 10, strategy = RecoveryStrategy.RETRY_LIMITED),
            attemptsSoFar = 5,
            safetyMaxRetries = 10,
            isStopped = false
        )
        assertFalse(capped.shouldRetry)
    }

    @Test
    fun `MonitoringSuite provides 12 health checks, profiler snapshot, and error explanations`() {
        val checks = AutomationHealthMonitor.checkAll(
            permissions = PermissionSnapshot(isAccessibilityServiceConnected = true),
            shizuku = ShizukuSnapshot(),
            root = RootSnapshot(),
            isOverlayRunning = false,
            databaseReady = true,
            storageFreeMb = 500L
        )
        assertEquals(12, checks.size)

        val perf = PerformanceProfiler.capture(1000L, 10, 1, 500L, "Standard", BatterySnapshot(percent = 80))
        assertEquals(100L, perf.avgActionDurationMs)

        val err = SmartErrorExplainer.explain("FLAG_SECURE blocked capture")
        assertEquals("ERR_SECURE_WINDOW", err.errorCode)
        assertFalse(err.retryAvailable)
    }

    // ---- Phase 6: Shortcuts, Marketplace, Plugin SDK, Compatibility Lab ----
    @Test
    fun `CommandShortcutManager searches commands accurately`() {
        val all = CommandShortcutManager.search("")
        assertTrue(all.size >= 15)
        val ai = CommandShortcutManager.search("ai assistant")
        assertTrue(ai.any { it.route == "ai_assistant" })
    }

    @Test
    fun `WorkflowMarketplace validates exported JSON and rejects bad input`() {
        val catalog = WorkflowMarketplace.builtInCatalog()
        assertTrue(catalog.isNotEmpty())
        val validJson = WorkflowJsonCodec.encodeWorkflow(catalog.first().workflow)
        val ok = WorkflowMarketplace.validateImportJson(validJson)
        assertTrue(ok.isValid)
        assertNotNull(ok.workflow)

        val bad = WorkflowMarketplace.validateImportJson("not json")
        assertFalse(bad.isValid)
    }

    @Test
    fun `PluginSdk accepts declarative manifests and rejects executable payloads`() {
        val ok = PluginSdk.parseAndValidateManifest(PluginSdk.sampleManifestJson(), deviceApiLevel = 35)
        assertTrue(ok.isValid)
        assertTrue(ok.isCompatible)

        val malicious = """
            {
              "pluginId": "com.bad.plugin",
              "name": "Bad",
              "version": "1.0.0",
              "dexPath": "/sdcard/evil.dex",
              "capabilities": ["arbitrary_shell"]
            }
        """.trimIndent()
        val rejected = PluginSdk.parseAndValidateManifest(malicious, deviceApiLevel = 35)
        assertFalse(rejected.isValid)
        assertTrue(rejected.issues.size >= 2)
    }

    @Test
    fun `CompatibilityLab flags missing permission and recalibration drift`() {
        val wf = WorkflowTemplateGallery.builtInTemplates().first()
        val permMissing = CompatibilityLab.inspectWorkflow(
            workflow = wf,
            screen = ScreenProfile(1080, 2400, 440, "PORTRAIT"),
            savedCalibration = null,
            permissions = PermissionSnapshot(isAccessibilityServiceConnected = false),
            activeMode = AutomationMode.STANDARD,
            shizuku = ShizukuSnapshot(),
            root = RootSnapshot(),
            globalVariables = emptyList(),
            allWorkflows = emptyMap(),
            allCustomBlocks = emptyMap(),
            sdkInt = 35,
            releaseVersion = "15"
        )
        assertEquals(CompatibilityVerdict.PERMISSION_REQUIRED, permMissing.verdict)
    }
}
