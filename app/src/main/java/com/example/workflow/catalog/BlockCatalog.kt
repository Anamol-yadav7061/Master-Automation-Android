package com.example.workflow.catalog

import com.example.workflow.model.BlockCategory
import com.example.workflow.model.BlockType
import com.example.workflow.model.CustomBlockDefinition
import com.example.workflow.model.PortDataType
import com.example.workflow.model.PortDef
import com.example.workflow.model.WorkflowNode
import java.util.UUID

/**
 * Factory and metadata registry for all 50+ workflow block types across 7 built-in
 * categories plus user-defined custom blocks.
 */
object BlockCatalog {

    fun allCategories(): List<BlockCategory> = BlockCategory.entries

    fun blocksInCategory(category: BlockCategory): List<BlockType> =
        BlockType.entries.filter { it.category == category && it != BlockType.CUSTOM_BLOCK }

    fun searchBlocks(query: String): List<BlockType> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return BlockType.entries.filter { it != BlockType.CUSTOM_BLOCK }
        return BlockType.entries.filter {
            it != BlockType.CUSTOM_BLOCK && (
                it.label.lowercase().contains(q) ||
                    it.shortDesc.lowercase().contains(q) ||
                    it.category.label.lowercase().contains(q)
                )
        }
    }

    fun createNode(
        type: BlockType,
        x: Float = 120f,
        y: Float = 120f,
        id: String = "n_${UUID.randomUUID().toString().take(8)}",
        customLabel: String? = null
    ): WorkflowNode {
        val inputs = defaultInputs(type)
        val outputs = defaultOutputs(type)
        val params = defaultParams(type)
        return WorkflowNode(
            id = id,
            type = type,
            label = customLabel ?: type.label,
            x = x,
            y = y,
            params = params,
            inputPorts = inputs,
            outputPorts = outputs
        )
    }

    fun createCustomBlockNode(
        block: CustomBlockDefinition,
        x: Float = 160f,
        y: Float = 160f,
        id: String = "cb_${UUID.randomUUID().toString().take(8)}"
    ): WorkflowNode {
        val defaultParams = block.parameters.associate { it.name to it.defaultValue }
        return WorkflowNode(
            id = id,
            type = BlockType.CUSTOM_BLOCK,
            label = block.name,
            x = x,
            y = y,
            params = defaultParams,
            inputPorts = block.inputPorts.ifEmpty {
                listOf(PortDef("in_flow", "In", PortDataType.FLOW, true))
            },
            outputPorts = block.outputPorts.ifEmpty {
                listOf(PortDef("out_flow", "Next", PortDataType.FLOW, false))
            },
            customBlockId = block.id
        )
    }

    fun defaultInputs(type: BlockType): List<PortDef> = when (type) {
        BlockType.START -> emptyList()
        BlockType.MERGE -> listOf(
            PortDef("in_a", "In A", PortDataType.FLOW, true),
            PortDef("in_b", "In B", PortDataType.FLOW, true)
        )
        else -> listOf(PortDef("in_flow", "In", PortDataType.FLOW, true))
    }

    fun defaultOutputs(type: BlockType): List<PortDef> = when (type) {
        BlockType.END, BlockType.STOP, BlockType.STOP_AUTOMATION -> emptyList()
        BlockType.IF -> listOf(
            PortDef("out_true", "True", PortDataType.FLOW, false),
            PortDef("out_false", "False", PortDataType.FLOW, false)
        )
        BlockType.SWITCH -> listOf(
            PortDef("out_case_1", "Case 1", PortDataType.FLOW, false),
            PortDef("out_case_2", "Case 2", PortDataType.FLOW, false),
            PortDef("out_default", "Default", PortDataType.FLOW, false)
        )
        BlockType.FOR_LOOP, BlockType.WHILE_LOOP, BlockType.REPEAT -> listOf(
            PortDef("out_body", "Loop Body", PortDataType.FLOW, false),
            PortDef("out_done", "Done", PortDataType.FLOW, false)
        )
        BlockType.PERMISSION_CHECK, BlockType.SERVICE_CHECK, BlockType.CONFIRM_ACTION -> listOf(
            PortDef("out_ok", "Pass", PortDataType.FLOW, false),
            PortDef("out_fail", "Fail", PortDataType.FLOW, false)
        )
        BlockType.ERROR_HANDLER -> listOf(
            PortDef("out_recovered", "Recovered", PortDataType.FLOW, false)
        )
        BlockType.BREAK, BlockType.CONTINUE -> emptyList()
        else -> listOf(PortDef("out_flow", "Next", PortDataType.FLOW, false))
    }

    fun defaultParams(type: BlockType): Map<String, String> = when (type) {
        BlockType.CLICK -> mapOf("x" to "540", "y" to "1230", "holdMs" to "50")
        BlockType.MULTI_CLICK -> mapOf("x" to "540", "y" to "1230", "count" to "3", "gapMs" to "120")
        BlockType.DOUBLE_TAP -> mapOf("x" to "540", "y" to "1230", "gapMs" to "90")
        BlockType.LONG_PRESS -> mapOf("x" to "540", "y" to "1230", "holdMs" to "650")
        BlockType.SWIPE -> mapOf(
            "startX" to "540", "startY" to "1750",
            "endX" to "540", "endY" to "650",
            "durationMs" to "350"
        )
        BlockType.WAIT -> mapOf("ms" to "500")
        BlockType.DELAY -> mapOf("ms" to "400", "jitterMs" to "0")
        BlockType.SEQUENTIAL_CLICK -> mapOf("points" to "360,1000;720,1000", "delayMs" to "250")
        BlockType.RECORDED_TAP -> mapOf("slot" to "tap_1", "x" to "540", "y" to "1230")
        BlockType.RECORDED_SWIPE -> mapOf(
            "slot" to "swipe_1",
            "startX" to "540", "startY" to "1700", "endX" to "540", "endY" to "700",
            "durationMs" to "350"
        )
        BlockType.REPLAY_RECORDING -> mapOf("recordingName" to "default", "repeat" to "1")
        BlockType.CLICK_GROUP -> mapOf("points" to "400,1100;680,1100", "repeat" to "1")
        BlockType.SWIPE_GROUP -> mapOf("startX" to "540", "startY" to "1700", "endX" to "540", "endY" to "700", "repeat" to "2")
        BlockType.REUSABLE_ACTION_GROUP -> mapOf("groupName" to "Action Set", "repeat" to "1")
        BlockType.IF -> mapOf("left" to "counter", "op" to "<", "right" to "5")
        BlockType.SWITCH -> mapOf("variable" to "mode", "case1" to "click", "case2" to "swipe")
        BlockType.CASE -> mapOf("matchValue" to "click")
        BlockType.FOR_LOOP -> mapOf("iterations" to "5", "indexVar" to "i")
        BlockType.WHILE_LOOP -> mapOf("left" to "counter", "op" to "<", "right" to "5")
        BlockType.REPEAT -> mapOf("count" to "3")
        BlockType.SUBWORKFLOW -> mapOf("workflowId" to "", "workflowName" to "")
        BlockType.SET_XY -> mapOf("varName" to "pos", "x" to "540", "y" to "1230")
        BlockType.GET_COORDINATES -> mapOf("varName" to "pos")
        BlockType.SAVE_POSITION -> mapOf("varName" to "saved_pos", "x" to "540", "y" to "1230")
        BlockType.LOAD_POSITION -> mapOf("varName" to "saved_pos")
        BlockType.RELATIVE_POSITION -> mapOf("varName" to "pos", "dx" to "0", "dy" to "-100")
        BlockType.CREATE_VARIABLE -> mapOf("name" to "counter", "type" to "NUMBER", "value" to "0")
        BlockType.SET_VARIABLE -> mapOf("name" to "counter", "value" to "1")
        BlockType.GET_VARIABLE -> mapOf("name" to "counter")
        BlockType.COMPARE_VALUES -> mapOf("left" to "counter", "op" to "==", "right" to "1", "target" to "matched")
        BlockType.INCREMENT -> mapOf("name" to "counter", "step" to "1")
        BlockType.DECREMENT -> mapOf("name" to "counter", "step" to "1")
        BlockType.MATH_OPERATION -> mapOf("target" to "result", "left" to "counter", "op" to "+", "right" to "1")
        BlockType.LOG -> mapOf("message" to "Checkpoint reached")
        BlockType.NOTIFICATION -> mapOf("title" to "Workflow Update", "message" to "Step completed")
        BlockType.STRING_OPERATION -> mapOf("target" to "textOut", "input" to "hello", "op" to "UPPER", "arg" to "")
        BlockType.PERMISSION_CHECK -> mapOf("permission" to "ACCESSIBILITY")
        BlockType.SERVICE_CHECK -> mapOf("service" to "DISPATCHER")
        BlockType.CONFIRM_ACTION -> mapOf("prompt" to "Proceed with next automation step?")
        BlockType.ERROR_HANDLER -> mapOf("maxRetries" to "1", "message" to "Recovered from error")
        BlockType.EXECUTION_LIMIT -> mapOf("maxActions" to "100")
        else -> emptyMap()
    }
}
