package com.example.presentation.screens.supermaster

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AppSettings
import com.example.ui.motion.LocalMotionConfig
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Star Plaster — optional account-only movie-inspired time-freeze cinematic mode.
 * Strict rules honored:
 * - Gated only behind optional local-offline device profile (never blocks core automation or Emergency Stop).
 * - Calm Mode / MotionMode.OFF renders a static poster with instant SKIP.
 * - Zero flashes >3Hz (smooth radial burst + plaster-dust shards + title card + countdown ring).
 */
@Composable
fun StarPlasterScreen(
    settings: AppSettings,
    onEnableLocalAccount: (String) -> Unit,
    onEmergencyStop: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val motion = LocalMotionConfig.current
    var profileInput by remember { mutableStateOf(settings.localAccountName.ifBlank { "Creator" }) }
    var replayKey by remember { mutableStateOf(0) }
    val timeline = remember { Animatable(if (!motion.animate) 0.72f else 0f) }

    LaunchedEffect(settings.localAccountEnabled, replayKey, motion.animate) {
        if (!settings.localAccountEnabled) return@LaunchedEffect
        if (!motion.animate) {
            timeline.snapTo(0.72f)
        } else {
            timeline.snapTo(0f)
            timeline.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 5200, easing = LinearEasing)
            )
        }
    }

    val isHindi = settings.language.code == "hi"
    val t = timeline.value
    val shardSpread = (t / 0.55f).coerceIn(0f, 1f)
    val titleAlpha = ((t - 0.25f) / 0.30f).coerceIn(0f, 1f)
    val slowZoom = if (motion.animate) 1f + (t * 0.08f) else 1f
    val desatAlpha = if (t < 0.75f) 0.85f else 0.85f - ((t - 0.75f) / 0.25f) * 0.35f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF282E36), Color(0xFF121417))
                )
            )
            .testTag("star_plaster_screen")
    ) {
        // Animated plaster shards & radial burst canvas (skipped to static poster in Calm Mode)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = slowZoom
                    scaleY = slowZoom
                }
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = size.minDimension * 0.62f

            // Subtle desaturation vignette
            drawCircle(
                color = Color(0xFF8BA99A).copy(alpha = 0.09f * desatAlpha),
                radius = maxR * (0.35f + shardSpread * 0.65f),
                center = Offset(cx, cy)
            )

            // Geometric radial rings (calm, zero strobe)
            for (rIdx in 1..3) {
                drawCircle(
                    color = Color(0xFFA5B4FC).copy(alpha = (0.22f - rIdx * 0.05f) * shardSpread),
                    radius = maxR * (0.22f * rIdx) * (0.6f + shardSpread * 0.4f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5f)
                )
            }

            // 24 plaster-dust geometric shards radiating smoothly from center
            for (i in 0 until 24) {
                val angleDeg = i * 15.0 + (if (motion.cinematic) t * 18.0 else 0.0)
                val rad = angleDeg * PI / 180.0
                val distBase = (i % 4 + 1) * 0.20f
                val dist = maxR * distBase * FastOutSlowInEasing.transform(shardSpread)
                val px = cx + cos(rad).toFloat() * dist
                val py = cy + sin(rad).toFloat() * dist
                val shardSize = if (i % 3 == 0) 6.5f else 3.5f
                val shardColor = when (i % 3) {
                    0 -> Color(0xFFDCE1E7)
                    1 -> Color(0xFF8BA99A)
                    else -> Color(0xFFC49A62)
                }
                drawCircle(
                    color = shardColor.copy(alpha = (0.75f * (1f - t * 0.2f)).coerceIn(0f, 1f)),
                    radius = shardSize,
                    center = Offset(px, py)
                )
            }

            // Countdown arc ring around assembled title
            if (settings.localAccountEnabled) {
                drawArc(
                    color = Color(0xFF373D44),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(cx - 125f, cy - 125f),
                    size = androidx.compose.ui.geometry.Size(250f, 250f),
                    style = Stroke(width = 4f)
                )
                drawArc(
                    color = Color(0xFF8BA99A),
                    startAngle = -90f,
                    sweepAngle = 360f * (1f - t),
                    useCenter = false,
                    topLeft = Offset(cx - 125f, cy - 125f),
                    size = androidx.compose.ui.geometry.Size(250f, 250f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
        }

        // Top Bar: Back + Skip + Emergency Stop always reachable
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("star_plaster_back")) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFFD8DCE1)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("star_plaster_skip"),
                    border = BorderStroke(1.dp, Color(0xFF4A525C))
                ) {
                    Text(if (isHindi) "छोड़ें" else "SKIP", color = Color(0xFFD8DCE1))
                }
                Button(
                    onClick = onEmergencyStop,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("star_plaster_emergency_stop"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("STOP")
                }
            }
        }

        if (!settings.localAccountEnabled) {
            // Optional local-offline profile gate (never blocks core automation)
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 460.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = if (isHindi) "लोकल प्रोफ़ाइल आवश्यक" else "Local Profile Required",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isHindi)
                            "स्टार प्लास्टर एक वैकल्पिक ऑफ़लाइन सिनेमैटिक टाइम-फ़्रीज़ मोड है। इसे शुरू करने के लिए एक लोकल प्रोफ़ाइल नाम दर्ज करें। मुख्य ऑटोमेशन बिना अकाउंट के चलता रहता है।"
                        else
                            "Star Plaster is an optional cinematic time-freeze mode. Create a local offline device profile to unlock it. Core automation never requires an account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = profileInput,
                        onValueChange = { profileInput = it },
                        label = { Text(if (isHindi) "प्रोफ़ाइल नाम" else "Local profile name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("star_plaster_profile_input")
                    )
                    Button(
                        onClick = { onEnableLocalAccount(profileInput) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("star_plaster_unlock_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(if (isHindi) "लोकल प्रोफ़ाइल चालू करें" else "Enable Local Profile & Play")
                    }
                }
            }
        } else {
            // Assembled Star Plaster Title Card
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
                    .graphicsLayer { alpha = titleAlpha },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (!motion.animate) "CALM POSTER" else "TIME-FREEZE MODE",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF8BA99A),
                    letterSpacing = 3.sp
                )
                Text(
                    text = "STAR PLASTER",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 5.sp
                    ),
                    color = Color(0xFFE8ECF0),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isHindi)
                        "सक्रिय प्रोफ़ाइल: ${settings.localAccountName} • ऑफ़लाइन सिनेमैटिक प्रीव्यू"
                    else
                        "Profile: ${settings.localAccountName} • Safe Offline Cinema",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA0A8B0),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { replayKey++ },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("star_plaster_replay"),
                        border = BorderStroke(1.dp, Color(0xFF8BA99A))
                    ) {
                        Icon(Icons.Filled.Replay, contentDescription = null, tint = Color(0xFF8BA99A))
                        Spacer(Modifier.size(6.dp))
                        Text(if (isHindi) "फिर से चलाएँ" else "Replay", color = Color(0xFF8BA99A))
                    }
                    Button(
                        onClick = onBack,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (isHindi) "स्टूडियो में लौटें" else "Return")
                    }
                }
            }
        }
    }
}
