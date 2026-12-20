package com.example.ecosystem.plugin

import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

/**
 * Strictly allowlisted capabilities for declarative MASTER AUTOMATION plugins.
 * Dynamic code execution (.dex, .jar, .so) is strictly prohibited for Google Play compliance & security.
 */
enum class PluginCapability(val key: String, val label: String, val riskNote: String) {
    READ_WORKFLOW_METADATA("read_workflow_meta", "Read Workflow Metadata", "Reads workflow names, tags, and block counts."),
    ADD_CUSTOM_BLOCK_TEMPLATE("add_block_template", "Provide Block Templates", "Contributes validated JSON action templates."),
    LOG_DIAGNOSTICS("log_diagnostics", "Diagnostic Notes", "Appends advisory messages to local diagnostics."),
    EXPORT_SUMMARY("export_summary", "Local Summary Formatting", "Formats local stats summaries for user export.")
}

data class PluginManifest(
    val pluginId: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val sdkApiVersion: Int = PluginSdk.CURRENT_SDK_API_VERSION,
    val minAndroidApi: Int = 29,
    val maxAndroidApi: Int = 37,
    val declaredCapabilities: Set<PluginCapability> = emptySet(),
    val rawUnknownCapabilities: List<String> = emptyList()
)

data class InstalledPlugin(
    val manifest: PluginManifest,
    val approvedCapabilities: Set<PluginCapability>,
    val isEnabled: Boolean,
    val installedAt: Long
)

data class PluginValidationResult(
    val isValid: Boolean,
    val isCompatible: Boolean,
    val manifest: PluginManifest? = null,
    val issues: List<String> = emptyList()
)

data class PluginDiagnostic(
    val pluginId: String,
    val name: String,
    val status: String,
    val detail: String
)

/**
 * Phase 6 Feature 28 — Secure, declarative Plugin Developer SDK validator & registry.
 * Enforces allowlisted APIs, explicit user capability approval, and zero arbitrary code execution.
 */
object PluginSdk {

    const val CURRENT_SDK_API_VERSION = 1
    private val ID_REGEX = Regex("^[a-z][a-z0-9_.-]{3,63}$")

    fun parseAndValidateManifest(
        rawJson: String,
        deviceApiLevel: Int = Build.VERSION.SDK_INT
    ): PluginValidationResult {
        val obj = runCatching { JSONObject(rawJson.trim()) }.getOrElse {
            return PluginValidationResult(false, false, issues = listOf("Manifest is not valid JSON."))
        }
        val issues = mutableListOf<String>()
        val id = obj.optString("pluginId", "").trim()
        val name = obj.optString("name", "").trim()
        val version = obj.optString("version", "").trim()
        val author = obj.optString("author", "").trim().ifBlank { "Community" }
        val desc = obj.optString("description", "").trim()
        val sdkVer = obj.optInt("sdkApiVersion", CURRENT_SDK_API_VERSION)
        val minApi = obj.optInt("minAndroidApi", 29)
        val maxApi = obj.optInt("maxAndroidApi", 37)

        if (!ID_REGEX.matches(id)) issues.add("pluginId must match ^[a-z][a-z0-9_.-]{3,63}$.")
        if (name.isBlank()) issues.add("Manifest is missing plugin name.")
        if (version.isBlank()) issues.add("Manifest is missing version string.")
        if (obj.has("dexPath") || obj.has("nativeLib") || obj.has("jarUrl") || obj.has("scriptCode")) {
            issues.add("Rejected: executable code payloads (dex/jar/so/scripts) are prohibited.")
        }

        val caps = mutableSetOf<PluginCapability>()
        val unknownCaps = mutableListOf<String>()
        val capArr = obj.optJSONArray("capabilities") ?: JSONArray()
        for (i in 0 until capArr.length()) {
            val raw = capArr.optString(i).trim()
            val match = PluginCapability.entries.firstOrNull { it.key == raw }
            if (match != null) caps.add(match) else if (raw.isNotBlank()) unknownCaps.add(raw)
        }
        if (unknownCaps.isNotEmpty()) {
            issues.add("Rejected non-allowlisted capabilities: ${unknownCaps.joinToString()}.")
        }

        val compatible = sdkVer == CURRENT_SDK_API_VERSION && deviceApiLevel in minApi..maxApi
        if (sdkVer != CURRENT_SDK_API_VERSION) {
            issues.add("Unsupported SDK API version $sdkVer (supported: $CURRENT_SDK_API_VERSION).")
        }
        if (deviceApiLevel !in minApi..maxApi) {
            issues.add("Device API $deviceApiLevel is outside supported range $minApi–$maxApi.")
        }

        val manifest = PluginManifest(
            pluginId = id,
            name = name,
            version = version,
            author = author,
            description = desc,
            sdkApiVersion = sdkVer,
            minAndroidApi = minApi,
            maxAndroidApi = maxApi,
            declaredCapabilities = caps,
            rawUnknownCapabilities = unknownCaps
        )
        return PluginValidationResult(
            isValid = issues.none { !it.startsWith("Device API") },
            isCompatible = compatible,
            manifest = manifest,
            issues = issues
        )
    }

    fun sampleManifestJson(): String = JSONObject()
        .put("pluginId", "com.masterautomation.sample.reader_pack")
        .put("name", "Reading Delay Templates")
        .put("version", "1.0.0")
        .put("author", "MASTER AUTOMATION SDK")
        .put("description", "Adds declarative template metadata for calm reading scroll intervals.")
        .put("sdkApiVersion", CURRENT_SDK_API_VERSION)
        .put("minAndroidApi", 29)
        .put("maxAndroidApi", 37)
        .put("capabilities", JSONArray().put(PluginCapability.ADD_CUSTOM_BLOCK_TEMPLATE.key).put(PluginCapability.READ_WORKFLOW_METADATA.key))
        .toString(2)

    fun diagnose(plugin: InstalledPlugin, deviceApiLevel: Int = Build.VERSION.SDK_INT): PluginDiagnostic {
        val compat = deviceApiLevel in plugin.manifest.minAndroidApi..plugin.manifest.maxAndroidApi
        val missingApproval = plugin.manifest.declaredCapabilities - plugin.approvedCapabilities
        val status = when {
            !compat -> "Incompatible"
            missingApproval.isNotEmpty() -> "Pending Approval"
            !plugin.isEnabled -> "Disabled"
            else -> "Active (Sandboxed)"
        }
        val detail = when {
            !compat -> "Targets API ${plugin.manifest.minAndroidApi}–${plugin.manifest.maxAndroidApi}."
            missingApproval.isNotEmpty() -> "Awaiting approval for: ${missingApproval.joinToString { it.label }}."
            !plugin.isEnabled -> "Manifest valid; plugin disabled by user."
            else -> "Allowlisted capabilities approved: ${plugin.approvedCapabilities.joinToString { it.label }.ifBlank { "None" }}."
        }
        return PluginDiagnostic(plugin.manifest.pluginId, plugin.manifest.name, status, detail)
    }

    fun encodeCapabilities(caps: Set<PluginCapability>): String =
        JSONArray(caps.map { it.key }).toString()

    fun decodeCapabilities(raw: String): Set<PluginCapability> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val key = arr.optString(i)
            PluginCapability.entries.firstOrNull { it.key == key }
        }.toSet()
    }.getOrDefault(emptySet())
}
