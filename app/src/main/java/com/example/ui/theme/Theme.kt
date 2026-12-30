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
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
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
    accentCyan = Color(0xFF00666D),
    accentViolet = Color(0xFF5D46D4),
    accentCoral = Color(0xFFD94158),
    accentMint = Color(0xFF0B9D6D),
    accentAmber = Color(0xFFC47B00),
)

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

// I comandi sono neutri apposta: l'unica luce colorata e quella degli occhi e di cio che accade.
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF1F4F8),
    onPrimary = Color(0xFF12181F),
    primaryContainer = Color(0xFF394656),
    onPrimaryContainer = Color(0xFFF3F6F9),
    secondary = AuroraCyan,
    onSecondary = Color(0xFF002022),
    secondaryContainer = Color(0xFF252F3B),
    onSecondaryContainer = DarkOnSurface,
    surfaceContainerHighest = Color(0xFF252F3B),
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
    primary = Color(0xFF17212D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E1EA),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF00666D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0F7F9),
    onSecondaryContainer = Color(0xFF002D30),
    surfaceContainerHighest = Color(0xFFE9EFF5),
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
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

object IsolaTheme {
    val glass: GlassPalette
        @Composable get() = LocalGlassPalette.current
}

@Composable
fun IsolaLauncherTheme(
    darkTheme: Boolean = true,
    accent: Color? = null,
    content: @Composable () -> Unit,
) {
    // Nel tema chiaro l'accento dallo sfondo si scurisce, altrimenti sul vetro bianco non si legge.
    val target = when {
        accent == null -> if (darkTheme) DarkGlassPalette.accentCyan else LightGlassPalette.accentCyan
        darkTheme -> accent
        else -> lerp(accent, Color.Black, 0.45f)
    }
    val animated by animateColorAsState(target, tween(600), label = "accent")
    val colorScheme = (if (darkTheme) DarkColorScheme else LightColorScheme).copy(secondary = animated)
    val glassPalette = (if (darkTheme) DarkGlassPalette else LightGlassPalette).copy(accentCyan = animated)

    CompositionLocalProvider(LocalGlassPalette provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
