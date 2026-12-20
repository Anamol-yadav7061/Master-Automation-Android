package com.example.workflow.engine

import com.example.automation.GestureDispatcher
import com.example.automation.GestureResult
import com.example.core.model.SafetyLimitsConfig
import com.example.core.model.SessionCompletionStatus
import com.example.domain.future.WorkflowEngineContract
import com.example.safety.SafetyCheckResult
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.model.BlockType
import com.example.workflow.model.CrashCheckpoint
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowNode
import com.example.intelligence.conditions.SmartConditionEvaluator
import com.example.intelligence.conditions.SmartRuntimeContext
import com.example.workflow.model.WorkflowVariable
import kotlinx.coroutines.delay

enum class LogLevel { INFO, BRANCH, ACTION, WARNING, ERROR, SIM }

data class WorkflowExecutionLog(
    val timestampMs: Long,
    val level: LogLevel,
    val nodeId: String?,
    val message: String
)

data class WorkflowDebugSnapshot(
    val isRunning: Boolean = false,
    val isSimulation: Boolean = false,
    val isPausedForDebug: Boolean = false,
    val currentNodeId: String? = null,
    val activeNodeLabel: String = "",
    val executedOrder: List<String> = emptyList(),
    val branchDecisions: List<String> = emptyList(),
    val variables: Map<String, String> = emptyMap(),
    val loopStateSummary: String = "Idle",
    val actionsExecuted: Int = 0,
    val clicksExecuted: Int = 0,
    val swipesExecuted: Int = 0,
    val logs: List<WorkflowExecutionLog> = emptyList(),
    val errorNodeIds: Set<String> = emptySet(),
    val status: SessionCompletionStatus? = null,
    val errorMessage: String? = null,
    val validationReport: WorkflowValidationReport = WorkflowValidationReport()
)

/**
 * Graph-based workflow execution engine implementing Phase 1's WorkflowEngineContract.
 * Strictly executes along port connections (never by canvas x/y position).
 * Supports real dispatch, Safe Test Run simulation, step debugging, breakpoints,
 * custom blocks, subworkflows, and crash checkpoints.
 */
class WorkflowExecutionEngine(
    private val dispatcher: GestureDispatcher?,
    private val globalSafety: SafetyLimitsConfig,
    private val globalVariables: List<WorkflowVariable> = emptyList(),
    private val allWorkflows: Map<Long, WorkflowDefinition> = emptyMap(),
    private val allCustomBlocks: Map<Long, CustomBlockDefinition> = emptyMap(),
    private val onCheckpoint: suspend (CrashCheckpoint) -> Unit = {},
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val smartContextProvider: (Long) -> SmartRuntimeContext = { elapsed -> SmartRuntimeContext(elapsedMs = elapsed) }
) : WorkflowEngineContract {

    override val engineVersion: String = "2.0.0"

    override suspend fun validateWorkflowId(workflowId: Long): Boolean {
        val wf = allWorkflows[workflowId] ?: return false
        return WorkflowValidator.validate(wf, globalSafety, allWorkflows, allCustomBlocks).isValid
    }

    suspend fun execute(
        workflow: WorkflowDefinition,
        isSimulation: Boolean = false,
        stepMode: Boolean = false,
        resumeFromNodeId: String? = null,
        initialActionsCount: Int = 0,
        isPaused: () -> Boolean = { false },
        isStopped: () -> Boolean = { false },
        waitForStep: suspend () -> Unit = {},
        onSnapshot: (WorkflowDebugSnapshot) -> Unit
    ): WorkflowDebugSnapshot {
        val report = WorkflowValidator.validate(workflow, globalSafety, allWorkflows, allCustomBlocks)
        val logs = mutableListOf<WorkflowExecutionLog>()
        val executedOrder = mutableListOf<String>()
        val branchDecisions = mutableListOf<String>()
        val errorNodes = mutableSetOf<String>()
        val safetyGuard = WorkflowSafetyGuard(globalSafety, workflow.safetyConfig)
        val vars = VariableEngine(globalVariables, workflow.localVariables)

        var totalActions = initialActionsCount
        var totalClicks = 0
        var totalSwipes = 0
        var customExecutions = 0
        var stoppedFlag = false
        var loopStateText = "None"
        val startedAt = clock()

        fun log(level: LogLevel, nodeId: String?, msg: String) {
            logs.add(WorkflowExecutionLog(clock(), level, nodeId, msg))
            if (logs.size > 200) logs.removeAt(0)
        }

        fun emit(
            currNode: WorkflowNode?,
            pausedForDebug: Boolean = false,
            status: SessionCompletionStatus? = null,
            err: String? = null
        ): WorkflowDebugSnapshot {
            val snap = WorkflowDebugSnapshot(
                isRunning = status == null,
                isSimulation = isSimulation,
                isPausedForDebug = pausedForDebug,
                currentNodeId = currNode?.id,
                activeNodeLabel = currNode?.label ?: "",
                executedOrder = executedOrder.toList(),
                branchDecisions = branchDecisions.toList(),
                variables = vars.snapshotValues(),
                loopStateSummary = loopStateText,
                actionsExecuted = totalActions,
                clicksExecuted = totalClicks,
                swipesExecuted = totalSwipes,
                logs = logs.toList(),
                errorNodeIds = errorNodes.toSet(),
                status = status,
                errorMessage = err,
                validationReport = report
            )
            onSnapshot(snap)
            return snap
        }

        if (!report.isValid) {
            val err = report.issues.firstOrNull { it.severity == ValidationSeverity.ERROR }?.message
                ?: "Workflow validation failed."
            log(LogLevel.ERROR, null, err)
            return emit(null, status = SessionCompletionStatus.ERROR, err = err)
        }

        log(
            if (isSimulation) LogLevel.SIM else LogLevel.INFO,
            null,
            if (isSimulation) "SIMULATION MODE started — zero screen gestures will be executed."
            else "Started real execution of \"${workflow.name}\"."
        )

        val loopDepth = arrayOf(0)
        val subDepth = arrayOf(0)

        suspend fun runGraph(
            wf: WorkflowDefinition,
            entryNodeId: String?
        ): Pair<SessionCompletionStatus, String?> {
            val nodeMap = wf.nodes.associateBy { it.id }
            var current: WorkflowNode? = if (entryNodeId != null) {
                nodeMap[entryNodeId]
            } else {
                wf.nodes.firstOrNull { it.type == BlockType.START }
            }

            fun nextNode(fromId: String, portId: String = "out_flow"): WorkflowNode? {
                val edge = wf.connections.firstOrNull { it.fromNodeId == fromId && it.fromPortId == portId }
                    ?: wf.connections.firstOrNull { it.fromNodeId == fromId }
                return edge?.let { nodeMap[it.toNodeId] }
            }

            var stepsGuard = 0
            while (current != null) {
                if (++stepsGuard > safetyGuard.effectiveMaxTotalActions + 500) {
                    return SessionCompletionStatus.SAFETY_LIMIT_REACHED to "Step safety guard triggered."
                }
                if (isStopped() || stoppedFlag) {
                    return SessionCompletionStatus.STOPPED_BY_USER to null
                }
                while (isPaused()) {
                    if (isStopped()) return SessionCompletionStatus.STOPPED_BY_USER to null
                    delay(80L)
                }

                // Debug breakpoint or step-by-step pause
                if (stepMode || current.isBreakpoint) {
                    log(LogLevel.INFO, current.id, "Paused at \"${current.label}\"")
                    emit(current, pausedForDebug = true)
                    waitForStep()
                    if (isStopped()) return SessionCompletionStatus.STOPPED_BY_USER to null
                }

                executedOrder.add(current.label)
                emit(current)

                if (!isSimulation) {
                    onCheckpoint(
                        CrashCheckpoint(
                            workflowId = workflow.id,
                            workflowName = workflow.name,
                            currentNodeId = current.id,
                            actionsExecuted = totalActions,
                            variablesJson = WorkflowJsonCodec.encodeStringMap(vars.snapshotValues()),
                            status = "IN_PROGRESS",
                            startedAt = startedAt,
                            updatedAt = clock()
                        )
                    )
                }

                val limitCheck = safetyGuard.checkAction(totalActions, totalClicks, totalSwipes, clock() - startedAt)
                if (limitCheck is SafetyCheckResult.Blocked) {
                    log(LogLevel.ERROR, current.id, limitCheck.reason)
                    errorNodes.add(current.id)
                    return SessionCompletionStatus.SAFETY_LIMIT_REACHED to limitCheck.reason
                }

                var explicitNext: WorkflowNode? = null
                var useExplicitNext = false

                when (current.type) {
                    BlockType.START -> {
                        log(LogLevel.INFO, current.id, "Start")
                    }
                    BlockType.END -> {
                        log(LogLevel.INFO, current.id, "Reached End")
                        return SessionCompletionStatus.COMPLETED to null
                    }
                    BlockType.STOP, BlockType.STOP_AUTOMATION -> {
                        log(LogLevel.WARNING, current.id, "Stopped by block \"${current.label}\"")
                        stoppedFlag = true
                        return SessionCompletionStatus.STOPPED_BY_USER to null
                    }
                    BlockType.WAIT, BlockType.DELAY -> {
                        val baseMs = (current.params["ms"]?.toLongOrNull() ?: 300L).coerceIn(0L, 60_000L)
                        val jitter = (current.params["jitterMs"]?.toLongOrNull() ?: 0L).coerceIn(0L, 5_000L)
                        val waitMs = if (jitter > 0L) baseMs + (clock() % (jitter + 1L)) else baseMs
                        log(if (isSimulation) LogLevel.SIM else LogLevel.INFO, current.id, "Wait ${waitMs}ms")
                        if (!isSimulation && waitMs > 0L) delay(waitMs)
                    }
                    BlockType.CLICK, BlockType.RECORDED_TAP -> {
                        val x = current.params["x"]?.toFloatOrNull() ?: 540f
                        val y = current.params["y"]?.toFloatOrNull() ?: 1230f
                        val hold = current.params["holdMs"]?.toLongOrNull() ?: 50L
                        totalActions++; totalClicks++
                        if (isSimulation) {
                            log(LogLevel.SIM, current.id, "SIM Tap (${x.toInt()}, ${y.toInt()}) hold ${hold}ms")
                        } else {
                            val res = dispatcher?.dispatchTap(x, y, hold)
                                ?: GestureResult.Failed("Dispatcher not connected.")
                            if (res is GestureResult.Failed) {
                                errorNodes.add(current.id)
                                log(LogLevel.ERROR, current.id, res.reason)
                                if (safetyGuard.stopOnError) return SessionCompletionStatus.ERROR to res.reason
                            } else {
                                log(LogLevel.ACTION, current.id, "Tap (${x.toInt()}, ${y.toInt()})")
                            }
                        }
                    }
                    BlockType.MULTI_CLICK -> {
                        val x = current.params["x"]?.toFloatOrNull() ?: 540f
                        val y = current.params["y"]?.toFloatOrNull() ?: 1230f
                        val count = (current.params["count"]?.toIntOrNull() ?: 3).coerceIn(1, 50)
                        val gap = (current.params["gapMs"]?.toLongOrNull() ?: 120L).coerceAtLeast(25L)
                        repeat(count) {
                            totalActions++; totalClicks++
                            if (isSimulation) {
                                log(LogLevel.SIM, current.id, "SIM MultiTap #${it + 1} (${x.toInt()}, ${y.toInt()})")
                            } else {
                                val res = dispatcher?.dispatchTap(x, y, 45L)
                                    ?: GestureResult.Failed("Dispatcher not connected.")
                                if (res is GestureResult.Failed && safetyGuard.stopOnError) {
                                    errorNodes.add(current.id)
                                    return SessionCompletionStatus.ERROR to res.reason
                                }
                                if (it < count - 1) delay(gap)
                            }
                        }
                    }
                    BlockType.DOUBLE_TAP -> {
                        val x = current.params["x"]?.toFloatOrNull() ?: 540f
                        val y = current.params["y"]?.toFloatOrNull() ?: 1230f
                        val gap = current.params["gapMs"]?.toLongOrNull() ?: 90L
                        totalActions += 2; totalClicks += 2
                        if (isSimulation) {
                            log(LogLevel.SIM, current.id, "SIM DoubleTap (${x.toInt()}, ${y.toInt()})")
                        } else {
                            val res = dispatcher?.dispatchDoubleTap(x, y, gap)
                                ?: GestureResult.Failed("Dispatcher not connected.")
                            if (res is GestureResult.Failed && safetyGuard.stopOnError) {
                                errorNodes.add(current.id)
                                return SessionCompletionStatus.ERROR to res.reason
                            }
                        }
                    }
                    BlockType.LONG_PRESS -> {
                        val x = current.params["x"]?.toFloatOrNull() ?: 540f
                        val y = current.params["y"]?.toFloatOrNull() ?: 1230f
                        val hold = (current.params["holdMs"]?.toLongOrNull() ?: 650L).coerceAtLeast(300L)
                        totalActions++; totalClicks++
                        if (isSimulation) {
                            log(LogLevel.SIM, current.id, "SIM LongPress (${x.toInt()}, ${y.toInt()}) ${hold}ms")
                        } else {
                            val res = dispatcher?.dispatchTap(x, y, hold)
                                ?: GestureResult.Failed("Dispatcher not connected.")
                            if (res is GestureResult.Failed && safetyGuard.stopOnError) {
                                errorNodes.add(current.id)
                                return SessionCompletionStatus.ERROR to res.reason
                            }
                        }
                    }
                    BlockType.SWIPE, BlockType.RECORDED_SWIPE -> {
                        val sx = current.params["startX"]?.toFloatOrNull() ?: 540f
                        val sy = current.params["startY"]?.toFloatOrNull() ?: 1750f
                        val ex = current.params["endX"]?.toFloatOrNull() ?: 540f
                        val ey = current.params["endY"]?.toFloatOrNull() ?: 650f
                        val dur = (current.params["durationMs"]?.toLongOrNull() ?: 350L).coerceIn(50L, 10_000L)
                        totalActions++; totalSwipes++
                        if (isSimulation) {
                            log(LogLevel.SIM, current.id, "SIM Swipe (${sx.toInt()},${sy.toInt()})->(${ex.toInt()},${ey.toInt()})")
                        } else {
                            val res = dispatcher?.dispatchSwipe(sx, sy, ex, ey, dur)
                                ?: GestureResult.Failed("Dispatcher not connected.")
                            if (res is GestureResult.Failed && safetyGuard.stopOnError) {
                                errorNodes.add(current.id)
                                return SessionCompletionStatus.ERROR to res.reason
                            }
                        }
                    }
                    BlockType.SEQUENTIAL_CLICK, BlockType.CLICK_GROUP -> {
                        val pts = current.params["points"].orEmpty().split(';').mapNotNull { token ->
                            val xy = token.split(',')
                            if (xy.size == 2) (xy[0].trim().toFloatOrNull() ?: return@mapNotNull null) to
                                (xy[1].trim().toFloatOrNull() ?: return@mapNotNull null) else null
                        }
                        val gap = (current.params["delayMs"]?.toLongOrNull() ?: 250L).coerceAtLeast(25L)
                        for ((i, xy) in pts.withIndex()) {
                            totalActions++; totalClicks++
                            if (isSimulation) {
                                log(LogLevel.SIM, current.id, "SIM SeqTap #${i + 1} (${xy.first.toInt()}, ${xy.second.toInt()})")
                            } else {
                                val res = dispatcher?.dispatchTap(xy.first, xy.second, 50L)
                                    ?: GestureResult.Failed("Dispatcher not connected.")
                                if (res is GestureResult.Failed && safetyGuard.stopOnError) {
                                    errorNodes.add(current.id)
                                    return SessionCompletionStatus.ERROR to res.reason
                                }
                                if (i < pts.lastIndex) delay(gap)
                            }
                        }
                    }
                    BlockType.SWIPE_GROUP -> {
                        val sx = current.params["startX"]?.toFloatOrNull() ?: 540f
                        val sy = current.params["startY"]?.toFloatOrNull() ?: 1700f
                        val ex = current.params["endX"]?.toFloatOrNull() ?: 540f
                        val ey = current.params["endY"]?.toFloatOrNull() ?: 700f
                        val repeat = (current.params["repeat"]?.toIntOrNull() ?: 2).coerceIn(1, 20)
                        repeat(repeat) {
                            totalActions++; totalSwipes++
                            if (isSimulation) {
                                log(LogLevel.SIM, current.id, "SIM SwipeGroup #${it + 1}")
                            } else {
                                val res = dispatcher?.dispatchSwipe(sx, sy, ex, ey, 350L)
                                    ?: GestureResult.Failed("Dispatcher not connected.")
                                if (res is GestureResult.Failed && safetyGuard.stopOnError) {
                                    errorNodes.add(current.id)
                                    return SessionCompletionStatus.ERROR to res.reason
                                }
                            }
                        }
                    }
                    BlockType.CREATE_VARIABLE, BlockType.SET_VARIABLE -> {
                        val name = current.params["name"].orEmpty()
                        val raw = vars.interpolate(current.params["value"].orEmpty())
                        val type = current.params["type"]?.let {
                            runCatching { com.example.workflow.model.VariableType.valueOf(it) }.getOrNull()
                        }
                        val err = vars.set(name, raw, type)
                        if (err != null) {
                            errorNodes.add(current.id)
                            log(LogLevel.ERROR, current.id, err)
                            if (safetyGuard.stopOnError) return SessionCompletionStatus.ERROR to err
                        } else {
                            log(LogLevel.INFO, current.id, "Set $name = ${vars.getValue(name)}")
                        }
                    }
                    BlockType.GET_VARIABLE -> {
                        val name = current.params["name"].orEmpty()
                        log(LogLevel.INFO, current.id, "Read $name = ${vars.getValue(name)}")
                    }
                    BlockType.INCREMENT -> {
                        val name = current.params["name"].orEmpty()
                        val next = vars.increment(name, current.params["step"] ?: "1")
                        log(LogLevel.INFO, current.id, "Increment $name → $next")
                    }
                    BlockType.DECREMENT -> {
                        val name = current.params["name"].orEmpty()
                        val next = vars.decrement(name, current.params["step"] ?: "1")
                        log(LogLevel.INFO, current.id, "Decrement $name → $next")
                    }
                    BlockType.COMPARE_VALUES -> {
                        val matched = vars.evaluateCondition(
                            current.params["left"].orEmpty(),
                            current.params["op"] ?: "==",
                            current.params["right"].orEmpty()
                        )
                        val target = current.params["target"].orEmpty().ifBlank { "cmpResult" }
                        vars.set(target, matched.toString(), com.example.workflow.model.VariableType.BOOLEAN)
                        log(LogLevel.INFO, current.id, "Compare → $target=$matched")
                    }
                    BlockType.MATH_OPERATION -> {
                        val target = current.params["target"].orEmpty().ifBlank { "result" }
                        val res = vars.performMath(
                            current.params["left"].orEmpty(),
                            current.params["op"] ?: "+",
                            current.params["right"].orEmpty()
                        )
                        res.onSuccess {
                            vars.set(target, it, com.example.workflow.model.VariableType.NUMBER)
                            log(LogLevel.INFO, current.id, "Math → $target=$it")
                        }.onFailure {
                            errorNodes.add(current.id)
                            log(LogLevel.ERROR, current.id, it.message ?: "Math error")
                            if (safetyGuard.stopOnError) return SessionCompletionStatus.ERROR to it.message
                        }
                    }
                    BlockType.STRING_OPERATION -> {
                        val target = current.params["target"].orEmpty().ifBlank { "textOut" }
                        val out = vars.performStringOp(
                            current.params["input"].orEmpty(),
                            current.params["op"] ?: "UPPER",
                            current.params["arg"].orEmpty()
                        )
                        vars.set(target, out, com.example.workflow.model.VariableType.STRING)
                        log(LogLevel.INFO, current.id, "String → $target=$out")
                    }
                    BlockType.SET_XY, BlockType.SAVE_POSITION -> {
                        val name = current.params["varName"].orEmpty().ifBlank { "pos" }
                        val xy = "${current.params["x"] ?: "540"},${current.params["y"] ?: "1230"}"
                        vars.set(name, xy, com.example.workflow.model.VariableType.STRING)
                        log(LogLevel.INFO, current.id, "Saved position $name=($xy)")
                    }
                    BlockType.LOAD_POSITION, BlockType.GET_COORDINATES -> {
                        val name = current.params["varName"].orEmpty().ifBlank { "pos" }
                        log(LogLevel.INFO, current.id, "Loaded position $name=(${vars.getValue(name)})")
                    }
                    BlockType.RELATIVE_POSITION -> {
                        val name = current.params["varName"].orEmpty().ifBlank { "pos" }
                        val parts = vars.getValue(name).split(',')
                        val bx = parts.getOrNull(0)?.toFloatOrNull() ?: 540f
                        val by = parts.getOrNull(1)?.toFloatOrNull() ?: 1230f
                        val dx = current.params["dx"]?.toFloatOrNull() ?: 0f
                        val dy = current.params["dy"]?.toFloatOrNull() ?: 0f
                        val out = "${(bx + dx).toInt()},${(by + dy).toInt()}"
                        vars.set(name, out, com.example.workflow.model.VariableType.STRING)
                        log(LogLevel.INFO, current.id, "Offset $name → ($out)")
                    }
                    BlockType.LOG -> {
                        val msg = vars.interpolate(current.params["message"].orEmpty())
                        log(LogLevel.INFO, current.id, "LOG: $msg")
                    }
                    BlockType.NOTIFICATION -> {
                        val title = vars.interpolate(current.params["title"].orEmpty())
                        val msg = vars.interpolate(current.params["message"].orEmpty())
                        log(LogLevel.INFO, current.id, "NOTIFY [$title]: $msg")
                    }
                    BlockType.IF -> {
                        val condType = SmartConditionEvaluator.parseType(current.params)
                        val smartCtx = smartContextProvider((clock() - startedAt).coerceAtLeast(0L))
                        val res = SmartConditionEvaluator.evaluate(condType, current.params, vars, smartCtx)
                        val branch = if (res.matched) "True" else "False"
                        branchDecisions.add("${current.label} → $branch (${condType.label})")
                        log(LogLevel.BRANCH, current.id, "If [${condType.label}]: ${res.explanation}")
                        explicitNext = nextNode(current.id, if (res.matched) "out_true" else "out_false")
                        useExplicitNext = true
                    }
                    BlockType.SWITCH -> {
                        val value = vars.getValue(current.params["variable"].orEmpty())
                        val c1 = current.params["case1"].orEmpty()
                        val c2 = current.params["case2"].orEmpty()
                        val port = when (value) {
                            c1 -> "out_case_1"
                            c2 -> "out_case_2"
                            else -> "out_default"
                        }
                        branchDecisions.add("${current.label} → $port ($value)")
                        log(LogLevel.BRANCH, current.id, "Switch matched $port")
                        explicitNext = nextNode(current.id, port)
                        useExplicitNext = true
                    }
                    BlockType.FOR_LOOP, BlockType.REPEAT -> {
                        loopDepth[0]++
                        val requested = (current.params["iterations"] ?: current.params["count"])
                            ?.toIntOrNull() ?: 3
                        val maxIters = requested.coerceIn(1, safetyGuard.effectiveMaxLoopIterations)
                        val idxVar = current.params["indexVar"]
                        val bodyNode = nextNode(current.id, "out_body")
                        if (bodyNode != null) {
                            for (i in 1..maxIters) {
                                val loopChk = safetyGuard.checkLoop(loopDepth[0], i)
                                if (loopChk is SafetyCheckResult.Blocked) {
                                    loopDepth[0]--
                                    return SessionCompletionStatus.SAFETY_LIMIT_REACHED to loopChk.reason
                                }
                                loopStateText = "${current.label}: $i/$maxIters"
                                if (!idxVar.isNullOrBlank()) {
                                    vars.set(idxVar, i.toString(), com.example.workflow.model.VariableType.NUMBER)
                                }
                                val bodyWf = wf.copy(connections = wf.connections.filterNot { it.toNodeId == current.id })
                                val bodyRes = runGraph(bodyWf, bodyNode.id)
                                if (bodyRes.first != SessionCompletionStatus.COMPLETED) {
                                    loopDepth[0]--
                                    return bodyRes
                                }
                                if (isStopped()) {
                                    loopDepth[0]--
                                    return SessionCompletionStatus.STOPPED_BY_USER to null
                                }
                            }
                        }
                        loopDepth[0]--
                        loopStateText = "Idle"
                        explicitNext = nextNode(current.id, "out_done")
                        useExplicitNext = true
                    }
                    BlockType.WHILE_LOOP -> {
                        loopDepth[0]++
                        var iter = 0
                        val bodyNode = nextNode(current.id, "out_body")
                        while (vars.evaluateCondition(
                                current.params["left"].orEmpty(),
                                current.params["op"] ?: "<",
                                current.params["right"].orEmpty()
                            )
                        ) {
                            iter++
                            val chk = safetyGuard.checkLoop(loopDepth[0], iter)
                            if (chk is SafetyCheckResult.Blocked) {
                                loopDepth[0]--
                                return SessionCompletionStatus.SAFETY_LIMIT_REACHED to chk.reason
                            }
                            loopStateText = "${current.label}: iter $iter"
                            if (bodyNode != null) {
                                val bodyWf = wf.copy(connections = wf.connections.filterNot { it.toNodeId == current.id })
                                val bodyRes = runGraph(bodyWf, bodyNode.id)
                                if (bodyRes.first != SessionCompletionStatus.COMPLETED) {
                                    loopDepth[0]--
                                    return bodyRes
                                }
                            } else break
                        }
                        loopDepth[0]--
                        loopStateText = "Idle"
                        explicitNext = nextNode(current.id, "out_done")
                        useExplicitNext = true
                    }
                    BlockType.PERMISSION_CHECK, BlockType.SERVICE_CHECK -> {
                        val ready = isSimulation || (dispatcher?.isReady == true)
                        branchDecisions.add("${current.label} → ${if (ready) "Pass" else "Fail"}")
                        log(LogLevel.BRANCH, current.id, "Check ${if (ready) "passed" else "failed"}")
                        explicitNext = nextNode(current.id, if (ready) "out_ok" else "out_fail")
                        useExplicitNext = true
                    }
                    BlockType.EXECUTION_LIMIT -> {
                        val cap = current.params["maxActions"]?.toIntOrNull() ?: safetyGuard.effectiveMaxTotalActions
                        if (totalActions >= cap) {
                            return SessionCompletionStatus.SAFETY_LIMIT_REACHED to "Block limit reached ($cap)."
                        }
                    }
                    BlockType.SUBWORKFLOW -> {
                        subDepth[0]++
                        if (subDepth[0] > 4) {
                            subDepth[0]--
                            return SessionCompletionStatus.ERROR to "Maximum subworkflow depth exceeded."
                        }
                        val subId = current.params["workflowId"]?.toLongOrNull()
                        val sub = subId?.let { allWorkflows[it] }
                        if (sub != null) {
                            log(LogLevel.INFO, current.id, "Entering subworkflow \"${sub.name}\"")
                            val subRes = runGraph(sub, null)
                            if (subRes.first != SessionCompletionStatus.COMPLETED) {
                                subDepth[0]--
                                return subRes
                            }
                        } else {
                            log(LogLevel.WARNING, current.id, "Subworkflow not found; skipping.")
                        }
                        subDepth[0]--
                    }
                    BlockType.CUSTOM_BLOCK -> {
                        customExecutions++
                        val cbCheck = safetyGuard.checkCustomBlock(customExecutions)
                        if (cbCheck is SafetyCheckResult.Blocked) {
                            return SessionCompletionStatus.SAFETY_LIMIT_REACHED to cbCheck.reason
                        }
                        val cb = current.customBlockId?.let { allCustomBlocks[it] }
                        if (cb != null && cb.internalWorkflowJson.isNotBlank()) {
                            val internal = WorkflowJsonCodec.decodeWorkflow(cb.internalWorkflowJson)
                            if (internal != null) {
                                log(LogLevel.INFO, current.id, "Running custom block \"${cb.name}\"")
                                val cbRes = runGraph(internal, null)
                                if (cbRes.first != SessionCompletionStatus.COMPLETED) return cbRes
                            }
                        } else {
                            log(LogLevel.INFO, current.id, "Executed custom block \"${current.label}\"")
                        }
                    }
                    BlockType.REPLAY_RECORDING, BlockType.REUSABLE_ACTION_GROUP -> {
                        log(
                            if (isSimulation) LogLevel.SIM else LogLevel.INFO,
                            current.id,
                            "${current.type.label}: ${current.params["recordingName"] ?: current.params["groupName"] ?: "default"}"
                        )
                    }
                    BlockType.CONFIRM_ACTION -> {
                        log(LogLevel.INFO, current.id, "Confirmation checkpoint: ${current.params["prompt"].orEmpty()}")
                        explicitNext = nextNode(current.id, "out_ok")
                        useExplicitNext = true
                    }
                    BlockType.ERROR_HANDLER -> {
                        log(LogLevel.INFO, current.id, "Error handler ready: ${current.params["message"].orEmpty()}")
                    }
                    BlockType.ELSE, BlockType.CASE, BlockType.MERGE, BlockType.BREAK, BlockType.CONTINUE -> {
                        log(LogLevel.INFO, current.id, current.label)
                    }
                }

                current = if (useExplicitNext) explicitNext else nextNode(current.id)
            }
            return SessionCompletionStatus.COMPLETED to null
        }

        val (finalStatus, finalError) = runGraph(workflow, resumeFromNodeId)
        log(
            if (finalStatus == SessionCompletionStatus.ERROR) LogLevel.ERROR else LogLevel.INFO,
            null,
            "Finished: ${finalStatus.label} ($totalActions actions)${finalError?.let { " — $it" } ?: ""}"
        )
        return emit(null, pausedForDebug = false, status = finalStatus, err = finalError)
    }
}
