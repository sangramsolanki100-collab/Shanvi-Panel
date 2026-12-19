package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CrosshairColorOption
import com.example.data.CrosshairStyle
import com.example.data.DragPatternType
import com.example.ui.theme.LocalNeonColors

@Composable
fun CyberGridBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val bgColor = MaterialTheme.colorScheme.background
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val cyan = MaterialTheme.colorScheme.primary
    val magenta = MaterialTheme.colorScheme.secondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                val step = 36.dp.toPx()
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridColor.copy(alpha = 0.35f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f,
                    )
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridColor.copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                    y += step
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cyan.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.08f),
                        radius = size.minDimension * 0.85f,
                    ),
                    radius = size.minDimension * 0.85f,
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(magenta.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.55f),
                        radius = size.minDimension * 0.75f,
                    ),
                    radius = size.minDimension * 0.75f,
                    center = Offset(size.width * 0.08f, size.height * 0.55f),
                )
            },
        content = content,
    )
}

@Composable
fun NeonHudCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.outline,
    secondaryAccent: Color = accentColor,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: Shape = MaterialTheme.shapes.medium,
    borderWidth: Dp = 1.dp,
    showCornerTicks: Boolean = false,
    tickColor: Color = accentColor,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val borderBrush = Brush.linearGradient(
        colors = listOf(accentColor, secondaryAccent),
    )
    val baseModifier = modifier
        .clip(shape)
        .background(containerColor, shape)
        .border(BorderStroke(borderWidth, borderBrush), shape)
        .let { mod ->
            if (showCornerTicks) {
                mod.drawBehind {
                    val tick = 10.dp.toPx()
                    val stroke = 2.dp.toPx()
                    drawLine(tickColor, Offset(size.width - tick, 1f), Offset(size.width - 1f, 1f), stroke)
                    drawLine(tickColor, Offset(size.width - 1f, 1f), Offset(size.width - 1f, tick), stroke)
                    drawLine(tickColor, Offset(1f, size.height - tick), Offset(1f, size.height - 1f), stroke)
                    drawLine(tickColor, Offset(1f, size.height - 1f), Offset(tick, size.height - 1f), stroke)
                }
            } else {
                mod
            }
        }
        .let { mod ->
            if (onClick != null) mod.clickable(onClick = onClick) else mod
        }

    Box(modifier = baseModifier, content = content)
}

@Composable
fun AutoAimTrainingToggleButton(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cyan = MaterialTheme.colorScheme.primary
    val lime = MaterialTheme.colorScheme.tertiary
    val magenta = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val surface = MaterialTheme.colorScheme.surfaceContainer
    val offTint = MaterialTheme.colorScheme.error

    val primaryBorder by animateColorAsState(
        targetValue = if (enabled) cyan else outline.copy(alpha = 0.9f),
        animationSpec = tween(250),
        label = "toggle_border_start",
    )
    val secondaryBorder by animateColorAsState(
        targetValue = if (enabled) lime else magenta.copy(alpha = 0.45f),
        animationSpec = tween(250),
        label = "toggle_border_end",
    )
    val trackColor by animateColorAsState(
        targetValue = if (enabled) lime.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        animationSpec = tween(220),
        label = "toggle_track",
    )
    val trackBorder by animateColorAsState(
        targetValue = if (enabled) lime else outline,
        animationSpec = tween(220),
        label = "toggle_track_border",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (enabled) lime else offTint.copy(alpha = 0.85f),
        animationSpec = tween(220),
        label = "toggle_thumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (enabled) 36.dp else 4.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "toggle_thumb_offset",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val toggleCd = stringResource(R.string.cd_auto_aim_toggle)
    val stateDesc = stringResource(if (enabled) R.string.status_on else R.string.status_off)
    val cardShape = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp, topEnd = 6.dp, bottomStart = 6.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = toggleCd
                stateDescription = stateDesc
            }
            .testTag("auto_aim_training_toggle")
            .clip(cardShape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = if (enabled) {
                        listOf(
                            cyan.copy(alpha = 0.16f),
                            surfaceHigh,
                            lime.copy(alpha = 0.14f),
                        )
                    } else {
                        listOf(surface, surfaceHigh)
                    },
                ),
                shape = cardShape,
            )
            .border(
                width = if (enabled) 1.75.dp else 1.dp,
                brush = Brush.horizontalGradient(listOf(primaryBorder, secondaryBorder)),
                shape = cardShape,
            )
            .clickable(role = Role.Switch) { onToggle(!enabled) }
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (enabled) cyan.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    .border(
                        width = 1.dp,
                        color = if (enabled) cyan.copy(alpha = 0.8f) else outline,
                        shape = RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = null,
                    tint = if (enabled) cyan else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp),
                )
                if (enabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(lime.copy(alpha = pulseAlpha)),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.toggle_auto_aim_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (enabled) R.string.toggle_auto_aim_sub_on else R.string.toggle_auto_aim_sub_off,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) cyan.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(50))
                        .background(trackColor)
                        .border(1.25.dp, trackBorder, RoundedCornerShape(50)),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = thumbOffset)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(thumbColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.7f)),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stateDesc,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (enabled) lime else offTint,
                    modifier = Modifier.testTag("auto_aim_status_label"),
                )
            }
        }
    }
}

@Composable
fun NeonSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(if (subtitle != null) 28.dp else 18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun DragPatternDiagram(
    pattern: DragPatternType,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val cyan = MaterialTheme.colorScheme.primary
    val magenta = MaterialTheme.colorScheme.secondary
    val lime = MaterialTheme.colorScheme.tertiary
    val grid = MaterialTheme.colorScheme.outline
    val bg = MaterialTheme.colorScheme.surfaceContainerLowest

    val progress = if (animate) {
        val transition = rememberInfiniteTransition(label = "drag_diag_${pattern.name}")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "drag_prog",
        )
        value
    } else {
        0.85f
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, grid.copy(alpha = 0.8f), RoundedCornerShape(10.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val w = size.width
            val h = size.height

            // Subtle target silhouette reference
            drawCircle(
                color = magenta.copy(alpha = 0.25f),
                radius = w * 0.14f,
                center = Offset(w * 0.5f, h * 0.24f),
            )
            drawCircle(
                color = magenta,
                radius = w * 0.10f,
                center = Offset(w * 0.5f, h * 0.24f),
                style = Stroke(width = 1.6.dp.toPx()),
            )

            val path = Path().apply {
                when (pattern) {
                    DragPatternType.STRAIGHT_UP -> {
                        moveTo(w * 0.5f, h * 0.84f)
                        lineTo(w * 0.5f, h * 0.26f)
                    }
                    DragPatternType.J_ROTATION -> {
                        moveTo(w * 0.34f, h * 0.72f)
                        cubicTo(w * 0.32f, h * 0.94f, w * 0.68f, h * 0.92f, w * 0.58f, h * 0.52f)
                        lineTo(w * 0.50f, h * 0.26f)
                    }
                    DragPatternType.COLLAR_HOLD -> {
                        moveTo(w * 0.22f, h * 0.44f)
                        lineTo(w * 0.78f, h * 0.44f)
                    }
                    DragPatternType.DIAGONAL_TRACK -> {
                        moveTo(w * 0.28f, h * 0.80f)
                        quadraticTo(w * 0.44f, h * 0.62f, w * 0.56f, h * 0.26f)
                    }
                    DragPatternType.RECOIL_BURST -> {
                        moveTo(w * 0.5f, h * 0.82f)
                        lineTo(w * 0.5f, h * 0.54f)
                        moveTo(w * 0.5f, h * 0.46f)
                        lineTo(w * 0.5f, h * 0.26f)
                    }
                    DragPatternType.MICRO_DRAG -> {
                        moveTo(w * 0.5f, h * 0.52f)
                        lineTo(w * 0.5f, h * 0.27f)
                    }
                }
            }

            // Static dashed reference trail
            drawPath(
                path = path,
                color = cyan.copy(alpha = 0.28f),
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                ),
            )

            // Active animated segment
            val measure = PathMeasure()
            measure.setPath(path, false)
            val totalLen = measure.length
            val sweep = (progress * 1.25f).coerceIn(0f, 1f)
            val segment = Path()
            if (totalLen > 0f && sweep > 0.01f) {
                measure.getSegment(0f, totalLen * sweep, segment, true)
                drawPath(
                    path = segment,
                    brush = Brush.verticalGradient(
                        colors = listOf(magenta, cyan),
                        startY = h * 0.2f,
                        endY = h * 0.9f,
                    ),
                    style = Stroke(
                        width = 2.8.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                val headPos = measure.getPosition(totalLen * sweep)
                drawCircle(
                    color = lime,
                    radius = 3.2.dp.toPx(),
                    center = headPos,
                )
            }
        }
    }
}

@Composable
fun resolveCrosshairColor(option: CrosshairColorOption): Color {
    val neon = LocalNeonColors.current
    return when (option) {
        CrosshairColorOption.CYAN -> MaterialTheme.colorScheme.primary
        CrosshairColorOption.MAGENTA -> MaterialTheme.colorScheme.secondary
        CrosshairColorOption.LIME -> MaterialTheme.colorScheme.tertiary
        CrosshairColorOption.AMBER -> neon.amber
        CrosshairColorOption.WHITE -> neon.pureWhite
    }
}

fun DrawScope.drawCrosshair(
    center: Offset,
    style: CrosshairStyle,
    color: Color,
    radiusPx: Float,
    strokePx: Float,
) {
    val gap = radiusPx * 0.36f
    when (style) {
        CrosshairStyle.DOT -> {
            drawCircle(color = color.copy(alpha = 0.28f), radius = radiusPx * 0.52f, center = center)
            drawCircle(color = color, radius = strokePx * 1.9f, center = center)
        }
        CrosshairStyle.CLASSIC -> {
            drawLine(color, Offset(center.x, center.y - radiusPx), Offset(center.x, center.y - gap), strokePx, StrokeCap.Round)
            drawLine(color, Offset(center.x, center.y + gap), Offset(center.x, center.y + radiusPx), strokePx, StrokeCap.Round)
            drawLine(color, Offset(center.x - radiusPx, center.y), Offset(center.x - gap, center.y), strokePx, StrokeCap.Round)
            drawLine(color, Offset(center.x + gap, center.y), Offset(center.x + radiusPx, center.y), strokePx, StrokeCap.Round)
            drawCircle(color = color, radius = strokePx * 0.9f, center = center)
        }
        CrosshairStyle.T_CROSS -> {
            drawLine(color, Offset(center.x, center.y + gap * 0.8f), Offset(center.x, center.y + radiusPx), strokePx, StrokeCap.Round)
            drawLine(color, Offset(center.x - radiusPx, center.y), Offset(center.x - gap, center.y), strokePx, StrokeCap.Round)
            drawLine(color, Offset(center.x + gap, center.y), Offset(center.x + radiusPx, center.y), strokePx, StrokeCap.Round)
            drawCircle(color = color, radius = strokePx * 0.9f, center = center)
        }
        CrosshairStyle.DIAMOND -> {
            val path = Path().apply {
                moveTo(center.x, center.y - radiusPx)
                lineTo(center.x + radiusPx, center.y)
                lineTo(center.x, center.y + radiusPx)
                lineTo(center.x - radiusPx, center.y)
                close()
            }
            drawPath(path = path, color = color, style = Stroke(width = strokePx))
            drawCircle(color = color, radius = strokePx * 1.2f, center = center)
        }
    }
}

@Composable
fun FairPlayBanner(
    modifier: Modifier = Modifier,
) {
    val lime = MaterialTheme.colorScheme.tertiary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = lime.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, lime.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.VerifiedUser,
                contentDescription = null,
                tint = lime,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.fair_play_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = lime,
                )
                Text(
                    text = stringResource(R.string.fair_play_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
