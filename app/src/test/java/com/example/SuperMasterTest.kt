package com.example

import androidx.compose.ui.geometry.Offset
import com.example.core.model.AppLanguage
import com.example.core.model.AppSettings
import com.example.core.model.MotionMode
import com.example.core.model.ScenePack
import com.example.crossplace.DeepLinkHandoffHub
import com.example.crossplace.DeepLinkTarget
import com.example.crossplace.PlaceTriggerManager
import com.example.crossplace.RelayDestination
import com.example.crossplace.RelayEngine
import com.example.crossplace.RelaySource
import com.example.engine.catalog.BlockCatalogRegistry
import com.example.engine.expressions.ExpressionEngine
import com.example.engine.fiber.FiberBlock
import com.example.engine.fiber.FiberBlockType
import com.example.engine.fiber.FiberFlow
import com.example.engine.fiber.FiberRuntime
import com.example.engine.fiber.FiberStatus
import com.example.engine.fiber.ProceedMode
import com.example.presentation.screens.supermaster.GestureConstellationBuilder
import com.example.presentation.screens.supermaster.PromoVideoCatalog
import com.example.ui.motion.MotionSpecConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperMasterTest {

    @Test
    fun expressionEngine_registersExactly104Functions() {
        assertEquals(104, ExpressionEngine.allFunctionNames.size)
        assertEquals(104, ExpressionEngine.allFunctionNames.distinct().size)
        assertEquals(104, ExpressionEngine.catalog.size)
    }

    @Test
    fun expressionEngine_evaluatesCoercionInterpolationAndCoreFunctions() {
        assertEquals(true, ExpressionEngine.evaluate("+a = +b", mapOf("a" to "12", "b" to 12)))
        assertEquals(true, ExpressionEngine.evaluate("++a = ++b", mapOf("a" to 7, "b" to "7")))
        assertEquals(true, ExpressionEngine.evaluate("!a = !b", mapOf("a" to 0, "b" to false)))
        assertEquals(30.0, ExpressionEngine.evaluate("[10, 20, 30][-1]"))
        assertEquals(255.0, ExpressionEngine.evaluate("+\"0xFF\""))

        val greeting = ExpressionEngine.evaluateString("Today is {Now;dateFormat;MMM dd}", mapOf("Now" to 1700000000.0))
        assertTrue(greeting.startsWith("Today is "))

        assertEquals("aGVsbG8=", ExpressionEngine.callFunction("base64Encode", listOf("hello")))
        assertEquals("hello", ExpressionEngine.callFunction("base64Decode", listOf("aGVsbG8=")))
        assertEquals(3, ExpressionEngine.callFunction("levenshtein", listOf("kitten", "sitting")))
        assertTrue((ExpressionEngine.callFunction("vercmp", listOf("2.1.0", "2.0.9")) as Int) > 0)
        assertEquals("MA_42", ExpressionEngine.callFunction("format", listOf("%s_%d", "MA", 42.0)))
        val sha = ExpressionEngine.callFunction("sha256", listOf("master")) as String
        assertEquals(64, sha.length)
        val dist = ExpressionEngine.callFunction("distance", listOf(28.6139, 77.2090, 19.0760, 72.8777)) as Double
        assertTrue(dist > 1_000_000.0 && dist < 1_300_000.0)
        val decoded = ExpressionEngine.callFunction("jsonDecode", listOf("{\"k\":\"v\"}")) as Map<*, *>
        assertEquals("v", decoded["k"])
    }

    @Test
    fun fiberRuntime_stepsIsolatesVariablesForksAndSerializesSnapshot() {
        val runtime = FiberRuntime()
        val flow = runtime.buildSampleDemoFlow()
        val f1 = runtime.startFiber(flow, initialVars = mapOf("seed" to 10))
        val f2 = runtime.startFiber(flow, initialVars = mapOf("seed" to 99))

        repeat(6) {
            runtime.stepFiber(f1.fiberId) { expr, env -> ExpressionEngine.evaluate(expr, env) }
        }
        val state1 = runtime.fibers.value.first { it.fiberId == f1.fiberId }
        val state2 = runtime.fibers.value.first { it.fiberId == f2.fiberId }
        assertEquals(FiberStatus.COMPLETED, state1.status)
        assertEquals(FiberStatus.READY, state2.status)
        assertEquals(3.0, state1.variables["count"])
        assertEquals(99, state2.variables["seed"])

        val snapshot = runtime.exportSnapshotJson()
        val restoredRuntime = FiberRuntime()
        val count = restoredRuntime.restoreSnapshotJson(snapshot)
        assertEquals(2, count)
        assertEquals(30, runtime.freeBlockIndicatorLimit)
        assertFalse(runtime.exceedsFreeIndicator)
    }

    @Test
    fun fiberRuntime_supportsForkAndFailureCatch() {
        val runtime = FiberRuntime()
        val blocks = linkedMapOf(
            "start" to FiberBlock("start", FiberBlockType.FLOW_BEGINNING, "Start", ProceedMode.WHEN_CHANGED, nextOkId = "fork"),
            "fork" to FiberBlock("fork", FiberBlockType.FORK, "Fork", nextOkId = "err", nextNoId = "child"),
            "err" to FiberBlock("err", FiberBlockType.LOG_APPEND, "Boom", expression = "nonExistentFn(1)", nextCatchId = "recover"),
            "recover" to FiberBlock("recover", FiberBlockType.FIBER_STOP, "Recovered"),
            "child" to FiberBlock("child", FiberBlockType.FIBER_STOP, "Child End")
        )
        val flow = FiberFlow("fork_flow", "Fork Test", "start", blocks)
        val root = runtime.startFiber(flow)
        runtime.stepFiber(root.fiberId) { expr, env -> ExpressionEngine.evaluate(expr, env) } // start -> fork
        runtime.stepFiber(root.fiberId) { expr, env -> ExpressionEngine.evaluate(expr, env) } // fork spawns child
        assertEquals(2, runtime.fibers.value.size)
        runtime.stepFiber(root.fiberId) { expr, env -> ExpressionEngine.evaluate(expr, env) } // err -> catch
        val afterCatch = runtime.fibers.value.first { it.fiberId == root.fiberId }
        assertEquals("recover", afterCatch.currentBlockId)
        assertNotNull(afterCatch.lastError)
    }

    @Test
    fun blockCatalog_hasAll16CategoriesAnd418ReferenceTotal() {
        assertEquals(16, BlockCatalogRegistry.categories.size)
        assertEquals(418, BlockCatalogRegistry.totalTargetBlocks)
    }

    @Test
    fun relayEngine_blocksExternalDestinationWithoutConsent() {
        val engine = RelayEngine()
        val blocked = engine.dispatch(RelaySource.MANUAL, RelayDestination.SHARE_SHEET, "secret", externalConsentGranted = false)
        assertFalse(blocked.delivered)
        val local = engine.dispatch(RelaySource.MANUAL, RelayDestination.LOCAL_LOG, "ok", externalConsentGranted = false)
        assertTrue(local.delivered)
        val allowed = engine.dispatch(RelaySource.MANUAL, RelayDestination.SHARE_SHEET, "shared", externalConsentGranted = true)
        assertTrue(allowed.delivered)
    }

    @Test
    fun deepLinkHub_parsesValidAndRejectsInvalidUris() {
        val ok = DeepLinkHandoffHub.parse("masterautomation://route/expression_lab")
        assertTrue(ok is DeepLinkTarget.OpenRoute && ok.routeName == "EXPRESSION_LAB")
        val badScheme = DeepLinkHandoffHub.parse("https://evil.example/route/home")
        assertTrue(badScheme is DeepLinkTarget.Invalid)
        val badRoute = DeepLinkHandoffHub.parse("masterautomation://route/unknown_screen")
        assertTrue(badRoute is DeepLinkTarget.Invalid)
    }

    @Test
    fun gestureConstellation_andPromoAndCalmMotionWork() {
        val points = listOf(Offset(100f, 100f), Offset(200f, 300f), Offset(300f, 100f))
        val wf = GestureConstellationBuilder.buildWorkflowFromPoints(points)
        assertEquals(5, wf.nodes.size) // START + 3 stars + END

        assertEquals(6, PromoVideoCatalog.chapters.size)
        assertTrue(PromoVideoCatalog.chapters.all { it.captionEn.isNotBlank() && it.captionHi.isNotBlank() })
        assertTrue(PlaceTriggerManager.defaultRules().isNotEmpty())

        val calmSpec = MotionSpecConfig(mode = MotionMode.CINEMATIC, calmMode = true)
        assertFalse(calmSpec.animate)
        assertFalse(calmSpec.cinematic)

        val offSpec = MotionSpecConfig(mode = MotionMode.OFF, calmMode = false)
        assertFalse(offSpec.animate)

        val defaults = AppSettings()
        assertEquals(AppLanguage.ENGLISH, defaults.language)
        assertEquals(MotionMode.BALANCED, defaults.motionMode)
        assertEquals(ScenePack.MORNING, defaults.activeScenePack)
    }
}
