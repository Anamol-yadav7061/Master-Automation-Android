package com.example.core.util

import com.example.domain.model.ClickPoint
import com.example.domain.model.SwipeSegment

/**
 * Pure-Kotlin, zero-dependency lossless codec for storing click points and swipe
 * segments locally in Room without relying on external JSON reflection libraries.
 */
object PointCodec {
    private const val RECORD_SEP = ";"
    private const val FIELD_SEP = "|"

    fun encodeClickPoints(points: List<ClickPoint>): String {
        if (points.isEmpty()) return ""
        return points.joinToString(RECORD_SEP) { p ->
            val safeLabel = sanitize(p.label)
            listOf(
                p.id.toString(),
                p.x.toString(),
                p.y.toString(),
                p.delayAfterMs.toString(),
                p.holdDurationMs.toString(),
                safeLabel
            ).joinToString(FIELD_SEP)
        }
    }

    fun decodeClickPoints(raw: String): List<ClickPoint> {
        if (raw.isBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { entry ->
            val parts = entry.split(FIELD_SEP)
            if (parts.size < 6) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val x = parts[1].toFloatOrNull() ?: return@mapNotNull null
            val y = parts[2].toFloatOrNull() ?: return@mapNotNull null
            val delay = parts[3].toLongOrNull() ?: 250L
            val hold = parts[4].toLongOrNull() ?: 50L
            val label = desanitize(parts[5])
            ClickPoint(
                id = id,
                x = x,
                y = y,
                delayAfterMs = delay.coerceAtLeast(0L),
                holdDurationMs = hold.coerceAtLeast(10L),
                label = label
            )
        }
    }

    fun encodeSwipeSegments(segments: List<SwipeSegment>): String {
        if (segments.isEmpty()) return ""
        return segments.joinToString(RECORD_SEP) { s ->
            val safeLabel = sanitize(s.label)
            listOf(
                s.id.toString(),
                s.startX.toString(),
                s.startY.toString(),
                s.endX.toString(),
                s.endY.toString(),
                s.durationMs.toString(),
                s.delayAfterMs.toString(),
                safeLabel
            ).joinToString(FIELD_SEP)
        }
    }

    fun decodeSwipeSegments(raw: String): List<SwipeSegment> {
        if (raw.isBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { entry ->
            val parts = entry.split(FIELD_SEP)
            if (parts.size < 8) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val sx = parts[1].toFloatOrNull() ?: return@mapNotNull null
            val sy = parts[2].toFloatOrNull() ?: return@mapNotNull null
            val ex = parts[3].toFloatOrNull() ?: return@mapNotNull null
            val ey = parts[4].toFloatOrNull() ?: return@mapNotNull null
            val dur = parts[5].toLongOrNull() ?: 350L
            val delay = parts[6].toLongOrNull() ?: 400L
            val label = desanitize(parts[7])
            SwipeSegment(
                id = id,
                startX = sx,
                startY = sy,
                endX = ex,
                endY = ey,
                durationMs = dur.coerceAtLeast(50L),
                delayAfterMs = delay.coerceAtLeast(0L),
                label = label
            )
        }
    }

    private fun sanitize(value: String): String =
        value.replace("%", "%25").replace(FIELD_SEP, "%7C").replace(RECORD_SEP, "%3B")

    private fun desanitize(value: String): String =
        value.replace("%3B", RECORD_SEP).replace("%7C", FIELD_SEP).replace("%25", "%")
}
