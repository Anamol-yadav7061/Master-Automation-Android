package com.example.engine.catalog

enum class CatalogSupportStatus(val label: String) {
    SUPPORTED("Supported"),
    PERMISSION_REQUIRED("Permission Req."),
    LIMITED("Limited"),
    PLANNED("Roadmap")
}

data class CatalogBlockEntry(
    val id: String,
    val name: String,
    val description: String,
    val status: CatalogSupportStatus
)

data class CatalogCategory(
    val id: String,
    val name: String,
    val targetCount: Int,
    val description: String,
    val representativeBlocks: List<CatalogBlockEntry>
)

/**
 * 16-Category Block Catalog Registry totaling the 418-block platform reference specification.
 * Clearly distinguishes implemented Tier-1 blocks from permission-gated, limited, and planned OS bindings.
 */
object BlockCatalogRegistry {

    val totalTargetBlocks: Int get() = categories.sumOf { it.targetCount }

    val categories: List<CatalogCategory> = listOf(
        CatalogCategory(
            "apps", "Apps", 43, "App launch, decisions, broadcasts, and optional shell checks",
            listOf(
                CatalogBlockEntry("app_start", "App Start", "Launch an installed app by package/intent", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("app_decision", "App Decision", "Branch on foreground app check", CatalogSupportStatus.PERMISSION_REQUIRED),
                CatalogBlockEntry("broadcast_send", "Broadcast Send", "Dispatch allowed explicit broadcast", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("shell_cmd", "Shell Command", "Run guarded read-only check via Shizuku/Root", CatalogSupportStatus.PERMISSION_REQUIRED)
            )
        ),
        CatalogCategory(
            "battery", "Battery & Power", 17, "Battery level checks, charging triggers, Doze & keep-awake guards",
            listOf(
                CatalogBlockEntry("battery_level", "Battery Level?", "Read real device battery percent", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("charging_state", "Charging State?", "Detect AC/USB/Wireless power", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("keep_awake", "Keep Awake", "Optional foreground wake guard", CatalogSupportStatus.LIMITED),
                CatalogBlockEntry("reboot", "Reboot", "Requires privileged system/root permission", CatalogSupportStatus.PLANNED)
            )
        ),
        CatalogCategory(
            "camera_sound", "Camera & Sound", 52, "Barcode/OCR, audio cues, volume, TTS, vibration & camera triggers",
            listOf(
                CatalogBlockEntry("ocr_read", "OCR Screen Text", "Extract text locally via ML Kit", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("vibrate", "Vibrate", "Haptic cue with calm-mode respect", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("speak", "Speak (TTS)", "Text-to-speech announcement", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("take_picture", "Take Picture", "CameraX capture flow", CatalogSupportStatus.PERMISSION_REQUIRED)
            )
        ),
        CatalogCategory(
            "concurrency", "Concurrency", 7, "Fiber fork, mutex, semaphore, atomic variables & synchronization",
            listOf(
                CatalogBlockEntry("fork_fiber", "Fork", "Spawn parallel cooperative fiber", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("atomic_var", "Atomic Load/Store", "Thread-safe shared variable update", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("mutex_lock", "Lock / Signal", "Coordinate concurrent flows", CatalogSupportStatus.LIMITED)
            )
        ),
        CatalogCategory(
            "connectivity", "Connectivity", 51, "Wi-Fi, Bluetooth, NFC, HTTP requests, ping, USB & wake-on-LAN",
            listOf(
                CatalogBlockEntry("network_check", "Network State?", "Detect online/Wi-Fi/metered status", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("http_request", "HTTP Request", "User-configured REST call (no hidden telemetry)", CatalogSupportStatus.LIMITED),
                CatalogBlockEntry("wifi_trigger", "Wi-Fi Connected?", "Place trigger readiness check", CatalogSupportStatus.PERMISSION_REQUIRED),
                CatalogBlockEntry("nfc_tag", "NFC Tag", "Tag scan dispatch trigger", CatalogSupportStatus.PLANNED)
            )
        ),
        CatalogCategory(
            "content", "Content", 30, "Alarms, calendar, contacts, local database & sync bindings",
            listOf(
                CatalogBlockEntry("db_read_write", "Room Storage", "Read/write local app profiles & logs", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("alarm_schedule", "Alarm Schedule", "Local schedule trigger via WorkManager", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("calendar_event", "Calendar Event", "Read/create calendar reminders", CatalogSupportStatus.PERMISSION_REQUIRED)
            )
        ),
        CatalogCategory(
            "date_time", "Date & Time", 7, "Delays, timers, time windows, schedules & sunrise/sunset",
            listOf(
                CatalogBlockEntry("delay", "Delay", "Pause fiber cooperatively for N ms", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("time_window", "Time Window?", "Check current time inside schedule range", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("await_time", "Time Await", "Wait until next cron/target time", CatalogSupportStatus.SUPPORTED)
            )
        ),
        CatalogCategory(
            "file_storage", "File & Storage", 36, "Local SAF files, backups, JSON export/import, zip & cloud drives",
            listOf(
                CatalogBlockEntry("json_backup", "JSON Export/Import", "Full Room backup via Storage Access Framework", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("file_read", "File Read", "Read user-picked SAF document", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("zip_pack", "Zip Archive", "Compress/extract local workflow packs", CatalogSupportStatus.LIMITED),
                CatalogBlockEntry("cloud_drive", "Cloud Drive Sync", "Optional external OAuth sync", CatalogSupportStatus.PLANNED)
            )
        ),
        CatalogCategory(
            "flow", "Flow", 13, "Flow beginning, fork, subroutine, failure catch, log & stop",
            listOf(
                CatalogBlockEntry("flow_begin", "Flow Beginning", "Entry point with Proceed mode", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("subroutine", "Subroutine", "Reusable modular sub-flow call", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("failure_catch", "Failure Catch", "Intercept errors with recovery path", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("log_append", "Log Append", "Write structured line to Fiber log", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("fiber_stop", "Fiber Stop", "Stop self or target cooperative fiber", CatalogSupportStatus.SUPPORTED)
            )
        ),
        CatalogCategory(
            "general", "General", 10, "Variables, 104-function expressions, loops, arrays & dictionaries",
            listOf(
                CatalogBlockEntry("var_set", "Variable Set", "Assign expression result to fiber variable", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("expr_true", "Expression True?", "Branch using 104-function ExpressionEngine", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("for_each", "For Each", "Iterate array or dictionary items", CatalogSupportStatus.SUPPORTED)
            )
        ),
        CatalogCategory(
            "interface", "Interface", 66, "Tap/swipe gestures, overlay, dialogs, notifications, toast & clipboard",
            listOf(
                CatalogBlockEntry("tap_gesture", "Tap / Multi-Tap", "Accessibility gesture dispatch", CatalogSupportStatus.PERMISSION_REQUIRED),
                CatalogBlockEntry("swipe_gesture", "Swipe / Path", "Multi-segment custom swipe path", CatalogSupportStatus.PERMISSION_REQUIRED),
                CatalogBlockEntry("toast_show", "Toast / Relay", "Display instant message via Relay Engine", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("clipboard_set", "Clipboard Set/Get", "Copy text with consent notice", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("notif_post", "Notification Post", "Post control/alert notification", CatalogSupportStatus.PERMISSION_REQUIRED)
            )
        ),
        CatalogCategory(
            "location", "Location", 10, "Geofence, place triggers, distance/bearing math & geocoding",
            listOf(
                CatalogBlockEntry("distance_calc", "Distance / Bearing", "Pure Haversine math via ExpressionEngine", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("place_trigger", "Place / Geofence", "Readiness check & OEM battery guidance", CatalogSupportStatus.PERMISSION_REQUIRED),
                CatalogBlockEntry("location_mock", "Mock Location", "Developer setting only; not enabled", CatalogSupportStatus.PLANNED)
            )
        ),
        CatalogCategory(
            "messaging", "Messaging", 12, "Share sheets, notification relay, SMS/MMS & email intents",
            listOf(
                CatalogBlockEntry("share_sheet", "Android Share Sheet", "Safe user-confirmed external share", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("sms_send", "SMS / MMS", "Requires sensitive Play permission review", CatalogSupportStatus.PLANNED)
            )
        ),
        CatalogCategory(
            "sensor", "Sensor", 15, "Orientation, light, proximity, accelerometer & step counter",
            listOf(
                CatalogBlockEntry("orientation", "Screen Orientation?", "Detect portrait/landscape state", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("light_sensor", "Ambient Light", "Read device lux sensor when supported", CatalogSupportStatus.LIMITED),
                CatalogBlockEntry("heart_rate", "Heart Rate Sensor", "Hardware dependent (unavailable on Redmi 12 5G)", CatalogSupportStatus.PLANNED)
            )
        ),
        CatalogCategory(
            "settings", "Settings", 24, "Theme, language, brightness, ringer mode & safe preferences",
            listOf(
                CatalogBlockEntry("app_lang", "App Language", "Switch English / Hindi dynamically", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("motion_mode", "Motion / Calm Mode", "Switch Cinematic / Balanced / Off", CatalogSupportStatus.SUPPORTED),
                CatalogBlockEntry("brightness", "Brightness Set", "Requires WRITE_SETTINGS grant", CatalogSupportStatus.PERMISSION_REQUIRED)
            )
        ),
        CatalogCategory(
            "telephony", "Telephony", 25, "Call screening, signal checks & carrier utilities",
            listOf(
                CatalogBlockEntry("call_state", "Call State?", "Read-only call awareness placeholder", CatalogSupportStatus.PLANNED),
                CatalogBlockEntry("ussd_send", "USSD Request", "Restricted carrier API", CatalogSupportStatus.PLANNED)
            )
        )
    )
}
