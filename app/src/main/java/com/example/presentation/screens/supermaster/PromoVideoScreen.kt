package com.example.presentation.screens.supermaster

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.model.AppSettings
import com.example.ui.motion.LocalMotionConfig
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class PromoChapter(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val captionEn: String,
    val captionHi: String,
    val accentColor: Color,
    val startSec: Float,
    val endSec: Float
)

object PromoVideoCatalog {
    const val TOTAL_DURATION_SEC = 36f

    val chapters: List<PromoChapter> = listOf(
        PromoChapter(
            "core", "1. Precision Core", "1. सटीक कोर",
            "Offline-first tap, swipe & target automation guarded by Emergency Stop.",
            "आपातकालीन स्टॉप के साथ सुरक्षित ऑफ़लाइन टैप, स्वाइप और टारगेट ऑटोमेशन।",
            Color(0xFF8BA99A), 0f, 6f
        ),
        PromoChapter(
            "studio", "2. Visual Studio", "2. विज़ुअल स्टूडियो",
            "Flow + Fiber cooperative graphs, Proceed triggers & live comet playback.",
            "फ़्लो + फ़ाइबर ग्राफ़, Proceed ट्रिगर और लाइव कॉमेट प्लेबैक।",
            Color(0xFF788FA5), 6f, 12f
        ),
        PromoChapter(
            "intel", "3. Intelligence", "3. स्मार्ट इंटेलिजेंस",
            "Consent-gated AI workflow drafts, ML Kit OCR & 104 expression functions.",
            "सहमति-आधारित AI ड्राफ्ट, ML Kit OCR और 104 एक्सप्रेशन फ़ंक्शन।",
            Color(0xFFC49A62), 12f, 18f
        ),
        PromoChapter(
            "control", "4. Control & Safety", "4. नियंत्रण और सुरक्षा",
            "Multi-workflow queue, Shizuku/Root capability matrix & smart recovery.",
            "मल्टी-वर्कफ़्लो क्यू, Shizuku/Root मैट्रिक्स और स्मार्ट रिकवरी।",
            Color(0xFF8BA99A), 18f, 24f
        ),
        PromoChapter(
            "eco", "5. Ecosystem", "5. इकोसिस्टम",
            "16 block categories, Relay Hub, deep links, Hindi & English offline Help.",
            "16 ब्लॉक कैटेगरी, रिले हब, डीप लिंक, हिंदी और अंग्रेज़ी ऑफ़लाइन गाइड।",
            Color(0xFF788FA5), 24f, 30f
        ),
        PromoChapter(
            "star", "6. Star Plaster", "6. स्टार प्लास्टर",
            "Optional calm-safe cinematic time-freeze mode & 10 tactile UI transitions.",
            "वैकल्पिक शांत सिनेमैटिक टाइम-फ़्रीज़ मोड और 10 उच्च-गुणवत्ता UI ट्रांज़िशन।",
            Color(0xFFA5B4FC), 30f, 36f
        )
    )

    fun chapterAt(sec: Float): PromoChapter =
        chapters.firstOrNull { sec in it.startSec..it.endSec } ?: chapters.last()
}

/**
 * Offline 36-second Flow Cinema Promo Trailer rendered directly via Compose Canvas chapters.
 * Starts muted by default, supports play/pause, scrub, Hindi+English captions, fullscreen,
 * Calm/Reduce-Motion static storyboard mode, SKIP, and share sheet export.
 */
@Composable
fun PromoVideoScreen(
    settings: AppSettings,
    onMarkSeen: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        onMarkSeen()
        onBack()
    }
    val context = LocalContext.current
    val motion = LocalMotionConfig.current
    val isHindi = settings.language.code == "hi"

    var isPlaying by remember { mutableStateOf(motion.animate) }
    var positionSec by remember { mutableFloatStateOf(0f) }
    var muted by remember { mutableStateOf(true) } // Sound OFF by default
    var showCaptions by remember { mutableStateOf(true) }
    var fullscreen by remember { mutableStateOf(false) }

    val chapter = PromoVideoCatalog.chapterAt(positionSec)
    val localProgress = ((positionSec - chapter.startSec) / (chapter.endSec - chapter.startSec)).coerceIn(0f, 1f)

    LaunchedEffect(isPlaying, motion.animate) {
        if (!motion.animate) {
            isPlaying = false
            return@LaunchedEffect
        }
        while (isPlaying) {
            delay(50)
            positionSec += 0.05f
            if (positionSec >= PromoVideoCatalog.TOTAL_DURATION_SEC) {
                positionSec = PromoVideoCatalog.TOTAL_DURATION_SEC
                isPlaying = false
                onMarkSeen()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF14171A))
            .testTag("promo_video_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (fullscreen) 8.dp else 16.dp)
                .widthIn(max = 780.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!fullscreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onMarkSeen(); onBack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFFD8DCE1))
                        }
                        Column {
                            Text(
                                "MASTER AUTOMATION",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFD8DCE1),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isHindi) "ऑफ़लाइन प्रोडक्ट ट्रेलर (36 सेकंड)" else "Offline Flow Cinema Trailer (36s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF858D96)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onMarkSeen(); onBack() },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("promo_skip_button"),
                        border = BorderStroke(1.dp, Color(0xFF373D44))
                    ) {
                        Text(if (isHindi) "छोड़ें" else "SKIP", color = Color(0xFFD8DCE1))
                    }
                }
            }

            // Cinema Viewport
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable { if (motion.animate) isPlaying = !isPlaying },
                shape = RoundedCornerShape(if (fullscreen) 8.dp else 20.dp),
                color = Color(0xFF1A1E23),
                border = BorderStroke(1.dp, chapter.accentColor.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height * 0.42f
                        val minR = size.minDimension * 0.28f

                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(chapter.accentColor.copy(alpha = 0.16f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = size.minDimension * 0.65f
                            )
                        )

                        // Chapter orbit rings
                        drawCircle(
                            color = chapter.accentColor.copy(alpha = 0.28f),
                            radius = minR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5f)
                        )
                        drawArc(
                            color = chapter.accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * localProgress,
                            useCenter = false,
                            topLeft = Offset(cx - minR, cy - minR),
                            size = androidx.compose.ui.geometry.Size(minR * 2, minR * 2),
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )

                        // Traveling fiber comet dots
                        val count = 6
                        for (i in 0 until count) {
                            val angle = ((i * 60f) + localProgress * 360f) * PI / 180.0
                            val px = cx + cos(angle).toFloat() * minR
                            val py = cy + sin(angle).toFloat() * minR
                            drawCircle(
                                color = if (i == 0) Color(0xFFE8ECF0) else chapter.accentColor.copy(alpha = 0.7f),
                                radius = if (i == 0) 9f else 5f,
                                center = Offset(px, py)
                            )
                        }
                    }

                    // Chapter Headline + Caption Overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color(0xCC14171A))
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!motion.animate) {
                            Text(
                                text = if (isHindi) "शांत मोड: स्थिर स्टोरीबोर्ड" else "CALM MODE: STATIC STORYBOARD",
                                style = MaterialTheme.typography.labelSmall,
                                color = chapter.accentColor
                            )
                        }
                        Text(
                            text = if (isHindi) chapter.titleHi else chapter.titleEn,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFFE8ECF0),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        if (showCaptions) {
                            Text(
                                text = if (isHindi) chapter.captionHi else chapter.captionEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFB7BDC4),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Chapter jump pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PromoVideoCatalog.chapters.forEachIndexed { idx, ch ->
                    val active = ch.id == chapter.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clickable { positionSec = ch.startSec }
                            .padding(vertical = 18.dp)
                            .background(
                                color = if (active) ch.accentColor else Color(0xFF2C3137),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .testTag("promo_chapter_${idx + 1}")
                    )
                }
            }

            // Scrub bar
            Column {
                Slider(
                    value = positionSec,
                    onValueChange = { positionSec = it },
                    valueRange = 0f..PromoVideoCatalog.TOTAL_DURATION_SEC
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${positionSec.toInt()}s / ${PromoVideoCatalog.TOTAL_DURATION_SEC.toInt()}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF858D96)
                    )
                    Text(
                        if (muted) (if (isHindi) "ध्वनि बंद (डिफ़ॉल्ट)" else "Muted (Default)") else "Audio On (Visual)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF858D96)
                    )
                }
            }

            // Controls bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        onClick = {
                            if (positionSec >= PromoVideoCatalog.TOTAL_DURATION_SEC) positionSec = 0f
                            isPlaying = !isPlaying
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("promo_play_pause")
                    ) {
                        Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (isPlaying) (if (isHindi) "रोकें" else "Pause") else (if (isHindi) "चलाएँ" else "Play"))
                    }
                    IconButton(onClick = { muted = !muted }) {
                        Icon(
                            if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Toggle mute",
                            tint = Color(0xFFD8DCE1)
                        )
                    }
                    IconButton(onClick = { showCaptions = !showCaptions }) {
                        Icon(
                            Icons.Filled.ClosedCaption,
                            contentDescription = "Toggle captions",
                            tint = if (showCaptions) chapter.accentColor else Color(0xFF858D96)
                        )
                    }
                }
                Row {
                    IconButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "MASTER AUTOMATION — ${chapter.titleEn}: ${chapter.captionEn}"
                            )
                        }
                        context.startActivity(Intent.createChooser(share, "Share chapter"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share trailer note", tint = Color(0xFFD8DCE1))
                    }
                    IconButton(onClick = { fullscreen = !fullscreen }) {
                        Icon(
                            if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = "Toggle fullscreen",
                            tint = Color(0xFFD8DCE1)
                        )
                    }
                }
            }
        }
    }
}
