package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AimExercise
import com.example.data.DragHeadshotTip
import com.example.data.ExerciseDifficulty
import com.example.data.PracticeMode
import com.example.data.TipCategory
import com.example.ui.PanelUiState
import com.example.ui.components.AutoAimTrainingToggleButton
import com.example.ui.components.DragPatternDiagram
import com.example.ui.components.FairPlayBanner
import com.example.ui.components.NeonHudCard
import com.example.ui.components.NeonSectionHeader
import com.example.ui.theme.LocalNeonColors

@Composable
fun PanelScreen(
    uiState: PanelUiState,
    isWideLayout: Boolean,
    contentPadding: PaddingValues,
    onToggleAutoAim: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleGhostGuide: (Boolean) -> Unit,
    onSelectTipCategory: (TipCategory) -> Unit,
    onOpenExercise: (AimExercise) -> Unit,
    onCloseExercise: () -> Unit,
    onToggleDrillTimer: () -> Unit,
    onResetDrillTimer: () -> Unit,
    onToggleExerciseComplete: (String) -> Unit,
    onNavigateToPractice: (PracticeMode?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val prefs = uiState.preferences

    fun triggerHaptic() {
        if (prefs.hapticFeedbackEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("panel_screen_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "hero_banner") {
                HeroBrandBanner()
            }

            item(key = "auto_aim_toggle") {
                AutoAimTrainingToggleButton(
                    enabled = prefs.autoAimTrainingEnabled,
                    onToggle = { next ->
                        triggerHaptic()
                        onToggleAutoAim(next)
                    },
                )
            }

            item(key = "quick_utility_row") {
                QuickUtilityStrip(
                    hapticsEnabled = prefs.hapticFeedbackEnabled,
                    ghostGuideEnabled = prefs.showGhostGuide,
                    onToggleHaptics = {
                        onToggleHaptics(!prefs.hapticFeedbackEnabled)
                    },
                    onToggleGhost = {
                        triggerHaptic()
                        onToggleGhostGuide(!prefs.showGhostGuide)
                    },
                    onOpenPad = {
                        triggerHaptic()
                        onNavigateToPractice(null)
                    },
                )
            }

            item(key = "training_body") {
                AnimatedContent(
                    targetState = prefs.autoAimTrainingEnabled,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 18 })
                            .togetherWith(fadeOut(tween(180)))
                    },
                    label = "training_module_visibility",
                ) { trainingEnabled ->
                    if (!trainingEnabled) {
                        StandbyTrainingCard(
                            onEnable = {
                                triggerHaptic()
                                onToggleAutoAim(true)
                            },
                        )
                    } else {
                        ActiveTrainingContent(
                            uiState = uiState,
                            isWideLayout = isWideLayout,
                            onSelectTipCategory = onSelectTipCategory,
                            onOpenExercise = { exercise ->
                                triggerHaptic()
                                onOpenExercise(exercise)
                            },
                            onOpenPad = {
                                triggerHaptic()
                                onNavigateToPractice(null)
                            },
                        )
                    }
                }
            }

            item(key = "fair_play_footer") {
                FairPlayBanner()
            }
        }
    }

    val activeExercise = uiState.drillTimer.activeExercise
    if (activeExercise != null) {
        ExerciseDetailBottomSheet(
            exercise = activeExercise,
            timerState = uiState.drillTimer,
            isCompleted = activeExercise.id in uiState.completedExerciseIds,
            onDismiss = onCloseExercise,
            onToggleTimer = {
                triggerHaptic()
                onToggleDrillTimer()
            },
            onResetTimer = onResetDrillTimer,
            onToggleComplete = {
                triggerHaptic()
                onToggleExerciseComplete(activeExercise.id)
            },
            onTryOnPad = {
                val mode = activeExercise.recommendedMode
                onCloseExercise()
                onNavigateToPractice(mode)
            },
        )
    }
}

@Composable
private fun HeroBrandBanner() {
    val cyan = MaterialTheme.colorScheme.primary
    val magenta = MaterialTheme.colorScheme.secondary
    val lime = MaterialTheme.colorScheme.tertiary
    val shape = CutCornerShape(topStart = 20.dp, bottomEnd = 20.dp, topEnd = 6.dp, bottomStart = 6.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(listOf(cyan.copy(alpha = 0.65f), magenta.copy(alpha = 0.65f))),
                shape = shape,
            ),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_hud_1797562750757),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                        0.58f to MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                        1.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.16f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = lime.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, lime.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(lime),
                        )
                        Text(
                            text = stringResource(R.string.badge_fair_play),
                            style = MaterialTheme.typography.labelSmall,
                            color = lime,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.badge_version),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(modifier = Modifier.fillMaxWidth(0.76f)) {
                Text(
                    text = stringResource(R.string.brand_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.brand_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = cyan.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun QuickUtilityStrip(
    hapticsEnabled: Boolean,
    ghostGuideEnabled: Boolean,
    onToggleHaptics: () -> Unit,
    onToggleGhost: () -> Unit,
    onOpenPad: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickUtilityTile(
            icon = Icons.Filled.Vibration,
            label = stringResource(R.string.quick_haptics),
            status = stringResource(if (hapticsEnabled) R.string.status_on else R.string.status_off),
            isActive = hapticsEnabled,
            activeColor = MaterialTheme.colorScheme.primary,
            onClick = onToggleHaptics,
            role = Role.Switch,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_haptics_toggle"),
        )
        QuickUtilityTile(
            icon = if (ghostGuideEnabled) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
            label = stringResource(R.string.quick_ghost_guide),
            status = stringResource(if (ghostGuideEnabled) R.string.status_on else R.string.status_off),
            isActive = ghostGuideEnabled,
            activeColor = MaterialTheme.colorScheme.primary,
            onClick = onToggleGhost,
            role = Role.Switch,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_ghost_toggle"),
        )
        QuickUtilityTile(
            icon = Icons.Filled.TouchApp,
            label = stringResource(R.string.quick_open_pad),
            status = stringResource(R.string.quick_launch),
            isActive = true,
            activeColor = MaterialTheme.colorScheme.secondary,
            onClick = onOpenPad,
            role = Role.Button,
            modifier = Modifier
                .weight(1f)
                .testTag("quick_open_pad_button"),
        )
    }
}

@Composable
private fun QuickUtilityTile(
    icon: ImageVector,
    label: String,
    status: String,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    role: Role,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isActive) activeColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
    val bgColor = if (isActive) {
        activeColor.copy(alpha = 0.10f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(role = role, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = if (isActive) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun StandbyTrainingCard(
    onEnable: () -> Unit,
) {
    val cyan = MaterialTheme.colorScheme.primary
    val magenta = MaterialTheme.colorScheme.secondary
    val lime = MaterialTheme.colorScheme.tertiary

    NeonHudCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("training_standby_card"),
        accentColor = cyan.copy(alpha = 0.35f),
        secondaryAccent = magenta.copy(alpha = 0.35f),
        showCornerTicks = true,
        tickColor = cyan.copy(alpha = 0.6f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(cyan.copy(alpha = 0.12f))
                    .border(1.5.dp, cyan.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PowerSettingsNew,
                    contentDescription = null,
                    tint = cyan,
                    modifier = Modifier.size(28.dp),
                )
            }

            Text(
                text = stringResource(R.string.standby_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.standby_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StandbyPill(text = stringResource(R.string.standby_pill_exercises), color = cyan)
                StandbyPill(text = stringResource(R.string.standby_pill_tips), color = magenta)
                StandbyPill(text = stringResource(R.string.standby_pill_manual), color = lime)
            }

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onEnable,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("standby_enable_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cyan,
                    contentColor = MaterialTheme.colorScheme.background,
                ),
                shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_enable_training),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun StandbyPill(
    text: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.40f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun ActiveTrainingContent(
    uiState: PanelUiState,
    isWideLayout: Boolean,
    onSelectTipCategory: (TipCategory) -> Unit,
    onOpenExercise: (AimExercise) -> Unit,
    onOpenPad: () -> Unit,
) {
    val cyan = MaterialTheme.colorScheme.primary
    val magenta = MaterialTheme.colorScheme.secondary
    val lime = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_training_content"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Session Progress Telemetry Bar
        NeonHudCard(
            accentColor = lime.copy(alpha = 0.45f),
            secondaryAccent = cyan.copy(alpha = 0.45f),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column {
                        Text(
                            text = stringResource(R.string.progress_drills_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.progress_drills_format,
                                uiState.completedExerciseIds.size,
                                uiState.exercises.size,
                            ),
                            style = MaterialTheme.typography.headlineMedium,
                            color = lime,
                            modifier = Modifier.testTag("drills_progress_text"),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.progress_time_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.progress_time_value),
                            style = MaterialTheme.typography.headlineMedium,
                            color = cyan,
                        )
                    }
                }

                Button(
                    onClick = onOpenPad,
                    modifier = Modifier.testTag("progress_open_pad_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = magenta.copy(alpha = 0.18f),
                        contentColor = magenta,
                    ),
                    border = BorderStroke(1.dp, magenta.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Route,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.btn_open_practice_pad),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }
        }

        // Section 1: Aiming Practice Exercises
        NeonSectionHeader(
            title = stringResource(R.string.section_exercises),
            subtitle = stringResource(R.string.section_exercises_hint),
            accentColor = cyan,
        )

        if (isWideLayout) {
            uiState.exercises.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { exercise ->
                        ExerciseCard(
                            exercise = exercise,
                            isCompleted = exercise.id in uiState.completedExerciseIds,
                            onClick = { onOpenExercise(exercise) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.exercises.forEach { exercise ->
                    ExerciseCard(
                        exercise = exercise,
                        isCompleted = exercise.id in uiState.completedExerciseIds,
                        onClick = { onOpenExercise(exercise) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Section 2: Drag-Headshot Tips
        NeonSectionHeader(
            title = stringResource(R.string.section_tips),
            subtitle = stringResource(R.string.section_tips_hint),
            accentColor = magenta,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TipCategory.entries.forEach { category ->
                val selected = uiState.selectedTipCategory == category
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTipCategory(category) },
                    label = {
                        Text(
                            text = stringResource(category.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = magenta.copy(alpha = 0.22f),
                        selectedLabelColor = magenta,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outline,
                        selectedBorderColor = magenta,
                    ),
                    modifier = Modifier.testTag("tip_filter_${category.name.lowercase()}"),
                )
            }
        }

        if (isWideLayout) {
            uiState.filteredTips.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { tip ->
                        DragTipCard(
                            tip = tip,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uiState.filteredTips.forEach { tip ->
                    DragTipCard(
                        tip = tip,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: AimExercise,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cyan = MaterialTheme.colorScheme.primary
    val lime = MaterialTheme.colorScheme.tertiary
    val magenta = MaterialTheme.colorScheme.secondary
    val amber = LocalNeonColors.current.amber

    val diffColor = when (exercise.difficulty) {
        ExerciseDifficulty.BEGINNER -> lime
        ExerciseDifficulty.INTERMEDIATE -> amber
        ExerciseDifficulty.PRO -> magenta
    }

    NeonHudCard(
        modifier = modifier.testTag("exercise_card_${exercise.id}"),
        accentColor = if (isCompleted) lime.copy(alpha = 0.65f) else cyan.copy(alpha = 0.45f),
        secondaryAccent = if (isCompleted) cyan.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DragPatternDiagram(
                pattern = exercise.pattern,
                animate = false,
                modifier = Modifier.size(width = 52.dp, height = 66.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = diffColor.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = stringResource(exercise.difficulty.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = diffColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        val durationText = if (exercise.durationSeconds % 60 == 0) {
                            stringResource(R.string.duration_min_format, exercise.durationSeconds / 60)
                        } else {
                            stringResource(R.string.duration_seconds_format, exercise.durationSeconds)
                        }
                        Text(
                            text = durationText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = stringResource(exercise.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = stringResource(exercise.summaryRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isCompleted) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = stringResource(R.string.badge_done),
                    tint = lime,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.badge_start),
                    tint = cyan,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun DragTipCard(
    tip: DragHeadshotTip,
    modifier: Modifier = Modifier,
) {
    val magenta = MaterialTheme.colorScheme.secondary
    val cyan = MaterialTheme.colorScheme.primary
    val lime = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error

    NeonHudCard(
        modifier = modifier.testTag("tip_card_${tip.id}"),
        accentColor = magenta.copy(alpha = 0.5f),
        secondaryAccent = cyan.copy(alpha = 0.35f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                DragPatternDiagram(
                    pattern = tip.pattern,
                    animate = true,
                    modifier = Modifier.size(width = 56.dp, height = 74.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(tip.category.labelRes).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = magenta,
                    )
                    Text(
                        text = stringResource(tip.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(tip.bodyRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TipGuidanceRow(
                    badge = stringResource(R.string.label_do),
                    text = stringResource(tip.doRes),
                    icon = Icons.Filled.Check,
                    accent = lime,
                )
                TipGuidanceRow(
                    badge = stringResource(R.string.label_avoid),
                    text = stringResource(tip.avoidRes),
                    icon = Icons.Filled.Close,
                    accent = error,
                )
            }
        }
    }
}

@Composable
private fun TipGuidanceRow(
    badge: String,
    text: String,
    icon: ImageVector,
    accent: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.09f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}
