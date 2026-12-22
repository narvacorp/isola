package com.example.ui.island

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.live.IslandMood
import com.example.launcher.live.Sky
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.delay
import java.util.Date

private val Moonlight = Color(0xFFC9D4FF)

/** La Island a riposo: ferma, ma dice come sta il telefono. Nessun fotogramma finche non cambia qualcosa. */
@Composable
internal fun IdleIslandPill(mood: IslandMood, holeWidth: Dp) {
    if (!mood.lively) return
    Box(Modifier.fillMaxSize()) {
        if (mood.charge != null) ChargeOutline(mood.charge)
        else if (mood.sky == Sky.HORIZON && !mood.quiet) HorizonGlow()
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                when {
                    mood.focusEndsAt != null -> Icon(Icons.Rounded.CenterFocusStrong, "Focus attivo", Modifier.size(15.dp), SolarAmber)
                    mood.quiet -> Icon(Icons.Rounded.Bedtime, "Non disturbare attivo", Modifier.size(15.dp), Moonlight)
                }
            }
            Spacer(Modifier.width(holeWidth))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                when {
                    mood.focusEndsAt != null -> SideText("${rememberMinutesLeft(mood.focusEndsAt)}′", SolarAmber)
                    mood.quiet && mood.nextAlarmAt != null -> SideText(clockText(mood.nextAlarmAt), Moonlight)
                    mood.sky == Sky.RAIN -> Icon(Icons.Rounded.Umbrella, "Sta piovendo", Modifier.size(14.dp), Color(0xFF8CCBFF))
                    mood.sky == Sky.SNOW -> Icon(Icons.Rounded.AcUnit, "Sta nevicando", Modifier.size(14.dp), Color.White)
                }
            }
        }
    }
}

@Composable
private fun SideText(text: String, color: Color) =
    Text(text, color = color, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)

@Composable
internal fun clockText(at: Long): String = DateFormat.getTimeFormat(LocalContext.current).format(Date(at))

/** Minuti che mancano: un solo aggiornamento al minuto. */
@Composable
internal fun rememberMinutesLeft(until: Long): Int {
    var now by remember(until) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        while (now < until) {
            delay((until - now) % 60_000L + 50L)
            now = System.currentTimeMillis()
        }
    }
    return ((until - now + 59_999L) / 60_000L).coerceAtLeast(0L).toInt()
}

/** Il bordo si riempie con la batteria, partendo dall'alto al centro. */
@Composable
private fun ChargeOutline(charge: Float) = Canvas(Modifier.fillMaxSize()) {
    val inset = 1.5.dp.toPx()
    val radius = size.height / 2 - inset
    val outline = Path().apply {
        moveTo(size.width / 2, inset)
        lineTo(size.width - inset - radius, inset)
        arcTo(Rect(size.width - inset - 2 * radius, inset, size.width - inset, size.height - inset), -90f, 180f, false)
        lineTo(inset + radius, size.height - inset)
        arcTo(Rect(inset, inset, inset + 2 * radius, size.height - inset), 90f, 180f, false)
        close()
    }
    val measure = PathMeasure().apply { setPath(outline, true) }
    val filled = Path().also { measure.getSegment(0f, measure.length * charge.coerceIn(0f, 1f), it, true) }
    drawPath(outline, Color.White.copy(alpha = 0.10f), style = Stroke(2.dp.toPx()))
    drawPath(filled, EmeraldMint, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
}

@Composable
private fun HorizonGlow() = Canvas(Modifier.fillMaxSize()) {
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFFFF8A5C), Color(0xFFFFC46B), Color(0xFFB77BFF))),
        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()), size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
        cornerRadius = CornerRadius(size.height / 2), style = Stroke(1.5.dp.toPx()), alpha = 0.8f,
    )
}

/** Due occhi ai lati della fotocamera: guardano in su verso l'avviso, sbattono le palpebre e lasciano il posto. */
@Composable
internal fun IslandEyes(holeWidth: Dp) {
    val look = remember { Animatable(0f) }
    val lid = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        lid.animateTo(1f, tween(170))
        look.animateTo(1f, tween(200))
        delay(280)
        lid.animateTo(0.08f, tween(70))
        lid.animateTo(1f, tween(110))
        look.animateTo(-1f, tween(240))
    }
    Canvas(Modifier.fillMaxSize()) {
        val eye = 15.dp.toPx()
        val away = holeWidth.toPx() / 2 + 20.dp.toPx()
        for (side in intArrayOf(-1, 1)) {
            val centre = Offset(size.width / 2 + side * away, size.height / 2)
            val height = eye * lid.value
            drawOval(Color.White, Offset(centre.x - eye / 2, centre.y - height / 2), Size(eye, height))
            if (lid.value > 0.4f) drawCircle(Color.Black, eye * 0.23f, centre + Offset(look.value * eye * 0.17f, -eye * 0.1f))
        }
    }
}
