package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CrosshairColorOption
import com.example.data.CrosshairStyle
import com.example.data.DevicePreset
import com.example.data.SensitivitySettings
import com.example.data.TrainingCatalog
import com.example.ui.PanelUiState
import com.example.ui.components.FairPlayBanner
import com.example.ui.components.NeonHudCard
import com.example.ui.components.NeonSectionHeader
import com.example.ui.components.drawCrosshair
import com.example.ui.components.resolveCrosshairColor
import kotlin.math.roundToInt

@Composable
fun SetupScreen(
    uiState: PanelUiState,
    contentPadding: PaddingValues,
    onApplyPreset: (DevicePreset) -> Unit,
    onResetPreset: () -> Unit,
    onUpdateSensitivity: (SensitivitySettings) -> Unit,
    onSetFireButtonSize: (Int) -> Unit,
    onSetCrosshairStyle: (CrosshairStyle) -> Unit,
    onSetCrosshairColor: (CrosshairColorOption) -> Unit,
    onToggleAutoAim: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleGhostGuide: (Boolean) -> Unit,
    onSetupCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = uiState.preferences
    val sens = prefs.sensitivity
    val activePreset = TrainingCatalog.presetById(prefs.selectedPresetId)
    val cyan = MaterialTheme.colorScheme.primary
    val magenta = MaterialTheme.colorScheme.secondary
    val lime = MaterialTheme.colorScheme.tertiary

    val clipboardLabel = stringResource(R.string.clipboard_label)
    val presetLabel = stringResource(activePreset.labelRes)
    val generalLabel = stringResource(R.string.sens_general)
    val redDotLabel = stringResource(R.string.sens_red_dot)
    val scope2xLabel = stringResource(R.string.sens_2x)
    val scope4xLabel = stringResource(R.string.sens_4x)
    val sniperLabel = stringResource(R.string.sens_sniper)
    val freeLookLabel = stringResource(R.string.sens_free_look)
    val fireLabel = stringResource(R.string.fire_button_label)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("setup_screen_list"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "setup_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.setup_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.setup_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "presets_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonSectionHeader(
                        title = stringResource(R.string.section_presets),
                        accentColor = cyan,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TrainingCatalog.presets.forEach { preset ->
                            val selected = preset.id == prefs.selectedPresetId
                            FilterChip(
                                selected = selected,
                                onClick = { onApplyPreset(preset) },
                                label = {
                                    Text(
                                        text = stringResource(preset.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    selectedContainerColor = cyan.copy(alpha = 0.22f),
                                    selectedLabelColor = cyan,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = cyan,
                                ),
                                modifier = Modifier.testTag("preset_chip_${preset.id}"),
                            )
                        }
                    }
                    Text(
                        text = stringResource(activePreset.noteRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "sliders_section") {
                NeonHudCard(
                    accentColor = cyan.copy(alpha = 0.45f),
                    secondaryAccent = magenta.copy(alpha = 0.35f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        NeonSectionHeader(
                            title = stringResource(R.string.section_sliders),
                            accentColor = cyan,
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        SensitivitySliderRow(
                            label = generalLabel,
                            value = sens.general,
                            accent = cyan,
                            onValueChange = { onUpdateSensitivity(sens.copy(general = it)) },
                            testTag = "slider_general",
                        )
                        SensitivitySliderRow(
                            label = redDotLabel,
                            value = sens.redDot,
                            accent = magenta,
                            onValueChange = { onUpdateSensitivity(sens.copy(redDot = it)) },
                            testTag = "slider_red_dot",
                        )
                        SensitivitySliderRow(
                            label = scope2xLabel,
                            value = sens.scope2x,
                            accent = cyan,
                            onValueChange = { onUpdateSensitivity(sens.copy(scope2x = it)) },
                            testTag = "slider_2x",
                        )
                        SensitivitySliderRow(
                            label = scope4xLabel,
                            value = sens.scope4x,
                            accent = magenta,
                            onValueChange = { onUpdateSensitivity(sens.copy(scope4x = it)) },
                            testTag = "slider_4x",
                        )
                        SensitivitySliderRow(
                            label = sniperLabel,
                            value = sens.sniper,
                            accent = lime,
                            onValueChange = { onUpdateSensitivity(sens.copy(sniper = it)) },
                            testTag = "slider_sniper",
                        )
                        SensitivitySliderRow(
                            label = freeLookLabel,
                            value = sens.freeLook,
                            accent = cyan,
                            onValueChange = { onUpdateSensitivity(sens.copy(freeLook = it)) },
                            testTag = "slider_free_look",
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onResetPreset,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reset_preset_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_reset_preset),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Button(
                                onClick = {
                                    val summary = buildString {
                                        appendLine("SHANVI HEADSHOT PANEL ($presetLabel)")
                                        appendLine("$generalLabel: ${sens.general}")
                                        appendLine("$redDotLabel: ${sens.redDot}")
                                        appendLine("$scope2xLabel: ${sens.scope2x}")
                                        appendLine("$scope4xLabel: ${sens.scope4x}")
                                        appendLine("$sniperLabel: ${sens.sniper}")
                                        appendLine("$freeLookLabel: ${sens.freeLook}")
                                        append("$fireLabel: ${prefs.fireButtonSize}%")
                                    }
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText(clipboardLabel, summary))
                                    onSetupCopied()
                                },
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("copy_setup_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cyan,
                                    contentColor = MaterialTheme.colorScheme.background,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.btn_copy_setup),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "hud_preview_section") {
                NeonHudCard(
                    accentColor = magenta.copy(alpha = 0.45f),
                    secondaryAccent = cyan.copy(alpha = 0.35f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        NeonSectionHeader(
                            title = stringResource(R.string.section_hud_preview),
                            subtitle = stringResource(R.string.hud_preview_note),
                            accentColor = magenta,
                        )

                        // Live Fire Button & Reticle Preview Box
                        var draftFireSize by remember(prefs.fireButtonSize) {
                            mutableFloatStateOf(prefs.fireButtonSize.toFloat())
                        }
                        val displayFireSize = draftFireSize.roundToInt()
                        val reticleColor = resolveCrosshairColor(prefs.crosshairColor)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .padding(vertical = 16.dp, horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(84.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val visualDp = (displayFireSize * 1.2f).dp
                                Box(
                                    modifier = Modifier
                                        .size(visualDp)
                                        .clip(CircleShape)
                                        .background(cyan.copy(alpha = 0.14f))
                                        .border(2.dp, cyan, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = null,
                                        tint = cyan,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(56.dp)
                                    .background(MaterialTheme.colorScheme.outline),
                            )

                            Box(
                                modifier = Modifier.size(84.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCrosshair(
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        style = prefs.crosshairStyle,
                                        color = reticleColor,
                                        radiusPx = 18.dp.toPx(),
                                        strokePx = 2.6.dp.toPx(),
                                    )
                                }
                            }
                        }

                        // Fire button size slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = fireLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.fire_button_sweet_spot),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = lime,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.fire_button_value_format, displayFireSize),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = cyan,
                                )
                            }
                            Slider(
                                value = draftFireSize,
                                onValueChange = { draftFireSize = it },
                                onValueChangeFinished = { onSetFireButtonSize(draftFireSize.roundToInt()) },
                                valueRange = 38f..62f,
                                colors = SliderDefaults.colors(
                                    thumbColor = cyan,
                                    activeTrackColor = cyan,
                                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                ),
                                modifier = Modifier.testTag("slider_fire_button_size"),
                            )
                        }

                        Text(
                            text = stringResource(R.string.crosshair_style_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CrosshairStyle.entries.forEach { style ->
                                val selected = style == prefs.crosshairStyle
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetCrosshairStyle(style) },
                                    label = {
                                        Text(
                                            text = stringResource(style.labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                                    modifier = Modifier.testTag("reticle_style_${style.name.lowercase()}"),
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.crosshair_color_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CrosshairColorOption.entries.forEach { option ->
                                val swatchColor = resolveCrosshairColor(option)
                                val selected = option == prefs.crosshairColor
                                val colorName = stringResource(option.labelRes)
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(34.dp)
                                        .semantics { contentDescription = colorName }
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = CircleShape,
                                        )
                                        .clickable(role = Role.RadioButton) { onSetCrosshairColor(option) }
                                        .testTag("reticle_color_${option.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.background,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "preferences_section") {
                NeonHudCard(
                    accentColor = MaterialTheme.colorScheme.outline,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NeonSectionHeader(
                            title = stringResource(R.string.section_preferences),
                            accentColor = lime,
                        )
                        PreferenceSwitchRow(
                            title = stringResource(R.string.pref_training_title),
                            subtitle = stringResource(R.string.pref_training_sub),
                            checked = prefs.autoAimTrainingEnabled,
                            onCheckedChange = onToggleAutoAim,
                            accent = lime,
                            testTag = "pref_switch_training",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PreferenceSwitchRow(
                            title = stringResource(R.string.pref_haptics_title),
                            subtitle = stringResource(R.string.pref_haptics_sub),
                            checked = prefs.hapticFeedbackEnabled,
                            onCheckedChange = onToggleHaptics,
                            accent = cyan,
                            testTag = "pref_switch_haptics",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PreferenceSwitchRow(
                            title = stringResource(R.string.pref_ghost_title),
                            subtitle = stringResource(R.string.pref_ghost_sub),
                            checked = prefs.showGhostGuide,
                            onCheckedChange = onToggleGhostGuide,
                            accent = magenta,
                            testTag = "pref_switch_ghost",
                        )
                    }
                }
            }

            item(key = "setup_fair_play") {
                FairPlayBanner()
            }
        }
    }
}

@Composable
private fun SensitivitySliderRow(
    label: String,
    value: Int,
    accent: Color,
    onValueChange: (Int) -> Unit,
    testTag: String,
) {
    var draft by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = draft.roundToInt().toString(),
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
        }
        Slider(
            value = draft,
            onValueChange = { draft = it },
            onValueChangeFinished = { onValueChange(draft.roundToInt()) },
            valueRange = 0f..200f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.background,
                checkedTrackColor = accent,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
