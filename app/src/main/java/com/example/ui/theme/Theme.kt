package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VaaniDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = CyanPulseDark,
    primaryContainer = CyanContainer,
    onPrimaryContainer = OnCyanContainer,
    secondary = AuroraBlue,
    onSecondary = AuroraBlueDark,
    secondaryContainer = AuroraContainer,
    onSecondaryContainer = OnAuroraContainer,
    tertiary = SolarAmber,
    onTertiary = SolarAmberDark,
    tertiaryContainer = SolarContainer,
    onTertiaryContainer = OnSolarContainer,
    background = ObsidianDeep,
    onBackground = IceText,
    surface = ObsidianSurface,
    onSurface = IceText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = ObsidianDeep,
    surfaceContainerLow = ObsidianCardLow,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = ObsidianCardHighest,
    outline = GlassOutline,
    outlineVariant = GlassOutlineSubtle,
    error = CoralError,
    onError = CoralErrorDark,
    errorContainer = CoralErrorContainer,
    onErrorContainer = OnCoralErrorContainer
)

private val VaaniLightColorScheme = lightColorScheme(
    primary = TealDeep,
    onPrimary = Color.White,
    primaryContainer = TealLightContainer,
    onPrimaryContainer = OnTealLightContainer,
    secondary = CobaltDeep,
    onSecondary = Color.White,
    secondaryContainer = CobaltLightContainer,
    onSecondaryContainer = OnCobaltLightContainer,
    tertiary = AmberDeep,
    onTertiary = Color.White,
    tertiaryContainer = AmberLightContainer,
    onTertiaryContainer = OnAmberLightContainer,
    background = PorcelainBg,
    onBackground = InkDark,
    surface = PorcelainSurface,
    onSurface = InkDark,
    surfaceVariant = PorcelainCard,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PorcelainCardLow,
    surfaceContainer = PorcelainCard,
    surfaceContainerHigh = PorcelainCardHigh,
    surfaceContainerHighest = PorcelainCardHighest,
    outline = PorcelainOutline,
    outlineVariant = PorcelainOutlineSubtle,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonLightContainer,
    onErrorContainer = OnCrimsonLightContainer
)

val VaaniShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun VaaniTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) VaaniDarkColorScheme else VaaniLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VaaniTypography,
        shapes = VaaniShapes,
        content = content
    )
}
