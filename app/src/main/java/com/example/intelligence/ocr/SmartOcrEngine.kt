package com.example.intelligence.ocr

import kotlinx.coroutines.withTimeoutOrNull

enum class OcrMatchMode(val label: String) {
    EXACT("Exact Match"),
    PARTIAL("Partial Match")
}

data class OcrTextCandidate(
    val text: String,
    val confidence: Float,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
    val source: String = "Permitted Content"
) {
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
}

data class OcrSearchConfig(
    val targetText: String,
    val matchMode: OcrMatchMode = OcrMatchMode.PARTIAL,
    val caseSensitive: Boolean = false,
    val minConfidence: Float = 0.6f,
    val timeoutMs: Long = 5_000L,
    val selectedMatchIndex: Int = 0
)

sealed interface OcrSearchOutcome {
    data class Matched(
        val matches: List<OcrTextCandidate>,
        val selected: OcrTextCandidate,
        val elapsedMs: Long
    ) : OcrSearchOutcome

    data class NotFound(
        val scannedCount: Int,
        val elapsedMs: Long,
        val preview: List<OcrTextCandidate>
    ) : OcrSearchOutcome

    data class SecureScreenBlocked(val reason: String) : OcrSearchOutcome
    data class TimedOut(val timeoutMs: Long) : OcrSearchOutcome
    data class Unavailable(val reason: String) : OcrSearchOutcome
}

interface OcrEngine {
    val engineName: String
    val supportsImageOcr: Boolean
    suspend fun scanCandidates(isSecureScreen: Boolean = false): Result<List<OcrTextCandidate>>
}

/**
 * Pure-Kotlin OCR matching & timeout engine.
 * Works cleanly on permitted text nodes or user-provided preview text lists.
 * Never bypasses FLAG_SECURE / protected screens or collects password fields.
 */
object SmartOcrMatcher {

    suspend fun findText(
        config: OcrSearchConfig,
        sourceProvider: suspend () -> Result<List<OcrTextCandidate>>,
        isSecureScreen: Boolean = false,
        clock: () -> Long = { System.currentTimeMillis() }
    ): OcrSearchOutcome {
        if (isSecureScreen) {
            return OcrSearchOutcome.SecureScreenBlocked(
                "Protected / secure screen detected. Smart OCR respects Android security restrictions."
            )
        }
        val query = config.targetText.trim()
        if (query.isEmpty()) {
            return OcrSearchOutcome.Unavailable("Enter target text before running Smart OCR.")
        }

        val start = clock()
        val timedResult = withTimeoutOrNull(config.timeoutMs.coerceIn(250L, 60_000L)) {
            sourceProvider()
        } ?: return OcrSearchOutcome.TimedOut(config.timeoutMs)

        val candidates = timedResult.getOrElse {
            return OcrSearchOutcome.Unavailable(it.message ?: "OCR source is unavailable.")
        }
        val elapsed = (clock() - start).coerceAtLeast(0L)

        val matches = matchCandidates(candidates, config)
        return if (matches.isEmpty()) {
            OcrSearchOutcome.NotFound(
                scannedCount = candidates.size,
                elapsedMs = elapsed,
                preview = candidates.take(12)
            )
        } else {
            val safeIdx = config.selectedMatchIndex.coerceIn(0, matches.lastIndex)
            OcrSearchOutcome.Matched(
                matches = matches,
                selected = matches[safeIdx],
                elapsedMs = elapsed
            )
        }
    }

    fun matchCandidates(
        candidates: List<OcrTextCandidate>,
        config: OcrSearchConfig
    ): List<OcrTextCandidate> {
        val needle = if (config.caseSensitive) config.targetText.trim() else config.targetText.trim().lowercase()
        if (needle.isEmpty()) return emptyList()
        return candidates.filter { cand ->
            if (cand.confidence < config.minConfidence) return@filter false
            val hay = if (config.caseSensitive) cand.text.trim() else cand.text.trim().lowercase()
            when (config.matchMode) {
                OcrMatchMode.EXACT -> hay == needle
                OcrMatchMode.PARTIAL -> hay.contains(needle)
            }
        }
    }
}

/**
 * Default safe OCR adapter. Does NOT silently scrape background apps or read password fields.
 * Reports honestly that ML Kit optical bitmap OCR requires adding the ML Kit Text Recognition SDK.
 */
class PermittedContentOcrEngine(
    private val previewLinesProvider: () -> List<OcrTextCandidate> = { emptyList() }
) : OcrEngine {
    override val engineName: String = "Permitted Text Node OCR (No-MLKit Baseline)"
    override val supportsImageOcr: Boolean = false

    override suspend fun scanCandidates(isSecureScreen: Boolean): Result<List<OcrTextCandidate>> {
        if (isSecureScreen) {
            return Result.failure(SecurityException("Secure screen blocked by Android."))
        }
        return Result.success(previewLinesProvider())
    }
}
