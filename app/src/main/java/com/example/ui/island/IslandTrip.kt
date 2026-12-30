package com.example.ui.island

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.example.launcher.live.EyeMood
import com.example.ui.theme.IsolaTheme
import com.example.ui.theme.IslandObsidian
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** L'icona che qualcuno sta spostando: chi trascina scrive qui, gli occhi leggono. */
class CarriedIcon {
    /** Centro dell'icona sullo schermo, null se nessuno trascina. */
    var at by mutableStateOf<Offset?>(null)
    /** Vero quando, lasciandola, nascerebbe una cartella. */
    var merging by mutableStateOf(false)
    /** Vero mentre gli occhi sono fuori: la pillola resta vuota. */
    internal var eyesOut by mutableStateOf(false)

    /** Vero se lasciandola e nata davvero una cartella. */
    private var joined = false

    fun join() { joined = true }
    internal fun takeJoined() = joined.also { joined = false }
    fun drop() { at = null; merging = false }
}

val LocalCarriedIcon = staticCompositionLocalOf<CarriedIcon> { error("Manca chi trasporta le icone") }

/** Gli occhi scendono dalla pillola, accompagnano l'icona e tornano a casa. Non riceve tocchi e da fermo non disegna. */
@Composable
internal fun IslandTrip(carried: CarriedIcon, home: () -> Offset, enabled: Boolean) {
    val place = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val size = remember { Animatable(0f) }
    val lid = remember { Animatable(1f) }
    val close = remember { Animatable(0f) }
    var mood by remember { mutableStateOf(EyeMood.CALM) }
    val tint = IsolaTheme.glass.accentCyan
    LaunchedEffect(carried, enabled) {
        // Con le animazioni spente, o con un avviso nella pillola, restano a casa.
        if (!enabled || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        try {
            snapshotFlow { carried.at != null }.collectLatest { moving ->
                if (moving) {
                    close.snapTo(0f)
                    if (!carried.eyesOut) { place.snapTo(home()); size.snapTo(0.6f) }
                    carried.takeJoined()
                    carried.eyesOut = true
                    mood = EyeMood.CALM
                } else if (carried.eyesOut) {
                    // Un sorriso a lavoro finito, poi a casa.
                    mood = EyeMood.HAPPY
                    if (carried.takeJoined()) {
                        // Due icone diventano una cosa sola, e loro fanno lo stesso.
                        close.animateTo(1f, tween(170))
                        delay(130)
                        close.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium))
                    } else delay(650)
                    mood = EyeMood.CALM
                    place.animateTo(home(), tween(420, easing = FastOutSlowInEasing))
                    carried.eyesOut = false
                }
            }
        } finally {
            carried.eyesOut = false
        }
    }
    LaunchedEffect(carried.eyesOut) {
        if (!carried.eyesOut) return@LaunchedEffect
        size.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
        while (true) {
            delay(2_600)
            lid.animateTo(0.08f)
            lid.animateTo(1f)
        }
    }
    if (!carried.eyesOut) return
    TripFollow(carried, place)
    Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        val centre = place.value
        val pill = Size(64.dp.toPx(), 34.dp.toPx())
        val target = carried.at
        // Senza pupille lo sguardo e tutto l'occhio che si sposta verso l'icona.
        val look = if (target == null) Offset.Zero else (target - centre).let { it / maxOf(it.getDistance(), 1f) }
        val face = if (target != null && carried.merging) EyeMood.WOW else mood
        scale(size.value, size.value, centre) {
            val corner = centre - Offset(pill.width / 2, pill.height / 2)
            val radius = CornerRadius(pill.height / 2)
            drawRoundRect(IslandObsidian, corner, pill, radius)
            drawRoundRect(Color.White.copy(alpha = 0.22f), corner, pill, radius, style = Stroke(1.dp.toPx()))
            for (side in intArrayOf(-1, 1)) {
                val eye = centre + Offset(side * (13.dp - 6.5.dp * close.value).toPx() + look.x * 4.dp.toPx(), look.y * 3.dp.toPx())
                scale(0.8f, 0.8f, eye) { eye(eye, side, face, tint, lid.value.coerceAtLeast(0.06f), 1f) }
            }
        }
    }
}

/** Sta sopra l'icona, mai sotto il dito; se in alto non c'e posto si mette di fianco. */
@Composable
private fun TripFollow(carried: CarriedIcon, place: Animatable<Offset, *>) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val width = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width.toFloat()
    LaunchedEffect(width, density) {
        snapshotFlow { carried.at }.collectLatest { at ->
            if (at == null) return@collectLatest
            val goal = with(density) { beside(at, width, 78.dp.toPx(), 40.dp.toPx(), 110.dp.toPx()) }
            place.snapTo(place.value + (goal - place.value) * 0.12f)
            place.animateTo(goal, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
        }
    }
}

/** Dove mettersi per guardare un'icona in [at]: sopra di [gap], oppure di lato quando sopra c'e la pillola ([roof]). */
internal fun beside(at: Offset, width: Float, gap: Float, half: Float, roof: Float): Offset {
    val up = at.y - gap
    if (up > roof) return Offset(at.x.coerceIn(half, width - half), up)
    val side = if (at.x < width / 2) 1 else -1
    return Offset(at.x + side * gap * 1.15f, at.y.coerceAtLeast(half))
}
