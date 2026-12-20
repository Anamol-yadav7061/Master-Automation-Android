package com.example.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.model.MotionMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Ambient motion configuration respected by all 10 Wait How Studio high-craft transitions.
 * Never allows >3Hz flashes and instantly settles when MotionMode.OFF or calmMode is enabled.
 */
data class MotionSpecConfig(
    val mode: MotionMode = MotionMode.BALANCED,
    val calmMode: Boolean = false
) {
    val animate: Boolean get() = mode != MotionMode.OFF && !calmMode
    val cinematic: Boolean get() = mode == MotionMode.CINEMATIC && !calmMode
}

val LocalMotionConfig = androidx.compose.runtime.staticCompositionLocalOf { MotionSpecConfig() }

/**
 * Transition 1 — Toggle Squash: tactile elastic squash-and-stretch thumb on state flip.
 */
@Composable
fun SquashToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDesc: String = "Toggle switch",
    testTag: String = "squash_toggle"
) {
    val motion = LocalMotionConfig.current
    val haptics = LocalHapticFeedback.current
    val scaleX = remember { Animatable(1f) }
    val scaleY = remember { Animatable(1f) }
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (motion.animate) spring(dampingRatio = 0.65f, stiffness = 420f) else snap(),
        label = "squash_thumb"
    )
    LaunchedEffect(checked) {
        if (motion.animate) {
            scaleX.snapTo(1.28f)
            scaleY.snapTo(0.80f)
            launch { scaleX.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f)) }
            scaleY.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f))
        }
    }
    val trackColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val borderColor = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                contentDescription = contentDesc
                stateDescription = if (checked) "On" else "Off"
                role = Role.Switch
            }
            .testTag(testTag)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .width(56.dp)
                .height(32.dp),
            shape = CircleShape,
            color = trackColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset((thumbProgress * 24.dp.toPx()).roundToInt(), 0) }
                        .size(24.dp)
                        .graphicsLayer {
                            this.scaleX = scaleX.value
                            this.scaleY = scaleY.value
                        }
                        .clip(CircleShape)
                        .background(
                            if (checked) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                )
            }
        }
    }
}

/**
 * Transition 2 — Hold to Confirm: progressive radial fill preventing accidental destructive actions.
 * Emergency Stop still supports immediate tap bypass where configured.
 */
@Composable
fun HoldToConfirmButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdDurationMs: Long = 900L,
    containerColor: Color = MaterialTheme.colorScheme.errorContainer,
    contentColor: Color = MaterialTheme.colorScheme.onErrorContainer,
    testTag: String = "hold_confirm_button"
) {
    val motion = LocalMotionConfig.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    var holding by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .testTag(testTag)
            .semantics {
                contentDescription = "$label. Press and hold to confirm."
                role = Role.Button
            }
            .pointerInput(holdDurationMs, motion.animate) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        val job = scope.launch {
                            progress.snapTo(0f)
                            progress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = if (motion.animate) holdDurationMs.toInt() else 320,
                                    easing = LinearEasing
                                )
                            )
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConfirmed()
                            progress.snapTo(0f)
                        }
                        tryAwaitRelease()
                        holding = false
                        if (job.isActive) {
                            job.cancel()
                            scope.launch {
                                progress.animateTo(0f, tween(180))
                            }
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Fill sweep bar
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                .height(52.dp)
                .align(Alignment.CenterStart)
                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.28f))
        )
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                drawArc(
                    color = contentColor.copy(alpha = 0.25f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx())
                )
                drawArc(
                    color = contentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.value,
                    useCenter = false,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = if (holding) "Keep holding..." else label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Transition 3 — Magnetic Button: responds to drag/touch offset with subtle spring pull back.
 */
@Composable
fun MagneticCtaButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    testTag: String = "magnetic_button"
) {
    val motion = LocalMotionConfig.current
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 50.dp)
            .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
            .testTag(testTag)
            .pointerInput(motion.animate) {
                if (!motion.animate) return@pointerInput
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo((offsetX.value + dragAmount.x * 0.25f).coerceIn(-18f, 18f))
                            offsetY.snapTo((offsetY.value + dragAmount.y * 0.25f).coerceIn(-12f, 12f))
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            launch { offsetX.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 360f)) }
                            offsetY.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 360f))
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            launch { offsetX.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 360f)) }
                            offsetY.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 360f))
                        }
                    }
                )
            },
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Transition 4 — Tab Pill Glide: animated sliding capsule backing active tab.
 */
@Composable
fun GlideTabPillRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "glide_tab_row"
) {
    val motion = LocalMotionConfig.current
    if (tabs.isEmpty()) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(4.dp)
        ) {
            val count = tabs.size
            val tabWidth = maxWidth / count
            val pillOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex.coerceIn(0, count - 1),
                animationSpec = if (motion.animate) spring(dampingRatio = 0.72f, stiffness = 380f) else snap(),
                label = "glide_pill_offset"
            )
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, label ->
                    val selected = idx == selectedIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Transition 5 — Skeleton Handoff: calm breathing skeleton transitioning smoothly into real content.
 */
@Composable
fun SkeletonHandoffBox(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val motion = LocalMotionConfig.current
    val pulse = if (motion.animate && isLoading) {
        val inf = rememberInfiniteTransition(label = "skeleton_pulse")
        inf.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "skeleton_alpha"
        ).value
    } else 0.45f

    AnimatedContent(
        targetState = isLoading,
        modifier = modifier,
        transitionSpec = {
            if (motion.animate) fadeIn(tween(240)) togetherWith fadeOut(tween(180))
            else fadeIn(snap()) togetherWith fadeOut(snap())
        },
        label = "skeleton_handoff"
    ) { loading ->
        if (loading) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .fillMaxWidth(0.75f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulse))
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulse * 0.85f))
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.55f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulse * 0.7f))
                )
            }
        } else {
            content()
        }
    }
}

enum class MorphButtonPhase { IDLE, WORKING, DONE }

/**
 * Transition 6 — Button to Progress: morphs idle CTA into pill spinner and checkmark state.
 */
@Composable
fun MorphProgressButton(
    phase: MorphButtonPhase,
    idleLabel: String,
    doneLabel: String = "Done",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "morph_progress_button"
) {
    val motion = LocalMotionConfig.current
    val targetWidth by animateDpAsState(
        targetValue = when (phase) {
            MorphButtonPhase.IDLE -> 210.dp
            MorphButtonPhase.WORKING -> 56.dp
            MorphButtonPhase.DONE -> 150.dp
        },
        animationSpec = if (motion.animate) spring(dampingRatio = 0.72f, stiffness = 360f) else snap(),
        label = "morph_width"
    )
    val bgColor = when (phase) {
        MorphButtonPhase.IDLE -> MaterialTheme.colorScheme.primary
        MorphButtonPhase.WORKING -> MaterialTheme.colorScheme.secondaryContainer
        MorphButtonPhase.DONE -> MaterialTheme.colorScheme.primaryContainer
    }
    val fgColor = when (phase) {
        MorphButtonPhase.IDLE -> MaterialTheme.colorScheme.onPrimary
        MorphButtonPhase.WORKING -> MaterialTheme.colorScheme.onSecondaryContainer
        MorphButtonPhase.DONE -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        onClick = { if (phase == MorphButtonPhase.IDLE) onClick() },
        modifier = modifier
            .width(targetWidth)
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = CircleShape,
        color = bgColor,
        contentColor = fgColor
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    if (motion.animate) fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    else fadeIn(snap()) togetherWith fadeOut(snap())
                },
                label = "morph_content"
            ) { state ->
                when (state) {
                    MorphButtonPhase.IDLE -> Text(idleLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    MorphButtonPhase.WORKING -> CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = fgColor,
                        strokeWidth = 2.5.dp
                    )
                    MorphButtonPhase.DONE -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = doneLabel, modifier = Modifier.size(18.dp))
                        Text(doneLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Transition 7 — Origin-Aware Menu: scales cleanly out from the anchor button corner.
 */
@Composable
fun OriginAwareMenu(
    expanded: Boolean,
    items: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalMotionConfig.current
    AnimatedVisibility(
        visible = expanded,
        modifier = modifier,
        enter = if (motion.animate) {
            scaleIn(
                initialScale = 0.72f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 420f)
            ) + fadeIn(tween(160))
        } else fadeIn(snap()),
        exit = if (motion.animate) {
            scaleOut(
                targetScale = 0.80f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = tween(140)
            ) + fadeOut(tween(120))
        } else fadeOut(snap())
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            tonalElevation = 4.dp,
            modifier = Modifier.widthIn(min = 180.dp)
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                items.forEach { (label, action) ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                onDismiss()
                                action()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Transition 8 — Search Expand: compact circular pill smoothly expands into full search field.
 */
@Composable
fun ExpandableSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "Search...",
    modifier: Modifier = Modifier,
    testTag: String = "expandable_search_pill"
) {
    val motion = LocalMotionConfig.current
    var expanded by remember { mutableStateOf(query.isNotEmpty()) }
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = if (expanded) 12.dp else 4.dp)
                .widthIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (expanded && query.isEmpty()) expanded = false else expanded = true
                }
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Toggle search",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = if (motion.animate) fadeIn(tween(200)) else fadeIn(snap()),
                exit = if (motion.animate) fadeOut(tween(150)) else fadeOut(snap())
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.widthIn(min = 120.dp, max = 240.dp)) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(onClick = {
                        onQueryChange("")
                        expanded = false
                    }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Transition 9 — Velocity Tilt: live value pill gently tilts proportionally to drag speed.
 */
@Composable
fun VelocityTiltSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    label: String,
    unit: String = "ms",
    modifier: Modifier = Modifier,
    testTag: String = "velocity_tilt_slider"
) {
    val motion = LocalMotionConfig.current
    var lastVal by remember { mutableFloatStateOf(value) }
    var lastTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var tiltTarget by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(tiltTarget) {
        if (abs(tiltTarget) > 0.1f) {
            delay(140)
            tiltTarget = 0f
        }
    }
    val tilt by animateFloatAsState(
        targetValue = if (motion.animate) tiltTarget else 0f,
        animationSpec = if (motion.animate) spring(dampingRatio = 0.52f, stiffness = 300f) else snap(),
        label = "velocity_tilt"
    )

    Column(modifier = modifier.fillMaxWidth().testTag(testTag)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Surface(
                modifier = Modifier.graphicsLayer { rotationZ = tilt },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "${value.roundToInt()} $unit",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = { next ->
                val now = System.currentTimeMillis()
                val dt = (now - lastTime).coerceAtLeast(16L)
                val dv = next - lastVal
                val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f)
                tiltTarget = ((dv / span) * (1000f / dt) * 14f).coerceIn(-16f, 16f)
                lastVal = next
                lastTime = now
                onValueChange(next)
            },
            valueRange = valueRange
        )
    }
}

/**
 * Transition 10 — Liquid Heart: elastic spring pop with radial micro-droplets on favorite toggle.
 */
@Composable
fun LiquidHeartButton(
    isLiked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    contentDesc: String = "Favorite",
    testTag: String = "liquid_heart_button"
) {
    val motion = LocalMotionConfig.current
    val haptics = LocalHapticFeedback.current
    val burst = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val heartColor = if (isLiked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant

    LaunchedEffect(isLiked) {
        if (isLiked && motion.animate) {
            burst.snapTo(0f)
            scale.snapTo(0.7f)
            launch { scale.animateTo(1.25f, tween(110)).let { scale.animateTo(1f, spring(0.45f, 350f)) } }
            burst.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
            burst.snapTo(0f)
        }
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .testTag(testTag)
            .semantics {
                contentDescription = contentDesc
                stateDescription = if (isLiked) "Favorited" else "Not favorited"
                role = Role.Button
            }
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
        contentAlignment = Alignment.Center
    ) {
        if (burst.value > 0.01f && motion.animate) {
            val dropletColor = MaterialTheme.colorScheme.tertiary
            Canvas(modifier = Modifier.size(46.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.minDimension * 0.48f
                val alpha = (1f - burst.value).coerceIn(0f, 1f)
                for (i in 0 until 6) {
                    val angle = (i * 60.0) * PI / 180.0
                    val r = 8f + burst.value * maxR
                    drawCircle(
                        color = dropletColor.copy(alpha = alpha),
                        radius = (3.5f * (1f - burst.value * 0.6f)).coerceAtLeast(1f),
                        center = Offset(cx + cos(angle).toFloat() * r, cy + sin(angle).toFloat() * r)
                    )
                }
            }
        }
        Icon(
            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = null,
            tint = heartColor,
            modifier = Modifier
                .size(24.dp)
                .scale(scale.value)
        )
    }
}
