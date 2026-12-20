package com.example.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import kotlinx.coroutines.withTimeoutOrNull

enum class BatteryPolicy(val label: String) {
    CONTINUE("Continue"),
    WARN("Warn Only"),
    PAUSE_RECOMMENDED("Recommend Pause"),
    BLOCK("Block Execution")
}

data class BatterySnapshot(
    val percent: Int = 100,
    val isCharging: Boolean = false,
    val temperatureC: Float = 0f,
    val statusLabel: String = "Unknown"
)

data class BatteryPolicyDecision(
    val allowed: Boolean,
    val warning: String? = null,
    val recommendPause: Boolean = false
)

/**
 * Phase 5 Feature 16 — On-demand, zero-polling Battery-Aware monitor.
 */
object BatteryMonitor {

    fun snapshot(context: Context): BatterySnapshot {
        return runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?: return BatterySnapshot()
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val temp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
            val label = when {
                status == BatteryManager.BATTERY_STATUS_FULL -> "Full"
                charging -> "Charging"
                pct <= 15 -> "Low"
                else -> "Discharging"
            }
            BatterySnapshot(percent = pct, isCharging = charging, temperatureC = temp, statusLabel = label)
        }.getOrDefault(BatterySnapshot())
    }

    fun evaluatePolicy(
        snapshot: BatterySnapshot,
        thresholdPercent: Int,
        policy: BatteryPolicy
    ): BatteryPolicyDecision {
        val isLow = !snapshot.isCharging && snapshot.percent <= thresholdPercent.coerceIn(5, 80)
        if (!isLow) return BatteryPolicyDecision(allowed = true)
        return when (policy) {
            BatteryPolicy.CONTINUE -> BatteryPolicyDecision(allowed = true)
            BatteryPolicy.WARN -> BatteryPolicyDecision(
                allowed = true,
                warning = "Battery is low (${snapshot.percent}% <= $thresholdPercent%)."
            )
            BatteryPolicy.PAUSE_RECOMMENDED -> BatteryPolicyDecision(
                allowed = true,
                warning = "Low battery (${snapshot.percent}%). Pausing automation is recommended.",
                recommendPause = true
            )
            BatteryPolicy.BLOCK -> BatteryPolicyDecision(
                allowed = false,
                warning = "Blocked by battery policy (${snapshot.percent}% <= $thresholdPercent%)."
            )
        }
    }
}

enum class NetworkKind(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Cellular"),
    ETHERNET("Ethernet"),
    NONE("Offline")
}

data class NetworkSnapshot(
    val isAvailable: Boolean = false,
    val isWifi: Boolean = false,
    val isValidated: Boolean = false,
    val kind: NetworkKind = NetworkKind.NONE
)

/**
 * Phase 5 Feature 17 — On-demand Network-Aware monitor.
 * Zero hidden background monitoring; inspects state only when explicitly queried.
 */
object NetworkMonitor {

    fun snapshot(context: Context): NetworkSnapshot {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkSnapshot()
            val network = cm.activeNetwork ?: return NetworkSnapshot()
            val caps = cm.getNetworkCapabilities(network) ?: return NetworkSnapshot()
            val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val isCell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            val isEth = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val hasNet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val kind = when {
                isWifi -> NetworkKind.WIFI
                isCell -> NetworkKind.CELLULAR
                isEth -> NetworkKind.ETHERNET
                else -> NetworkKind.NONE
            }
            NetworkSnapshot(
                isAvailable = hasNet && kind != NetworkKind.NONE,
                isWifi = isWifi,
                isValidated = validated,
                kind = kind
            )
        }.getOrDefault(NetworkSnapshot())
    }

    suspend fun checkWithTimeout(
        timeoutMs: Long,
        probe: suspend () -> NetworkSnapshot
    ): NetworkSnapshot? {
        return withTimeoutOrNull(timeoutMs.coerceIn(250L, 30_000L)) { probe() }
    }
}
