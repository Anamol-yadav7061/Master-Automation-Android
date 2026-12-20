package com.example.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.AdsClick
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(
    val route: String,
    val label: String,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isTopLevel: Boolean
) {
    HOME("home", "Home", "Home", Icons.Filled.Home, Icons.Outlined.Home, true),
    CLICKER("clicker", "Auto Click", "Click", Icons.Filled.AdsClick, Icons.Outlined.AdsClick, true),
    SWIPE("swipe", "Swipe Automation", "Swipe", Icons.Filled.Swipe, Icons.Outlined.Swipe, true),
    PROFILES("profiles", "Profiles", "Profiles", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, true),
    HISTORY("history", "History", "History", Icons.Filled.History, Icons.Outlined.History, true),
    SETTINGS("settings", "Settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, true),

    // Secondary Phase 1 + Phase 2 + Phase 3 Destinations (keeps bottom bar clean & uncrowded!)
    PERMISSIONS("permissions", "Permission Center", "Perms", Icons.Filled.Security, Icons.Outlined.Security, false),
    STUDIO_HUB("studio_hub", "Automation Studio", "Studio", Icons.Filled.AccountTree, Icons.Filled.AccountTree, false),
    VISUAL_STUDIO("visual_studio", "Visual Workflow Editor", "Editor", Icons.Filled.AccountTree, Icons.Filled.AccountTree, false),
    CUSTOM_BLOCKS("custom_blocks", "Custom Block Builder", "Blocks", Icons.Filled.Extension, Icons.Filled.Extension, false),
    TEMPLATES("templates", "Template Gallery", "Templates", Icons.Filled.ViewCarousel, Icons.Filled.ViewCarousel, false),
    VARIABLES("variables", "Variable Inspector", "Vars", Icons.Filled.DataObject, Icons.Filled.DataObject, false),
    SCHEDULER("scheduler", "Scheduler", "Schedule", Icons.Filled.Schedule, Icons.Filled.Schedule, false),
    ANALYTICS("analytics", "Session Analytics", "Analytics", Icons.Filled.Analytics, Icons.Filled.Analytics, false),
    BACKUP("backup", "Backup & Restore", "Backup", Icons.Filled.Backup, Icons.Filled.Backup, false),
    VERSIONS("versions", "Version History", "Versions", Icons.Filled.Restore, Icons.Filled.Restore, false),
    INTEGRATIONS("integrations", "Modes & Integrations", "Modes", Icons.Filled.Hub, Icons.Filled.Hub, false),
    CAPABILITY_MATRIX("capability_matrix", "Capability Matrix", "Matrix", Icons.Filled.GridView, Icons.Filled.GridView, false),
    DIAGNOSTICS("diagnostics", "Diagnostics Center", "Diag", Icons.Filled.HealthAndSafety, Icons.Filled.HealthAndSafety, false),
    ROOT_DASHBOARD("root_dashboard", "Root Dashboard", "Root", Icons.Filled.Terminal, Icons.Filled.Terminal, false),

    // Phase 4: Smart Intelligence & Advanced Workflow
    AI_ASSISTANT("ai_assistant", "AI Workflow Assistant", "AI Draft", Icons.Filled.AccountTree, Icons.Filled.AccountTree, false),
    OCR_VISION("ocr_vision", "Smart OCR & Vision", "OCR", Icons.Filled.GridView, Icons.Filled.GridView, false),
    ADAPTIVE_SUGGESTIONS("adaptive_suggestions", "Adaptive & Suggestions", "Adaptive", Icons.Filled.Analytics, Icons.Filled.Analytics, false),
    RECORDER_TIMELINE("recorder_timeline", "Recorder & Timeline", "Record", Icons.Filled.History, Icons.Filled.History, false),
    VERSION_COMPARE("version_compare", "Version Comparison", "Diff", Icons.Filled.Restore, Icons.Filled.Restore, false),
    DEPENDENCY_REPORT("dependency_report", "Dependency Manager", "Deps", Icons.Filled.Security, Icons.Filled.Security, false),

    // Phase 5: Advanced Control & Monitoring
    MULTI_WORKFLOW("multi_workflow", "Multi-Workflow Manager", "Workflows", Icons.Filled.Bookmarks, Icons.Filled.Bookmarks, false),
    ACTION_QUEUE("action_queue", "Action Queue", "Queue", Icons.Filled.Schedule, Icons.Filled.Schedule, false),
    MONITORING_HUB("monitoring_hub", "Health & Device Monitor", "Monitor", Icons.Filled.HealthAndSafety, Icons.Filled.HealthAndSafety, false),
    DEBUGGER_REPLAY("debugger_replay", "Debugger & Replay", "Debug", Icons.Filled.Terminal, Icons.Filled.Terminal, false),
    RECOVERY_PROFILER("recovery_profiler", "Recovery & Profiler", "Profiler", Icons.Filled.Analytics, Icons.Filled.Analytics, false),

    // Phase 6: Ecosystem, Privacy & Compatibility
    DASHBOARD_CUSTOMIZE("dashboard_customize", "Customize Dashboard", "Dashboard", Icons.Filled.GridView, Icons.Filled.GridView, false),
    SHORTCUTS_PALETTE("shortcuts_palette", "Shortcuts & Palette", "Shortcuts", Icons.Filled.Hub, Icons.Filled.Hub, false),
    MARKETPLACE("marketplace", "Template Marketplace", "Market", Icons.Filled.ViewCarousel, Icons.Filled.ViewCarousel, false),
    PLUGINS("plugins", "Plugin Developer SDK", "Plugins", Icons.Filled.Extension, Icons.Filled.Extension, false),
    PRIVACY_CENTER("privacy_center", "Privacy Control Center", "Privacy", Icons.Filled.Security, Icons.Filled.Security, false),
    COMPATIBILITY_LAB("compatibility_lab", "Compatibility Lab", "Compat", Icons.Filled.HealthAndSafety, Icons.Filled.HealthAndSafety, false),

    // Super Master Platform Routes (Phases 7–10)
    SUPER_MASTER_HUB("super_master_hub", "Master Automation Hub", "Hub", Icons.Filled.Hub, Icons.Filled.Hub, false),
    EXPRESSION_LAB("expression_lab", "Expression Lab", "Expr", Icons.Filled.DataObject, Icons.Filled.DataObject, false),
    RELAY_HUB("relay_hub", "Relay & Place Hub", "Relay", Icons.Filled.Hub, Icons.Filled.Hub, false),
    STAR_PLASTER("star_plaster", "Star Plaster", "Star", Icons.Filled.Extension, Icons.Filled.Extension, false),
    PROMO_VIDEO("promo_video", "Product Trailer", "Promo", Icons.Filled.ViewCarousel, Icons.Filled.ViewCarousel, false),
    CINEMATIC_STUDIO("cinematic_studio", "Flow Cinema", "Cinema", Icons.Filled.AccountTree, Icons.Filled.AccountTree, false),
    TRANSITIONS_LAB("transitions_lab", "Transitions Lab", "Motion", Icons.Filled.GridView, Icons.Filled.GridView, false),
    LOCAL_HELP("local_help", "Offline Help", "Help", Icons.Filled.HealthAndSafety, Icons.Filled.HealthAndSafety, false);

    companion object {
        val topLevelDestinations = entries.filter { it.isTopLevel }
    }
}
