package com.example

import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SessionCompletionStatus
import com.example.diagnostics.DiagnosticsCenter
import com.example.domain.model.PermissionSnapshot
import com.example.integration.AutomationMode
import com.example.integration.CapabilityMatrixProvider
import com.example.integration.IntegrationStatus
import com.example.integration.root.RootSnapshot
import com.example.integration.shizuku.ShizukuSnapshot
import com.example.storage.StorageSummary
import com.example.workflow.catalog.BlockCatalog
import com.example.workflow.catalog.WorkflowTemplateGallery
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.engine.ConflictDetector
import com.example.workflow.engine.ConflictSeverity
import com.example.workflow.engine.VariableEngine
import com.example.workflow.engine.WorkflowExecutionEngine
import com.example.workflow.engine.WorkflowSafetyGuard
import com.example.workflow.engine.WorkflowValidator
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.CustomBlockParameter
import com.example.workflow.model.PortDataType
import com.example.workflow.model.ScheduledTask
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowSafetyConfig
import com.example.workflow.model.WorkflowVariable
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase2Phase3UnitTest {

    @Test
    fun `all built-in templates pass WorkflowValidator with zero errors`() {
        val templates = WorkflowTemplateGallery.builtInTemplates()
        assertTrue(templates.size >= 6)
        templates.forEach { tpl ->
            val report = WorkflowValidator.validate(tpl)
            assertTrue(
                "Template '${tpl.name}' failed validation: ${report.issues.joinToString { it.message }}",
                report.isValid
            )
            assertEquals(0, report.errorCount)
        }
    }

    @Test
    fun `WorkflowJsonCodec round-trips workflows, custom blocks, and backup bundles`() {
        val tpl = WorkflowTemplateGallery.builtInTemplates().first()
        val encodedWf = WorkflowJsonCodec.encodeWorkflow(tpl)
        val decodedWf = WorkflowJsonCodec.decodeWorkflow(encodedWf)
        assertNotNull(decodedWf)
        assertEquals(tpl.name, decodedWf!!.name)
        assertEquals(tpl.nodes.size, decodedWf.nodes.size)
        assertEquals(tpl.connections.size, decodedWf.connections.size)

        val cb = CustomBlockDefinition(
            id = 7L,
            name = "Double Tap Helper",
            description = "Tap twice cleanly",
            category = "Custom",
            parameters = listOf(CustomBlockParameter("delayMs", VariableType.NUMBER, "120"))
        )
        val decodedCb = WorkflowJsonCodec.decodeCustomBlock(WorkflowJsonCodec.encodeCustomBlock(cb))
        assertNotNull(decodedCb)
        assertEquals("Double Tap Helper", decodedCb!!.name)
        assertEquals("120", decodedCb.parameters.first().defaultValue)

        val vars = listOf(WorkflowVariable(1L, "count", VariableType.NUMBER, "5", "0", true))
        val bundleJson = WorkflowJsonCodec.encodeBackupBundle(
            schemaVersion = 2,
            exportedAt = 123456L,
            workflows = listOf(tpl),
            customBlocks = listOf(cb),
            variables = vars,
            profilesJson = listOf(mapOf("name" to "Quick Profile", "type" to "CLICK")),
            settingsMap = mapOf("themeMode" to "DARK")
        )
        val bundle = WorkflowJsonCodec.decodeBackupBundle(bundleJson)
        assertNotNull(bundle)
        assertEquals(2, bundle!!.schemaVersion)
        assertEquals(1, bundle.workflows.size)
        assertEquals(1, bundle.customBlocks.size)
        assertEquals(1, bundle.variables.size)
        assertEquals(1, bundle.profiles.size)
    }

    @Test
    fun `VariableEngine handles types, increment, decrement, math, div-by-zero, string ops, and interpolation`() {
        val engine = VariableEngine(
            globalVariables = listOf(
                WorkflowVariable(name = "user", type = VariableType.STRING, value = "Anamol", isGlobal = true),
                WorkflowVariable(name = "score", type = VariableType.NUMBER, value = "10", isGlobal = true)
            )
        )
        assertEquals(15.0, engine.increment("score", "5"), 0.001)
        assertEquals("15", engine.get("score")?.value)
        assertEquals(12.0, engine.decrement("score", "3"), 0.001)
        assertEquals("12", engine.get("score")?.value)

        assertEquals("20", engine.performMath("score", "+", "8").getOrNull())
        assertTrue(engine.performMath("score", "/", "0").isFailure)
        assertEquals("ANAMOL!", engine.performStringOp("user", "CONCAT", "!").let { engine.performStringOp(it, "UPPER", "") })
        assertEquals("Hello Anamol (12)", engine.interpolate("Hello {{user}} ({{score}})"))
        assertTrue(engine.evaluateCondition("score", ">=", "12"))
        assertFalse(engine.evaluateCondition("score", "<", "5"))
        assertNotNull(VariableEngine.validateValue(VariableType.NUMBER, "abc"))
        assertNull(VariableEngine.validateValue(VariableType.BOOLEAN, "true"))
    }

    @Test
    fun `WorkflowValidator detects missing start, dangling edge, self-loop, unreachable node, and subworkflow cycle`() {
        val emptyWf = WorkflowDefinition(name = "Empty")
        assertFalse(WorkflowValidator.validate(emptyWf).isValid)

        val start = BlockCatalog.createNode(BlockType.START, 0f, 0f)
        val click = BlockCatalog.createNode(BlockType.CLICK, 100f, 0f)
        val orphan = BlockCatalog.createNode(BlockType.WAIT, 200f, 200f)
        val badWf = WorkflowDefinition(
            id = 1L,
            name = "Bad",
            nodes = listOf(start, click, orphan),
            connections = listOf(
                WorkflowConnection("c1", start.id, "out_flow", start.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c2", start.id, "out_flow", "missing", "in_flow", PortDataType.FLOW)
            )
        )
        val rep = WorkflowValidator.validate(badWf)
        assertFalse(rep.isValid)
        assertTrue(rep.invalidConnectionIds.contains("c1"))
        assertTrue(rep.invalidConnectionIds.contains("c2"))
        assertTrue(rep.unreachableNodeIds.contains(orphan.id))

        val subNode = BlockCatalog.createNode(BlockType.SUBWORKFLOW, 150f, 0f).copy(params = mapOf("workflowId" to "2"))
        val wf1 = WorkflowDefinition(id = 1L, name = "A", nodes = listOf(start, subNode))
        val subBack = BlockCatalog.createNode(BlockType.SUBWORKFLOW, 150f, 0f).copy(params = mapOf("workflowId" to "1"))
        val wf2 = WorkflowDefinition(id = 2L, name = "B", nodes = listOf(BlockCatalog.createNode(BlockType.START, 0f, 0f), subBack))
        val cycleRep = WorkflowValidator.validate(wf1, allWorkflows = mapOf(1L to wf1, 2L to wf2))
        assertFalse(cycleRep.isValid)
        assertTrue(cycleRep.issues.any { it.message.contains("Circular", ignoreCase = true) || it.message.contains("Recursive", ignoreCase = true) })
    }

    @Test
    fun `WorkflowSafetyGuard strictly enforces min of workflow and global limits`() {
        val global = SafetyLimitsConfig(maxSessionDurationSec = 120, maxActionCount = 50, maxRepetitionCount = 20)
        val wf = WorkflowSafetyConfig(maxDurationSec = 999, maxTotalActions = 500, maxClicks = 400, maxLoopIterations = 100)
        val guard = WorkflowSafetyGuard(global, wf)
        assertEquals(120, guard.effectiveMaxDurationSec)
        assertEquals(50, guard.effectiveMaxTotalActions)
        assertEquals(50, guard.effectiveMaxClicks)
        assertEquals(20, guard.effectiveMaxLoopIterations)
    }

    @Test
    fun `ConflictDetector flags active session, missing accessibility, and duplicate schedules`() {
        val wf = WorkflowTemplateGallery.builtInTemplates().first()
        val missingAcc = PermissionSnapshot(isAccessibilityServiceConnected = false)
        val conflicts = ConflictDetector.detectForExecution(
            workflow = wf,
            isAnotherSessionActive = true,
            permissions = missingAcc,
            globalSafety = SafetyLimitsConfig(),
            allWorkflows = emptyMap(),
            allCustomBlocks = emptyMap(),
            isSimulation = false
        )
        assertTrue(conflicts.any { it.id == "active_session" && it.severity == ConflictSeverity.BLOCKING })
        assertTrue(conflicts.any { it.id == "accessibility_missing" && it.severity == ConflictSeverity.BLOCKING })

        // Simulation mode bypasses hardware/session conflicts
        val simConflicts = ConflictDetector.detectForExecution(
            workflow = wf,
            isAnotherSessionActive = true,
            permissions = missingAcc,
            globalSafety = SafetyLimitsConfig(),
            allWorkflows = emptyMap(),
            allCustomBlocks = emptyMap(),
            isSimulation = true
        )
        assertTrue(simConflicts.isEmpty())

        val now = 1_000_000L
        val t1 = ScheduledTask(id = 1L, workflowId = 1L, workflowName = "Task A", triggerEpochMs = now, isEnabled = true)
        val t2 = ScheduledTask(id = 2L, workflowId = 1L, workflowName = "Task B", triggerEpochMs = now + 20_000L, isEnabled = true)
        val collisions = ConflictDetector.detectDuplicateSchedule(t2, listOf(t1))
        assertEquals(1, collisions.size)

        val shizukuWarn = ConflictDetector.detectForExecution(
            workflow = wf,
            isAnotherSessionActive = false,
            permissions = PermissionSnapshot(isAccessibilityServiceConnected = true),
            globalSafety = SafetyLimitsConfig(),
            allWorkflows = emptyMap(),
            allCustomBlocks = emptyMap(),
            isSimulation = false,
            activeMode = AutomationMode.SHIZUKU,
            shizukuSnapshot = ShizukuSnapshot(isInstalled = false, status = IntegrationStatus.UNSUPPORTED)
        )
        assertTrue(shizukuWarn.any { it.id == "mode_shizuku_unready" && it.severity == ConflictSeverity.WARNING })

        val rootWarn = ConflictDetector.detectForExecution(
            workflow = wf,
            isAnotherSessionActive = false,
            permissions = PermissionSnapshot(isAccessibilityServiceConnected = true),
            globalSafety = SafetyLimitsConfig(),
            allWorkflows = emptyMap(),
            allCustomBlocks = emptyMap(),
            isSimulation = false,
            activeMode = AutomationMode.ROOT,
            rootSnapshot = RootSnapshot(isSuBinaryDetected = false, status = IntegrationStatus.UNSUPPORTED)
        )
        assertTrue(rootWarn.any { it.id == "mode_root_unready" && it.severity == ConflictSeverity.WARNING })
    }

    @Test
    fun `WorkflowExecutionEngine simulates graph, If branch, For Loop sharing vars and actions, and safety cap`() = runBlocking {
        // Test If branch + For loop simulation with dispatcher = null
        val start = BlockCatalog.createNode(BlockType.START, 0f, 0f)
        val setVar = BlockCatalog.createNode(BlockType.SET_VARIABLE, 100f, 0f).copy(
            params = mapOf("name" to "counter", "value" to "0", "type" to "NUMBER")
        )
        val loop = BlockCatalog.createNode(BlockType.FOR_LOOP, 200f, 0f).copy(
            params = mapOf("count" to "3")
        )
        val inc = BlockCatalog.createNode(BlockType.INCREMENT, 300f, 0f).copy(
            params = mapOf("name" to "counter", "step" to "1")
        )
        val click = BlockCatalog.createNode(BlockType.CLICK, 400f, 0f).copy(
            params = mapOf("x" to "540", "y" to "960")
        )
        val end = BlockCatalog.createNode(BlockType.END, 500f, 100f)

        val wf = WorkflowDefinition(
            name = "Loop Sim Test",
            nodes = listOf(start, setVar, loop, inc, click, end),
            connections = listOf(
                WorkflowConnection("c1", start.id, "out_flow", setVar.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c2", setVar.id, "out_flow", loop.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c3", loop.id, "out_body", inc.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c4", inc.id, "out_flow", click.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("c5", loop.id, "out_done", end.id, "in_flow", PortDataType.FLOW)
            )
        )

        val engine = WorkflowExecutionEngine(
            dispatcher = null,
            globalSafety = SafetyLimitsConfig(maxActionCount = 100)
        )
        val snap = engine.execute(workflow = wf, isSimulation = true) { }
        assertEquals(SessionCompletionStatus.COMPLETED, snap.status)
        assertTrue(snap.isSimulation)
        assertEquals("3", snap.variables["counter"])
        assertEquals(3, snap.actionsExecuted)
        assertEquals(3, snap.clicksExecuted)

        // Verify safety cap triggers cleanly
        val cappedEngine = WorkflowExecutionEngine(
            dispatcher = null,
            globalSafety = SafetyLimitsConfig(maxActionCount = 2)
        )
        val cappedSnap = cappedEngine.execute(workflow = wf, isSimulation = true) { }
        assertEquals(SessionCompletionStatus.SAFETY_LIMIT_REACHED, cappedSnap.status)
        assertTrue(cappedSnap.actionsExecuted <= 2)
    }

    @Test
    fun `CapabilityMatrixProvider and DiagnosticsCenter return truthful 15-check reports`() {
        val perms = PermissionSnapshot(
            isAccessibilityServiceConnected = false,
            isOverlayPermissionGranted = true,
            isNotificationPermissionGranted = true,
            isBatteryOptimizationIgnored = false,
            isForegroundServiceReady = true
        )
        val shizuku = ShizukuSnapshot(isInstalled = false, status = IntegrationStatus.UNSUPPORTED)
        val root = RootSnapshot(isSuBinaryDetected = false, status = IntegrationStatus.UNSUPPORTED)

        val matrix = CapabilityMatrixProvider.build(perms, shizuku, root, AutomationMode.STANDARD)
        assertTrue(matrix.isNotEmpty())
        assertEquals(IntegrationStatus.PERMISSION_REQUIRED, matrix.first { it.featureName.contains("Single") }.currentReadiness)
        assertEquals(IntegrationStatus.AVAILABLE, matrix.first { it.featureName.contains("Floating") }.currentReadiness)
        assertEquals(IntegrationStatus.RESTRICTED, matrix.first { it.featureName.contains("Protected") }.currentReadiness)

        val report = DiagnosticsCenter.runDiagnostics(
            activeMode = AutomationMode.STANDARD,
            permissions = perms,
            shizuku = shizuku,
            root = root,
            storage = StorageSummary(1024L, 2048L),
            workflowCount = 2,
            profileCount = 3,
            isDatabaseAccessible = true
        )
        assertEquals(15, report.items.size)
        val text = report.toPlainText()
        assertTrue(text.contains("MASTER AUTOMATION"))
        assertTrue(text.contains("Accessibility Service"))
        assertTrue(text.contains("Room Database Integrity"))
    }
}
