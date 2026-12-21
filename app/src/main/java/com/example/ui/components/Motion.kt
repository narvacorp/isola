package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember

/**
 * Oscillazione della modalita modifica. La transizione infinita esiste SOLO mentre [active] e vero:
 * una transizione composta ma non usata tiene comunque sveglio lo schermo a 120 Hz.
 * Leggere il valore dentro graphicsLayer, mai in composizione.
 */
@Composable
fun rememberWiggle(active: Boolean, degrees: Float, periodMs: Int): State<Float> {
    if (!active) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "wiggle").animateFloat(
        initialValue = -degrees,
        targetValue = degrees,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Reverse),
        label = "wiggleDeg",
    )
}
