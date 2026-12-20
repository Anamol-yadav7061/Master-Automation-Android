package com.example.ecosystem.shortcuts

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R

data class CommandEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String,
    val category: String
)

/**
 * Phase 6 Feature 26 — Advanced Shortcut System & searchable Command Palette.
 * Supports dynamic Android home-screen shortcut pinning via ShortcutManagerCompat.
 */
object CommandShortcutManager {

    const val EXTRA_TARGET_ROUTE = "extra_target_route"

    val builtInCommands: List<CommandEntry> = listOf(
        CommandEntry("cmd_clicker", "Open Auto Click", "Single & multi-point tap engine", "clicker", "Core"),
        CommandEntry("cmd_swipe", "Open Swipe Engine", "Directional & custom swipe sequences", "swipe", "Core"),
        CommandEntry("cmd_studio", "Open Visual Studio", "Node-based workflow editor", "visual_studio", "Studio"),
        CommandEntry("cmd_ai", "AI Workflow Assistant", "Consent-gated draft generator", "ai_assistant", "Intelligence"),
        CommandEntry("cmd_ocr", "Smart OCR & Vision", "Text & template matching tools", "ocr_vision", "Intelligence"),
        CommandEntry("cmd_adaptive", "Adaptive Calibration", "Screen drift & suggestions", "adaptive_suggestions", "Intelligence"),
        CommandEntry("cmd_recorder", "Workflow Recorder & Timeline", "Record taps/swipes & edit delays", "recorder_timeline", "Workflow"),
        CommandEntry("cmd_compare", "Version Comparison", "Diff two saved workflow versions", "version_compare", "Workflow"),
        CommandEntry("cmd_deps", "Dependency Manager", "Pre-execution check report", "dependency_report", "Workflow"),
        CommandEntry("cmd_multi", "Multi-Workflow Manager", "Categories, favorites & tags", "multi_workflow", "Control"),
        CommandEntry("cmd_queue", "Action Queue", "Reorder, pause & cancel queued runs", "action_queue", "Control"),
        CommandEntry("cmd_monitor", "Health & Device Monitor", "Battery, network & 12 readiness checks", "monitoring_hub", "Monitoring"),
        CommandEntry("cmd_debug", "Debugger & Replay", "Breakpoints & inspection replay", "debugger_replay", "Monitoring"),
        CommandEntry("cmd_profiler", "Recovery & Profiler", "Checkpoints, metrics & error explanations", "recovery_profiler", "Monitoring"),
        CommandEntry("cmd_market", "Template Marketplace", "Offline-first validated templates", "marketplace", "Ecosystem"),
        CommandEntry("cmd_plugins", "Plugin Developer SDK", "Sandboxed manifest plugins", "plugins", "Ecosystem"),
        CommandEntry("cmd_privacy", "Privacy Control Center", "Permissions, logs & data deletion", "privacy_center", "Privacy"),
        CommandEntry("cmd_compat", "Compatibility Lab", "Device API, resolution & mode audit", "compatibility_lab", "System"),
        CommandEntry("cmd_perms", "Permission Center", "Accessibility, overlay & notifications", "permissions", "System"),
        CommandEntry("cmd_diag", "Diagnostics Center", "Full system & mode diagnostics", "diagnostics", "System"),
        CommandEntry("cmd_dashboard", "Customize Dashboard", "Reorder & toggle home widgets", "dashboard_customize", "Ecosystem")
    )

    fun search(query: String, customEntries: List<CommandEntry> = emptyList()): List<CommandEntry> {
        val all = builtInCommands + customEntries
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return all
        return all.filter { entry ->
            val hay = "${entry.title} ${entry.subtitle} ${entry.category}".lowercase()
            tokens.all { hay.contains(it) }
        }
    }

    /**
     * Requests pinning a safe in-app navigation shortcut to the Android home screen.
     */
    fun pinHomeScreenShortcut(context: Context, command: CommandEntry): Boolean {
        return runCatching {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra(EXTRA_TARGET_ROUTE, command.route)
            }
            val shortcut = ShortcutInfoCompat.Builder(context, "anamol_${command.id}")
                .setShortLabel(command.title.take(24))
                .setLongLabel(command.title)
                .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
                .setIntent(launchIntent)
                .build()
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        }.getOrDefault(false)
    }
}
