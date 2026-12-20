package com.example.workflow.model

enum class BlockCategory(val label: String) {
    BASIC_ACTIONS("Basic Actions"),
    ADVANCED_ACTIONS("Advanced Actions"),
    FLOW_CONTROL("Flow Control"),
    POSITION("Position"),
    VARIABLES("Variables"),
    UTILITY("Utility"),
    SAFETY("Safety"),
    CUSTOM("Custom Blocks")
}

enum class BlockType(val label: String, val category: BlockCategory, val shortDesc: String) {
    // BASIC ACTIONS
    START("Start", BlockCategory.BASIC_ACTIONS, "Entry point of the workflow"),
    END("End", BlockCategory.BASIC_ACTIONS, "Gracefully ends workflow execution"),
    CLICK("Click", BlockCategory.BASIC_ACTIONS, "Single tap at target coordinates"),
    MULTI_CLICK("Multi Click", BlockCategory.BASIC_ACTIONS, "Multiple taps at one coordinate"),
    DOUBLE_TAP("Double Tap", BlockCategory.BASIC_ACTIONS, "Two rapid taps at coordinates"),
    LONG_PRESS("Long Press", BlockCategory.BASIC_ACTIONS, "Press and hold at coordinates"),
    SWIPE("Swipe", BlockCategory.BASIC_ACTIONS, "Swipe from start to end point"),
    WAIT("Wait", BlockCategory.BASIC_ACTIONS, "Pause execution for milliseconds"),
    STOP("Stop", BlockCategory.BASIC_ACTIONS, "Stop the active workflow run"),

    // ADVANCED ACTIONS
    SEQUENTIAL_CLICK("Sequential Click", BlockCategory.ADVANCED_ACTIONS, "Tap an ordered list of coordinates"),
    RECORDED_TAP("Recorded Tap", BlockCategory.ADVANCED_ACTIONS, "Execute a stored tap coordinate"),
    RECORDED_SWIPE("Recorded Swipe", BlockCategory.ADVANCED_ACTIONS, "Execute a stored swipe vector"),
    REPLAY_RECORDING("Replay Recording", BlockCategory.ADVANCED_ACTIONS, "Replay a named gesture recording"),
    CLICK_GROUP("Click Group", BlockCategory.ADVANCED_ACTIONS, "Execute grouped click targets"),
    SWIPE_GROUP("Swipe Group", BlockCategory.ADVANCED_ACTIONS, "Execute grouped swipe vectors"),
    REUSABLE_ACTION_GROUP("Reusable Action Group", BlockCategory.ADVANCED_ACTIONS, "Invoke a reusable action bundle"),

    // FLOW CONTROL
    IF("If", BlockCategory.FLOW_CONTROL, "Branch true or false by condition"),
    ELSE("Else", BlockCategory.FLOW_CONTROL, "Alternative branch target"),
    SWITCH("Switch", BlockCategory.FLOW_CONTROL, "Route execution by value match"),
    CASE("Case", BlockCategory.FLOW_CONTROL, "Match branch for a Switch node"),
    FOR_LOOP("For Loop", BlockCategory.FLOW_CONTROL, "Iterate a fixed number of times"),
    WHILE_LOOP("While Loop", BlockCategory.FLOW_CONTROL, "Repeat while condition stays true"),
    REPEAT("Repeat", BlockCategory.FLOW_CONTROL, "Repeat connected body N times"),
    BREAK("Break", BlockCategory.FLOW_CONTROL, "Exit the current loop immediately"),
    CONTINUE("Continue", BlockCategory.FLOW_CONTROL, "Skip to the next loop iteration"),
    MERGE("Merge", BlockCategory.FLOW_CONTROL, "Join multiple branches into one flow"),
    SUBWORKFLOW("Subworkflow", BlockCategory.FLOW_CONTROL, "Run another saved workflow"),

    // POSITION
    SET_XY("Set X/Y", BlockCategory.POSITION, "Assign coordinates to a position slot"),
    GET_COORDINATES("Get Coordinates", BlockCategory.POSITION, "Read saved X/Y coordinates"),
    SAVE_POSITION("Save Position", BlockCategory.POSITION, "Persist X/Y into a named variable"),
    LOAD_POSITION("Load Position", BlockCategory.POSITION, "Load X/Y from a named variable"),
    RELATIVE_POSITION("Relative Position", BlockCategory.POSITION, "Offset X/Y by dx and dy"),

    // VARIABLES
    CREATE_VARIABLE("Create Variable", BlockCategory.VARIABLES, "Declare a typed local variable"),
    SET_VARIABLE("Set Variable", BlockCategory.VARIABLES, "Assign value to a variable"),
    GET_VARIABLE("Get Variable", BlockCategory.VARIABLES, "Read current value of a variable"),
    COMPARE_VALUES("Compare Values", BlockCategory.VARIABLES, "Compare two values to boolean"),
    INCREMENT("Increment", BlockCategory.VARIABLES, "Increase numeric variable"),
    DECREMENT("Decrement", BlockCategory.VARIABLES, "Decrease numeric variable"),

    // UTILITY
    DELAY("Delay", BlockCategory.UTILITY, "Wait with optional random jitter"),
    MATH_OPERATION("Math Operation", BlockCategory.UTILITY, "Perform +, -, *, /, or %"),
    LOG("Log", BlockCategory.UTILITY, "Write structured entry to execution log"),
    NOTIFICATION("Notification", BlockCategory.UTILITY, "Post status log/notification event"),
    STRING_OPERATION("String Operation", BlockCategory.UTILITY, "Concat, upper, lower, trim, length"),

    // SAFETY
    PERMISSION_CHECK("Permission Check", BlockCategory.SAFETY, "Verify Accessibility/Overlay readiness"),
    SERVICE_CHECK("Service Check", BlockCategory.SAFETY, "Verify gesture dispatcher connection"),
    CONFIRM_ACTION("Confirm Action", BlockCategory.SAFETY, "Require confirmation before continuing"),
    STOP_AUTOMATION("Stop Automation", BlockCategory.SAFETY, "Trigger immediate safe stop"),
    ERROR_HANDLER("Error Handler", BlockCategory.SAFETY, "Catch and handle branch error"),
    EXECUTION_LIMIT("Execution Limit", BlockCategory.SAFETY, "Assert remaining action/duration cap"),

    // CUSTOM
    CUSTOM_BLOCK("Custom Block", BlockCategory.CUSTOM, "User-built reusable block")
}

enum class PortDataType(val label: String) {
    FLOW("Flow"),
    NUMBER("Number"),
    STRING("String"),
    BOOLEAN("Boolean"),
    LIST("List"),
    POSITION("Position"),
    ANY("Any")
}

enum class VariableType(val label: String) {
    STRING("String"),
    NUMBER("Number"),
    BOOLEAN("Boolean"),
    LIST("List")
}

data class PortDef(
    val id: String,
    val label: String,
    val dataType: PortDataType,
    val isInput: Boolean
)

data class WorkflowNode(
    val id: String,
    val type: BlockType,
    val label: String,
    val x: Float = 80f,
    val y: Float = 80f,
    val params: Map<String, String> = emptyMap(),
    val inputPorts: List<PortDef> = emptyList(),
    val outputPorts: List<PortDef> = emptyList(),
    val groupId: String? = null,
    val customBlockId: Long? = null,
    val isBreakpoint: Boolean = false
) {
    val category: BlockCategory get() = type.category
}

data class WorkflowConnection(
    val id: String,
    val fromNodeId: String,
    val fromPortId: String,
    val toNodeId: String,
    val toPortId: String,
    val dataType: PortDataType = PortDataType.FLOW
)

data class WorkflowGroup(
    val id: String,
    val name: String,
    val isCollapsed: Boolean = false,
    val nodeIds: List<String> = emptyList()
)

data class WorkflowVariable(
    val id: Long = 0L,
    val name: String,
    val type: VariableType = VariableType.STRING,
    val value: String = "",
    val defaultValue: String = "",
    val isGlobal: Boolean = true,
    val description: String = ""
)

data class WorkflowSafetyConfig(
    val maxDurationSec: Int = 900,
    val maxTotalActions: Int = 5_000,
    val maxClicks: Int = 3_000,
    val maxSwipes: Int = 1_500,
    val maxLoopIterations: Int = 500,
    val maxRepetitions: Int = 500,
    val maxNestedLoops: Int = 3,
    val maxRetryCount: Int = 3,
    val maxCustomBlockExecutions: Int = 200,
    val stopOnError: Boolean = true
)

data class WorkflowDefinition(
    val id: Long = 0L,
    val name: String = "Untitled Workflow",
    val description: String = "",
    val category: String = "General",
    val isFavorite: Boolean = false,
    val isTemplate: Boolean = false,
    val version: Int = 1,
    val nodes: List<WorkflowNode> = emptyList(),
    val connections: List<WorkflowConnection> = emptyList(),
    val groups: List<WorkflowGroup> = emptyList(),
    val localVariables: List<WorkflowVariable> = emptyList(),
    val safetyConfig: WorkflowSafetyConfig = WorkflowSafetyConfig(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CustomBlockParameter(
    val name: String,
    val type: VariableType = VariableType.STRING,
    val defaultValue: String = ""
)

data class CustomBlockDefinition(
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val iconName: String = "extension",
    val category: String = "General",
    val version: Int = 1,
    val isFavorite: Boolean = false,
    val inputPorts: List<PortDef> = listOf(PortDef("in_flow", "In", PortDataType.FLOW, true)),
    val outputPorts: List<PortDef> = listOf(PortDef("out_flow", "Next", PortDataType.FLOW, false)),
    val parameters: List<CustomBlockParameter> = emptyList(),
    val internalWorkflowJson: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class WorkflowVersionSnapshot(
    val id: Long = 0L,
    val workflowId: Long,
    val versionNumber: Int,
    val label: String,
    val isAutoSnapshot: Boolean,
    val nodeCount: Int,
    val connectionCount: Int,
    val workflowJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class ScheduledTask(
    val id: Long = 0L,
    val workflowId: Long,
    val workflowName: String,
    val triggerEpochMs: Long,
    val repeatIntervalMinutes: Int = 0,
    val requireAccessibility: Boolean = true,
    val requireOverlay: Boolean = false,
    val isEnabled: Boolean = true,
    val lastRunAt: Long = 0L,
    val lastStatus: String = "Pending",
    val createdAt: Long = System.currentTimeMillis()
)

data class CrashCheckpoint(
    val id: Long = 0L,
    val workflowId: Long,
    val workflowName: String,
    val currentNodeId: String,
    val actionsExecuted: Int,
    val variablesJson: String,
    val status: String = "IN_PROGRESS",
    val errorLog: String? = null,
    val startedAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class BackupRecord(
    val id: Long = 0L,
    val label: String,
    val fileName: String,
    val isAutoBackup: Boolean,
    val itemSummary: String,
    val createdAt: Long = System.currentTimeMillis()
)
