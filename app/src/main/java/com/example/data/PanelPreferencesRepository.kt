package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.panelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shanvi_panel_prefs",
)

class PanelPreferencesRepository(
    private val context: Context,
) {
    private object Keys {
        val AUTO_AIM_TRAINING = booleanPreferencesKey("auto_aim_training_enabled")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback_enabled")
        val SHOW_GHOST_GUIDE = booleanPreferencesKey("show_ghost_guide")
        val SELECTED_PRESET = stringPreferencesKey("selected_preset_id")
        val SENS_GENERAL = intPreferencesKey("sens_general")
        val SENS_RED_DOT = intPreferencesKey("sens_red_dot")
        val SENS_2X = intPreferencesKey("sens_2x")
        val SENS_4X = intPreferencesKey("sens_4x")
        val SENS_SNIPER = intPreferencesKey("sens_sniper")
        val SENS_FREE_LOOK = intPreferencesKey("sens_free_look")
        val FIRE_BUTTON_SIZE = intPreferencesKey("fire_button_size")
        val CROSSHAIR_STYLE = stringPreferencesKey("crosshair_style")
        val CROSSHAIR_COLOR = stringPreferencesKey("crosshair_color")
    }

    val preferencesFlow: Flow<PanelPreferences> = context.panelDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val defaults = SensitivitySettings()
            val styleName = prefs[Keys.CROSSHAIR_STYLE]
            val colorName = prefs[Keys.CROSSHAIR_COLOR]
            PanelPreferences(
                autoAimTrainingEnabled = prefs[Keys.AUTO_AIM_TRAINING] ?: false,
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
                showGhostGuide = prefs[Keys.SHOW_GHOST_GUIDE] ?: true,
                selectedPresetId = prefs[Keys.SELECTED_PRESET] ?: "preset_6gb",
                sensitivity = SensitivitySettings(
                    general = prefs[Keys.SENS_GENERAL] ?: defaults.general,
                    redDot = prefs[Keys.SENS_RED_DOT] ?: defaults.redDot,
                    scope2x = prefs[Keys.SENS_2X] ?: defaults.scope2x,
                    scope4x = prefs[Keys.SENS_4X] ?: defaults.scope4x,
                    sniper = prefs[Keys.SENS_SNIPER] ?: defaults.sniper,
                    freeLook = prefs[Keys.SENS_FREE_LOOK] ?: defaults.freeLook,
                ),
                fireButtonSize = (prefs[Keys.FIRE_BUTTON_SIZE] ?: 48).coerceIn(38, 62),
                crosshairStyle = CrosshairStyle.entries.firstOrNull { it.name == styleName }
                    ?: CrosshairStyle.CLASSIC,
                crosshairColor = CrosshairColorOption.entries.firstOrNull { it.name == colorName }
                    ?: CrosshairColorOption.CYAN,
            )
        }

    suspend fun setAutoAimTrainingEnabled(enabled: Boolean) {
        context.panelDataStore.edit { it[Keys.AUTO_AIM_TRAINING] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.panelDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setShowGhostGuide(enabled: Boolean) {
        context.panelDataStore.edit { it[Keys.SHOW_GHOST_GUIDE] = enabled }
    }

    suspend fun applyPreset(preset: DevicePreset) {
        context.panelDataStore.edit { prefs ->
            prefs[Keys.SELECTED_PRESET] = preset.id
            prefs[Keys.SENS_GENERAL] = preset.sensitivity.general
            prefs[Keys.SENS_RED_DOT] = preset.sensitivity.redDot
            prefs[Keys.SENS_2X] = preset.sensitivity.scope2x
            prefs[Keys.SENS_4X] = preset.sensitivity.scope4x
            prefs[Keys.SENS_SNIPER] = preset.sensitivity.sniper
            prefs[Keys.SENS_FREE_LOOK] = preset.sensitivity.freeLook
            prefs[Keys.FIRE_BUTTON_SIZE] = preset.suggestedFireButton
        }
    }

    suspend fun updateSensitivity(updated: SensitivitySettings) {
        context.panelDataStore.edit { prefs ->
            prefs[Keys.SENS_GENERAL] = updated.general.coerceIn(0, 200)
            prefs[Keys.SENS_RED_DOT] = updated.redDot.coerceIn(0, 200)
            prefs[Keys.SENS_2X] = updated.scope2x.coerceIn(0, 200)
            prefs[Keys.SENS_4X] = updated.scope4x.coerceIn(0, 200)
            prefs[Keys.SENS_SNIPER] = updated.sniper.coerceIn(0, 200)
            prefs[Keys.SENS_FREE_LOOK] = updated.freeLook.coerceIn(0, 200)
        }
    }

    suspend fun setFireButtonSize(size: Int) {
        context.panelDataStore.edit { it[Keys.FIRE_BUTTON_SIZE] = size.coerceIn(38, 62) }
    }

    suspend fun setCrosshairStyle(style: CrosshairStyle) {
        context.panelDataStore.edit { it[Keys.CROSSHAIR_STYLE] = style.name }
    }

    suspend fun setCrosshairColor(color: CrosshairColorOption) {
        context.panelDataStore.edit { it[Keys.CROSSHAIR_COLOR] = color.name }
    }
}
