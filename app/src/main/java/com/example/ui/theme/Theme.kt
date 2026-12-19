package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NeonDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = OnNeonCyan,
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = NeonCyanSoft,
    secondary = NeonMagenta,
    onSecondary = OnNeonMagenta,
    secondaryContainer = NeonMagentaContainer,
    onSecondaryContainer = NeonMagentaSoft,
    tertiary = VoltLime,
    onTertiary = OnVoltLime,
    tertiaryContainer = VoltLimeContainer,
    onTertiaryContainer = VoltLime,
    background = VoidBlack,
    onBackground = IceWhite,
    surface = PanelDark,
    onSurface = IceWhite,
    surfaceVariant = PanelElevated,
    onSurfaceVariant = SteelSlate,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = PanelDark,
    surfaceContainer = PanelSurface,
    surfaceContainerHigh = PanelElevated,
    surfaceContainerHighest = PanelHighest,
    outline = GridLine,
    outlineVariant = GridLineSubtle,
    error = OffCrimson,
    onError = IceWhite,
    errorContainer = OffCrimsonContainer,
    onErrorContainer = OffCrimson,
)

@Immutable
data class NeonExtendedColors(
    val amber: Color = SignalAmber,
    val amberContainer: Color = SignalAmberContainer,
    val mutedInk: Color = MutedSlate,
    val pureWhite: Color = IceWhite,
)

val LocalNeonColors = staticCompositionLocalOf { NeonExtendedColors() }

val ShanviShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp),
    large = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp, topEnd = 6.dp, bottomStart = 6.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ShanviPanelTheme(
    content: @Composable () -> Unit,
) {
    val extendedColors = NeonExtendedColors()
    CompositionLocalProvider(LocalNeonColors provides extendedColors) {
        MaterialTheme(
            colorScheme = NeonDarkColorScheme,
            typography = ShanviTypography,
            shapes = ShanviShapes,
            content = content,
        )
    }
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    ShanviPanelTheme(content = content)
}
