package com.example.engine.fiber

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ProceedMode(val label: String) {
    IMMEDIATELY("Immediately"),
    WHEN_CHANGED("When changed")
}

enum class FiberBlockType(val label: String) {
    FLOW_BEGINNING("Flow Beginning"),
    VARIABLE_SET("Variable Set"),
    EXPRESSION_DECISION("Expression True?"),
    DELAY("Delay"),
    LOG_APPEND("Log Append"),
    FORK("Fork Fiber"),
    SUBROUTINE("Subroutine"),
    FAILURE_CATCH("Failure Catch"),
    FIBER_STOP("Fiber Stop")
}

data class FiberBlock(
    val id: String,
    val type: FiberBlockType,
    val label: String,
    val proceed: ProceedMode = ProceedMode.IMMEDIATELY,
    val expression: String = "",
    val variableName: String = "",
    val nextOkId: String? = null,
    val nextNoId: String? = null,
    val nextCatchId: String? = null
)

data class FiberFlow(
    val flowId: String,
    val name: String,
    val startBlockId: String,
    val blocks: Map<String, FiberBlock>
)

enum class FiberStatus { READY, RUNNING, WAITING, COMPLETED, FAILED, STOPPED }

data class FiberInstance(
    val fiberId: String,
    val flowId: String,
    val parentFiberId: String? = null,
    val currentBlockId: String?,
    val status: FiberStatus,
    val variables: Map<String, Any?> = emptyMap(),
    val stepCount: Int = 0,
    val lastError: String? = null
)

data class FiberLogEntry(
    val timestampMs: Long,
    val fiberId: String,
    val blockId: String?,
    val message: String,
    val isError: Boolean = false
)

/**
 * Live Fiber Comet telemetry emitted for glowing edge animations in Visual Studio & Flow Cinema.
 */
data class FiberCometState(
    val activeFiberId: String? = null,
    val fromBlockId: String? = null,
    val toBlockId: String? = null,
    val tick: Long = 0L,
    val lastStatus: FiberStatus = FiberStatus.READY
)

/**
 * Cooperative Flow + Fiber Runtime (Phase 3–10 architecture).
 * Keeps each running instance isolated with its own variable copy, supports fork,
 * failureCatch, Proceed semantics, JSON snapshot persistence, and a transparent
 * 30-running-block Free tier indicator (non-blocking educational notice, zero paywall bypass).
 */
class FiberRuntime(
    val freeBlockIndicatorLimit: Int = 30
) {
    private val _fibers = MutableStateFlow<List<FiberInstance>>(emptyList())
    val fibers: StateFlow<List<FiberInstance>> = _fibers.asStateFlow()

    private val _logs = MutableStateFlow<List<FiberLogEntry>>(emptyList())
    val logs: StateFlow<List<FiberLogEntry>> = _logs.asStateFlow()

    private val _comet = MutableStateFlow(FiberCometState())
    val comet: StateFlow<FiberCometState> = _comet.asStateFlow()

    private val flows = LinkedHashMap<String, FiberFlow>()
    private var tickCounter = 0L

    val runningBlockCount: Int
        get() = _fibers.value.count { it.status == FiberStatus.RUNNING || it.status == FiberStatus.READY }

    val exceedsFreeIndicator: Boolean
        get() = runningBlockCount > freeBlockIndicatorLimit

    fun registerFlow(flow: FiberFlow) {
        flows[flow.flowId] = flow
    }

    fun startFiber(
        flow: FiberFlow,
        initialVars: Map<String, Any?> = emptyMap(),
        parentFiberId: String? = null
    ): FiberInstance {
        registerFlow(flow)
        val instance = FiberInstance(
            fiberId = "fib_${UUID.randomUUID().toString().take(8)}",
            flowId = flow.flowId,
            parentFiberId = parentFiberId,
            currentBlockId = flow.startBlockId,
            status = FiberStatus.READY,
            variables = LinkedHashMap(initialVars)
        )
        _fibers.value = _fibers.value + instance
        appendLog(instance.fiberId, flow.startBlockId, "Started fiber for \"${flow.name}\"")
        return instance
    }

    fun stopFiber(fiberId: String) {
        _fibers.value = _fibers.value.map { f ->
            if (f.fiberId == fiberId) f.copy(status = FiberStatus.STOPPED, currentBlockId = null) else f
        }
        appendLog(fiberId, null, "Fiber stopped by user")
    }

    fun stopAll() {
        _fibers.value = _fibers.value.map { f ->
            if (f.status == FiberStatus.RUNNING || f.status == FiberStatus.READY || f.status == FiberStatus.WAITING) {
                f.copy(status = FiberStatus.STOPPED, currentBlockId = null)
            } else f
        }
        appendLog("ALL", null, "Emergency stop halted all fibers")
    }

    /**
     * Advances a single fiber by one cooperative step using ExpressionEngine for evaluation.
     */
    fun stepFiber(
        fiberId: String,
        evaluator: (String, Map<String, Any?>) -> Any?
    ): FiberInstance? {
        val current = _fibers.value.firstOrNull { it.fiberId == fiberId } ?: return null
        if (current.status in setOf(FiberStatus.COMPLETED, FiberStatus.FAILED, FiberStatus.STOPPED)) return current
        val flow = flows[current.flowId] ?: return null
        val blockId = current.currentBlockId ?: return updateFiber(current.copy(status = FiberStatus.COMPLETED))
        val block = flow.blocks[blockId] ?: return updateFiber(current.copy(status = FiberStatus.COMPLETED))

        val vars = LinkedHashMap(current.variables)
        var nextId: String? = block.nextOkId
        var nextStatus = FiberStatus.RUNNING
        var errorMsg: String? = null

        try {
            when (block.type) {
                FiberBlockType.FLOW_BEGINNING -> {
                    appendLog(fiberId, block.id, "Beginning flow \"${flow.name}\" (${block.proceed.label})")
                }
                FiberBlockType.VARIABLE_SET -> {
                    val value = evaluator(block.expression, vars)
                    if (block.variableName.isNotBlank()) vars[block.variableName] = value
                    appendLog(fiberId, block.id, "Set ${block.variableName} = $value")
                }
                FiberBlockType.EXPRESSION_DECISION -> {
                    val result = evaluator(block.expression, vars)
                    val ok = result == true || (result is Number && result.toDouble() != 0.0) ||
                        (result is String && result.isNotEmpty() && !result.equals("false", true))
                    nextId = if (ok) block.nextOkId else block.nextNoId
                    appendLog(fiberId, block.id, "Decision [${block.proceed.label}] → ${if (ok) "YES" else "NO"}")
                }
                FiberBlockType.DELAY -> {
                    appendLog(fiberId, block.id, "Cooperative wait: ${block.expression.ifBlank { "100" }} ms")
                }
                FiberBlockType.LOG_APPEND -> {
                    val msg = evaluator(block.expression, vars)?.toString() ?: block.label
                    appendLog(fiberId, block.id, msg)
                }
                FiberBlockType.FORK -> {
                    val childTarget = block.nextNoId ?: block.nextOkId
                    if (childTarget != null) {
                        val childFlow = flow.copy(startBlockId = childTarget)
                        startFiber(childFlow, vars, parentFiberId = fiberId)
                    }
                    appendLog(fiberId, block.id, "Forked child fiber at $childTarget")
                }
                FiberBlockType.SUBROUTINE -> {
                    appendLog(fiberId, block.id, "Subroutine executed: ${block.label}")
                }
                FiberBlockType.FAILURE_CATCH -> {
                    appendLog(fiberId, block.id, "Entered guarded block: ${block.label}")
                }
                FiberBlockType.FIBER_STOP -> {
                    nextId = null
                    nextStatus = FiberStatus.COMPLETED
                    appendLog(fiberId, block.id, "Fiber reached stop block")
                }
            }
        } catch (t: Throwable) {
            errorMsg = t.message ?: "Fiber error"
            if (block.nextCatchId != null) {
                vars["lastError"] = errorMsg
                nextId = block.nextCatchId
                appendLog(fiberId, block.id, "Caught failure → routing to ${block.nextCatchId}: $errorMsg", isError = true)
            } else {
                nextId = null
                nextStatus = FiberStatus.FAILED
                appendLog(fiberId, block.id, "Unhandled failure: $errorMsg", isError = true)
            }
        }

        if (nextId == null && nextStatus == FiberStatus.RUNNING) {
            nextStatus = FiberStatus.COMPLETED
        }

        val updated = current.copy(
            currentBlockId = nextId,
            status = nextStatus,
            variables = vars,
            stepCount = current.stepCount + 1,
            lastError = errorMsg
        )
        tickCounter++
        _comet.value = FiberCometState(
            activeFiberId = fiberId,
            fromBlockId = block.id,
            toBlockId = nextId,
            tick = tickCounter,
            lastStatus = nextStatus
        )
        return updateFiber(updated)
    }

    fun exportSnapshotJson(): String {
        val arr = JSONArray()
        _fibers.value.forEach { f ->
            val varsObj = JSONObject()
            f.variables.forEach { (k, v) -> varsObj.put(k, v?.toString() ?: JSONObject.NULL) }
            arr.put(
                JSONObject()
                    .put("fiberId", f.fiberId)
                    .put("flowId", f.flowId)
                    .put("parentFiberId", f.parentFiberId ?: JSONObject.NULL)
                    .put("currentBlockId", f.currentBlockId ?: JSONObject.NULL)
                    .put("status", f.status.name)
                    .put("stepCount", f.stepCount)
                    .put("lastError", f.lastError ?: JSONObject.NULL)
                    .put("variables", varsObj)
            )
        }
        return JSONObject().put("fibers", arr).put("savedAt", System.currentTimeMillis()).toString()
    }

    fun restoreSnapshotJson(raw: String): Int = runCatching {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("fibers") ?: return 0
        val restored = mutableListOf<FiberInstance>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val vars = LinkedHashMap<String, Any?>()
            val vObj = o.optJSONObject("variables")
            vObj?.keys()?.forEach { k ->
                vars[k] = if (vObj.isNull(k)) null else vObj.opt(k)
            }
            restored.add(
                FiberInstance(
                    fiberId = o.getString("fiberId"),
                    flowId = o.getString("flowId"),
                    parentFiberId = if (o.isNull("parentFiberId")) null else o.optString("parentFiberId"),
                    currentBlockId = if (o.isNull("currentBlockId")) null else o.optString("currentBlockId"),
                    status = runCatching { FiberStatus.valueOf(o.getString("status")) }.getOrDefault(FiberStatus.READY),
                    variables = vars,
                    stepCount = o.optInt("stepCount", 0),
                    lastError = if (o.isNull("lastError")) null else o.optString("lastError")
                )
            )
        }
        _fibers.value = restored
        restored.size
    }.getOrDefault(0)

    fun buildSampleDemoFlow(): FiberFlow {
        val blocks = linkedMapOf(
            "b1" to FiberBlock("b1", FiberBlockType.FLOW_BEGINNING, "Start", ProceedMode.IMMEDIATELY, nextOkId = "b2"),
            "b2" to FiberBlock("b2", FiberBlockType.VARIABLE_SET, "Set Count", expression = "1 + 2", variableName = "count", nextOkId = "b3"),
            "b3" to FiberBlock("b3", FiberBlockType.EXPRESSION_DECISION, "Count >= 3?", expression = "count >= 3", nextOkId = "b4", nextNoId = "b5"),
            "b4" to FiberBlock("b4", FiberBlockType.LOG_APPEND, "Log Success", expression = "\"Fiber ok: {count}\"", nextOkId = "b6"),
            "b5" to FiberBlock("b5", FiberBlockType.LOG_APPEND, "Log Skip", expression = "\"Below threshold\"", nextOkId = "b6"),
            "b6" to FiberBlock("b6", FiberBlockType.FIBER_STOP, "Stop")
        )
        return FiberFlow("demo_fiber_flow", "Demo Cooperative Flow", "b1", blocks)
    }

    private fun updateFiber(updated: FiberInstance): FiberInstance {
        _fibers.value = _fibers.value.map { if (it.fiberId == updated.fiberId) updated else it }
        return updated
    }

    private fun appendLog(fiberId: String, blockId: String?, msg: String, isError: Boolean = false) {
        val entry = FiberLogEntry(System.currentTimeMillis(), fiberId, blockId, msg, isError)
        _logs.value = (listOf(entry) + _logs.value).take(80)
    }
}
