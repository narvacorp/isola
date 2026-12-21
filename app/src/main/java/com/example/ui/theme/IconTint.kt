package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.lerp

/** Filtro delle icone delle app; null = colori originali. */
val LocalIconTint = staticCompositionLocalOf<ColorFilter?> { null }

fun iconTint(accent: Color): ColorFilter = ColorFilter.colorMatrix(ColorMatrix(duotone(accent)))

/** Dal chiaro allo scuro dell'icona, in due toni dello stesso colore. */
internal fun duotone(accent: Color): FloatArray {
    val dark = lerp(accent, Color.Black, 0.82f)
    val light = lerp(accent, Color.White, 0.45f)
    fun row(low: Float, high: Float) = floatArrayOf(0.299f * (high - low), 0.587f * (high - low), 0.114f * (high - low), 0f, low * 255f)
    return row(dark.red, light.red) + row(dark.green, light.green) + row(dark.blue, light.blue) + floatArrayOf(0f, 0f, 0f, 1f, 0f)
}
