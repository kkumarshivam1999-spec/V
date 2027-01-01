package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = AegeanTeal,
    onPrimary = SoftIvory,
    primaryContainer = MistTealContainer,
    onPrimaryContainer = OnMistTealContainer,
    secondary = Terracotta,
    onSecondary = SoftIvory,
    secondaryContainer = PeachContainer,
    onSecondaryContainer = OnPeachContainer,
    tertiary = IndigoSlate,
    onTertiary = SoftIvory,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = OnIndigoContainer,
    background = ParchmentBg,
    onBackground = InkText,
    surface = SoftIvory,
    onSurface = InkText,
    surfaceVariant = WarmSand,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = SoftIvory,
    surfaceContainerLow = ParchmentBg,
    surfaceContainer = WarmSand,
    surfaceContainerHigh = WarmSandHigh,
    outline = HairlineLight,
    outlineVariant = HairlineLight,
    error = ErrorCrimson,
    onError = SoftIvory,
    errorContainer = ErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTealPrimary,
    onPrimary = AegeanTealDark,
    primaryContainer = DarkTealContainer,
    onPrimaryContainer = OnDarkTealContainer,
    secondary = DarkTerracotta,
    onSecondary = DarkTerracottaContainer,
    secondaryContainer = DarkTerracottaContainer,
    onSecondaryContainer = OnDarkTerracottaContainer,
    tertiary = DarkIndigo,
    onTertiary = DarkIndigoContainer,
    tertiaryContainer = DarkIndigoContainer,
    onTertiaryContainer = DarkIndigo,
    background = MidnightInk,
    onBackground = PaperWhite,
    surface = ElevatedSlate,
    onSurface = PaperWhite,
    surfaceVariant = SurfaceSlate,
    onSurfaceVariant = MutedPaper,
    surfaceContainerLowest = MidnightInk,
    surfaceContainerLow = ElevatedSlate,
    surfaceContainer = SurfaceSlate,
    surfaceContainerHigh = SurfaceSlate,
    outline = HairlineDark,
    outlineVariant = HairlineDark,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DialectlyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
