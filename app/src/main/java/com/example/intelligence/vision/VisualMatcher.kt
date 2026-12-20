package com.example.intelligence.vision

import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

data class GrayscaleImage(
    val width: Int,
    val height: Int,
    val pixels: IntArray
) {
    init {
        require(width > 0 && height > 0 && pixels.size == width * height) {
            "Invalid grayscale image buffer."
        }
    }

    /**
     * Integer-factor downscale for fast, low-memory template matching.
     */
    fun downscale(factor: Int): GrayscaleImage {
        val f = factor.coerceAtLeast(1)
        if (f == 1 || width < f * 2 || height < f * 2) return this
        val nw = width / f
        val nh = height / f
        val out = IntArray(nw * nh)
        for (y in 0 until nh) {
            val sy = y * f
            for (x in 0 until nw) {
                val sx = x * f
                var sum = 0
                for (dy in 0 until f) {
                    val row = (sy + dy) * width
                    for (dx in 0 until f) {
                        sum += pixels[row + sx + dx]
                    }
                }
                out[y * nw + x] = sum / (f * f)
            }
        }
        return GrayscaleImage(nw, nh, out)
    }
}

data class VisualMatch(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val score: Float
) {
    val centerX: Int get() = x + width / 2
    val centerY: Int get() = y + height / 2
}

data class VisualMatchConfig(
    val threshold: Float = 0.80f,
    val maxMatches: Int = 5,
    val downsampleFactor: Int = 2,
    val stride: Int = 2,
    val timeoutMs: Long = 3_000L,
    val requireManualConfirmation: Boolean = true
)

sealed interface VisualMatchOutcome {
    data class Matched(
        val matches: List<VisualMatch>,
        val elapsedMs: Long,
        val requiresConfirmation: Boolean
    ) : VisualMatchOutcome

    data class NotFound(val bestScore: Float, val elapsedMs: Long) : VisualMatchOutcome
    data class SecureScreenBlocked(val reason: String) : VisualMatchOutcome
    data class TimedOut(val elapsedMs: Long) : VisualMatchOutcome
    data class InvalidInput(val reason: String) : VisualMatchOutcome
}

/**
 * Pure-Kotlin Normalized Cross-Correlation (NCC) visual template matcher.
 * Runs fully offline on downscaled grayscale buffers with non-maximum suppression.
 * Never bypasses protected screens or captures screens without explicit user authorization.
 */
object VisualMatcher {

    fun rgbToGrayscale(argb: IntArray, width: Int, height: Int): GrayscaleImage {
        val gray = IntArray(width * height)
        for (i in argb.indices) {
            val c = argb[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            gray[i] = (r * 299 + g * 587 + b * 114) / 1000
        }
        return GrayscaleImage(width, height, gray)
    }

    fun findTemplate(
        scene: GrayscaleImage,
        template: GrayscaleImage,
        config: VisualMatchConfig = VisualMatchConfig(),
        isSecureScreen: Boolean = false,
        clock: () -> Long = { System.currentTimeMillis() }
    ): VisualMatchOutcome {
        if (isSecureScreen) {
            return VisualMatchOutcome.SecureScreenBlocked(
                "Protected screen detected. Visual recognition cannot inspect secure windows."
            )
        }
        if (template.width > scene.width || template.height > scene.height) {
            return VisualMatchOutcome.InvalidInput("Reference image is larger than the target scene.")
        }
        val start = clock()
        val factor = config.downsampleFactor.coerceIn(1, 4)
        val dsScene = scene.downscale(factor)
        val dsTpl = template.downscale(factor)
        if (dsTpl.width > dsScene.width || dsTpl.height > dsScene.height || dsTpl.width < 2 || dsTpl.height < 2) {
            return findTemplateInternal(scene, template, factor = 1, config = config, start = start, clock = clock)
        }
        return findTemplateInternal(dsScene, dsTpl, factor = factor, config = config, start = start, clock = clock)
    }

    private fun findTemplateInternal(
        scene: GrayscaleImage,
        tpl: GrayscaleImage,
        factor: Int,
        config: VisualMatchConfig,
        start: Long,
        clock: () -> Long
    ): VisualMatchOutcome {
        val n = tpl.pixels.size
        var tplSum = 0.0
        for (v in tpl.pixels) tplSum += v
        val tplMean = tplSum / n
        var tplVar = 0.0
        for (v in tpl.pixels) {
            val d = v - tplMean
            tplVar += d * d
        }
        val tplStd = sqrt(tplVar)
        val isFlatTemplate = tplStd < 1e-4

        val stride = config.stride.coerceAtLeast(1)
        val rawMatches = mutableListOf<VisualMatch>()
        var bestScore = 0f

        var y = 0
        while (y <= scene.height - tpl.height) {
            if (clock() - start > config.timeoutMs) {
                return VisualMatchOutcome.TimedOut(clock() - start)
            }
            var x = 0
            while (x <= scene.width - tpl.width) {
                val score = if (isFlatTemplate) {
                    computeFlatSimilarity(scene, tpl, x, y)
                } else {
                    computeNcc(scene, tpl, x, y, tplMean, tplStd)
                }
                if (score > bestScore) bestScore = score
                if (score >= config.threshold) {
                    rawMatches.add(
                        VisualMatch(
                            x = x * factor,
                            y = y * factor,
                            width = tpl.width * factor,
                            height = tpl.height * factor,
                            score = score.coerceIn(0f, 1f)
                        )
                    )
                }
                x += stride
            }
            y += stride
        }

        val elapsed = (clock() - start).coerceAtLeast(0L)
        if (rawMatches.isEmpty()) {
            return VisualMatchOutcome.NotFound(bestScore = bestScore, elapsedMs = elapsed)
        }

        val suppressed = nonMaxSuppression(rawMatches, config.maxMatches.coerceIn(1, 20))
        return VisualMatchOutcome.Matched(
            matches = suppressed,
            elapsedMs = elapsed,
            requiresConfirmation = config.requireManualConfirmation
        )
    }

    private fun computeNcc(
        scene: GrayscaleImage,
        tpl: GrayscaleImage,
        ox: Int,
        oy: Int,
        tplMean: Double,
        tplStd: Double
    ): Float {
        val tw = tpl.width
        val th = tpl.height
        val sw = scene.width
        val n = tw * th

        var sSum = 0.0
        for (ty in 0 until th) {
            val sRow = (oy + ty) * sw + ox
            for (tx in 0 until tw) {
                sSum += scene.pixels[sRow + tx]
            }
        }
        val sMean = sSum / n

        var num = 0.0
        var sVar = 0.0
        for (ty in 0 until th) {
            val sRow = (oy + ty) * sw + ox
            val tRow = ty * tw
            for (tx in 0 until tw) {
                val sd = scene.pixels[sRow + tx] - sMean
                val td = tpl.pixels[tRow + tx] - tplMean
                num += sd * td
                sVar += sd * sd
            }
        }
        val denom = sqrt(sVar) * tplStd
        if (denom < 1e-4) return 0f
        return (num / denom).toFloat()
    }

    private fun computeFlatSimilarity(scene: GrayscaleImage, tpl: GrayscaleImage, ox: Int, oy: Int): Float {
        var diffSum = 0.0
        val tw = tpl.width
        val th = tpl.height
        val sw = scene.width
        for (ty in 0 until th) {
            val sRow = (oy + ty) * sw + ox
            val tRow = ty * tw
            for (tx in 0 until tw) {
                diffSum += abs(scene.pixels[sRow + tx] - tpl.pixels[tRow + tx])
            }
        }
        val mad = diffSum / (tw * th * 255.0)
        return (1.0 - mad).toFloat()
    }

    private fun nonMaxSuppression(matches: List<VisualMatch>, maxCount: Int): List<VisualMatch> {
        val sorted = matches.sortedByDescending { it.score }
        val kept = mutableListOf<VisualMatch>()
        for (cand in sorted) {
            if (kept.size >= maxCount) break
            val overlaps = kept.any { existing ->
                val ix = min(existing.x + existing.width, cand.x + cand.width) - maxOf(existing.x, cand.x)
                val iy = min(existing.y + existing.height, cand.y + cand.height) - maxOf(existing.y, cand.y)
                ix > 0 && iy > 0 && (ix * iy) > 0.3f * (existing.width * existing.height)
            }
            if (!overlaps) kept.add(cand)
        }
        return kept
    }
}
