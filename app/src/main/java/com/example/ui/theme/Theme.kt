package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GambitColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = OnGold,
    primaryContainer = ChampagneGoldDim,
    onPrimaryContainer = WarmIvory,
    secondary = ParchmentMuted,
    onSecondary = EspressoBg,
    secondaryContainer = EspressoSurfaceHighest,
    onSecondaryContainer = WarmIvory,
    tertiary = LegalSage,
    onTertiary = EspressoBg,
    background = EspressoBg,
    onBackground = WarmIvory,
    surface = EspressoSurface,
    onSurface = WarmIvory,
    surfaceVariant = EspressoSurfaceHigh,
    onSurfaceVariant = ParchmentMuted,
    surfaceContainerLowest = EspressoBg,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoSurfaceHigh,
    surfaceContainerHigh = EspressoSurfaceHighest,
    outline = OutlineSubtle,
    outlineVariant = OutlineStrong,
    error = CheckCrimson,
    onError = WarmIvory,
)

private val GambitShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun GambitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GambitColorScheme,
        typography = GambitTypography,
        shapes = GambitShapes,
        content = content,
    )
}
