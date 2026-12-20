package com.example.permissions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Safe Android settings launchers with fallback handling for OEM ROMs (including HyperOS / MIUI).
 */
object PermissionIntents {

    fun openAccessibilitySettings(context: Context): Boolean =
        launchSafe(
            context,
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )

    fun openOverlaySettings(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        return launchSafe(
            context,
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkgUri),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
        )
    }

    fun openNotificationSettings(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        val primary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
        }
        return launchSafe(context, primary, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        return launchSafe(
            context,
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri)
        )
    }

    fun openAppDetails(context: Context): Boolean {
        val pkgUri = Uri.parse("package:${context.packageName}")
        return launchSafe(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri))
    }

    private fun launchSafe(context: Context, vararg candidates: Intent): Boolean {
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolved = intent.resolveActivity(context.packageManager)
            if (resolved != null) {
                val ok = runCatching { context.startActivity(intent) }.isSuccess
                if (ok) return true
            }
        }
        return false
    }
}
