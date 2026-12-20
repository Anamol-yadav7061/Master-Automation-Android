package com.example.workflow.engine

import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowVariable

/**
 * Typed runtime variable engine supporting String, Number, Boolean, and List
 * with global + local scope resolution, comparisons, math, and string operations.
 */
class VariableEngine(
    globalVariables: List<WorkflowVariable> = emptyList(),
    localVariables: List<WorkflowVariable> = emptyList()
) {
    private val globals = linkedMapOf<String, WorkflowVariable>()
    private val locals = linkedMapOf<String, WorkflowVariable>()

    init {
        globalVariables.forEach { globals[it.name] = it }
        localVariables.forEach { locals[it.name] = it }
    }

    fun snapshot(): Map<String, WorkflowVariable> = linkedMapOf<String, WorkflowVariable>().apply {
        putAll(globals)
        putAll(locals)
    }

    fun snapshotValues(): Map<String, String> = snapshot().mapValues { it.value.value }

    fun get(name: String): WorkflowVariable? = locals[name] ?: globals[name]

    fun getValue(name: String): String = get(name)?.value ?: name

    fun set(name: String, rawValue: String, type: VariableType? = null, isGlobal: Boolean = false): String? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return "Variable name cannot be empty."
        val resolvedType = type ?: get(cleanName)?.type ?: inferType(rawValue)
        val validationError = validateValue(resolvedType, rawValue)
        if (validationError != null) return validationError

        val existing = get(cleanName)
        val updated = WorkflowVariable(
            id = existing?.id ?: 0L,
            name = cleanName,
            type = resolvedType,
            value = normalizeValue(resolvedType, rawValue),
            defaultValue = existing?.defaultValue ?: rawValue,
            isGlobal = existing?.isGlobal ?: isGlobal,
            description = existing?.description ?: ""
        )
        if (updated.isGlobal || (!locals.containsKey(cleanName) && globals.containsKey(cleanName))) {
            globals[cleanName] = updated
        } else {
            locals[cleanName] = updated
        }
        return null
    }

    fun increment(name: String, stepRaw: String = "1"): Double {
        val current = get(name)?.value?.toDoubleOrNull() ?: 0.0
        val step = stepRaw.toDoubleOrNull() ?: 1.0
        val next = current + step
        set(name, formatNumber(next), VariableType.NUMBER)
        return next
    }

    fun decrement(name: String, stepRaw: String = "1"): Double {
        val current = get(name)?.value?.toDoubleOrNull() ?: 0.0
        val step = stepRaw.toDoubleOrNull() ?: 1.0
        val next = current - step
        set(name, formatNumber(next), VariableType.NUMBER)
        return next
    }

    fun evaluateCondition(leftToken: String, op: String, rightToken: String): Boolean {
        val left = resolveOperand(leftToken)
        val right = resolveOperand(rightToken)
        val lNum = left.toDoubleOrNull()
        val rNum = right.toDoubleOrNull()

        return when (op.trim().lowercase()) {
            "==", "=" -> if (lNum != null && rNum != null) lNum == rNum else left == right
            "!=", "<>" -> if (lNum != null && rNum != null) lNum != rNum else left != right
            "<" -> if (lNum != null && rNum != null) lNum < rNum else left < right
            "<=" -> if (lNum != null && rNum != null) lNum <= rNum else left <= right
            ">" -> if (lNum != null && rNum != null) lNum > rNum else left > right
            ">=" -> if (lNum != null && rNum != null) lNum >= rNum else left >= right
            "contains" -> left.contains(right, ignoreCase = true)
            "starts_with" -> left.startsWith(right, ignoreCase = true)
            "ends_with" -> left.endsWith(right, ignoreCase = true)
            else -> left.equals(right, ignoreCase = true)
        }
    }

    fun performMath(leftToken: String, op: String, rightToken: String): Result<String> {
        val l = resolveOperand(leftToken).toDoubleOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid left number: $leftToken"))
        val r = resolveOperand(rightToken).toDoubleOrNull()
            ?: return Result.failure(IllegalArgumentException("Invalid right number: $rightToken"))
        val value = when (op.trim()) {
            "+" -> l + r
            "-" -> l - r
            "*" -> l * r
            "/" -> if (r == 0.0) return Result.failure(ArithmeticException("Division by zero")) else l / r
            "%" -> if (r == 0.0) return Result.failure(ArithmeticException("Modulo by zero")) else l % r
            else -> return Result.failure(IllegalArgumentException("Unsupported math op: $op"))
        }
        return Result.success(formatNumber(value))
    }

    fun performStringOp(inputToken: String, op: String, argToken: String): String {
        val input = resolveOperand(inputToken)
        val arg = resolveOperand(argToken)
        return when (op.trim().uppercase()) {
            "CONCAT" -> input + arg
            "UPPER" -> input.uppercase()
            "LOWER" -> input.lowercase()
            "TRIM" -> input.trim()
            "LENGTH" -> input.length.toString()
            "REPLACE" -> {
                val parts = arg.split("::", limit = 2)
                if (parts.size == 2) input.replace(parts[0], parts[1]) else input.replace(arg, "")
            }
            else -> input
        }
    }

    fun interpolate(template: String): String {
        val regex = Regex("\\{\\{([a-zA-Z0-9_]+)\\}\\}")
        return regex.replace(template) { match ->
            val key = match.groupValues[1]
            get(key)?.value ?: match.value
        }
    }

    fun resolveOperand(token: String): String {
        val trimmed = token.trim()
        return locals[trimmed]?.value ?: globals[trimmed]?.value ?: trimmed
    }

    companion object {
        fun validateValue(type: VariableType, rawValue: String): String? = when (type) {
            VariableType.NUMBER -> if (rawValue.trim().isEmpty() || rawValue.toDoubleOrNull() != null) null
            else "\"$rawValue\" is not a valid Number."
            VariableType.BOOLEAN -> if (rawValue.trim().lowercase() in setOf("", "true", "false", "1", "0")) null
            else "\"$rawValue\" must be true or false."
            VariableType.STRING, VariableType.LIST -> null
        }

        private fun normalizeValue(type: VariableType, rawValue: String): String = when (type) {
            VariableType.NUMBER -> rawValue.toDoubleOrNull()?.let(::formatNumber) ?: "0"
            VariableType.BOOLEAN -> when (rawValue.trim().lowercase()) {
                "true", "1" -> "true"
                else -> "false"
            }
            VariableType.STRING -> rawValue
            VariableType.LIST -> rawValue.trim()
        }

        private fun inferType(rawValue: String): VariableType = when {
            rawValue.toDoubleOrNull() != null -> VariableType.NUMBER
            rawValue.lowercase() == "true" || rawValue.lowercase() == "false" -> VariableType.BOOLEAN
            else -> VariableType.STRING
        }

        private fun formatNumber(value: Double): String =
            if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString()
    }
}
