package com.example.permissions

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.automation.AnamolAccessibilityService
import com.example.domain.model.PermissionSnapshot

class PermissionMonitor(private val context: Context) {

    fun snapshot(): PermissionSnapshot {
        val (width, height, dpi) = readScreenMetrics()
        return PermissionSnapshot(
            isAccessibilityEnabledInSettings = isAccessibilityEnabledInSettings(),
            isAccessibilityServiceConnected = AnamolAccessibilityService.isConnected.value,
            isOverlayPermissionGranted = Settings.canDrawOverlays(context),
            isNotificationPermissionGranted = isNotificationsGranted(),
            isForegroundServiceReady = true,
            isBatteryOptimizationIgnored = isIgnoringBatteryOptimizations(),
            screenWidthPx = width,
            screenHeightPx = height,
            screenDensityDpi = dpi
        )
    }

    fun isAccessibilityEnabledInSettings(): Boolean {
        val expectedComponent = ComponentName(context, AnamolAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':').any { entry ->
            ComponentName.unflattenFromString(entry)?.equals(expectedComponent) == true
        }
    }

    fun isNotificationsGranted(): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun readScreenMetrics(): Triple<Int, Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: return Triple(1080, 2460, 420)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            val dpi = context.resources.displayMetrics.densityDpi
            Triple(bounds.width().coerceAtLeast(320), bounds.height().coerceAtLeast(480), dpi)
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            Triple(dm.widthPixels.coerceAtLeast(320), dm.heightPixels.coerceAtLeast(480), dm.densityDpi)
        }
    }
}
