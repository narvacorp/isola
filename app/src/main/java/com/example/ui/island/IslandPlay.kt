package com.example.ui.island

import android.animation.ValueAnimator
import android.os.PowerManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.launcher.live.Toy
import com.example.launcher.live.yoyo
import com.example.ui.theme.IsolaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.atan2

private const val FIRST_PLAY = 10_000L
private const val NEXT_PLAY = 60_000L

/** Il gioco in corso. Vive fuori dalla pillola, perche i giochi ne escono. */
internal class IslandPlay {
    var toy by mutableStateOf<Toy?>(null)
        private set
    private val clock = Animatable(0f)
    val time get() = clock.value

    /** Dove sta il giocattolo rispetto al centro della pillola, nelle unita dello sguardo. */
    val gaze: Offset
        get() = when (toy) {
            null -> Offset.Zero
            Toy.YOYO -> Offset(0.45f, 0.15f + 0.85f * yoyo(time))
            Toy.PLANE -> planeAt(time).let { Offset((it.x * 1.5f).coerceIn(-1f, 1f), it.y.coerceIn(0.01f, 1f)) }
        }

    suspend fun play(next: Toy) {
        try {
            clock.snapTo(0f)
            toy = next
            clock.animateTo(1f, tween(next.millis, easing = LinearEasing))
        } finally {
            toy = null
        }
    }
}

/** Gioca solo se [idle] e nessuno tocca lo schermo; al primo tocco mette via tutto. */
@Composable
internal fun rememberIslandPlay(idle: Boolean, touch: () -> Offset): IslandPlay {
    val play = remember { IslandPlay() }
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    LaunchedEffect(idle, touch, owner) {
        // Chi ha spento le animazioni non vuole sorprese.
        if (!idle || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        val power = context.getSystemService(PowerManager::class.java)
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var next = Toy.entries.random().ordinal
            snapshotFlow { touch() == Offset.Zero }.collectLatest { still ->
                if (!still) return@collectLatest
                delay(FIRST_PLAY)
                // Un giro per gioco e basta: poi gli occhi si addormentano.
                repeat(Toy.entries.size) {
                    // Con il risparmio energetico si sta fermi.
                    if (!power.isPowerSaveMode) play.play(Toy.entries[next++ % Toy.entries.size])
                    delay(NEXT_PLAY)
                }
            }
        }
    }
    return play
}

/** Si disegna sotto la pillola e non riceve tocchi: quello che c'e dietro resta usabile. */
@Composable
internal fun IslandPlayground(play: IslandPlay, centre: Dp, top: Dp, bottom: Dp, holeWidth: Dp, modifier: Modifier = Modifier) {
    val toy = play.toy ?: return
    val color = IsolaTheme.glass.accentCyan
    Canvas(modifier.clearAndSetSemantics { }) {
        val middle = Offset(size.width / 2 + centre.toPx(), bottom.toPx())
        when (toy) {
            Toy.YOYO -> yoyo(Offset(middle.x + holeWidth.toPx() / 2 + 17.dp.toPx(), middle.y), play.time, color)
            Toy.PLANE -> plane(Offset(middle.x, (top + (bottom - top) / 2).toPx()), middle.y, play.time)
        }
    }
}

private fun DrawScope.yoyo(hand: Offset, time: Float, color: Color) {
    val radius = 9.dp.toPx()
    val out = yoyo(time)
    if (out <= 0.02f) return
    val centre = Offset(hand.x, hand.y - radius + out * 104.dp.toPx())
    clipBelow(hand.y) {
        drawLine(Color.White.copy(alpha = 0.75f), hand, centre, 1.2.dp.toPx())
        drawCircle(Color.Black.copy(alpha = 0.25f), radius + 1.dp.toPx(), centre + Offset(0f, 1.5.dp.toPx()))
        drawCircle(color, radius, centre)
        // La striscia bianca fa vedere che gira.
        withTransform({ rotate(time * 5_400f, centre) }) {
            drawLine(Color.White, centre - Offset(radius * 0.62f, 0f), centre + Offset(radius * 0.62f, 0f), 2.4.dp.toPx(), StrokeCap.Round)
        }
        drawCircle(Color.White, radius * 0.24f, centre)
    }
}

private val flight = PathMeasure().apply {
    // Esce da sinistra, fa un giro della morte e rientra da destra. x: meta larghezza = 1, y: altezza del volo = 1.
    setPath(Path().apply {
        moveTo(-0.12f, 0f)
        cubicTo(-0.55f, 0.10f, -0.85f, 0.55f, -0.45f, 0.80f)
        cubicTo(-0.05f, 1.02f, 0.38f, 0.95f, 0.36f, 0.62f)
        cubicTo(0.34f, 0.34f, -0.06f, 0.36f, -0.04f, 0.66f)
        cubicTo(-0.02f, 0.98f, 0.62f, 1.00f, 0.72f, 0.62f)
        cubicTo(0.80f, 0.30f, 0.45f, 0.08f, 0.12f, 0f)
    }, false)
}

private fun planeAt(time: Float): Offset = flight.getPosition(flight.length * time.coerceIn(0f, 1f))

private fun DrawScope.plane(origin: Offset, edge: Float, time: Float) {
    fun place(at: Float) = planeAt(at).let { Offset(origin.x + it.x * minOf(size.width / 2, 210.dp.toPx()), origin.y + it.y * 175.dp.toPx()) }
    val here = place(time)
    val ahead = place(time + 0.01f) - place(time - 0.01f)
    clipBelow(edge) {
        val trail = Path().apply {
            for (step in 0..14) place(time - step * 0.011f).let { if (step == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) }
        }
        drawPath(trail, Color.White.copy(alpha = 0.45f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 6.dp.toPx()))))
        // Nasce e sparisce piccolo, vicino agli occhi.
        val grow = minOf(1f, 0.45f + time * 5, 0.45f + (1 - time) * 5)
        withTransform({
            translate(here.x, here.y)
            rotate(Math.toDegrees(atan2(ahead.y, ahead.x).toDouble()).toFloat(), Offset.Zero)
            // Sempre a pancia in giu, anche quando vola verso sinistra.
            scale(grow, if (ahead.x < 0) -grow else grow, Offset.Zero)
        }) {
            val unit = 1.dp.toPx()
            fun fold(color: Color, vararg points: Pair<Float, Float>) = drawPath(Path().apply {
                points.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x * unit, y * unit) else lineTo(x * unit, y * unit) }
                close()
            }, color)
            fold(Color(0xFF8FA0B4), 15f to 0f, -7f to 1f, -5f to 8f)
            fold(Color(0xFFC9D3DF), 15f to 0f, -8f to 1.5f, -11f to 4f)
            fold(Color.White, 15f to 0f, -13f to -9f, -8f to 1.5f)
        }
    }
}

private inline fun DrawScope.clipBelow(edge: Float, crossinline draw: DrawScope.() -> Unit) =
    withTransform({ clipRect(0f, edge, size.width, size.height) }) { draw() }
