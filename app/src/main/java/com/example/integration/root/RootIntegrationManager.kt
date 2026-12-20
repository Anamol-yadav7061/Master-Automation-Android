package com.example.integration.root

import com.example.domain.future.RootIntegrationContract
import com.example.integration.AutomationMode
import com.example.integration.IntegrationOperationLog
import com.example.integration.IntegrationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

data class RootSnapshot(
    val isSuBinaryDetected: Boolean = false,
    val detectedSuPath: String? = null,
    val isRootEnabledByUser: Boolean = false,
    val isAuthorized: Boolean = false,
    val status: IntegrationStatus = IntegrationStatus.UNSUPPORTED,
    val statusDetail: String = "No root binary detected on this device.",
    val supportedOperations: List<String> = emptyList(),
    val lastError: String? = null
)

/**
 * Independent Root integration module implementing Phase 1's RootIntegrationContract.
 * Strictly least-privilege: never runs silent privileged commands or bypasses Android security.
 * Requests superuser authorization ONLY when explicitly triggered by the user.
 */
class RootIntegrationManager : RootIntegrationContract {

    companion object {
        private val KNOWN_SU_PATHS = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/system/sd/xbin/su",
            "/data/local/su",
            "/data/local/bin/su",
            "/data/local/xbin/su"
        )
    }

    private val _snapshot = MutableStateFlow(RootSnapshot())
    val snapshot: StateFlow<RootSnapshot> = _snapshot.asStateFlow()

    private val _logs = MutableStateFlow<List<IntegrationOperationLog>>(emptyList())
    val logs: StateFlow<List<IntegrationOperationLog>> = _logs.asStateFlow()

    override val isRootDetected: Boolean
        get() = _snapshot.value.isSuBinaryDetected

    override suspend fun probeCapability(): Boolean = withContext(Dispatchers.IO) {
        detectBinary()
        _snapshot.value.isSuBinaryDetected
    }

    fun detectBinary(): RootSnapshot {
        val foundPath = KNOWN_SU_PATHS.firstOrNull { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        val curr = _snapshot.value
        val detected = foundPath != null
        val status = when {
            !detected -> IntegrationStatus.UNSUPPORTED
            !curr.isRootEnabledByUser -> IntegrationStatus.RESTRICTED
            !curr.isAuthorized -> IntegrationStatus.AUTHORIZATION_REQUIRED
            else -> IntegrationStatus.AVAILABLE
        }
        val detail = when (status) {
            IntegrationStatus.UNSUPPORTED -> "Standard non-rooted device detected. Standard Mode remains fully available."
            IntegrationStatus.RESTRICTED -> "Root binary found at $foundPath. Root Mode is currently disabled."
            IntegrationStatus.AUTHORIZATION_REQUIRED -> "Root binary found ($foundPath). Explicit superuser authorization required."
            IntegrationStatus.AVAILABLE -> "Root Mode authorized and ready for explicit user-approved operations."
            else -> curr.statusDetail
        }
        val snap = curr.copy(
            isSuBinaryDetected = detected,
            detectedSuPath = foundPath,
            status = status,
            statusDetail = detail,
            supportedOperations = if (detected && curr.isAuthorized) {
                listOf("Explicit diagnostic `id` verification", "Authorized capability probe logging")
            } else emptyList()
        )
        _snapshot.value = snap
        appendLog("Binary Scan", true, detail)
        return snap
    }

    fun setRootModeEnabled(enabled: Boolean) {
        if (!enabled) {
            _snapshot.value = _snapshot.value.copy(
                isRootEnabledByUser = false,
                isAuthorized = false,
                supportedOperations = emptyList()
            )
            appendLog("Root Mode Disabled", true, "User disabled Root Mode and cleared session authorization.")
        } else {
            _snapshot.value = _snapshot.value.copy(isRootEnabledByUser = true)
            appendLog("Root Mode Enabled", true, "Root Mode enabled. Tap Request Authorization to verify superuser grant.")
        }
        detectBinary()
    }

    /**
     * Explicitly requests superuser authorization via a minimal read-only `su -c id` check.
     * Never called automatically in the background.
     */
    suspend fun requestUserAuthorizedCheck(): Boolean = withContext(Dispatchers.IO) {
        val current = detectBinary()
        if (!current.isSuBinaryDetected) {
            appendLog("Request Authorization", false, "No su binary detected on device.")
            return@withContext false
        }
        if (!current.isRootEnabledByUser) {
            appendLog("Request Authorization", false, "Enable Root Mode toggle first.")
            return@withContext false
        }

        val result = runCatching {
            val process = ProcessBuilder(current.detectedSuPath ?: "su", "-c", "id").start()
            val output = process.inputStream.bufferedReader().readText().trim()
            val exitCode = process.waitFor()
            exitCode to output
        }

        return@withContext result.fold(
            onSuccess = { (exitCode, output) ->
                val granted = exitCode == 0 && output.contains("uid=0")
                _snapshot.value = _snapshot.value.copy(
                    isAuthorized = granted,
                    status = if (granted) IntegrationStatus.AVAILABLE else IntegrationStatus.AUTHORIZATION_REQUIRED,
                    statusDetail = if (granted) "Superuser check succeeded ($output)."
                    else "Superuser request denied or cancelled (exit $exitCode).",
                    lastError = if (granted) null else "Denied (exit $exitCode)",
                    supportedOperations = if (granted) {
                        listOf("Explicit diagnostic `id` verification", "Authorized capability probe logging")
                    } else emptyList()
                )
                appendLog("Superuser Check", granted, if (granted) output else "Exit code $exitCode")
                granted
            },
            onFailure = { ex ->
                _snapshot.value = _snapshot.value.copy(
                    isAuthorized = false,
                    status = IntegrationStatus.ERROR,
                    statusDetail = "Root check failed: ${ex.message ?: "unknown error"}",
                    lastError = ex.message
                )
                appendLog("Superuser Check", false, ex.message ?: "Process error")
                false
            }
        )
    }

    fun revokeSessionAuthorization() {
        _snapshot.value = _snapshot.value.copy(
            isAuthorized = false,
            supportedOperations = emptyList()
        )
        detectBinary()
        appendLog("Revoke Authorization", true, "Cleared in-app Root authorization state.")
    }

    private fun appendLog(op: String, ok: Boolean, detail: String) {
        val entry = IntegrationOperationLog(System.currentTimeMillis(), AutomationMode.ROOT, op, ok, detail)
        _logs.value = (listOf(entry) + _logs.value).take(50)
    }
}
