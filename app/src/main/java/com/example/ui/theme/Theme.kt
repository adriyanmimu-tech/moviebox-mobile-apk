package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorAlphaOutline = ObsidianBorder.copy(alpha = 0.72f)

private val CinePulseDarkColorScheme = darkColorScheme(
    primary = BrandEmerald,
    onPrimary = OnPureWhite,
    primaryContainer = BrandEmeraldTinted,
    onPrimaryContainer = TextPrimary,
    secondary = BrandCyan,
    onSecondary = OnPureWhite,
    secondaryContainer = ElectricCyanContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = VipGold,
    onTertiary = VipGoldOnPill,
    tertiaryContainer = VipGoldSurface,
    onTertiaryContainer = VipGold,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianSurfaceVariant,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ColorAlphaOutline,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary
)

private val CinePulseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CinePulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CinePulseDarkColorScheme,
        typography = CinePulseTypography,
        shapes = CinePulseShapes,
        content = content
    )
}
