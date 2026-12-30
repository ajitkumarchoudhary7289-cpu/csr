package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SnapDarkColorScheme = darkColorScheme(
    primary = SnapYellow,
    onPrimary = ObsidianBlack,
    primaryContainer = SnapYellowContainerDark,
    onPrimaryContainer = SnapYellowBright,
    secondary = PureWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = GraphiteElevated,
    onSecondaryContainer = SoftWhite,
    tertiary = CyanAccent,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = CharcoalSurface,
    onSurface = PureWhite,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = MutedSilver,
    outline = SlateBorder,
    outlineVariant = GraphiteElevated,
    error = ErrorCrimson,
    onError = PureWhite,
)

private val SnapLightColorScheme = lightColorScheme(
    primary = SnapYellowDark,
    onPrimary = ObsidianBlack,
    primaryContainer = SnapYellowContainerLight,
    onPrimaryContainer = InkBlack,
    secondary = InkBlack,
    onSecondary = PureWhite,
    secondaryContainer = LightCard,
    onSecondaryContainer = InkBlack,
    tertiary = CyanAccent,
    onTertiary = ObsidianBlack,
    background = AlabasterBg,
    onBackground = InkBlack,
    surface = LightSurface,
    onSurface = InkBlack,
    surfaceVariant = LightCard,
    onSurfaceVariant = InkMuted,
    outline = LightBorder,
    outlineVariant = LightCard,
    error = ErrorCrimson,
    onError = PureWhite,
)

val SnapShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SnapFxProTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SnapDarkColorScheme else SnapLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SnapTypography,
        shapes = SnapShapes,
        content = content,
    )
}
