package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalSixtyColors = staticCompositionLocalOf { LightSixtyPalette }

object SixtyTheme {
    val colors: SixtyColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalSixtyColors.current
}

private val LightSixtyColorScheme = lightColorScheme(
    primary = CobaltAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE9FF),
    onPrimaryContainer = LightPrimaryInk,
    secondary = BrandTeal,
    onSecondary = Color.White,
    secondaryContainer = LightRagGreenFill,
    onSecondaryContainer = LightPrimaryInk,
    tertiary = BrandEmerald,
    onTertiary = Color.White,
    background = LightAppCanvas,
    onBackground = LightPrimaryInk,
    surface = LightPureCard,
    onSurface = LightPrimaryInk,
    surfaceVariant = Color(0xFFEAF0F6),
    onSurfaceVariant = LightMutedInk,
    outline = LightSoftPillBorder,
    outlineVariant = LightHairlineDivider,
    error = LightRagRedDot,
    onError = Color.White,
    errorContainer = LightRagRedFill,
    onErrorContainer = LightPrimaryInk
)

private val DarkSixtyColorScheme = darkColorScheme(
    primary = CobaltAccentDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1A3158),
    onPrimaryContainer = DarkPrimaryInk,
    secondary = BrandTealDark,
    onSecondary = Color(0xFF06211A),
    secondaryContainer = DarkRagGreenFill,
    onSecondaryContainer = DarkPrimaryInk,
    tertiary = BrandGlowMint,
    onTertiary = Color(0xFF06211A),
    background = DarkAppCanvas,
    onBackground = DarkPrimaryInk,
    surface = DarkPureCard,
    onSurface = DarkPrimaryInk,
    surfaceVariant = Color(0xFF1E2938),
    onSurfaceVariant = DarkMutedInk,
    outline = DarkSoftPillBorder,
    outlineVariant = DarkHairlineDivider,
    error = DarkRagRedDot,
    onError = Color.White,
    errorContainer = DarkRagRedFill,
    onErrorContainer = DarkPrimaryInk
)

private val SixtyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SixtyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkSixtyPalette else LightSixtyPalette
    val colorScheme = if (darkTheme) DarkSixtyColorScheme else LightSixtyColorScheme

    CompositionLocalProvider(LocalSixtyColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SixtyTypography,
            shapes = SixtyShapes,
            content = content
        )
    }
}
