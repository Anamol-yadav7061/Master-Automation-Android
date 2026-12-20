package com.example.workflow.codec

import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.CustomBlockParameter
import com.example.workflow.model.PortDataType
import com.example.workflow.model.PortDef
import com.example.workflow.model.VariableType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowGroup
import com.example.workflow.model.WorkflowNode
import com.example.workflow.model.WorkflowSafetyConfig
import com.example.workflow.model.WorkflowVariable

/**
 * Pure-Kotlin JSON serializer/parser (zero Android/org.json dependency) so workflow
 * serialization works identically on Android runtime and pure JVM unit tests.
 */
object WorkflowJsonCodec {

    fun encodeWorkflow(wf: WorkflowDefinition): String = writeJson(workflowToMap(wf))

    fun decodeWorkflow(raw: String): WorkflowDefinition? = runCatching {
        val map = parseJson(raw) as? Map<*, *> ?: return null
        mapToWorkflow(map)
    }.getOrNull()

    fun encodeCustomBlock(block: CustomBlockDefinition): String = writeJson(customBlockToMap(block))

    fun decodeCustomBlock(raw: String): CustomBlockDefinition? = runCatching {
        val map = parseJson(raw) as? Map<*, *> ?: return null
        mapToCustomBlock(map)
    }.getOrNull()

    fun encodeVariables(vars: List<WorkflowVariable>): String =
        writeJson(vars.map { variableToMap(it) })

    fun decodeVariables(raw: String): List<WorkflowVariable> = runCatching {
        val list = parseJson(raw) as? List<*> ?: return emptyList()
        list.mapNotNull { (it as? Map<*, *>)?.let(::mapToVariable) }
    }.getOrDefault(emptyList())

    fun encodeStringMap(map: Map<String, String>): String = writeJson(map)

    fun decodeStringMap(raw: String): Map<String, String> = runCatching {
        val map = parseJson(raw) as? Map<*, *> ?: return emptyMap()
        map.entries.associate { (k, v) -> k.toString() to (v?.toString() ?: "") }
    }.getOrDefault(emptyMap())

    fun encodeBackupBundle(
        schemaVersion: Int,
        exportedAt: Long,
        workflows: List<WorkflowDefinition>,
        customBlocks: List<CustomBlockDefinition>,
        variables: List<WorkflowVariable>,
        profilesJson: List<Map<String, Any?>>,
        settingsMap: Map<String, Any?>
    ): String {
        val root = linkedMapOf<String, Any?>(
            "app" to "MASTER_AUTOMATION",
            "schemaVersion" to schemaVersion,
            "exportedAt" to exportedAt,
            "workflows" to workflows.map(::workflowToMap),
            "customBlocks" to customBlocks.map(::customBlockToMap),
            "variables" to variables.map(::variableToMap),
            "profiles" to profilesJson,
            "settings" to settingsMap
        )
        return writeJson(root)
    }

    data class DecodedBackupBundle(
        val schemaVersion: Int,
        val exportedAt: Long,
        val workflows: List<WorkflowDefinition>,
        val customBlocks: List<CustomBlockDefinition>,
        val variables: List<WorkflowVariable>,
        val profiles: List<Map<String, Any?>>,
        val settings: Map<String, Any?>
    )

    fun decodeBackupBundle(raw: String): DecodedBackupBundle? = runCatching {
        val root = parseJson(raw) as? Map<*, *> ?: return null
        if (root["app"] != "MASTER_AUTOMATION" && root["app"] != "ANAMOL_AUTO_CLICKER") return null
        val schema = root.int("schemaVersion", 0)
        if (schema <= 0) return null
        val exportedAt = root.long("exportedAt", System.currentTimeMillis())
        val workflows = (root["workflows"] as? List<*>)
            ?.mapNotNull { (it as? Map<*, *>)?.let(::mapToWorkflow) } ?: emptyList()
        val customBlocks = (root["customBlocks"] as? List<*>)
            ?.mapNotNull { (it as? Map<*, *>)?.let(::mapToCustomBlock) } ?: emptyList()
        val variables = (root["variables"] as? List<*>)
            ?.mapNotNull { (it as? Map<*, *>)?.let(::mapToVariable) } ?: emptyList()
        @Suppress("UNCHECKED_CAST")
        val profiles = (root["profiles"] as? List<*>)
            ?.mapNotNull { it as? Map<String, Any?> } ?: emptyList()
        @Suppress("UNCHECKED_CAST")
        val settings = (root["settings"] as? Map<String, Any?>) ?: emptyMap()
        DecodedBackupBundle(schema, exportedAt, workflows, customBlocks, variables, profiles, settings)
    }.getOrNull()

    fun encodeNodes(nodes: List<WorkflowNode>): String = writeJson(nodes.map(::nodeToMap))
    fun decodeNodes(raw: String): List<WorkflowNode> = runCatching {
        val list = parseJson(raw) as? List<*> ?: return emptyList()
        list.mapNotNull { (it as? Map<*, *>)?.let(::mapToNode) }
    }.getOrDefault(emptyList())

    fun encodeConnections(conns: List<WorkflowConnection>): String = writeJson(conns.map(::connectionToMap))
    fun decodeConnections(raw: String): List<WorkflowConnection> = runCatching {
        val list = parseJson(raw) as? List<*> ?: return emptyList()
        list.mapNotNull { (it as? Map<*, *>)?.let(::mapToConnection) }
    }.getOrDefault(emptyList())

    fun encodeGroups(groups: List<WorkflowGroup>): String = writeJson(groups.map(::groupToMap))
    fun decodeGroups(raw: String): List<WorkflowGroup> = runCatching {
        val list = parseJson(raw) as? List<*> ?: return emptyList()
        list.mapNotNull { (it as? Map<*, *>)?.let(::mapToGroup) }
    }.getOrDefault(emptyList())

    fun encodeSafety(cfg: WorkflowSafetyConfig): String = writeJson(safetyToMap(cfg))
    fun decodeSafety(raw: String): WorkflowSafetyConfig = runCatching {
        val map = parseJson(raw) as? Map<*, *> ?: return WorkflowSafetyConfig()
        mapToSafety(map)
    }.getOrDefault(WorkflowSafetyConfig())

    fun encodePorts(ports: List<PortDef>): String = writeJson(ports.map(::portToMap))
    fun decodePorts(raw: String): List<PortDef> = runCatching {
        val list = parseJson(raw) as? List<*> ?: return emptyList()
        list.mapNotNull { (it as? Map<*, *>)?.let(::mapToPort) }
    }.getOrDefault(emptyList())

    fun encodeCustomParams(params: List<CustomBlockParameter>): String =
        writeJson(params.map { linkedMapOf("name" to it.name, "type" to it.type.name, "defaultValue" to it.defaultValue) })

    fun decodeCustomParams(raw: String): List<CustomBlockParameter> = runCatching {
        val list = parseJson(raw) as? List<*> ?: return emptyList()
        list.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            CustomBlockParameter(
                name = m.str("name", ""),
                type = parseEnum(m.str("type", ""), VariableType.STRING),
                defaultValue = m.str("defaultValue", "")
            )
        }
    }.getOrDefault(emptyList())

    private fun workflowToMap(wf: WorkflowDefinition): Map<String, Any?> = linkedMapOf(
        "id" to wf.id,
        "name" to wf.name,
        "description" to wf.description,
        "category" to wf.category,
        "isFavorite" to wf.isFavorite,
        "isTemplate" to wf.isTemplate,
        "version" to wf.version,
        "nodes" to wf.nodes.map(::nodeToMap),
        "connections" to wf.connections.map(::connectionToMap),
        "groups" to wf.groups.map(::groupToMap),
        "localVariables" to wf.localVariables.map(::variableToMap),
        "safetyConfig" to safetyToMap(wf.safetyConfig),
        "createdAt" to wf.createdAt,
        "updatedAt" to wf.updatedAt
    )

    private fun mapToWorkflow(m: Map<*, *>): WorkflowDefinition = WorkflowDefinition(
        id = m.long("id", 0L),
        name = m.str("name", "Untitled Workflow"),
        description = m.str("description", ""),
        category = m.str("category", "General"),
        isFavorite = m.bool("isFavorite", false),
        isTemplate = m.bool("isTemplate", false),
        version = m.int("version", 1),
        nodes = (m["nodes"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToNode) } ?: emptyList(),
        connections = (m["connections"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToConnection) } ?: emptyList(),
        groups = (m["groups"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToGroup) } ?: emptyList(),
        localVariables = (m["localVariables"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToVariable) } ?: emptyList(),
        safetyConfig = (m["safetyConfig"] as? Map<*, *>)?.let(::mapToSafety) ?: WorkflowSafetyConfig(),
        createdAt = m.long("createdAt", System.currentTimeMillis()),
        updatedAt = m.long("updatedAt", System.currentTimeMillis())
    )

    private fun nodeToMap(n: WorkflowNode): Map<String, Any?> = linkedMapOf(
        "id" to n.id,
        "type" to n.type.name,
        "label" to n.label,
        "x" to n.x.toDouble(),
        "y" to n.y.toDouble(),
        "params" to n.params,
        "inputPorts" to n.inputPorts.map(::portToMap),
        "outputPorts" to n.outputPorts.map(::portToMap),
        "groupId" to n.groupId,
        "customBlockId" to n.customBlockId,
        "isBreakpoint" to n.isBreakpoint
    )

    private fun mapToNode(m: Map<*, *>): WorkflowNode {
        val rawParams = m["params"] as? Map<*, *>
        val params = rawParams?.entries?.associate { (k, v) -> k.toString() to (v?.toString() ?: "") } ?: emptyMap()
        return WorkflowNode(
            id = m.str("id", "n_${System.nanoTime()}"),
            type = parseEnum(m.str("type", ""), BlockType.CLICK),
            label = m.str("label", "Node"),
            x = m.double("x", 80.0).toFloat(),
            y = m.double("y", 80.0).toFloat(),
            params = params,
            inputPorts = (m["inputPorts"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToPort) } ?: emptyList(),
            outputPorts = (m["outputPorts"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToPort) } ?: emptyList(),
            groupId = m["groupId"]?.toString()?.takeIf { it.isNotBlank() && it != "null" },
            customBlockId = (m["customBlockId"] as? Number)?.toLong(),
            isBreakpoint = m.bool("isBreakpoint", false)
        )
    }

    private fun connectionToMap(c: WorkflowConnection): Map<String, Any?> = linkedMapOf(
        "id" to c.id,
        "fromNodeId" to c.fromNodeId,
        "fromPortId" to c.fromPortId,
        "toNodeId" to c.toNodeId,
        "toPortId" to c.toPortId,
        "dataType" to c.dataType.name
    )

    private fun mapToConnection(m: Map<*, *>): WorkflowConnection = WorkflowConnection(
        id = m.str("id", "c_${System.nanoTime()}"),
        fromNodeId = m.str("fromNodeId", ""),
        fromPortId = m.str("fromPortId", "out_flow"),
        toNodeId = m.str("toNodeId", ""),
        toPortId = m.str("toPortId", "in_flow"),
        dataType = parseEnum(m.str("dataType", ""), PortDataType.FLOW)
    )

    private fun groupToMap(g: WorkflowGroup): Map<String, Any?> = linkedMapOf(
        "id" to g.id,
        "name" to g.name,
        "isCollapsed" to g.isCollapsed,
        "nodeIds" to g.nodeIds
    )

    private fun mapToGroup(m: Map<*, *>): WorkflowGroup = WorkflowGroup(
        id = m.str("id", ""),
        name = m.str("name", "Group"),
        isCollapsed = m.bool("isCollapsed", false),
        nodeIds = (m["nodeIds"] as? List<*>)?.map { it.toString() } ?: emptyList()
    )

    private fun portToMap(p: PortDef): Map<String, Any?> = linkedMapOf(
        "id" to p.id,
        "label" to p.label,
        "dataType" to p.dataType.name,
        "isInput" to p.isInput
    )

    private fun mapToPort(m: Map<*, *>): PortDef = PortDef(
        id = m.str("id", "port"),
        label = m.str("label", "Port"),
        dataType = parseEnum(m.str("dataType", ""), PortDataType.FLOW),
        isInput = m.bool("isInput", true)
    )

    private fun variableToMap(v: WorkflowVariable): Map<String, Any?> = linkedMapOf(
        "id" to v.id,
        "name" to v.name,
        "type" to v.type.name,
        "value" to v.value,
        "defaultValue" to v.defaultValue,
        "isGlobal" to v.isGlobal,
        "description" to v.description
    )

    private fun mapToVariable(m: Map<*, *>): WorkflowVariable = WorkflowVariable(
        id = m.long("id", 0L),
        name = m.str("name", "var"),
        type = parseEnum(m.str("type", ""), VariableType.STRING),
        value = m.str("value", ""),
        defaultValue = m.str("defaultValue", ""),
        isGlobal = m.bool("isGlobal", true),
        description = m.str("description", "")
    )

    private fun safetyToMap(s: WorkflowSafetyConfig): Map<String, Any?> = linkedMapOf(
        "maxDurationSec" to s.maxDurationSec,
        "maxTotalActions" to s.maxTotalActions,
        "maxClicks" to s.maxClicks,
        "maxSwipes" to s.maxSwipes,
        "maxLoopIterations" to s.maxLoopIterations,
        "maxRepetitions" to s.maxRepetitions,
        "maxNestedLoops" to s.maxNestedLoops,
        "maxRetryCount" to s.maxRetryCount,
        "maxCustomBlockExecutions" to s.maxCustomBlockExecutions,
        "stopOnError" to s.stopOnError
    )

    private fun mapToSafety(m: Map<*, *>): WorkflowSafetyConfig = WorkflowSafetyConfig(
        maxDurationSec = m.int("maxDurationSec", 900),
        maxTotalActions = m.int("maxTotalActions", 5_000),
        maxClicks = m.int("maxClicks", 3_000),
        maxSwipes = m.int("maxSwipes", 1_500),
        maxLoopIterations = m.int("maxLoopIterations", 500),
        maxRepetitions = m.int("maxRepetitions", 500),
        maxNestedLoops = m.int("maxNestedLoops", 3),
        maxRetryCount = m.int("maxRetryCount", 3),
        maxCustomBlockExecutions = m.int("maxCustomBlockExecutions", 200),
        stopOnError = m.bool("stopOnError", true)
    )

    private fun customBlockToMap(b: CustomBlockDefinition): Map<String, Any?> = linkedMapOf(
        "id" to b.id,
        "name" to b.name,
        "description" to b.description,
        "iconName" to b.iconName,
        "category" to b.category,
        "version" to b.version,
        "isFavorite" to b.isFavorite,
        "inputPorts" to b.inputPorts.map(::portToMap),
        "outputPorts" to b.outputPorts.map(::portToMap),
        "parameters" to b.parameters.map { linkedMapOf("name" to it.name, "type" to it.type.name, "defaultValue" to it.defaultValue) },
        "internalWorkflowJson" to b.internalWorkflowJson,
        "createdAt" to b.createdAt,
        "updatedAt" to b.updatedAt
    )

    private fun mapToCustomBlock(m: Map<*, *>): CustomBlockDefinition = CustomBlockDefinition(
        id = m.long("id", 0L),
        name = m.str("name", "Custom Block"),
        description = m.str("description", ""),
        iconName = m.str("iconName", "extension"),
        category = m.str("category", "General"),
        version = m.int("version", 1),
        isFavorite = m.bool("isFavorite", false),
        inputPorts = (m["inputPorts"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToPort) } ?: emptyList(),
        outputPorts = (m["outputPorts"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.let(::mapToPort) } ?: emptyList(),
        parameters = (m["parameters"] as? List<*>)?.mapNotNull { item ->
            val p = item as? Map<*, *> ?: return@mapNotNull null
            CustomBlockParameter(
                name = p.str("name", ""),
                type = parseEnum(p.str("type", ""), VariableType.STRING),
                defaultValue = p.str("defaultValue", "")
            )
        } ?: emptyList(),
        internalWorkflowJson = m.str("internalWorkflowJson", ""),
        createdAt = m.long("createdAt", System.currentTimeMillis()),
        updatedAt = m.long("updatedAt", System.currentTimeMillis())
    )

    private fun writeJson(value: Any?): String = buildString { appendJson(value) }

    private fun StringBuilder.appendJson(value: Any?) {
        when (value) {
            null -> append("null")
            is Boolean -> append(value.toString())
            is Number -> {
                val d = value.toDouble()
                if (d.isFinite()) {
                    if (value is Int || value is Long) append(value.toString()) else append(d.toString())
                } else append("0")
            }
            is String -> {
                append('"')
                value.forEach { ch ->
                    when (ch) {
                        '"' -> append("\\\"")
                        '\\' -> append("\\\\")
                        '\b' -> append("\\b")
                        '\u000C' -> append("\\f")
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        '\t' -> append("\\t")
                        else -> {
                            if (ch < ' ') append(String.format("\\u%04x", ch.code))
                            else append(ch)
                        }
                    }
                }
                append('"')
            }
            is Map<*, *> -> {
                append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) append(',')
                    first = false
                    appendJson(k.toString())
                    append(':')
                    appendJson(v)
                }
                append('}')
            }
            is Iterable<*> -> {
                append('[')
                var first = true
                for (item in value) {
                    if (!first) append(',')
                    first = false
                    appendJson(item)
                }
                append(']')
            }
            else -> appendJson(value.toString())
        }
    }

    private fun parseJson(input: String): Any? = JsonReader(input).readValue()

    private class JsonReader(private val s: String) {
        private var pos = 0

        fun readValue(): Any? {
            skipWs()
            if (pos >= s.length) return null
            return when (s[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> { pos += 4; true }
                'f' -> { pos += 5; false }
                'n' -> { pos += 4; null }
                else -> readNumber()
            }
        }

        private fun readObject(): Map<String, Any?> {
            val map = linkedMapOf<String, Any?>()
            pos++ // {
            skipWs()
            if (pos < s.length && s[pos] == '}') { pos++; return map }
            while (pos < s.length) {
                skipWs()
                val key = readString()
                skipWs()
                if (pos < s.length && s[pos] == ':') pos++
                val value = readValue()
                map[key] = value
                skipWs()
                if (pos < s.length && s[pos] == ',') { pos++; continue }
                if (pos < s.length && s[pos] == '}') { pos++; break }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            val list = mutableListOf<Any?>()
            pos++ // [
            skipWs()
            if (pos < s.length && s[pos] == ']') { pos++; return list }
            while (pos < s.length) {
                list.add(readValue())
                skipWs()
                if (pos < s.length && s[pos] == ',') { pos++; continue }
                if (pos < s.length && s[pos] == ']') { pos++; break }
            }
            return list
        }

        private fun readString(): String {
            pos++ // opening quote
            val sb = StringBuilder()
            while (pos < s.length) {
                val c = s[pos++]
                if (c == '"') break
                if (c == '\\' && pos < s.length) {
                    when (val esc = s[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= s.length) {
                                val code = s.substring(pos, pos + 4).toInt(16)
                                sb.append(code.toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < s.length && s[pos] in "-+0123456789.eE") pos++
            val token = s.substring(start, pos)
            return if (token.contains('.') || token.contains('e') || token.contains('E')) {
                token.toDoubleOrNull() ?: 0.0
            } else {
                token.toLongOrNull() ?: 0L
            }
        }

        private fun skipWs() {
            while (pos < s.length && s[pos] <= ' ') pos++
        }
    }

    private fun Map<*, *>.str(key: String, fallback: String): String =
        this[key]?.toString() ?: fallback

    private fun Map<*, *>.bool(key: String, fallback: Boolean): Boolean =
        when (val v = this[key]) {
            is Boolean -> v
            is String -> v.toBooleanStrictOrNull() ?: fallback
            else -> fallback
        }

    private fun Map<*, *>.int(key: String, fallback: Int): Int =
        (this[key] as? Number)?.toInt() ?: this[key]?.toString()?.toIntOrNull() ?: fallback

    private fun Map<*, *>.long(key: String, fallback: Long): Long =
        (this[key] as? Number)?.toLong() ?: this[key]?.toString()?.toLongOrNull() ?: fallback

    private fun Map<*, *>.double(key: String, fallback: Double): Double =
        (this[key] as? Number)?.toDouble() ?: this[key]?.toString()?.toDoubleOrNull() ?: fallback

    private inline fun <reified T : Enum<T>> parseEnum(raw: String, fallback: T): T =
        runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
}
