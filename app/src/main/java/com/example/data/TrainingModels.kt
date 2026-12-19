package com.example.data

import androidx.annotation.StringRes
import com.example.R

enum class ExerciseDifficulty(@StringRes val labelRes: Int) {
    BEGINNER(R.string.diff_beginner),
    INTERMEDIATE(R.string.diff_intermediate),
    PRO(R.string.diff_pro),
}

enum class DragPatternType {
    STRAIGHT_UP,
    J_ROTATION,
    COLLAR_HOLD,
    DIAGONAL_TRACK,
    RECOIL_BURST,
    MICRO_DRAG,
}

enum class TipCategory(@StringRes val labelRes: Int) {
    ALL(R.string.cat_all),
    DRAG_PATH(R.string.cat_drag_path),
    CROSSHAIR(R.string.cat_crosshair),
    TIMING(R.string.cat_timing),
    HUD(R.string.cat_hud),
}

enum class PracticeMode(@StringRes val labelRes: Int) {
    STRAIGHT(R.string.mode_straight),
    J_DRAG(R.string.mode_j_drag),
    STRAFE(R.string.mode_strafe),
    FLICK(R.string.mode_flick),
}

enum class CrosshairStyle(@StringRes val labelRes: Int) {
    DOT(R.string.style_dot),
    CLASSIC(R.string.style_classic),
    T_CROSS(R.string.style_tcross),
    DIAMOND(R.string.style_diamond),
}

enum class CrosshairColorOption(@StringRes val labelRes: Int) {
    CYAN(R.string.color_cyan),
    MAGENTA(R.string.color_magenta),
    LIME(R.string.color_lime),
    AMBER(R.string.color_amber),
    WHITE(R.string.color_white),
}

data class AimExercise(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val weaponRes: Int,
    @StringRes val rangeRes: Int,
    @StringRes val repsRes: Int,
    @StringRes val summaryRes: Int,
    val stepResIds: List<Int>,
    val durationSeconds: Int,
    val difficulty: ExerciseDifficulty,
    val pattern: DragPatternType,
    val recommendedMode: PracticeMode,
)

data class DragHeadshotTip(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @StringRes val doRes: Int,
    @StringRes val avoidRes: Int,
    val category: TipCategory,
    val pattern: DragPatternType,
)

data class SensitivitySettings(
    val general: Int = 178,
    val redDot: Int = 162,
    val scope2x: Int = 148,
    val scope4x: Int = 132,
    val sniper: Int = 92,
    val freeLook: Int = 140,
)

data class DevicePreset(
    val id: String,
    @StringRes val labelRes: Int,
    @StringRes val noteRes: Int,
    val sensitivity: SensitivitySettings,
    val suggestedFireButton: Int,
)

data class PanelPreferences(
    val autoAimTrainingEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val showGhostGuide: Boolean = true,
    val selectedPresetId: String = "preset_6gb",
    val sensitivity: SensitivitySettings = SensitivitySettings(),
    val fireButtonSize: Int = 48,
    val crosshairStyle: CrosshairStyle = CrosshairStyle.CLASSIC,
    val crosshairColor: CrosshairColorOption = CrosshairColorOption.CYAN,
)
