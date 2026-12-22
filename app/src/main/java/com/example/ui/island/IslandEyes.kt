package com.example.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.launcher.live.EyeMood
import com.example.ui.theme.IsolaTheme
import kotlinx.coroutines.delay

private val LoveRed = Color(0xFFFF5C7A)
private val LaughYellow = Color(0xFFFFD35C)
private val SleepBlue = Color(0xFF9DB4FF)

/**
 * Occhi luminosi da robottino, senza pupille: si aprono, danno un'occhiata, sbattono le palpebre e poi prendono
 * l'espressione del messaggio. Durano poco piu di un secondo e mezzo e finiscono da soli.
 */
@Composable
internal fun IslandEyes(holeWidth: Dp, mood: EyeMood, glance: Int = 0) {
    val tint = IsolaTheme.glass.accentCyan
    val lid = remember { Animatable(0f) }
    val look = remember { Animatable(0f) }
    val feel = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        lid.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
        if (glance != 0) {
            // Segue il dito verso la pagina nuova.
            look.animateTo(glance * 1.5f, tween(140))
            delay(330)
        } else {
            look.animateTo(-1f, tween(110))
            delay(90)
            look.animateTo(1f, tween(150))
            delay(90)
        }
        look.animateTo(0f, tween(90))
        lid.animateTo(0.1f, tween(60))
        // Cambia espressione a occhi chiusi, come fa chiunque.
        feel.snapTo(0.35f)
        lid.animateTo(1f, tween(90))
        feel.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
    }
    Canvas(Modifier.fillMaxSize()) {
        val away = holeWidth.toPx() / 2 + 20.dp.toPx()
        for (side in intArrayOf(-1, 1)) {
            val centre = Offset(size.width / 2 + side * away + look.value * 4.dp.toPx(), size.height / 2)
            eye(centre, side, mood, tint, lid.value.coerceAtLeast(0.06f), feel.value)
        }
    }
}

private fun DrawScope.eye(centre: Offset, side: Int, mood: EyeMood, tint: Color, lid: Float, feel: Float) {
    val on = feel.coerceIn(0f, 1f)
    val color = when (mood) {
        EyeMood.LOVE -> LoveRed
        EyeMood.LAUGH -> LaughYellow
        EyeMood.SLEEPY -> SleepBlue
        else -> tint
    }.let { if (on > 0.3f) it else tint }
    // Curiosita: un occhio grande e uno piccolo. Sorpresa: tutti e due spalancati.
    val grow = when (mood) {
        EyeMood.CURIOUS -> if (side < 0) 0.22f else -0.24f
        EyeMood.WOW -> 0.24f
        EyeMood.HAPPY -> 0.22f
        EyeMood.WINK -> if (side < 0) 0.12f else 0.22f
        else -> 0f
    } * feel
    val width = 14.dp.toPx() * (1 + grow)
    val height = 18.dp.toPx() * (1 + grow) * lid
    val paint = Brush.verticalGradient(listOf(lerp(color, Color.White, 0.45f), color), centre.y - 9.dp.toPx(), centre.y + 9.dp.toPx())
    // Un alone leggero: sembra uno schermo acceso.
    val halo = 17.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.30f), Color.Transparent), centre, halo), halo, centre)

    if (mood == EyeMood.LOVE && on > 0.3f) {
        drawPath(heart(centre, 20.dp.toPx() * (0.55f + 0.45f * feel)), paint)
        return
    }
    // L'occhiolino: uno resta aperto, l'altro si chiude in un sorriso.
    val smiling = mood == EyeMood.HAPPY || (mood == EyeMood.WINK && side > 0)
    if (mood == EyeMood.LAUGH && on > 0.3f) {
        // > <
        val w = 5.5.dp.toPx(); val h = 6.dp.toPx() * feel
        val chevron = Path().apply {
            moveTo(centre.x + side * w, centre.y - h)
            lineTo(centre.x - side * w, centre.y)
            lineTo(centre.x + side * w, centre.y + h)
        }
        drawPath(chevron, paint, style = Stroke(3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        return
    }
    // Tolta la guancia resta la meta alta: la si riporta al centro.
    val drop = if (smiling) height * 0.18f * on else 0f
    val box = Rect(Offset(centre.x - width / 2, centre.y - height / 2 + drop), Size(width, height))
    var shape = Path().apply { addRoundRect(RoundRect(box, CornerRadius(minOf(width * 0.42f, height / 2)))) }
    when {
        // La guancia sale e l'occhio diventa un sorriso.
        smiling -> {
            val radius = width * 0.62f
            val cheek = Offset(centre.x, box.bottom + radius - box.height * 0.52f * on)
            shape = Path.combine(PathOperation.Difference, shape, Path().apply { addOval(Rect(cheek, radius)) })
        }
        // La palpebra scende a meta.
        mood == EyeMood.SLEEPY -> shape = Path.combine(PathOperation.Difference, shape, Path().apply {
            addRect(Rect(box.left, box.top, box.right, box.top + box.height * 0.56f * on))
        })
        else -> Unit
    }
    drawPath(shape, paint)
}

private fun heart(c: Offset, s: Float) = Path().apply {
    val top = c.y - s * 0.20f
    moveTo(c.x, c.y + s * 0.42f)
    cubicTo(c.x - s * 0.85f, c.y - s * 0.10f, c.x - s * 0.38f, c.y - s * 0.68f, c.x, top)
    cubicTo(c.x + s * 0.38f, c.y - s * 0.68f, c.x + s * 0.85f, c.y - s * 0.10f, c.x, c.y + s * 0.42f)
    close()
}
