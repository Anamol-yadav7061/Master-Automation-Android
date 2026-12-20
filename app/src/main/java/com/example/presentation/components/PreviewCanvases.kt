package com.example.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ClickPoint
import com.example.domain.model.SwipeSegment
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive miniature screen preview showing configured click points.
 * Tapping anywhere adds or updates a coordinate scaled to the real device resolution.
 */
@Composable
fun CoordinatePreviewCanvas(
    points: List<ClickPoint>,
    screenWidth: Float,
    screenHeight: Float,
    activeIndex: Int,
    onTapAddPoint: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val accent = MaterialTheme.colorScheme.primary
    val highlight = MaterialTheme.colorScheme.tertiary
    val pathColor = MaterialTheme.colorScheme.secondary
    val bgColor = MaterialTheme.colorScheme.background

    val safeW = screenWidth.coerceAtLeast(320f)
    val safeH = screenHeight.coerceAtLeast(480f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(safeW, safeH) {
                        detectTapGestures { tapOffset ->
                            val scaledX = (tapOffset.x / size.width.coerceAtLeast(1)) * safeW
                            val scaledY = (tapOffset.y / size.height.coerceAtLeast(1)) * safeH
                            onTapAddPoint(scaledX, scaledY)
                        }
                    }
            ) {
                // Subtle calibration grid
                for (i in 1..3) {
                    val x = size.width * (i / 4f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    val y = size.height * (i / 4f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                // Connecting sequence path
                if (points.size > 1) {
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    val seqPath = Path()
                    points.forEachIndexed { idx, p ->
                        val px = (p.x / safeW).coerceIn(0f, 1f) * size.width
                        val py = (p.y / safeH).coerceIn(0f, 1f) * size.height
                        if (idx == 0) seqPath.moveTo(px, py) else seqPath.lineTo(px, py)
                    }
                    drawPath(
                        path = seqPath,
                        color = pathColor.copy(alpha = 0.7f),
                        style = Stroke(width = 3f, pathEffect = dash)
                    )
                }

                // Target reticles
                points.forEachIndexed { idx, p ->
                    val px = (p.x / safeW).coerceIn(0f, 1f) * size.width
                    val py = (p.y / safeH).coerceIn(0f, 1f) * size.height
                    val markerColor = if (idx == activeIndex) highlight else accent
                    drawCircle(color = markerColor.copy(alpha = 0.2f), radius = 24f, center = Offset(px, py))
                    drawCircle(color = markerColor, radius = 14f, center = Offset(px, py), style = Stroke(width = 3f))
                    drawCircle(color = markerColor, radius = 5f, center = Offset(px, py))
                }
            }

            Text(
                text = "Tap canvas to add point • ${safeW.toInt()}×${safeH.toInt()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .background(bgColor.copy(alpha = 0.85f), shape = MaterialTheme.shapes.extraSmall)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

/**
 * Visual swipe-path preview canvas drawing start point, animated direction path, and arrowhead.
 */
@Composable
fun SwipePathPreviewCanvas(
    segments: List<SwipeSegment>,
    screenWidth: Float,
    screenHeight: Float,
    activeIndex: Int,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val startColor = MaterialTheme.colorScheme.primary
    val endColor = MaterialTheme.colorScheme.tertiary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val bgColor = MaterialTheme.colorScheme.background

    val safeW = screenWidth.coerceAtLeast(320f)
    val safeH = screenHeight.coerceAtLeast(480f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(210.dp),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (i in 1..3) {
                    val x = size.width * (i / 4f)
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    val y = size.height * (i / 4f)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                segments.forEachIndexed { idx, seg ->
                    val sx = (seg.startX / safeW).coerceIn(0f, 1f) * size.width
                    val sy = (seg.startY / safeH).coerceIn(0f, 1f) * size.height
                    val ex = (seg.endX / safeW).coerceIn(0f, 1f) * size.width
                    val ey = (seg.endY / safeH).coerceIn(0f, 1f) * size.height
                    val lineColor = if (idx == activeIndex) endColor else startColor

                    // Swipe trajectory
                    drawLine(
                        color = lineColor,
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = 6f,
                        cap = StrokeCap.Round
                    )

                    // Arrowhead
                    val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                    val arrowLen = 20f
                    val a1 = Offset(
                        (ex - arrowLen * cos(angle - 0.5)).toFloat(),
                        (ey - arrowLen * sin(angle - 0.5)).toFloat()
                    )
                    val a2 = Offset(
                        (ex - arrowLen * cos(angle + 0.5)).toFloat(),
                        (ey - arrowLen * sin(angle + 0.5)).toFloat()
                    )
                    drawLine(lineColor, Offset(ex, ey), a1, strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(lineColor, Offset(ex, ey), a2, strokeWidth = 5f, cap = StrokeCap.Round)

                    // Start and end markers
                    drawCircle(color = startColor.copy(alpha = 0.25f), radius = 16f, center = Offset(sx, sy))
                    drawCircle(color = startColor, radius = 7f, center = Offset(sx, sy))
                    drawCircle(color = endColor, radius = 6f, center = Offset(ex, ey), style = Stroke(width = 3f))
                }

                if (segments.isEmpty()) {
                    drawCircle(color = secondaryColor, radius = 8f, center = Offset(size.width / 2f, size.height / 2f))
                }
            }

            Text(
                text = "${segments.size} segment(s) • Start ●  End ○",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .background(bgColor.copy(alpha = 0.85f), shape = MaterialTheme.shapes.extraSmall)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
