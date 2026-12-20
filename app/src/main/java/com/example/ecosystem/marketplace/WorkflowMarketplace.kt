package com.example.ecosystem.marketplace

import com.example.workflow.catalog.BlockCatalog
import com.example.workflow.catalog.WorkflowTemplateGallery
import com.example.workflow.codec.WorkflowJsonCodec
import com.example.workflow.engine.WorkflowValidator
import com.example.workflow.model.BlockType
import com.example.workflow.model.PortDataType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition

data class MarketplaceTemplate(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val requiredPermissions: List<String>,
    val minAndroidApi: Int = 29,
    val recommendedMode: String = "Standard Mode",
    val workflow: WorkflowDefinition,
    val isBuiltIn: Boolean = true
)

data class TemplateImportValidation(
    val isValid: Boolean,
    val workflow: WorkflowDefinition? = null,
    val issues: List<String> = emptyList(),
    val requiredPermissions: List<String> = emptyList()
)

/**
 * Phase 6 Feature 27 — Offline-first Workflow Template Marketplace.
 * Strictly validates imported workflows before saving and NEVER auto-executes them.
 */
object WorkflowMarketplace {

    fun builtInCatalog(): List<MarketplaceTemplate> {
        val fromPhase2 = WorkflowTemplateGallery.builtInTemplates().mapIndexed { idx, wf ->
            MarketplaceTemplate(
                id = "tpl_core_$idx",
                title = wf.name,
                category = wf.category,
                description = wf.description.ifBlank { "Verified built-in studio workflow." },
                requiredPermissions = inferPermissions(wf),
                minAndroidApi = 29,
                recommendedMode = "Standard Mode",
                workflow = wf
            )
        }

        val extras = listOf(
            MarketplaceTemplate(
                id = "tpl_smart_battery_reader",
                title = "Battery-Safe Auto Scroll",
                category = "Reading",
                description = "Checks battery threshold via Smart If/Else before scrolling gently.",
                requiredPermissions = listOf("Accessibility Service"),
                minAndroidApi = 29,
                workflow = buildBatterySafeScroll()
            ),
            MarketplaceTemplate(
                id = "tpl_permission_guard",
                title = "Permission-Guarded Tapper",
                category = "Utility",
                description = "Verifies Accessibility readiness before executing taps and logging results.",
                requiredPermissions = listOf("Accessibility Service"),
                minAndroidApi = 29,
                workflow = buildPermissionGuardedTap()
            )
        )
        return fromPhase2 + extras
    }

    fun filter(
        templates: List<MarketplaceTemplate>,
        query: String = "",
        category: String = "All"
    ): List<MarketplaceTemplate> {
        val q = query.trim().lowercase()
        return templates.filter { t ->
            if (category != "All" && !t.category.equals(category, ignoreCase = true)) return@filter false
            if (q.isNotEmpty()) {
                val hay = "${t.title} ${t.category} ${t.description}".lowercase()
                if (!hay.contains(q)) return@filter false
            }
            true
        }
    }

    fun categories(templates: List<MarketplaceTemplate>): List<String> =
        listOf("All") + templates.map { it.category }.distinct().sorted()

    /**
     * Validates untrusted JSON before importing into user library.
     * Never auto-executes imported workflows.
     */
    fun validateImportJson(rawJson: String): TemplateImportValidation {
        val wf = WorkflowJsonCodec.decodeWorkflow(rawJson)
            ?: return TemplateImportValidation(
                isValid = false,
                issues = listOf("Invalid JSON format or missing workflow structure.")
            )
        val report = WorkflowValidator.validate(wf)
        val errors = report.issues.map { "${it.severity.name}: ${it.message}" }
        return TemplateImportValidation(
            isValid = report.isValid,
            workflow = wf.copy(id = 0L, isTemplate = false),
            issues = errors,
            requiredPermissions = inferPermissions(wf)
        )
    }

    fun exportTemplateJson(template: MarketplaceTemplate): String =
        WorkflowJsonCodec.encodeWorkflow(template.workflow)

    fun inferPermissions(workflow: WorkflowDefinition): List<String> {
        val perms = mutableSetOf<String>()
        if (workflow.nodes.any {
                it.type in setOf(BlockType.CLICK, BlockType.DOUBLE_TAP, BlockType.LONG_PRESS, BlockType.MULTI_CLICK, BlockType.SWIPE, BlockType.RECORDED_TAP, BlockType.RECORDED_SWIPE)
            }
        ) {
            perms.add("Accessibility Service")
        }
        if (workflow.nodes.any { it.params["conditionType"] == "NETWORK_AVAILABLE" }) {
            perms.add("Network State")
        }
        if (workflow.nodes.any { it.type == BlockType.NOTIFICATION }) {
            perms.add("Notifications")
        }
        return perms.toList().sorted()
    }

    private fun buildBatterySafeScroll(): WorkflowDefinition {
        val start = BlockCatalog.createNode(BlockType.START, 60f, 140f)
        val check = BlockCatalog.createNode(BlockType.IF, 300f, 140f).copy(
            label = "Battery >= 25%",
            params = mapOf("conditionType" to "BATTERY_THRESHOLD", "batteryPercent" to "25", "op" to ">=")
        )
        val swipe = BlockCatalog.createNode(BlockType.SWIPE, 540f, 90f).copy(
            label = "Scroll Next",
            params = mapOf("startX" to "540", "startY" to "1700", "endX" to "540", "endY" to "650", "durationMs" to "400")
        )
        val logLow = BlockCatalog.createNode(BlockType.LOG, 540f, 250f).copy(
            label = "Low Battery Pause",
            params = mapOf("message" to "Paused due to low battery.")
        )
        val end = BlockCatalog.createNode(BlockType.END, 780f, 140f)
        return WorkflowDefinition(
            name = "Battery-Safe Auto Scroll",
            description = "Checks battery level before scrolling.",
            category = "Reading",
            nodes = listOf(start, check, swipe, logLow, end),
            connections = listOf(
                WorkflowConnection("bs1", start.id, "out_flow", check.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("bs2", check.id, "out_true", swipe.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("bs3", check.id, "out_false", logLow.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("bs4", swipe.id, "out_flow", end.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("bs5", logLow.id, "out_flow", end.id, "in_flow", PortDataType.FLOW)
            )
        )
    }

    private fun buildPermissionGuardedTap(): WorkflowDefinition {
        val start = BlockCatalog.createNode(BlockType.START, 60f, 140f)
        val perm = BlockCatalog.createNode(BlockType.PERMISSION_CHECK, 300f, 140f)
        val tap = BlockCatalog.createNode(BlockType.CLICK, 540f, 90f).copy(
            params = mapOf("x" to "540", "y" to "1200", "holdMs" to "60")
        )
        val logFail = BlockCatalog.createNode(BlockType.LOG, 540f, 250f).copy(
            label = "Service Missing",
            params = mapOf("message" to "Enable Accessibility first.")
        )
        val end = BlockCatalog.createNode(BlockType.END, 780f, 140f)
        return WorkflowDefinition(
            name = "Permission-Guarded Tapper",
            description = "Checks Accessibility readiness before dispatching a tap.",
            category = "Utility",
            nodes = listOf(start, perm, tap, logFail, end),
            connections = listOf(
                WorkflowConnection("pg1", start.id, "out_flow", perm.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("pg2", perm.id, "out_ok", tap.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("pg3", perm.id, "out_fail", logFail.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("pg4", tap.id, "out_flow", end.id, "in_flow", PortDataType.FLOW),
                WorkflowConnection("pg5", logFail.id, "out_flow", end.id, "in_flow", PortDataType.FLOW)
            )
        )
    }
}
