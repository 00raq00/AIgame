package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalBlueprintDarkScheme = darkColorScheme(
    primary = TacticalCyan,
    onPrimary = MidnightNavy,
    primaryContainer = TacticalCyanDark,
    onPrimaryContainer = FrostWhite,
    secondary = HolidayAmber,
    onSecondary = MidnightNavy,
    secondaryContainer = HolidayAmberDark,
    onSecondaryContainer = WarmGlowCream,
    tertiary = EvergreenPine,
    onTertiary = MidnightNavy,
    tertiaryContainer = EvergreenDark,
    onTertiaryContainer = FrostWhite,
    error = McCallisterCrimson,
    onError = FrostWhite,
    errorContainer = CrimsonDark,
    onErrorContainer = FrostWhite,
    background = MidnightNavy,
    onBackground = FrostWhite,
    surface = BlueprintSlate,
    onSurface = FrostWhite,
    surfaceVariant = BlueprintElevated,
    onSurfaceVariant = FrostMuted,
    outline = BlueprintBorder,
    outlineVariant = BlueprintCard,
)

private val TacticalShapes = Shapes(
    small = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
    medium = CutCornerShape(topStart = 7.dp, bottomEnd = 7.dp),
    large = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp),
    extraLarge = RoundedCornerShape(4.dp),
)

@Composable
fun KevinsTrapsTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TacticalBlueprintDarkScheme,
        typography = KevinsTrapsTypography,
        shapes = TacticalShapes,
        content = content,
    )
}
