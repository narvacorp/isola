package com.example.ui.island

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.launcher.live.EyeProp
import com.example.ui.theme.IslandObsidian

private val Frame = Color(0xFFF1E6D0)
private val Dark = Color(0xFF14283A)
private val Tweed = Color(0xFFB98654)
private val TweedShade = Color(0xFF7F5633)
private val Nose = Color(0xFFFFA98F)
private val Brass = Color(0xFFE8B95A)

/** Quello che sta addosso a un occhio solo. Le misure sono quelle dell'occhio, che e largo 14 e alto 18. */
internal fun DrawScope.wearOn(prop: EyeProp, eye: Offset, side: Int, on: Float) {
    val dp = 1.dp.toPx()
    // Calano dall'alto.
    val at = eye - Offset(0f, (1 - on) * 30 * dp)
    val alpha = (on * 2).coerceIn(0f, 1f)
    fun glasses(width: Float, height: Float, round: Float, thick: Float, frame: Color, lens: Color?) {
        val corner = at - Offset(width / 2, height / 2)
        val radius = CornerRadius(round)
        if (lens != null) drawRoundRect(lens, corner, Size(width, height), radius, alpha = alpha * 0.94f)
        drawRoundRect(frame, corner, Size(width, height), radius, style = Stroke(thick), alpha = alpha)
    }
    when (prop) {
        EyeProp.SUNGLASSES -> {
            glasses(21 * dp, 19 * dp, 7 * dp, 1.6f * dp, Frame, Dark)
            for ((x, long) in listOf(-4f to 6f, 0f to 4f)) drawLine(
                Color.White, at + Offset((x + 1.5f) * dp, -long / 2 * dp), at + Offset((x - 1.5f) * dp, long / 2 * dp), 1.4f * dp, StrokeCap.Round, alpha = alpha * 0.75f,
            )
        }
        EyeProp.READING -> glasses(21 * dp, 21 * dp, 10.5f * dp, 1.7f * dp, Frame, null)
        EyeProp.DISGUISE -> {
            glasses(21 * dp, 20 * dp, 8 * dp, 2.2f * dp, Frame, null)
            // Le sopracciglia salgono verso il naso: stupite, mai arrabbiate.
            drawLine(TweedShade, at + Offset(side * 9 * dp, -11.5f * dp), at + Offset(-side * 6 * dp, -14 * dp), 3.4f * dp, StrokeCap.Round, alpha = alpha)
        }
        EyeProp.DETECTIVE -> if (side < 0) rotate(-8f, at) { cap(at - Offset(0f, 6.5f * dp), dp, alpha) }
        EyeProp.MAGNIFIER -> Unit
    }
}

/** Berretto a due visiere, con i paraorecchie annodati in cima. */
private fun DrawScope.cap(base: Offset, dp: Float, alpha: Float) {
    fun at(x: Float, y: Float) = base + Offset(x * dp, y * dp)
    for (way in intArrayOf(-1, 1)) drawPath(Path().apply {
        moveTo(at(way * 5f, -3f).x, at(0f, -3f).y)
        quadraticTo(at(way * 13f, -3f).x, at(0f, -3f).y, at(way * 14f, 2.2f).x, at(0f, 2.2f).y)
        quadraticTo(at(way * 9f, 0f).x, at(0f, 0f).y, at(way * 3f, 0.4f).x, at(0f, 0.4f).y)
        close()
    }, TweedShade, alpha)
    val dome = Path().apply { addArc(Rect(at(-9f, -10f), at(9f, 9f)), 180f, 180f); close() }
    drawPath(dome, Tweed, alpha)
    clipPath(dome) {
        for (x in intArrayOf(-4, 4)) drawLine(TweedShade, at(x.toFloat(), -11f), at(x * 1.5f, 0f), 0.9f * dp, alpha = alpha * 0.7f)
        drawLine(TweedShade, at(-10f, -5f), at(10f, -5f), 0.9f * dp, alpha = alpha * 0.7f)
    }
    for (way in intArrayOf(-1, 1)) drawOval(TweedShade, at(if (way < 0) -4.4f else 0f, -12f), Size(4.4f * dp, 3f * dp), alpha)
}

/**
 * Quello che unisce i due occhi. In mezzo c'e spesso la fotocamera: il ponte ci passa dietro, e con il travestimento
 * e proprio lei a fare il naso.
 */
internal fun DrawScope.wearBetween(prop: EyeProp, left: Offset, right: Offset, hole: Float, scale: Float, on: Float) {
    val dp = 1.dp.toPx()
    val fall = Offset(0f, (1 - on) * 30 * dp)
    val alpha = (on * 2).coerceIn(0f, 1f)
    val half = 10.5f * dp * scale
    if (prop == EyeProp.SUNGLASSES || prop == EyeProp.READING || prop == EyeProp.DISGUISE) {
        val rise = Offset(0f, 2 * dp * scale)
        drawLine(Frame, left + Offset(half, 0f) - rise - fall, right - Offset(half, 0f) - rise - fall, 1.7f * dp * scale, alpha = alpha)
    }
    if (prop != EyeProp.DISGUISE) return
    val centre = (left + right) / 2f - fall
    val radius = (hole / 2 + 1.5f * dp).coerceIn(5.5f * dp, size.height / 2 - 5 * dp)
    val under = centre.y + radius * 0.72f
    val wide = (right.x - left.x) / 2 - 1 * dp
    for (way in intArrayOf(-1, 1)) drawPath(Path().apply {
        moveTo(centre.x, under - 2.5f * dp)
        cubicTo(centre.x + way * wide * 0.45f, under - 4 * dp, centre.x + way * wide * 0.7f, under + 3 * dp, centre.x + way * wide, under - 1 * dp)
        cubicTo(centre.x + way * wide * 0.9f, under + 7 * dp, centre.x + way * wide * 0.3f, under + 7 * dp, centre.x, under + 3 * dp)
        close()
    }, Tweed, alpha)
    drawCircle(Nose, radius, centre, alpha)
    drawCircle(Color.White, radius * 0.16f, centre + Offset(-radius * 0.62f, -radius * 0.55f), alpha * 0.8f)
}

/** La lente: quello che sta sotto, disegnato da [eyes], si vede piu grande. */
internal fun DrawScope.magnifier(centre: Offset, size: Float, on: Float, eyes: DrawScope.() -> Unit) {
    val dp = 1.dp.toPx() * size
    val radius = 13 * dp * on
    if (radius < 1f) return
    val rim = centre + Offset(radius * 0.72f, radius * 0.72f)
    drawLine(TweedShade, rim, rim + Offset(7 * dp, 7 * dp), 4 * dp, StrokeCap.Round)
    val glass = Path().apply { addOval(Rect(centre, radius)) }
    drawPath(glass, IslandObsidian)
    clipPath(glass) {
        drawCircle(Color.White, radius, centre, 0.10f)
        eyes()
        drawArc(Color.White, 195f, 55f, false, centre - Offset(radius, radius) * 0.74f, Size(radius, radius) * 1.48f, 0.6f, Stroke(1.6f * dp, cap = StrokeCap.Round))
    }
    drawCircle(Brass, radius, centre, style = Stroke(2 * dp))
}
