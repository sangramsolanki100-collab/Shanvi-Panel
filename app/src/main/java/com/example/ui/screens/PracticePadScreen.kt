package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PracticeMode
import com.example.ui.PanelUiState
import com.example.ui.ShotOutcome
import com.example.ui.components.NeonHudCard
import com.example.ui.components.drawCrosshair
import com.example.ui.components.resolveCrosshairColor
import com.example.ui.theme.LocalNeonColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

@Composable
fun PracticePadScreen(
    uiState: PanelUiState,
    contentPadding: PaddingValues,
    onSelectMode: (PracticeMode) -> Unit,
    onRecordShot: (ShotOutcome, Int, Int, Int) -> Unit,
    onToggleGhostGuide: (Boolean) -> Unit,
    onResetSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val prefs = uiState.preferences
    val session = uiState.practiceSession
    val haptics = LocalHapticFeedback.current
    val cyan = MaterialTheme.colorScheme.primary
    val magenta = MaterialTheme.colorScheme.secondary
    val lime = MaterialTheme.colorScheme.tertiary
    val amber = LocalNeonColors.current.amber
    val error = MaterialTheme.colorScheme.error
    val crosshairColor = resolveCrosshairColor(prefs.crosshairColor)

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var targetXFraction by remember { mutableFloatStateOf(0.5f) }
    var targetYFraction by remember { mutableFloatStateOf(0.28f) }
    var strafePhase by remember { mutableFloatStateOf(0f) }

    // Manual drag tracking state — crosshair moves strictly from the user's real finger deltas.
    var isDragging by remember { mutableStateOf(false) }
    var dragTrail by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var manualReticlePos by remember { mutableStateOf<Offset?>(null) }
    var dragStartPos by remember { mutableStateOf<Offset?>(null) }
    var dragStartTimeMs by remember { mutableLongStateOf(0L) }
    var maxDownwardDip by remember { mutableFloatStateOf(0f) }
    var totalDragDistance by remember { mutableFloatStateOf(0f) }
    var flashOutcome by remember { mutableStateOf<ShotOutcome?>(null) }

    val latestMode by rememberUpdatedState(session.mode)
    val latestHaptics by rememberUpdatedState(prefs.hapticFeedbackEnabled)
    val latestOnRecord by rememberUpdatedState(onRecordShot)

    fun resetTargetForMode(mode: PracticeMode) {
        when (mode) {
            PracticeMode.STRAIGHT -> {
                targetXFraction = 0.5f
                targetYFraction = 0.27f
            }
            PracticeMode.J_DRAG -> {
                targetXFraction = if (Random.nextBoolean()) 0.58f else 0.42f
                targetYFraction = 0.29f
            }
            PracticeMode.STRAFE -> {
                targetXFraction = 0.5f
                targetYFraction = 0.29f
            }
            PracticeMode.FLICK -> {
                targetXFraction = Random.nextFloat() * 0.56f + 0.22f
                targetYFraction = Random.nextFloat() * 0.16f + 0.20f
            }
        }
    }

    LaunchedEffect(session.mode) {
        resetTargetForMode(session.mode)
        dragTrail = emptyList()
        manualReticlePos = null
        flashOutcome = null
    }

    LaunchedEffect(session.mode, isDragging) {
        if (session.mode == PracticeMode.STRAFE && !isDragging) {
            while (true) {
                delay(16L)
                strafePhase += 0.032f
                targetXFraction = 0.5f + 0.24f * sin(strafePhase.toDouble()).toFloat()
            }
        }
    }

    LaunchedEffect(flashOutcome) {
        if (flashOutcome != null) {
            delay(650L)
            flashOutcome = null
            if (!isDragging) {
                dragTrail = emptyList()
                manualReticlePos = null
                resetTargetForMode(latestMode)
            }
        }
    }

    val feedbackColor by animateColorAsState(
        targetValue = when (session.feedback.outcome) {
            ShotOutcome.HEADSHOT -> lime
            ShotOutcome.BODY -> amber
            ShotOutcome.OVERSHOT, ShotOutcome.SHORT, ShotOutcome.DRIFT, ShotOutcome.NO_CURVE -> error
            ShotOutcome.IDLE -> cyan
        },
        animationSpec = tween(200),
        label = "feedback_color",
    )

    val feedbackMessage = when (session.feedback.outcome) {
        ShotOutcome.HEADSHOT -> if (session.feedback.messageRes == R.string.pad_result_headshot) {
            stringResource(R.string.pad_result_headshot, session.feedback.angleDegrees)
        } else {
            stringResource(session.feedback.messageRes)
        }
        ShotOutcome.DRIFT -> stringResource(R.string.pad_result_drift, session.feedback.angleDegrees)
        else -> stringResource(session.feedback.messageRes)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentPadding.calculateTopPadding() + 14.dp,
                    bottom = contentPadding.calculateBottomPadding() + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.practice_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.practice_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { onToggleGhostGuide(!prefs.showGhostGuide) },
                        modifier = Modifier.testTag("pad_ghost_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (prefs.showGhostGuide) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                            contentDescription = stringResource(R.string.cd_toggle_ghost),
                            tint = if (prefs.showGhostGuide) cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = {
                            dragTrail = emptyList()
                            manualReticlePos = null
                            onResetSession()
                        },
                        modifier = Modifier.testTag("pad_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.cd_reset_session),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Telemetry Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryChip(
                    label = stringResource(R.string.stat_head_pct),
                    value = "${session.headshotPercent}%",
                    color = lime,
                    modifier = Modifier.weight(1f),
                )
                TelemetryChip(
                    label = stringResource(R.string.stat_hits),
                    value = "${session.headshots}/${session.attempts}",
                    color = cyan,
                    modifier = Modifier.weight(1f),
                )
                TelemetryChip(
                    label = stringResource(R.string.stat_streak),
                    value = "${session.streak}",
                    color = magenta,
                    modifier = Modifier.weight(1f),
                )
                TelemetryChip(
                    label = stringResource(R.string.stat_speed),
                    value = stringResource(R.string.stat_speed_unit, session.lastSpeed),
                    color = amber,
                    modifier = Modifier.weight(1f),
                )
            }

            // Mode Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PracticeMode.entries.forEach { mode ->
                    val selected = session.mode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(mode) },
                        label = {
                            Text(
                                text = stringResource(mode.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = cyan.copy(alpha = 0.2f),
                            selectedLabelColor = cyan,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = cyan,
                        ),
                        modifier = Modifier.testTag("practice_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            // Interactive Manual Drag Range Canvas
            val padCd = stringResource(R.string.cd_practice_canvas)
            val outlineColor = MaterialTheme.colorScheme.outline
            val gridColor = MaterialTheme.colorScheme.outlineVariant
            val padBg = MaterialTheme.colorScheme.surfaceContainerLowest
            val anchorColor = cyan.copy(alpha = if (isDragging) 0.35f else 0.75f)
            val padBorderColor by animateColorAsState(
                targetValue = when (flashOutcome) {
                    ShotOutcome.HEADSHOT -> lime
                    ShotOutcome.BODY -> amber
                    ShotOutcome.OVERSHOT, ShotOutcome.SHORT, ShotOutcome.DRIFT, ShotOutcome.NO_CURVE -> error
                    else -> cyan.copy(alpha = 0.55f)
                },
                animationSpec = tween(180),
                label = "pad_border",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .semantics { contentDescription = padCd }
                    .testTag("practice_drag_canvas")
                    .clip(RoundedCornerShape(18.dp))
                    .background(padBg)
                    .border(1.5.dp, padBorderColor, RoundedCornerShape(18.dp))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                flashOutcome = null
                                dragStartPos = startOffset
                                dragStartTimeMs = System.currentTimeMillis()
                                maxDownwardDip = 0f
                                totalDragDistance = 0f
                                val w = canvasSize.width.toFloat()
                                val h = canvasSize.height.toFloat()
                                val initialReticle = if (w > 0f && h > 0f) {
                                    Offset(
                                        x = if (latestMode == PracticeMode.J_DRAG) w * 0.5f else w * targetXFraction,
                                        y = h * 0.54f,
                                    )
                                } else {
                                    startOffset
                                }
                                manualReticlePos = initialReticle
                                dragTrail = listOf(initialReticle)
                            },
                            onDragCancel = {
                                isDragging = false
                                dragTrail = emptyList()
                                manualReticlePos = null
                            },
                            onDragEnd = {
                                isDragging = false
                                val w = canvasSize.width.toFloat()
                                val h = canvasSize.height.toFloat()
                                val endReticle = manualReticlePos
                                val startFinger = dragStartPos
                                if (w <= 0f || h <= 0f || endReticle == null || startFinger == null || dragTrail.size < 2) {
                                    return@detectDragGestures
                                }

                                val elapsedSec = ((System.currentTimeMillis() - dragStartTimeMs).coerceAtLeast(40L)) / 1000f
                                val speed = (totalDragDistance / elapsedSec).toInt().coerceIn(0, 9999)
                                val headCenter = Offset(w * targetXFraction, h * targetYFraction)
                                val headRadius = w.coerceAtMost(h) * 0.115f
                                val bodyCenter = Offset(w * targetXFraction, h * (targetYFraction + 0.19f))
                                val bodyRadiusX = headRadius * 1.45f
                                val bodyRadiusY = headRadius * 1.75f

                                val trailStart = dragTrail.first()
                                val dx = endReticle.x - trailStart.x
                                val dy = trailStart.y - endReticle.y // positive is upward
                                val angleFromVertical = if (hypot(dx, dy) > 4f) {
                                    abs((atan2(dx.toDouble(), dy.toDouble()) * 180.0 / PI).toInt())
                                } else {
                                    0
                                }

                                val distToHead = hypot(endReticle.x - headCenter.x, endReticle.y - headCenter.y)
                                val inBody = abs(endReticle.x - bodyCenter.x) <= bodyRadiusX &&
                                    abs(endReticle.y - bodyCenter.y) <= bodyRadiusY
                                val didJCurve = maxDownwardDip >= headRadius * 0.28f

                                val (outcome, messageRes) = when {
                                    distToHead <= headRadius * 1.18f -> {
                                        if (latestMode == PracticeMode.J_DRAG && !didJCurve) {
                                            ShotOutcome.NO_CURVE to R.string.pad_result_no_curve
                                        } else if (latestMode == PracticeMode.J_DRAG) {
                                            ShotOutcome.HEADSHOT to R.string.pad_result_headshot_j
                                        } else {
                                            ShotOutcome.HEADSHOT to R.string.pad_result_headshot
                                        }
                                    }
                                    endReticle.y < headCenter.y - headRadius -> {
                                        ShotOutcome.OVERSHOT to R.string.pad_result_overshot
                                    }
                                    inBody -> {
                                        ShotOutcome.BODY to R.string.pad_result_body
                                    }
                                    dy < headRadius * 1.1f -> {
                                        ShotOutcome.SHORT to R.string.pad_result_short
                                    }
                                    else -> {
                                        ShotOutcome.DRIFT to R.string.pad_result_drift
                                    }
                                }

                                flashOutcome = outcome
                                if (latestHaptics) {
                                    haptics.performHapticFeedback(
                                        if (outcome == ShotOutcome.HEADSHOT) {
                                            HapticFeedbackType.LongPress
                                        } else {
                                            HapticFeedbackType.TextHandleMove
                                        },
                                    )
                                }
                                latestOnRecord(outcome, messageRes, angleFromVertical, speed)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val w = canvasSize.width.toFloat()
                                val h = canvasSize.height.toFloat()
                                if (w <= 0f || h <= 0f) return@detectDragGestures

                                totalDragDistance += hypot(dragAmount.x, dragAmount.y)
                                val start = dragStartPos
                                if (start != null) {
                                    val dip = change.position.y - start.y
                                    if (dip > maxDownwardDip) {
                                        maxDownwardDip = dip
                                    }
                                }

                                val current = manualReticlePos ?: return@detectDragGestures
                                val next = Offset(
                                    x = (current.x + dragAmount.x * 1.15f).coerceIn(16f, w - 16f),
                                    y = (current.y + dragAmount.y * 1.15f).coerceIn(16f, h - 16f),
                                )
                                manualReticlePos = next
                                val updated = if (dragTrail.size >= 80) dragTrail.drop(1) + next else dragTrail + next
                                dragTrail = updated
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Tactical range grid
                    val step = 32.dp.toPx()
                    var gx = step
                    while (gx < w) {
                        drawLine(gridColor.copy(alpha = 0.45f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += step
                    }
                    var gy = step
                    while (gy < h) {
                        drawLine(gridColor.copy(alpha = 0.45f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += step
                    }

                    // Horizon line at head level
                    val headCenter = Offset(w * targetXFraction, h * targetYFraction)
                    drawLine(
                        color = magenta.copy(alpha = 0.16f),
                        start = Offset(0f, headCenter.y),
                        end = Offset(w, headCenter.y),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                    )

                    val headRadius = w.coerceAtMost(h) * 0.115f
                    val bodyTop = headCenter.y + headRadius * 1.25f
                    val bodyWidth = headRadius * 2.5f
                    val bodyHeight = headRadius * 2.75f

                    // Torso / Body silhouette
                    drawRoundRect(
                        color = cyan.copy(alpha = 0.12f),
                        topLeft = Offset(headCenter.x - bodyWidth / 2f, bodyTop),
                        size = Size(bodyWidth, bodyHeight),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                    )
                    drawRoundRect(
                        color = cyan.copy(alpha = 0.55f),
                        topLeft = Offset(headCenter.x - bodyWidth / 2f, bodyTop),
                        size = Size(bodyWidth, bodyHeight),
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )

                    // Head zone ring (Magenta target)
                    val headRingColor = if (flashOutcome == ShotOutcome.HEADSHOT) lime else magenta
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(headRingColor.copy(alpha = 0.34f), Color.Transparent),
                            center = headCenter,
                            radius = headRadius * 1.65f,
                        ),
                        radius = headRadius * 1.65f,
                        center = headCenter,
                    )
                    drawCircle(
                        color = headRingColor.copy(alpha = 0.18f),
                        radius = headRadius,
                        center = headCenter,
                    )
                    drawCircle(
                        color = headRingColor,
                        radius = headRadius,
                        center = headCenter,
                        style = Stroke(width = 2.4.dp.toPx()),
                    )
                    drawCircle(
                        color = headRingColor,
                        radius = 4.dp.toPx(),
                        center = headCenter,
                    )

                    // Static visual Ghost Guide reference curve (never moves the reticle)
                    val reticleStart = Offset(
                        x = if (session.mode == PracticeMode.J_DRAG) w * 0.5f else headCenter.x,
                        y = h * 0.54f,
                    )
                    if (prefs.showGhostGuide) {
                        val guidePath = Path().apply {
                            if (session.mode == PracticeMode.J_DRAG) {
                                moveTo(reticleStart.x, reticleStart.y)
                                val curveSign = if (headCenter.x >= reticleStart.x) 1f else -1f
                                cubicTo(
                                    reticleStart.x - curveSign * headRadius * 0.4f,
                                    reticleStart.y + headRadius * 1.15f,
                                    headCenter.x + curveSign * headRadius * 0.7f,
                                    reticleStart.y + headRadius * 0.55f,
                                    headCenter.x,
                                    headCenter.y,
                                )
                            } else {
                                moveTo(reticleStart.x, reticleStart.y)
                                lineTo(headCenter.x, headCenter.y)
                            }
                        }
                        drawPath(
                            path = guidePath,
                            color = outlineColor.copy(alpha = 0.85f),
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                            ),
                        )
                    }

                    // User's manual drag trail
                    if (dragTrail.size >= 2) {
                        val trailPath = Path().apply {
                            moveTo(dragTrail.first().x, dragTrail.first().y)
                            for (i in 1 until dragTrail.size) {
                                lineTo(dragTrail[i].x, dragTrail[i].y)
                            }
                        }
                        drawPath(
                            path = trailPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    if (flashOutcome == ShotOutcome.HEADSHOT) lime else magenta,
                                    cyan,
                                ),
                            ),
                            style = Stroke(
                                width = 4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    // Reticle (sits at idle chest point or follows exact user finger drag)
                    val reticlePos = manualReticlePos ?: reticleStart
                    drawCrosshair(
                        center = reticlePos,
                        style = prefs.crosshairStyle,
                        color = crosshairColor,
                        radiusPx = 15.dp.toPx(),
                        strokePx = 2.4.dp.toPx(),
                    )
                }

                // Visual thumb anchor fire button (scaled by user's preferred fireButtonSize)
                val buttonDiameter = (prefs.fireButtonSize * 1.18f).dp
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(buttonDiameter)
                            .clip(CircleShape)
                            .background(anchorColor.copy(alpha = 0.14f))
                            .border(2.dp, anchorColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = null,
                            tint = anchorColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.pad_anchor_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = anchorColor,
                    )
                }
            }

            // Live Feedback Readout Card
            NeonHudCard(
                accentColor = feedbackColor.copy(alpha = 0.65f),
                containerColor = feedbackColor.copy(alpha = 0.10f),
            ) {
                Text(
                    text = feedbackMessage,
                    style = MaterialTheme.typography.titleSmall,
                    color = feedbackColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                        .testTag("pad_feedback_text"),
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.pad_manual_caption),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TelemetryChip(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
