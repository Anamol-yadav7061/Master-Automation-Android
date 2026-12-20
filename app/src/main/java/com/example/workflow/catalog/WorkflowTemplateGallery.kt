package com.example.workflow.catalog

import com.example.workflow.model.BlockType
import com.example.workflow.model.PortDataType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowSafetyConfig

/**
 * Built-in valid workflow templates for the Workflow Template Gallery.
 * Every template passes WorkflowValidator with zero errors.
 */
object WorkflowTemplateGallery {

    fun builtInTemplates(): List<WorkflowDefinition> = listOf(
        dailyTapTemplate(),
        verticalFeedScrollTemplate(),
        conditionalCounterTemplate(),
        multiPointSequenceTemplate(),
        safePermissionGuardedTemplate(),
        doubleTapAndLogTemplate()
    )

    fun categories(): List<String> = listOf("All", "Daily", "Scrolling", "Logic", "Safety", "Testing")

    private fun conn(id: String, from: String, fromPort: String, to: String, toPort: String = "in_flow") =
        WorkflowConnection(id, from, fromPort, to, toPort, PortDataType.FLOW)

    private fun dailyTapTemplate(): WorkflowDefinition {
        val nStart = BlockCatalog.createNode(BlockType.START, 40f, 120f, "tpl1_start")
        val nWait = BlockCatalog.createNode(BlockType.WAIT, 240f, 120f, "tpl1_wait")
            .copy(params = mapOf("ms" to "400"))
        val nClick = BlockCatalog.createNode(BlockType.CLICK, 440f, 120f, "tpl1_click")
            .copy(params = mapOf("x" to "540", "y" to "1230", "holdMs" to "60"))
        val nLog = BlockCatalog.createNode(BlockType.LOG, 640f, 120f, "tpl1_log")
            .copy(params = mapOf("message" to "Daily check-in tap completed"))
        val nEnd = BlockCatalog.createNode(BlockType.END, 840f, 120f, "tpl1_end")
        return WorkflowDefinition(
            id = -101L,
            name = "Quick Daily Tap",
            description = "Waits briefly, performs one centered tap, logs completion, and stops cleanly.",
            category = "Daily",
            isTemplate = true,
            nodes = listOf(nStart, nWait, nClick, nLog, nEnd),
            connections = listOf(
                conn("c1", nStart.id, "out_flow", nWait.id),
                conn("c2", nWait.id, "out_flow", nClick.id),
                conn("c3", nClick.id, "out_flow", nLog.id),
                conn("c4", nLog.id, "out_flow", nEnd.id)
            ),
            safetyConfig = WorkflowSafetyConfig(maxTotalActions = 20, maxClicks = 10, maxDurationSec = 120)
        )
    }

    private fun verticalFeedScrollTemplate(): WorkflowDefinition {
        val nStart = BlockCatalog.createNode(BlockType.START, 40f, 160f, "tpl2_start")
        val nLoop = BlockCatalog.createNode(BlockType.FOR_LOOP, 250f, 160f, "tpl2_loop")
            .copy(params = mapOf("iterations" to "5", "indexVar" to "scroll_idx"))
        val nSwipe = BlockCatalog.createNode(BlockType.SWIPE, 480f, 60f, "tpl2_swipe")
            .copy(params = mapOf("startX" to "540", "startY" to "1800", "endX" to "540", "endY" to "650", "durationMs" to "360"))
        val nDelay = BlockCatalog.createNode(BlockType.WAIT, 700f, 60f, "tpl2_wait")
            .copy(params = mapOf("ms" to "750"))
        val nEnd = BlockCatalog.createNode(BlockType.END, 500f, 280f, "tpl2_end")
        return WorkflowDefinition(
            id = -102L,
            name = "Vertical Feed Scroll Loop",
            description = "Executes 5 vertical scroll gestures with a 750 ms reading pause between each.",
            category = "Scrolling",
            isTemplate = true,
            nodes = listOf(nStart, nLoop, nSwipe, nDelay, nEnd),
            connections = listOf(
                conn("c1", nStart.id, "out_flow", nLoop.id),
                conn("c2", nLoop.id, "out_body", nSwipe.id),
                conn("c3", nSwipe.id, "out_flow", nDelay.id),
                conn("c4", nLoop.id, "out_done", nEnd.id)
            ),
            safetyConfig = WorkflowSafetyConfig(maxSwipes = 50, maxLoopIterations = 25)
        )
    }

    private fun conditionalCounterTemplate(): WorkflowDefinition {
        val nStart = BlockCatalog.createNode(BlockType.START, 40f, 160f, "tpl3_start")
        val nCreate = BlockCatalog.createNode(BlockType.CREATE_VARIABLE, 230f, 160f, "tpl3_var")
            .copy(params = mapOf("name" to "score", "type" to "NUMBER", "value" to "1"))
        val nInc = BlockCatalog.createNode(BlockType.INCREMENT, 420f, 160f, "tpl3_inc")
            .copy(params = mapOf("name" to "score", "step" to "2"))
        val nIf = BlockCatalog.createNode(BlockType.IF, 620f, 160f, "tpl3_if")
            .copy(params = mapOf("left" to "score", "op" to ">=", "right" to "3"))
        val nLogT = BlockCatalog.createNode(BlockType.LOG, 850f, 60f, "tpl3_lt")
            .copy(params = mapOf("message" to "Threshold reached: score={{score}}"))
        val nLogF = BlockCatalog.createNode(BlockType.LOG, 850f, 260f, "tpl3_lf")
            .copy(params = mapOf("message" to "Below threshold: score={{score}}"))
        val nEnd = BlockCatalog.createNode(BlockType.END, 1080f, 160f, "tpl3_end")
        return WorkflowDefinition(
            id = -103L,
            name = "Conditional Counter Branch",
            description = "Demonstrates variables, increment, If branching, and structured logging without touching the screen.",
            category = "Logic",
            isTemplate = true,
            nodes = listOf(nStart, nCreate, nInc, nIf, nLogT, nLogF, nEnd),
            connections = listOf(
                conn("c1", nStart.id, "out_flow", nCreate.id),
                conn("c2", nCreate.id, "out_flow", nInc.id),
                conn("c3", nInc.id, "out_flow", nIf.id),
                conn("c4", nIf.id, "out_true", nLogT.id),
                conn("c5", nIf.id, "out_false", nLogF.id),
                conn("c6", nLogT.id, "out_flow", nEnd.id),
                conn("c7", nLogF.id, "out_flow", nEnd.id)
            )
        )
    }

    private fun multiPointSequenceTemplate(): WorkflowDefinition {
        val nStart = BlockCatalog.createNode(BlockType.START, 40f, 120f, "tpl4_start")
        val nSeq = BlockCatalog.createNode(BlockType.SEQUENTIAL_CLICK, 260f, 120f, "tpl4_seq")
            .copy(params = mapOf("points" to "320,900;540,1200;760,1500", "delayMs" to "300"))
        val nWait = BlockCatalog.createNode(BlockType.WAIT, 500f, 120f, "tpl4_wait")
            .copy(params = mapOf("ms" to "400"))
        val nEnd = BlockCatalog.createNode(BlockType.END, 720f, 120f, "tpl4_end")
        return WorkflowDefinition(
            id = -104L,
            name = "3-Point Sequence Tap",
            description = "Taps three staggered screen coordinates sequentially with 300 ms spacing.",
            category = "Daily",
            isTemplate = true,
            nodes = listOf(nStart, nSeq, nWait, nEnd),
            connections = listOf(
                conn("c1", nStart.id, "out_flow", nSeq.id),
                conn("c2", nSeq.id, "out_flow", nWait.id),
                conn("c3", nWait.id, "out_flow", nEnd.id)
            )
        )
    }

    private fun safePermissionGuardedTemplate(): WorkflowDefinition {
        val nStart = BlockCatalog.createNode(BlockType.START, 40f, 160f, "tpl5_start")
        val nCheck = BlockCatalog.createNode(BlockType.PERMISSION_CHECK, 240f, 160f, "tpl5_chk")
            .copy(params = mapOf("permission" to "ACCESSIBILITY"))
        val nClick = BlockCatalog.createNode(BlockType.CLICK, 480f, 60f, "tpl5_clk")
            .copy(params = mapOf("x" to "540", "y" to "1400", "holdMs" to "50"))
        val nFail = BlockCatalog.createNode(BlockType.LOG, 480f, 260f, "tpl5_fail")
            .copy(params = mapOf("message" to "Accessibility not granted — aborting safely."))
        val nEnd = BlockCatalog.createNode(BlockType.END, 720f, 160f, "tpl5_end")
        return WorkflowDefinition(
            id = -105L,
            name = "Permission-Guarded Click",
            description = "Verifies Accessibility readiness before dispatching a tap and exits cleanly if unavailable.",
            category = "Safety",
            isTemplate = true,
            nodes = listOf(nStart, nCheck, nClick, nFail, nEnd),
            connections = listOf(
                conn("c1", nStart.id, "out_flow", nCheck.id),
                conn("c2", nCheck.id, "out_ok", nClick.id),
                conn("c3", nCheck.id, "out_fail", nFail.id),
                conn("c4", nClick.id, "out_flow", nEnd.id),
                conn("c5", nFail.id, "out_flow", nEnd.id)
            )
        )
    }

    private fun doubleTapAndLogTemplate(): WorkflowDefinition {
        val nStart = BlockCatalog.createNode(BlockType.START, 40f, 120f, "tpl6_start")
        val nLimit = BlockCatalog.createNode(BlockType.EXECUTION_LIMIT, 240f, 120f, "tpl6_lim")
            .copy(params = mapOf("maxActions" to "10"))
        val nDbl = BlockCatalog.createNode(BlockType.DOUBLE_TAP, 460f, 120f, "tpl6_dbl")
            .copy(params = mapOf("x" to "540", "y" to "1150", "gapMs" to "90"))
        val nLog = BlockCatalog.createNode(BlockType.LOG, 680f, 120f, "tpl6_log")
            .copy(params = mapOf("message" to "Double-tap verification run complete"))
        val nEnd = BlockCatalog.createNode(BlockType.END, 880f, 120f, "tpl6_end")
        return WorkflowDefinition(
            id = -106L,
            name = "Double Tap Safety Check",
            description = "Good first test workflow using an explicit execution cap and double-tap gesture.",
            category = "Testing",
            isTemplate = true,
            nodes = listOf(nStart, nLimit, nDbl, nLog, nEnd),
            connections = listOf(
                conn("c1", nStart.id, "out_flow", nLimit.id),
                conn("c2", nLimit.id, "out_flow", nDbl.id),
                conn("c3", nDbl.id, "out_flow", nLog.id),
                conn("c4", nLog.id, "out_flow", nEnd.id)
            )
        )
    }
}
