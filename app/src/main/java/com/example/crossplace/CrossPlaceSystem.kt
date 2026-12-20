package com.example.crossplace

import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RelaySource(val label: String) {
    MANUAL("Manual"),
    WORKFLOW_EVENT("Workflow Event"),
    FIBER_LOG("Fiber Log"),
    PLACE_TRIGGER("Place Trigger")
}

enum class RelayDestination(val label: String, val requiresExternalConsent: Boolean) {
    LOCAL_LOG("Local Relay Log", false),
    TOAST("In-App Notice / Toast", false),
    CLIPBOARD("Clipboard", true),
    NOTIFICATION("Notification", true),
    SHARE_SHEET("Share Sheet (External)", true),
    ANOTHER_WORKFLOW("Trigger Workflow", false)
}

data class RelayRouteRecord(
    val id: Long,
    val timestampMs: Long,
    val source: RelaySource,
    val destination: RelayDestination,
    val payloadPreview: String,
    val delivered: Boolean,
    val note: String
)

/**
 * Visible Cross-Place Relay Engine with strict consent gating for external destinations.
 * Never performs hidden network uploads or silent background exfiltration.
 */
class RelayEngine {
    private val _records = MutableStateFlow<List<RelayRouteRecord>>(emptyList())
    val records: StateFlow<List<RelayRouteRecord>> = _records.asStateFlow()

    fun dispatch(
        source: RelaySource,
        destination: RelayDestination,
        payload: String,
        externalConsentGranted: Boolean,
        onLocalToast: (String) -> Unit = {},
        onTriggerWorkflow: (String) -> Unit = {}
    ): RelayRouteRecord {
        val blocked = destination.requiresExternalConsent && !externalConsentGranted
        val preview = payload.trim().take(120)
        val record = RelayRouteRecord(
            id = System.nanoTime(),
            timestampMs = System.currentTimeMillis(),
            source = source,
            destination = destination,
            payloadPreview = preview,
            delivered = !blocked,
            note = if (blocked) "Blocked: explicit consent required for ${destination.label}."
            else "Routed cleanly via ${destination.label}."
        )
        if (!blocked) {
            when (destination) {
                RelayDestination.TOAST -> onLocalToast(preview)
                RelayDestination.ANOTHER_WORKFLOW -> onTriggerWorkflow(preview)
                else -> Unit
            }
        }
        _records.value = (listOf(record) + _records.value).take(50)
        return record
    }

    fun clearLog() {
        _records.value = emptyList()
    }
}

sealed interface DeepLinkTarget {
    data class OpenRoute(val routeName: String) : DeepLinkTarget
    data class OpenFlow(val flowId: String) : DeepLinkTarget
    data class OpenProfile(val profileId: String) : DeepLinkTarget
    data class Invalid(val reason: String) : DeepLinkTarget
}

/**
 * Deep Link & Handoff Hub for masterautomation:// URLs.
 * Allowlists valid routes and rejects arbitrary schemes or malformed payloads.
 */
object DeepLinkHandoffHub {
    const val SCHEME = "masterautomation"

    private val allowedRoutes = setOf(
        "HOME", "CLICKER", "SWIPE", "PROFILES", "STUDIO", "SETTINGS",
        "SUPER_MASTER_HUB", "EXPRESSION_LAB", "RELAY_HUB", "STAR_PLASTER",
        "PROMO_VIDEO", "CINEMATIC_STUDIO", "TRANSITIONS_LAB", "LOCAL_HELP"
    )

    fun parse(rawUri: String?): DeepLinkTarget {
        if (rawUri.isNullOrBlank()) return DeepLinkTarget.Invalid("Empty URI")
        return runCatching {
            val uri = Uri.parse(rawUri.trim())
            if (!SCHEME.equals(uri.scheme, ignoreCase = true)) {
                return DeepLinkTarget.Invalid("Unsupported scheme: ${uri.scheme}")
            }
            val host = uri.host?.lowercase().orEmpty()
            val seg = uri.pathSegments.firstOrNull().orEmpty()
            when (host) {
                "route" -> {
                    val normalized = seg.uppercase()
                    if (normalized in allowedRoutes) DeepLinkTarget.OpenRoute(normalized)
                    else DeepLinkTarget.Invalid("Unknown route: $seg")
                }
                "flow" -> if (seg.matches(Regex("^[a-zA-Z0-9_-]{1,64}$"))) DeepLinkTarget.OpenFlow(seg)
                else DeepLinkTarget.Invalid("Invalid flow id")
                "profile" -> if (seg.matches(Regex("^[a-zA-Z0-9_-]{1,64}$"))) DeepLinkTarget.OpenProfile(seg)
                else DeepLinkTarget.Invalid("Invalid profile id")
                else -> DeepLinkTarget.Invalid("Unsupported host: $host")
            }
        }.getOrElse { DeepLinkTarget.Invalid(it.message ?: "Malformed URI") }
    }
}

enum class PlaceTriggerKind(val label: String) {
    GEOFENCE("Geofence Radius"),
    WIFI("Wi-Fi SSID"),
    TIME_WINDOW("Time Window"),
    ORIENTATION("Device Orientation")
}

data class PlaceTriggerRule(
    val id: String,
    val name: String,
    val kind: PlaceTriggerKind,
    val conditionDetail: String,
    val targetAction: String,
    val enabled: Boolean = true,
    val oemCaveat: String = "MIUI/HyperOS aggressive battery savers may delay background triggers."
)

object PlaceTriggerManager {
    fun defaultRules(): List<PlaceTriggerRule> = listOf(
        PlaceTriggerRule(
            id = "place_home",
            name = "Home Morning Ready",
            kind = PlaceTriggerKind.WIFI,
            conditionDetail = "On trusted home Wi-Fi",
            targetAction = "Switch Scene Pack → Morning"
        ),
        PlaceTriggerRule(
            id = "place_focus",
            name = "Night Focus Window",
            kind = PlaceTriggerKind.TIME_WINDOW,
            conditionDetail = "22:00 – 06:30 local time",
            targetAction = "Enable Calm Mode & Star Night"
        ),
        PlaceTriggerRule(
            id = "place_landscape",
            name = "Landscape Gaming Mode",
            kind = PlaceTriggerKind.ORIENTATION,
            conditionDetail = "Screen rotated to Landscape",
            targetAction = "Open Gaming timing preset"
        ),
        PlaceTriggerRule(
            id = "place_office",
            name = "Work Geofence Alert",
            kind = PlaceTriggerKind.GEOFENCE,
            conditionDetail = "200m radius (user coordinates)",
            targetAction = "Post Relay notification",
            enabled = false
        )
    )
}
