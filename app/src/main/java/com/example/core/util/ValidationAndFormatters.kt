package com.example.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ValidationResult(val isValid: Boolean, val errorMessage: String? = null)

object CoordinateValidator {
    const val DEFAULT_MAX_WIDTH = 1080f
    const val DEFAULT_MAX_HEIGHT = 2460f // Redmi 12 5G FHD+ resolution

    fun validatePoint(
        x: Float,
        y: Float,
        maxWidth: Float = DEFAULT_MAX_WIDTH,
        maxHeight: Float = DEFAULT_MAX_HEIGHT
    ): ValidationResult {
        if (!x.isFinite() || !y.isFinite()) {
            return ValidationResult(false, "Coordinates must be valid numbers.")
        }
        if (x < 0f || y < 0f) {
            return ValidationResult(false, "Coordinates cannot be negative.")
        }
        if (x > maxWidth || y > maxHeight) {
            return ValidationResult(
                false,
                "Coordinates exceed screen bounds (${maxWidth.toInt()} × ${maxHeight.toInt()})."
            )
        }
        return ValidationResult(true)
    }

    fun validateSwipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long,
        maxWidth: Float = DEFAULT_MAX_WIDTH,
        maxHeight: Float = DEFAULT_MAX_HEIGHT
    ): ValidationResult {
        val startCheck = validatePoint(startX, startY, maxWidth, maxHeight)
        if (!startCheck.isValid) return startCheck
        val endCheck = validatePoint(endX, endY, maxWidth, maxHeight)
        if (!endCheck.isValid) return endCheck
        if (startX == endX && startY == endY) {
            return ValidationResult(false, "Swipe start and end coordinates must differ.")
        }
        if (durationMs < 50L || durationMs > 10_000L) {
            return ValidationResult(false, "Swipe duration must be between 50 ms and 10,000 ms.")
        }
        return ValidationResult(true)
    }

    fun clampCoordinate(value: Float, max: Float): Float =
        value.coerceIn(0f, max.coerceAtLeast(1f))
}

object Formatters {
    fun formatDuration(durationMs: Long): String {
        val safe = durationMs.coerceAtLeast(0L)
        val totalSec = safe / 1000L
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0 -> String.format(Locale.US, "%dh %02dm %02ds", hours, mins, secs)
            mins > 0 -> String.format(Locale.US, "%dm %02ds", mins, secs)
            safe < 10_000L && safe % 1000L != 0L -> String.format(Locale.US, "%.1fs", safe / 1000f)
            else -> "${secs}s"
        }
    }

    fun formatTimestamp(epochMs: Long): String {
        if (epochMs <= 0L) return "—"
        val sdf = SimpleDateFormat("dd MMM, HH:mm:ss", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun formatShortDate(epochMs: Long): String {
        if (epochMs <= 0L) return "—"
        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun formatCoords(x: Float, y: Float): String = "(${x.toInt()}, ${y.toInt()})"

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L -> String.format(Locale.US, "%.2f MB", safe / (1024f * 1024f))
            safe >= 1024L -> String.format(Locale.US, "%.1f KB", safe / 1024f)
            else -> "$safe B"
        }
    }
}
