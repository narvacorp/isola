package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class GlassPalette(
    val fill: Color,
    val fillStrong: Color,
    val border: Color,
    val content: Color,
    val subContent: Color,
    val dockFill: Color,
    val accentCyan: Color,
    val accentViolet: Color,
    val accentCoral: Color,
    val accentMint: Color,
    val accentAmber: Color,
)

private val DarkGlassPalette = GlassPalette(
    fill = GlassDarkFill,
    fillStrong = GlassDarkFillStrong,
    border = GlassDarkBorder,
    content = GlassTextOnDark,
    subContent = GlassSubtextOnDark,
    dockFill = Color(0x78101628),
    accentCyan = AuroraCyan,
    accentViolet = IrisViolet,
    accentCoral = DuskCoral,
    accentMint = EmeraldMint,
    accentAmber = SolarAmber,
)

private val LightGlassPalette = GlassPalette(
    fill = GlassLightFill,
    fillStrong = GlassLightFillStrong,
    border = GlassLightBorder,
    content = Color(0xFF0E1424),
    subContent = Color(0xD933415C),
    dockFill = Color(0x94F0F5FF),
    accentCyan = Color(0xFF0077C2),
    accentViolet = Color(0xFF5D46D4),
    accentCoral = Color(0xFFD94158),
    accentMint = Color(0xFF0B9D6D),
    accentAmber = Color(0xFFC47B00),
)

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

private val DarkColorScheme = darkColorScheme(
    primary = AuroraCyan,
    onPrimary = Color(0xFF042030),
    secondary = IrisViolet,
    onSecondary = Color(0xFF1A1047),
    tertiary = EmeraldMint,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = SignalRed,
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0077C2),
    onPrimary = Color.White,
    secondary = Color(0xFF5D46D4),
    onSecondary = Color.White,
    tertiary = Color(0xFF0B9D6D),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = Color(0xFFD32F3F),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

object IsolaTheme {
    val glass: GlassPalette
        @Composable get() = LocalGlassPalette.current
}

@Composable
fun IsolaLauncherTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassPalette = if (darkTheme) DarkGlassPalette else LightGlassPalette

    CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
