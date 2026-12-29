package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexColorScheme = darkColorScheme(
    primary = PitchEmerald,
    onPrimary = StadiumDeep,
    primaryContainer = PitchDeep,
    onPrimaryContainer = PitchElectric,
    secondary = TrophyGold,
    onSecondary = StadiumDeep,
    secondaryContainer = TrophyGoldSoft,
    onSecondaryContainer = TrophyGold,
    tertiary = BroadcastCyan,
    onTertiary = StadiumDeep,
    tertiaryContainer = BroadcastCyanSoft,
    onTertiaryContainer = BroadcastCyan,
    background = StadiumMidnight,
    onBackground = BroadcastWhite,
    surface = StadiumSurface,
    onSurface = BroadcastWhite,
    surfaceVariant = StadiumSurfaceElevated,
    onSurfaceVariant = BroadcastMuted,
    surfaceContainerLowest = StadiumDeep,
    surfaceContainerLow = StadiumSurface,
    surfaceContainer = StadiumSurfaceElevated,
    surfaceContainerHigh = StadiumSurfaceHighlight,
    outline = StadiumBorder,
    outlineVariant = StadiumBorder.copy(alpha = 0.55f),
    error = AlertCrimson,
    onError = BroadcastWhite,
)

val ApexShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ApexPitchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ApexColorScheme,
        typography = ApexTypography,
        shapes = ApexShapes,
        content = content,
    )
}
