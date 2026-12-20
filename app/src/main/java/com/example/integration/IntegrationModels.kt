package com.example.integration

enum class AutomationMode(val label: String, val shortDesc: String) {
    STANDARD(
        label = "Standard Mode",
        shortDesc = "Android AccessibilityService & GestureDescription APIs"
    ),
    SHIZUKU(
        label = "Shizuku Mode",
        shortDesc = "Optional authorized Shizuku privileged API bridge"
    ),
    ROOT(
        label = "Root Mode",
        shortDesc = "Optional user-authorized superuser operations on rooted devices"
    )
}

enum class IntegrationStatus(val label: String) {
    AVAILABLE("Available"),
    PERMISSION_REQUIRED("Permission Required"),
    SERVICE_DISCONNECTED("Service Disconnected"),
    AUTHORIZATION_REQUIRED("Authorization Required"),
    UNSUPPORTED("Unsupported"),
    RESTRICTED("Restricted"),
    ERROR("Error")
}

data class IntegrationOperationLog(
    val timestampMs: Long,
    val mode: AutomationMode,
    val operation: String,
    val succeeded: Boolean,
    val detail: String
)
