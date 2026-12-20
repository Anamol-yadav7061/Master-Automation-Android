package com.example.intelligence.ai

import android.util.Log
import com.example.core.model.SafetyLimitsConfig
import com.example.workflow.catalog.BlockCatalog
import com.example.workflow.engine.WorkflowValidationReport
import com.example.workflow.engine.WorkflowValidator
import com.example.workflow.model.BlockType
import com.example.workflow.model.PortDataType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowNode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiWorkflowAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiDraftAction(
    val blockType: String,
    val label: String,
    val x: Int = 540,
    val y: Int = 1200,
    val endX: Int = 540,
    val endY: Int = 650,
    val durationMs: Long = 300L,
    val count: Int = 1,
    val condition: String = ""
)

data class AiWorkflowDraft(
    val name: String,
    val description: String,
    val category: String,
    val actions: List<AiDraftAction>,
    val workflow: WorkflowDefinition,
    val validationReport: WorkflowValidationReport,
    val warnings: List<String> = emptyList()
)

sealed interface AiDraftUiState {
    data object Idle : AiDraftUiState
    data object Generating : AiDraftUiState
    data class Streaming(val partialChars: Int) : AiDraftUiState
    data class Success(val draft: AiWorkflowDraft) : AiDraftUiState
    data class Error(val message: String) : AiDraftUiState
}

/**
 * Optional, consent-gated AI Workflow Assistant backed by Firebase AI Logic.
 * - Never auto-executes generated workflows.
 * - Requires explicit user consent before sending any prompt to Gemini.
 * - Offline automation remains 100% functional without AI.
 * - Needs no client-side API key (App Check attestation handles auth).
 */
class AiWorkflowAssistant {

    private val draftSchema: Schema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Short descriptive workflow title"),
            "description" to Schema.string(description = "One-sentence summary of what the workflow does"),
            "category" to Schema.string(description = "Category like Gaming, Reading, Testing, or Utility"),
            "warnings" to Schema.array(
                items = Schema.string(),
                description = "Any safety notes or parameters the user should calibrate"
            ),
            "actions" to Schema.array(
                description = "Ordered list of workflow actions (always start with CLICK/SWIPE/WAIT/IF/REPEAT/LOG)",
                items = Schema.obj(
                    properties = mapOf(
                        "blockType" to Schema.enumeration(
                            values = listOf(
                                "CLICK", "DOUBLE_TAP", "LONG_PRESS", "MULTI_CLICK",
                                "SWIPE", "WAIT", "LOG", "REPEAT", "IF", "PERMISSION_CHECK"
                            ),
                            description = "Block type"
                        ),
                        "label" to Schema.string(description = "Clear action label"),
                        "x" to Schema.integer(description = "Screen X coordinate (0..1080)"),
                        "y" to Schema.integer(description = "Screen Y coordinate (0..2400)"),
                        "endX" to Schema.integer(description = "Swipe end X coordinate (0..1080)"),
                        "endY" to Schema.integer(description = "Swipe end Y coordinate (0..2400)"),
                        "durationMs" to Schema.integer(description = "Wait or gesture duration in milliseconds"),
                        "count" to Schema.integer(description = "Repeat or multi-click count (1..100)"),
                        "condition" to Schema.string(description = "Optional condition summary for IF blocks")
                    ),
                    optionalProperties = listOf("endX", "endY", "durationMs", "count", "condition")
                )
            )
        ),
        optionalProperties = listOf("warnings")
    )

    private val systemPrompt = content {
        text(
            """
            You are an Android automation workflow designer for MASTER AUTOMATION.
            Convert the user's plain-English request into a safe, concise workflow draft matching the JSON schema.
            Rules:
            - Never invent passwords, hidden recording, security bypasses, or destructive actions.
            - Keep default coordinates inside a standard 1080x2400 phone screen.
            - Include a warning telling the user to review coordinates and safety limits before running.
            - Limit repeat counts to safe values (<= 100).
            - Return only structured JSON matching the provided schema.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = draftSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    // Lazily initialized so Firebase.ai is only touched when the user consents and invokes AI.
    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateDraft(
        instruction: String,
        consentGranted: Boolean,
        globalSafety: SafetyLimitsConfig = SafetyLimitsConfig(),
        onProgressChars: (Int) -> Unit = {}
    ): Result<AiWorkflowDraft> {
        if (!consentGranted) {
            return Result.failure(
                IllegalStateException("Explicit user consent is required before sending instructions to Firebase AI.")
            )
        }
        val trimmed = instruction.trim()
        if (trimmed.length < 5) {
            return Result.failure(
                IllegalArgumentException("Please describe the workflow in at least 5 characters.")
            )
        }
        return try {
            val rawJson = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(
                    "Design an Android automation workflow draft for: $trimmed"
                ).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onProgressChars(buffer.length)
                    }
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                Result.failure(IllegalStateException("AI returned an empty response."))
            } else {
                parseDraftJson(rawJson, globalSafety)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI draft generation timed out", e)
            Result.failure(Exception("AI request timed out. Try a shorter instruction or check network connection."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI draft generation failed", e)
            Result.failure(e)
        }
    }

    companion object {
        private val ALLOWED_BLOCK_TYPES = setOf(
            BlockType.CLICK, BlockType.DOUBLE_TAP, BlockType.LONG_PRESS,
            BlockType.MULTI_CLICK, BlockType.SWIPE, BlockType.WAIT,
            BlockType.LOG, BlockType.REPEAT, BlockType.IF, BlockType.PERMISSION_CHECK
        )

        /**
         * Pure-Kotlin parser & validator for AI JSON output.
         * Rejects malformed JSON, missing fields, and empty action lists without crashing.
         */
        fun parseDraftJson(
            rawJson: String,
            globalSafety: SafetyLimitsConfig = SafetyLimitsConfig()
        ): Result<AiWorkflowDraft> {
            return runCatching {
                val obj = JSONObject(rawJson.trim())
                val name = obj.optString("name", "").trim()
                    .ifBlank { error("AI draft is missing a valid workflow name.") }
                val description = obj.optString("description", "AI-generated workflow draft (review before running).").trim()
                val category = obj.optString("category", "AI Draft").trim().ifBlank { "AI Draft" }

                val warnings = mutableListOf<String>()
                val warningsArr = obj.optJSONArray("warnings")
                if (warningsArr != null) {
                    for (i in 0 until warningsArr.length()) {
                        val w = warningsArr.optString(i).trim()
                        if (w.isNotBlank()) warnings.add(w)
                    }
                }
                if (warnings.isEmpty()) {
                    warnings.add("Review all coordinates and delays on your device before running.")
                }

                val arr = obj.optJSONArray("actions") ?: JSONArray()
                if (arr.length() == 0) {
                    error("AI draft contained no valid workflow actions.")
                }

                val actions = mutableListOf<AiDraftAction>()
                for (i in 0 until arr.length().coerceAtMost(30)) {
                    val item = arr.optJSONObject(i) ?: continue
                    val rawType = item.optString("blockType", "").trim().uppercase()
                    val parsedType = runCatching { BlockType.valueOf(rawType) }.getOrNull()
                    if (parsedType == null || parsedType !in ALLOWED_BLOCK_TYPES) {
                        warnings.add("Skipped unsupported block type \"$rawType\".")
                        continue
                    }
                    actions.add(
                        AiDraftAction(
                            blockType = parsedType.name,
                            label = item.optString("label", parsedType.label).trim().ifBlank { parsedType.label },
                            x = item.optInt("x", 540).coerceIn(0, 4000),
                            y = item.optInt("y", 1200).coerceIn(0, 4000),
                            endX = item.optInt("endX", 540).coerceIn(0, 4000),
                            endY = item.optInt("endY", 650).coerceIn(0, 4000),
                            durationMs = item.optLong("durationMs", 300L).coerceIn(25L, 60_000L),
                            count = item.optInt("count", 1).coerceIn(1, 100),
                            condition = item.optString("condition", "").trim()
                        )
                    )
                }

                if (actions.isEmpty()) {
                    error("AI draft did not contain any supported automation actions.")
                }

                val workflow = buildWorkflowFromDraft(name, description, category, actions)
                val validation = WorkflowValidator.validate(workflow, globalSafety)
                AiWorkflowDraft(
                    name = name,
                    description = description,
                    category = category,
                    actions = actions,
                    workflow = workflow,
                    validationReport = validation,
                    warnings = warnings
                )
            }
        }

        fun buildWorkflowFromDraft(
            name: String,
            description: String,
            category: String,
            actions: List<AiDraftAction>
        ): WorkflowDefinition {
            val nodes = mutableListOf<WorkflowNode>()
            val connections = mutableListOf<WorkflowConnection>()

            val startNode = BlockCatalog.createNode(BlockType.START, 60f, 140f)
            nodes.add(startNode)
            var prevNode = startNode

            actions.forEachIndexed { idx, act ->
                val type = runCatching { BlockType.valueOf(act.blockType) }.getOrDefault(BlockType.LOG)
                val params = when (type) {
                    BlockType.CLICK, BlockType.DOUBLE_TAP -> mapOf("x" to act.x.toString(), "y" to act.y.toString(), "holdMs" to act.durationMs.coerceIn(25L, 300L).toString())
                    BlockType.LONG_PRESS -> mapOf("x" to act.x.toString(), "y" to act.y.toString(), "holdMs" to act.durationMs.coerceAtLeast(350L).toString())
                    BlockType.MULTI_CLICK -> mapOf("x" to act.x.toString(), "y" to act.y.toString(), "count" to act.count.toString(), "gapMs" to act.durationMs.coerceAtLeast(50L).toString())
                    BlockType.SWIPE -> mapOf("startX" to act.x.toString(), "startY" to act.y.toString(), "endX" to act.endX.toString(), "endY" to act.endY.toString(), "durationMs" to act.durationMs.coerceIn(100L, 5000L).toString())
                    BlockType.WAIT -> mapOf("ms" to act.durationMs.toString())
                    BlockType.REPEAT -> mapOf("count" to act.count.toString())
                    BlockType.IF -> mapOf("left" to "ready", "op" to "==", "right" to "true", "note" to act.condition)
                    BlockType.LOG -> mapOf("message" to act.label)
                    else -> emptyMap()
                }
                val col = (idx + 1) % 3
                val row = (idx + 1) / 3
                val node = BlockCatalog.createNode(type, 60f + col * 240f, 140f + row * 170f)
                    .copy(label = act.label, params = params)
                nodes.add(node)

                val outPort = when (prevNode.type) {
                    BlockType.IF -> "out_true"
                    BlockType.PERMISSION_CHECK -> "out_ok"
                    BlockType.REPEAT, BlockType.FOR_LOOP -> "out_done"
                    else -> "out_flow"
                }
                connections.add(
                    WorkflowConnection(
                        id = "ai_c_${idx + 1}",
                        fromNodeId = prevNode.id,
                        fromPortId = outPort,
                        toNodeId = node.id,
                        toPortId = "in_flow",
                        dataType = PortDataType.FLOW
                    )
                )
                prevNode = node
            }

            val endNode = BlockCatalog.createNode(
                BlockType.END,
                60f + ((actions.size + 1) % 3) * 240f,
                140f + ((actions.size + 1) / 3) * 170f
            )
            nodes.add(endNode)
            val finalPort = when (prevNode.type) {
                BlockType.IF -> "out_true"
                BlockType.PERMISSION_CHECK -> "out_ok"
                BlockType.REPEAT, BlockType.FOR_LOOP -> "out_done"
                else -> "out_flow"
            }
            connections.add(
                WorkflowConnection(
                    id = "ai_c_end",
                    fromNodeId = prevNode.id,
                    fromPortId = finalPort,
                    toNodeId = endNode.id,
                    toPortId = "in_flow",
                    dataType = PortDataType.FLOW
                )
            )

            return WorkflowDefinition(
                name = name,
                description = description,
                category = category,
                nodes = nodes,
                connections = connections
            )
        }
    }
}
