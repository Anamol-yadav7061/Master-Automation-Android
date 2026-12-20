package com.example.integration.shizuku

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.domain.future.ShizukuIntegrationContract
import com.example.integration.AutomationMode
import com.example.integration.IntegrationOperationLog
import com.example.integration.IntegrationStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ShizukuSnapshot(
    val isInstalled: Boolean = false,
    val installedVersion: String? = null,
    val isServiceRunning: Boolean = false,
    val isAuthorized: Boolean = false,
    val apiBridgePresent: Boolean = false,
    val status: IntegrationStatus = IntegrationStatus.UNSUPPORTED,
    val statusDetail: String = "Shizuku is not installed on this device.",
    val supportedCapabilities: List<String> = emptyList(),
    val unsupportedCapabilities: List<String> = listOf(
        "Unrestricted Root filesystem access",
        "Bypassing protected screens (banking/DRM/password)",
        "Silent permission grants without user approval"
    ),
    val lastError: String? = null
)

/**
 * Independent Shizuku integration module implementing Phase 1's ShizukuIntegrationContract.
 * Performs genuine runtime package and binder/API detection without claiming root access
 * or silently escalating privileges.
 */
class ShizukuIntegrationManager(private val context: Context) : ShizukuIntegrationContract {

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val SHIZUKU_API_CLASS = "rikka.shizuku.Shizuku"
    }

    private val _snapshot = MutableStateFlow(ShizukuSnapshot())
    val snapshot: StateFlow<ShizukuSnapshot> = _snapshot.asStateFlow()

    private val _logs = MutableStateFlow<List<IntegrationOperationLog>>(emptyList())
    val logs: StateFlow<List<IntegrationOperationLog>> = _logs.asStateFlow()

    override val isAvailable: Boolean
        get() = _snapshot.value.isInstalled && _snapshot.value.isServiceRunning

    override val isPermissionGranted: Boolean
        get() = _snapshot.value.isAuthorized

    override suspend fun checkBinderStatus(): Boolean {
        refreshStatus()
        return _snapshot.value.isServiceRunning
    }

    fun refreshStatus(): ShizukuSnapshot {
        val (installed, version) = detectPackage()
        if (!installed) {
            val snap = ShizukuSnapshot(
                isInstalled = false,
                status = IntegrationStatus.UNSUPPORTED,
                statusDetail = "Shizuku app ($SHIZUKU_PACKAGE) is not installed. Standard Mode remains fully available."
            )
            _snapshot.value = snap
            return snap
        }

        // Probe optional official Shizuku API binder class if present at runtime
        val bridgeProbe = probeShizukuApiBinder()
        val status = when {
            !bridgeProbe.bridgeClassPresent -> IntegrationStatus.RESTRICTED
            !bridgeProbe.binderRunning -> IntegrationStatus.SERVICE_DISCONNECTED
            !bridgeProbe.permissionGranted -> IntegrationStatus.AUTHORIZATION_REQUIRED
            else -> IntegrationStatus.AVAILABLE
        }
        val detail = when (status) {
            IntegrationStatus.AVAILABLE -> "Shizuku service connected and authorized."
            IntegrationStatus.AUTHORIZATION_REQUIRED -> "Shizuku is running. User authorization required."
            IntegrationStatus.SERVICE_DISCONNECTED -> "Shizuku v${version ?: "?"} installed, but service is not running."
            IntegrationStatus.RESTRICTED ->
                "Shizuku v${version ?: "?"} detected. Add the official rikka.shizuku:api runtime dependency to enable direct binder calls; Standard Mode remains fully active."
            else -> bridgeProbe.error ?: "Shizuku unavailable."
        }

        val supported = if (status == IntegrationStatus.AVAILABLE) {
            listOf(
                "Authorized binder status queries",
                "Service lifecycle & revocation monitoring",
                "Mode-isolated capability reporting"
            )
        } else {
            listOf("Installation & version detection", "Status diagnostics & setup launcher")
        }

        val snap = ShizukuSnapshot(
            isInstalled = true,
            installedVersion = version,
            isServiceRunning = bridgeProbe.binderRunning,
            isAuthorized = bridgeProbe.permissionGranted,
            apiBridgePresent = bridgeProbe.bridgeClassPresent,
            status = status,
            statusDetail = detail,
            supportedCapabilities = supported,
            lastError = bridgeProbe.error
        )
        _snapshot.value = snap
        appendLog("Status Check", true, detail)
        return snap
    }

    fun requestAuthorization(): Boolean {
        val snap = refreshStatus()
        if (!snap.isInstalled) {
            appendLog("Request Authorization", false, "Shizuku not installed.")
            return false
        }
        if (!snap.apiBridgePresent) {
            appendLog("Request Authorization", false, "Direct Shizuku API client library not bundled in this APK build.")
            return false
        }
        if (!snap.isServiceRunning) {
            appendLog("Request Authorization", false, "Start the Shizuku service before requesting authorization.")
            return false
        }
        val ok = runCatching {
            val clazz = Class.forName(SHIZUKU_API_CLASS)
            val method = clazz.getMethod("requestPermission", Int::class.javaPrimitiveType)
            method.invoke(null, 4201)
            true
        }.getOrElse { ex ->
            appendLog("Request Authorization", false, ex.message ?: "Authorization call failed.")
            false
        }
        if (ok) appendLog("Request Authorization", true, "Dispatched official Shizuku authorization request.")
        refreshStatus()
        return ok
    }

    fun openShizukuApp(): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
            ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            appendLog("Open Shizuku App", true, "Launched Shizuku manager.")
            true
        }.getOrElse {
            appendLog("Open Shizuku App", false, it.message ?: "Unable to launch Shizuku.")
            false
        }
    }

    private fun detectPackage(): Pair<Boolean, String?> {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    SHIZUKU_PACKAGE,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
            true to info.versionName
        }.getOrDefault(false to null)
    }

    private data class BridgeProbe(
        val bridgeClassPresent: Boolean,
        val binderRunning: Boolean,
        val permissionGranted: Boolean,
        val error: String? = null
    )

    private fun probeShizukuApiBinder(): BridgeProbe {
        return runCatching {
            val clazz = Class.forName(SHIZUKU_API_CLASS)
            val pingBinder = clazz.getMethod("pingBinder").invoke(null) as? Boolean ?: false
            val granted = if (pingBinder) {
                val perm = clazz.getMethod("checkSelfPermission").invoke(null) as? Int
                perm == PackageManager.PERMISSION_GRANTED
            } else false
            BridgeProbe(true, pingBinder, granted)
        }.getOrElse { ex ->
            when (ex) {
                is ClassNotFoundException -> BridgeProbe(false, false, false, null)
                else -> BridgeProbe(true, false, false, ex.message)
            }
        }
    }

    private fun appendLog(op: String, ok: Boolean, detail: String) {
        val entry = IntegrationOperationLog(System.currentTimeMillis(), AutomationMode.SHIZUKU, op, ok, detail)
        _logs.value = (listOf(entry) + _logs.value).take(50)
    }
}
