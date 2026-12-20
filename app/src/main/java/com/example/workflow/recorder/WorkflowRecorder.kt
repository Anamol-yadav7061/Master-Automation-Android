package com.example.workflow.recorder

import com.example.workflow.catalog.BlockCatalog
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.PortDataType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowNode
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class RecordedActionType(val label: String) {
    TAP("Tap"),
    SWIPE("Swipe"),
    WAIT("Wait")
}

data class RecordedAction(
    val id: String = "ra_${UUID.randomUUID().toString().take(8)}",
    val type: RecordedActionType,
    val label: String,
    val x: Int = 540,
    val y: Int = 1200,
    val endX: Int = 540,
    val endY: Int = 650,
    val durationMs: Long = 100L,
    val delayBeforeMs: Long = 350L
)

data class RecordingSession(
    val name: String = "Recorded Workflow",
    val isRecording: Boolean = false,
    val startedAtMs: Long = 0L,
    val screenWidthPx: Int = 1080,
    val screenHeightPx: Int = 2400,
    val sensitiveFieldsExcluded: Boolean = true,
    val actions: List<RecordedAction> = emptyList()
) {
    val totalDurationMs: Long
        get() = actions.sumOf { it.delayBeforeMs + it.durationMs }
}

/**
 * Phase 4 Feature 7 — Explicit, user-controlled Workflow Recorder.
 * Never records secretly, never collects passwords or sensitive form contents.
 */
class WorkflowRecorder(private val clock: () -> Long = { System.currentTimeMillis() }) {

    private var session = RecordingSession()
    private var lastEventTimeMs = 0L

    fun currentSession(): RecordingSession = session

    fun startRecording(name: String, widthPx: Int = 1080, heightPx: Int = 2400): RecordingSession {
        val now = clock()
        lastEventTimeMs = now
        session = RecordingSession(
            name = name.trim().ifBlank { "Recorded Workflow" },
            isRecording = true,
            startedAtMs = now,
            screenWidthPx = widthPx.coerceAtLeast(1),
            screenHeightPx = heightPx.coerceAtLeast(1),
            sensitiveFieldsExcluded = true,
            actions = emptyList()
        )
        return session
    }

    fun stopRecording(): RecordingSession {
        session = session.copy(isRecording = false)
        return session
    }

    fun recordTap(x: Int, y: Int, label: String = "Tap", isPasswordField: Boolean = false): RecordingSession {
        if (!session.isRecording || isPasswordField) return session
        val now = clock()
        val gap = (now - lastEventTimeMs).coerceIn(50L, 10_000L)
        lastEventTimeMs = now
        val action = RecordedAction(
            type = RecordedActionType.TAP,
            label = "$label (${x}, ${y})",
            x = x.coerceIn(0, session.screenWidthPx),
            y = y.coerceIn(0, session.screenHeightPx),
            durationMs = 60L,
            delayBeforeMs = gap
        )
        session = session.copy(actions = session.actions + action)
        return session
    }

    fun recordSwipe(
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
        durationMs: Long = 350L,
        label: String = "Swipe"
    ): RecordingSession {
        if (!session.isRecording) return session
        val now = clock()
        val gap = (now - lastEventTimeMs).coerceIn(50L, 10_000L)
        lastEventTimeMs = now
        val action = RecordedAction(
            type = RecordedActionType.SWIPE,
            label = label,
            x = startX.coerceIn(0, session.screenWidthPx),
            y = startY.coerceIn(0, session.screenHeightPx),
            endX = endX.coerceIn(0, session.screenWidthPx),
            endY = endY.coerceIn(0, session.screenHeightPx),
            durationMs = durationMs.coerceIn(50L, 10_000L),
            delayBeforeMs = gap
        )
        session = session.copy(actions = session.actions + action)
        return session
    }

    fun updateAction(actionId: String, updater: (RecordedAction) -> RecordedAction): RecordingSession {
        session = session.copy(actions = session.actions.map { if (it.id == actionId) updater(it) else it })
        return session
    }

    fun removeAction(actionId: String): RecordingSession {
        session = session.copy(actions = session.actions.filterNot { it.id == actionId })
        return session
    }

    fun toWorkflow(customName: String = session.name): WorkflowDefinition {
        return toWorkflow(session.copy(name = customName))
    }

    fun toCustomBlock(name: String = "${session.name} Block"): CustomBlockDefinition {
        val wf = toWorkflow(name)
        return CustomBlockDefinition(
            name = name.trim().ifBlank { "Recorded Component" },
            description = "Converted from ${session.actions.size} recorded gesture(s).",
            category = "Recorded",
            internalWorkflowJson = WorkflowJsonCodec.encodeWorkflow(wf)
        )
    }

    companion object {
        fun toWorkflow(session: RecordingSession): WorkflowDefinition {
            val nodes = mutableListOf<WorkflowNode>()
            val connections = mutableListOf<WorkflowConnection>()
            val start = BlockCatalog.createNode(BlockType.START, 60f, 140f)
            nodes.add(start)
            var prev = start

            session.actions.forEachIndexed { idx, act ->
                val delayNode = BlockCatalog.createNode(BlockType.WAIT, 60f + ((idx * 2 + 1) % 3) * 240f, 140f + ((idx * 2 + 1) / 3) * 160f)
                    .copy(label = "Wait ${act.delayBeforeMs}ms", params = mapOf("ms" to act.delayBeforeMs.toString()))
                nodes.add(delayNode)
                connections.add(
                    WorkflowConnection("rc_d_$idx", prev.id, "out_flow", delayNode.id, "in_flow", PortDataType.FLOW)
                )

                val actNode = when (act.type) {
                    RecordedActionType.TAP -> BlockCatalog.createNode(BlockType.RECORDED_TAP, 60f + ((idx * 2 + 2) % 3) * 240f, 140f + ((idx * 2 + 2) / 3) * 160f)
                        .copy(
                            label = act.label,
                            params = mapOf("x" to act.x.toString(), "y" to act.y.toString(), "holdMs" to act.durationMs.toString())
                        )
                    RecordedActionType.SWIPE -> BlockCatalog.createNode(BlockType.RECORDED_SWIPE, 60f + ((idx * 2 + 2) % 3) * 240f, 140f + ((idx * 2 + 2) / 3) * 160f)
                        .copy(
                            label = act.label,
                            params = mapOf(
                                "startX" to act.x.toString(),
                                "startY" to act.y.toString(),
                                "endX" to act.endX.toString(),
                                "endY" to act.endY.toString(),
                                "durationMs" to act.durationMs.toString()
                            )
                        )
                    RecordedActionType.WAIT -> BlockCatalog.createNode(BlockType.WAIT, 60f + ((idx * 2 + 2) % 3) * 240f, 140f + ((idx * 2 + 2) / 3) * 160f)
                        .copy(label = act.label, params = mapOf("ms" to act.durationMs.toString()))
                }
                nodes.add(actNode)
                connections.add(
                    WorkflowConnection("rc_a_$idx", delayNode.id, "out_flow", actNode.id, "in_flow", PortDataType.FLOW)
                )
                prev = actNode
            }

            val end = BlockCatalog.createNode(BlockType.END, 60f, 140f + (nodes.size / 3 + 1) * 160f)
            nodes.add(end)
            connections.add(WorkflowConnection("rc_end", prev.id, "out_flow", end.id, "in_flow", PortDataType.FLOW))

            return WorkflowDefinition(
                name = session.name,
                description = "Recorded ${session.actions.size} actions (${session.screenWidthPx}x${session.screenHeightPx}).",
                category = "Recorded",
                nodes = nodes,
                connections = connections
            )
        }

        fun encodeActions(actions: List<RecordedAction>): String {
            val arr = JSONArray()
            actions.forEach { a ->
                arr.put(
                    JSONObject()
                        .put("id", a.id)
                        .put("type", a.type.name)
                        .put("label", a.label)
                        .put("x", a.x)
                        .put("y", a.y)
                        .put("endX", a.endX)
                        .put("endY", a.endY)
                        .put("durationMs", a.durationMs)
                        .put("delayBeforeMs", a.delayBeforeMs)
                )
            }
            return arr.toString()
        }

        fun decodeActions(raw: String): List<RecordedAction> {
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    RecordedAction(
                        id = o.optString("id"),
                        type = runCatching { RecordedActionType.valueOf(o.optString("type")) }.getOrDefault(RecordedActionType.TAP),
                        label = o.optString("label", "Action"),
                        x = o.optInt("x", 540),
                        y = o.optInt("y", 1200),
                        endX = o.optInt("endX", 540),
                        endY = o.optInt("endY", 650),
                        durationMs = o.optLong("durationMs", 100L),
                        delayBeforeMs = o.optLong("delayBeforeMs", 300L)
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
