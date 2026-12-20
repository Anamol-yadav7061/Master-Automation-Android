package com.example.intelligence.conditions

import com.example.workflow.engine.VariableEngine

enum class SmartConditionType(val label: String, val requiresRuntimeProbe: Boolean = false) {
    VARIABLE_COMPARE("Variable Comparison"),
    TEXT_EXISTS("Text Exists (OCR)", true),
    TEXT_NOT_EXISTS("Text Does Not Exist (OCR)", true),
    VISUAL_DETECTED("Visual Element Detected", true),
    VISUAL_NOT_DETECTED("Visual Element Not Detected", true),
    TIMER_ELAPSED("Timer Condition (ms)"),
    PERMISSION_GRANTED("Permission Status"),
    NETWORK_AVAILABLE("Network Status"),
    BATTERY_THRESHOLD("Battery Threshold (%)"),
    WORKFLOW_RESULT("Previous Workflow Result")
}

data class SmartRuntimeContext(
    val elapsedMs: Long = 0L,
    val permissionsGranted: Map<String, Boolean> = emptyMap(),
    val isNetworkAvailable: Boolean = false,
    val isWifiConnected: Boolean = false,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val detectedTexts: Set<String> = emptySet(),
    val detectedVisualKeys: Set<String> = emptySet(),
    val lastWorkflowResult: String = "COMPLETED"
)

data class SmartConditionResult(
    val matched: Boolean,
    val explanation: String
)

/**
 * Evaluates all 10 Phase 4 Smart If/Else conditions deterministically inside WorkflowExecutionEngine.
 */
object SmartConditionEvaluator {

    fun evaluate(
        type: SmartConditionType,
        params: Map<String, String>,
        variables: VariableEngine,
        context: SmartRuntimeContext
    ): SmartConditionResult {
        return when (type) {
            SmartConditionType.VARIABLE_COMPARE -> {
                val left = params["left"].orEmpty()
                val op = params["op"] ?: "=="
                val right = params["right"].orEmpty()
                val ok = variables.evaluateCondition(left, op, right)
                SmartConditionResult(ok, "Variable $left $op $right → $ok")
            }
            SmartConditionType.TEXT_EXISTS -> {
                val target = params["targetText"].orEmpty().trim()
                val exact = params["matchMode"]?.equals("EXACT", ignoreCase = true) == true
                val found = target.isNotEmpty() && context.detectedTexts.any {
                    if (exact) it.equals(target, ignoreCase = true)
                    else it.contains(target, ignoreCase = true)
                }
                SmartConditionResult(found, "OCR text \"$target\" exists → $found")
            }
            SmartConditionType.TEXT_NOT_EXISTS -> {
                val target = params["targetText"].orEmpty().trim()
                val exact = params["matchMode"]?.equals("EXACT", ignoreCase = true) == true
                val found = target.isNotEmpty() && context.detectedTexts.any {
                    if (exact) it.equals(target, ignoreCase = true)
                    else it.contains(target, ignoreCase = true)
                }
                SmartConditionResult(!found, "OCR text \"$target\" absent → ${!found}")
            }
            SmartConditionType.VISUAL_DETECTED -> {
                val key = params["visualKey"].orEmpty().trim()
                val found = key.isNotEmpty() && key in context.detectedVisualKeys
                SmartConditionResult(found, "Visual \"$key\" detected → $found")
            }
            SmartConditionType.VISUAL_NOT_DETECTED -> {
                val key = params["visualKey"].orEmpty().trim()
                val found = key.isNotEmpty() && key in context.detectedVisualKeys
                SmartConditionResult(!found, "Visual \"$key\" absent → ${!found}")
            }
            SmartConditionType.TIMER_ELAPSED -> {
                val thresholdMs = (params["timerMs"]?.toLongOrNull() ?: 1_000L).coerceAtLeast(0L)
                val ok = context.elapsedMs >= thresholdMs
                SmartConditionResult(ok, "Elapsed ${context.elapsedMs}ms >= ${thresholdMs}ms → $ok")
            }
            SmartConditionType.PERMISSION_GRANTED -> {
                val permKey = params["permission"]?.trim().orEmpty().ifBlank { "accessibility" }.lowercase()
                val ok = context.permissionsGranted[permKey] ?: false
                SmartConditionResult(ok, "Permission \"$permKey\" ready → $ok")
            }
            SmartConditionType.NETWORK_AVAILABLE -> {
                val requireWifi = params["requireWifi"]?.toBooleanStrictOrNull() == true
                val ok = if (requireWifi) context.isWifiConnected else context.isNetworkAvailable
                val label = if (requireWifi) "Wi-Fi" else "Network"
                SmartConditionResult(ok, "$label available → $ok")
            }
            SmartConditionType.BATTERY_THRESHOLD -> {
                val minPercent = (params["batteryPercent"]?.toIntOrNull() ?: 20).coerceIn(1, 100)
                val op = params["op"] ?: ">="
                val ok = when (op) {
                    ">" -> context.batteryPercent > minPercent
                    "<" -> context.batteryPercent < minPercent
                    "<=" -> context.batteryPercent <= minPercent
                    "==" -> context.batteryPercent == minPercent
                    else -> context.batteryPercent >= minPercent
                }
                SmartConditionResult(ok, "Battery ${context.batteryPercent}% $op $minPercent% → $ok")
            }
            SmartConditionType.WORKFLOW_RESULT -> {
                val expected = params["expectedResult"]?.trim().orEmpty().ifBlank { "COMPLETED" }
                val ok = context.lastWorkflowResult.equals(expected, ignoreCase = true)
                SmartConditionResult(ok, "Result ${context.lastWorkflowResult} == $expected → $ok")
            }
        }
    }

    fun parseType(params: Map<String, String>): SmartConditionType {
        val raw = params["conditionType"].orEmpty().trim().uppercase()
        return runCatching { SmartConditionType.valueOf(raw) }.getOrDefault(SmartConditionType.VARIABLE_COMPARE)
    }
}
