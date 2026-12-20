package com.example.presentation.screens.supermaster

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.AppSettings
import com.example.core.model.ScenePack
import com.example.presentation.components.SectionCard
import com.example.presentation.components.StatusPill
import com.example.ui.motion.GlideTabPillRow
import com.example.ui.motion.LocalMotionConfig
import com.example.ui.motion.SquashToggleSwitch
import com.example.ui.motion.VelocityTiltSlider
import com.example.ui.motion.HoldToConfirmButton
import com.example.ui.motion.LiquidHeartButton
import com.example.ui.motion.MagneticCtaButton
import com.example.ui.motion.MorphButtonPhase
import com.example.ui.motion.MorphProgressButton
import com.example.ui.motion.OriginAwareMenu
import com.example.ui.motion.SkeletonHandoffBox
import com.example.ui.motion.ExpandableSearchPill
import com.example.workflow.model.BlockType
import com.example.workflow.model.PortDataType
import com.example.workflow.model.WorkflowConnection
import com.example.workflow.model.WorkflowDefinition
import com.example.workflow.model.WorkflowNode
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure helper converting a drawn Gesture Constellation into a real WorkflowDefinition graph.
 * Also detects a rough star/5-peak closed loop to unlock the Draw-a-Star Easter egg!
 */
object GestureConstellationBuilder {
    fun buildWorkflowFromPoints(points: List<Offset>, name: String = "Star Constellation"): WorkflowDefinition {
        val sampled = if (points.size <= 6) points else {
            val step = (points.size - 1) / 5f
            (0..5).map { points[(it * step).toInt().coerceIn(0, points.lastIndex)] }
        }
        val nodes = mutableListOf<WorkflowNode>()
        val connections = mutableListOf<WorkflowConnection>()
        nodes.add(WorkflowNode("n_start", BlockType.START, "Start", x = 120f, y = 80f))
        sampled.forEachIndexed { idx, pt ->
            val id = "n_star_${idx + 1}"
            nodes.add(
                WorkflowNode(
                    id = id,
                    type = BlockType.CLICK,
                    label = "Star ${idx + 1}",
                    x = pt.x.coerceIn(60f, 960f),
                    y = pt.y.coerceIn(80f, 1800f),
                    params = mapOf("x" to pt.x.toInt().toString(), "y" to pt.y.toInt().toString(), "durationMs" to "60")
                )
            )
            val prev = if (idx == 0) "n_start" else "n_star_$idx"
            connections.add(WorkflowConnection("c_${idx + 1}", prev, "flow_out", id, "flow_in", PortDataType.FLOW))
        }
        nodes.add(WorkflowNode("n_end", BlockType.END, "End", x = 120f, y = 780f))
        if (sampled.isNotEmpty()) {
            connections.add(WorkflowConnection("c_end", "n_star_${sampled.size}", "flow_out", "n_end", "flow_in", PortDataType.FLOW))
        }
        val now = System.currentTimeMillis()
        return WorkflowDefinition(
            id = 0L,
            name = name,
            description = "Generated from Gesture Constellation (${sampled.size} star nodes)",
            createdAt = now,
            updatedAt = now,
            nodes = nodes,
            connections = connections
        )
    }

    fun isStarLikeGesture(points: List<Offset>): Boolean {
        if (points.size < 16) return false
        val first = points.first()
        val last = points.last()
        val distClose = sqrt((last.x - first.x) * (last.x - first.x) + (last.y - first.y) * (last.y - first.y))
        val xs = points.map { it.x }
        val ys = points.map { it.y }
        val span = ((xs.maxOrNull() ?: 0f) - (xs.minOrNull() ?: 0f)).coerceAtLeast(1f)
        // Count vertical direction reversals (stars have multiple sharp peaks)
        var reversals = 0
        var lastDir = 0
        for (i in 1 until points.size) {
            val dy = points[i].y - points[i - 1].y
            if (abs(dy) > 6f) {
                val dir = if (dy > 0) 1 else -1
                if (lastDir != 0 && dir != lastDir) reversals++
                lastDir = dir
            }
        }
        return reversals >= 4 && distClose < span * 0.9f
    }
}

/**
 * Flow Cinema (animated playback movie), Gesture Constellation (draw → workflow graph),
 * Scene Packs, Mastery Rings, and Draw-a-Star Easter egg.
 */
@Composable
fun CinematicStudioScreen(
    settings: AppSettings,
    workflowCount: Int,
    profileCount: Int,
    onSelectScenePack: (ScenePack) -> Unit,
    onUnlockStarEasterEgg: () -> Unit,
    onSaveConstellationWorkflow: (WorkflowDefinition) -> Unit,
    onOpenStarPlaster: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val motion = LocalMotionConfig.current
    var tab by remember { mutableStateOf(0) }
    var playingCinema by remember { mutableStateOf(motion.animate) }
    var cinemaProgress by remember { mutableFloatStateOf(0.25f) }
    var simulateError by remember { mutableStateOf(false) }

    val drawnPoints = remember { mutableStateListOf<Offset>() }
    var starFeedback by remember { mutableStateOf("Draw a shape (or a star!) to convert it into workflow nodes.") }

    LaunchedEffect(playingCinema, motion.animate) {
        if (!motion.animate) { playingCinema = false; return@LaunchedEffect }
        while (playingCinema) {
            delay(40)
            cinemaProgress = (cinemaProgress + 0.012f) % 1f
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("cinematic_studio_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Flow Cinema & Constellation", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Animated run playback, Gesture Constellation, Scene Packs & Mastery Rings",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            GlideTabPillRow(
                tabs = listOf("Flow Cinema", "Constellation", "Scenes & Rings"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        when (tab) {
            0 -> {
                item {
                    SectionCard(
                        title = "Flow Cinema Playback",
                        subtitle = "Glowing fiber comet edge playback with slow-mo & failure glitch preview",
                        trailing = {
                            StatusPill(
                                label = if (simulateError) "FAILURE" else "SUCCESS",
                                color = if (simulateError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    ) {
                        val accent = if (simulateError) Color(0xFFC2726C) else Color(0xFF8BA99A)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .background(Color(0xFF17191C), RoundedCornerShape(14.dp))
                        ) {
                            val yMid = size.height / 2f
                            val nodes = listOf(
                                Offset(size.width * 0.12f, yMid),
                                Offset(size.width * 0.38f, yMid - 36f),
                                Offset(size.width * 0.64f, yMid + 34f),
                                Offset(size.width * 0.88f, yMid)
                            )
                            val path = Path().apply {
                                moveTo(nodes[0].x, nodes[0].y)
                                for (i in 1 until nodes.size) lineTo(nodes[i].x, nodes[i].y)
                            }
                            drawPath(path, color = Color(0xFF373D44), style = Stroke(width = 6f, cap = StrokeCap.Round))
                            if (simulateError && motion.animate) {
                                // Subtle RGB-split glitch offset (no >3Hz strobe)
                                drawPath(path, color = Color(0x55788FA5), style = Stroke(width = 4f))
                            }
                            nodes.forEach { pt ->
                                drawCircle(color = Color(0xFF2C3137), radius = 18f, center = pt)
                                drawCircle(color = accent, radius = 10f, center = pt)
                            }
                            // Traveling comet dot
                            val seg = (cinemaProgress * (nodes.size - 1)).toInt().coerceIn(0, nodes.size - 2)
                            val localT = (cinemaProgress * (nodes.size - 1)) - seg
                            val cx = nodes[seg].x + (nodes[seg + 1].x - nodes[seg].x) * localT
                            val cy = nodes[seg].y + (nodes[seg + 1].y - nodes[seg].y) * localT
                            drawCircle(color = accent.copy(alpha = 0.28f), radius = 26f, center = Offset(cx, cy))
                            drawCircle(color = Color(0xFFE8ECF0), radius = 9f, center = Offset(cx, cy))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { playingCinema = !playingCinema },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(4.dp))
                                Text(if (playingCinema) "Pause Comet" else "Play Comet")
                            }
                            OutlinedButton(
                                onClick = { simulateError = !simulateError },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text(if (simulateError) "Show Success" else "Preview Glitch")
                            }
                        }
                    }
                }
            }
            1 -> {
                item {
                    SectionCard(
                        title = "Gesture Constellation",
                        subtitle = "Draw a gesture path or a 5-point star to unlock Star Plaster Easter egg"
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .background(Color(0xFF17191C), RoundedCornerShape(14.dp))
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            drawnPoints.clear()
                                            drawnPoints.add(start)
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            drawnPoints.add(change.position)
                                        },
                                        onDragEnd = {
                                            if (GestureConstellationBuilder.isStarLikeGesture(drawnPoints)) {
                                                onUnlockStarEasterEgg()
                                                starFeedback = "Star constellation detected! Star Plaster Easter egg unlocked."
                                            } else {
                                                starFeedback = "Captured ${drawnPoints.size} points → ready to convert into workflow nodes."
                                            }
                                        }
                                    )
                                }
                                .testTag("gesture_constellation_canvas")
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                if (drawnPoints.size >= 2) {
                                    val p = Path().apply {
                                        moveTo(drawnPoints.first().x, drawnPoints.first().y)
                                        for (i in 1 until drawnPoints.size) lineTo(drawnPoints[i].x, drawnPoints[i].y)
                                    }
                                    drawPath(p, color = Color(0xFF8BA99A), style = Stroke(width = 4f, cap = StrokeCap.Round))
                                }
                                drawnPoints.filterIndexed { idx, _ -> idx % 6 == 0 }.forEach { pt ->
                                    drawCircle(Color(0xFFE8ECF0), radius = 5f, center = pt)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(starFeedback, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (drawnPoints.isNotEmpty()) {
                                        val wf = GestureConstellationBuilder.buildWorkflowFromPoints(drawnPoints.toList())
                                        onSaveConstellationWorkflow(wf)
                                        starFeedback = "Saved \"${wf.name}\" with ${wf.nodes.size} nodes to Studio!"
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Save to Studio")
                            }
                            OutlinedButton(
                                onClick = { drawnPoints.clear(); starFeedback = "Canvas cleared." },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Clear")
                            }
                        }
                        if (settings.starEasterEggUnlocked) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onOpenStarPlaster,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.size(6.dp))
                                Text("Open Unlocked Star Plaster")
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    SectionCard(title = "Scene Packs", subtitle = "Visual mood & quick automation focus presets") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScenePack.entries.forEach { pack ->
                                val active = settings.activeScenePack == pack
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectScenePack(pack) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (active) Color(pack.accentHex) else MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(pack.label, style = MaterialTheme.typography.titleSmall)
                                            Text(pack.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (active) StatusPill("ACTIVE", Color(pack.accentHex))
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    SectionCard(title = "Mastery Rings", subtitle = "Progress across profiles, workflows & Star Easter egg") {
                        val ring1 = (profileCount / 5f).coerceIn(0.1f, 1f)
                        val ring2 = (workflowCount / 5f).coerceIn(0.1f, 1f)
                        val ring3 = if (settings.starEasterEggUnlocked) 1f else 0.35f
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Canvas(modifier = Modifier.size(130.dp)) {
                                val cx = size.width / 2f; val cy = size.height / 2f
                                val rings = listOf(Triple(52f, ring1, Color(0xFF8BA99A)), Triple(38f, ring2, Color(0xFF788FA5)), Triple(24f, ring3, Color(0xFFC49A62)))
                                rings.forEach { (r, prog, col) ->
                                    drawCircle(Color(0xFF373D44), radius = r, center = Offset(cx, cy), style = Stroke(8f))
                                    drawArc(
                                        color = col,
                                        startAngle = -90f,
                                        sweepAngle = 360f * prog,
                                        useCenter = false,
                                        topLeft = Offset(cx - r, cy - r),
                                        size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                                        style = Stroke(8f, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Profiles: $profileCount / 5", style = MaterialTheme.typography.bodySmall, color = Color(0xFF8BA99A))
                                Text("Workflows: $workflowCount / 5", style = MaterialTheme.typography.bodySmall, color = Color(0xFF788FA5))
                                Text("Star Unlock: ${if (settings.starEasterEggUnlocked) "100%" else "Draw star"}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC49A62))
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive showcase of ALL 10 Wait How Studio high-craft UI transitions respecting MotionMode & Calm Mode.
 */
@Composable
fun TransitionsLabScreen(
    settings: AppSettings,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var toggleOn by remember { mutableStateOf(true) }
    var confirmCount by remember { mutableStateOf(0) }
    var magneticClicks by remember { mutableStateOf(0) }
    var selectedTab by remember { mutableStateOf(0) }
    var loadingSkeleton by remember { mutableStateOf(false) }
    var morphPhase by remember { mutableStateOf(MorphButtonPhase.IDLE) }
    var menuOpen by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var sliderVal by remember { mutableFloatStateOf(250f) }
    var heartLiked by remember { mutableStateOf(false) }

    LaunchedEffect(morphPhase) {
        if (morphPhase == MorphButtonPhase.WORKING) {
            delay(1100)
            morphPhase = MorphButtonPhase.DONE
            delay(1500)
            morphPhase = MorphButtonPhase.IDLE
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
            .testTag("transitions_lab_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Transitions Lab (10/10)", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Motion: ${settings.motionMode.label} • Calm Mode: ${if (settings.calmMode) "ON" else "OFF"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            SectionCard(title = "1. Toggle Squash & 10. Liquid Heart") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SquashToggleSwitch(checked = toggleOn, onCheckedChange = { toggleOn = it }, contentDesc = "Demo squash toggle")
                    LiquidHeartButton(isLiked = heartLiked, onToggle = { heartLiked = !heartLiked })
                }
            }
        }
        item {
            SectionCard(title = "2. Hold to Confirm") {
                HoldToConfirmButton(label = "Hold to Confirm ($confirmCount)", onConfirmed = { confirmCount++ }, modifier = Modifier.fillMaxWidth())
            }
        }
        item {
            SectionCard(title = "3. Magnetic Button & 6. Button to Progress") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    MagneticCtaButton(label = "Drag Me ($magneticClicks)", onClick = { magneticClicks++ })
                    MorphProgressButton(phase = morphPhase, idleLabel = "Run Check", doneLabel = "Verified", onClick = { morphPhase = MorphButtonPhase.WORKING })
                }
            }
        }
        item {
            SectionCard(title = "4. Tab Pill Glide") {
                GlideTabPillRow(tabs = listOf("Core", "Fiber", "Relay"), selectedIndex = selectedTab, onSelect = { selectedTab = it })
            }
        }
        item {
            SectionCard(title = "5. Skeleton Handoff") {
                SkeletonHandoffBox(isLoading = loadingSkeleton) {
                    Text("Content loaded smoothly with zero layout jump.", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { loadingSkeleton = !loadingSkeleton }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (loadingSkeleton) "Show Content" else "Show Skeleton")
                }
            }
        }
        item {
            SectionCard(title = "7. Origin-Aware Menu & 8. Search Expand") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    ExpandableSearchPill(query = searchText, onQueryChange = { searchText = it }, placeholder = "Filter...")
                    Box {
                        OutlinedButton(onClick = { menuOpen = !menuOpen }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Menu")
                        }
                        OriginAwareMenu(
                            expanded = menuOpen,
                            items = listOf("Option A" to {}, "Option B" to {}, "Option C" to {}),
                            onDismiss = { menuOpen = false }
                        )
                    }
                }
            }
        }
        item {
            SectionCard(title = "9. Velocity Tilt Slider") {
                VelocityTiltSlider(value = sliderVal, onValueChange = { sliderVal = it }, valueRange = 50f..1000f, label = "Drag rapidly to tilt badge", unit = "ms")
            }
        }
    }
}
