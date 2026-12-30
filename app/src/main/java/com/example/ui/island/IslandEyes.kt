package com.example.ui.island

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.CancellationException
import android.animation.ValueAnimator
import kotlinx.coroutines.flow.conflate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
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
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import android.os.SystemClock
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.example.launcher.live.EyeProp
import com.example.launcher.live.EyeWhim
import com.example.launcher.live.eyeWhim
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.launcher.live.Pulse
import com.example.launcher.live.next
import kotlin.random.Random

private val LoveRed = Color(0xFFFF5C7A)
private val LaughYellow = Color(0xFFFFD35C)
private val SleepBlue = Color(0xFF9DB4FF)

/**
 * Occhi luminosi da robottino, senza pupille: si aprono, danno un'occhiata, sbattono le palpebre e poi prendono
 * l'espressione del messaggio. Durano circa due secondi e finiscono da soli.
 */
@Composable
internal fun IslandEyes(holeWidth: Dp, mood: EyeMood, glance: Int = 0) {
    val tint = IsolaTheme.glass.accentCyan
    val lid = remember { Animatable(0f) }
    val look = remember { Animatable(0f) }
    val feel = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        lid.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = LIVELY))
        if (glance != 0) {
            // Segue il dito verso la pagina nuova.
            look.animateTo(glance * 1.5f, tween(190))
            delay(450)
        } else {
            look.animateTo(-1f, tween(150))
            delay(120)
            look.animateTo(1f, tween(200))
            delay(120)
        }
        look.animateTo(0f, tween(120))
        lid.animateTo(0.1f, tween(80))
        // Cambia espressione a occhi chiusi, come fa chiunque.
        feel.snapTo(0.35f)
        lid.animateTo(1f, tween(120))
        feel.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = LIVELY))
    }
    Canvas(Modifier.fillMaxSize()) {
        val away = holeWidth.toPx() / 2 + 20.dp.toPx()
        for (side in intArrayOf(-1, 1)) {
            val centre = Offset(size.width / 2 + side * away + look.value * 4.dp.toPx(), size.height / 2)
            eye(centre, side, mood, tint, lid.value.coerceAtLeast(0.06f), feel.value)
        }
    }
}

/**
 * Gli occhi che abitano la Island. Fermi non costano nulla: si disegna solo quando sbattono le palpebre, seguono il dito
 * fra le pagine o succede davvero qualcosa. Con le animazioni di sistema spente restano immobili.
 */
@Composable
internal fun LivingEyes(
    holeWidth: Dp, mood: EyeMood, scale: Float,
    /** Dove guardare: x da -1 a 1, y da 0 a 1 verso il basso. */
    gaze: () -> Offset,
    /** Cresce a ogni tocco sulla pillola. */
    tickle: Int,
    pulse: Pulse? = null,
    /** Quanto sono pieni, da 0 a 1: un avanzamento li riempie come due bicchieri. Null se non c'e niente in corso. */
    fill: Float? = null,
    /** Cambia quando compare qualcosa a sinistra: gli occhi ci danno un'occhiata. */
    news: Any? = null,
) {
    val tint = IsolaTheme.glass.accentCyan
    val lid = remember { Animatable(0.06f) }
    val look = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val feel = remember { Animatable(1f) }
    // Teso in alto se positivo, schiacciato se negativo: e quello che li fa sembrare di gomma.
    val stretch = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }
    val level = remember { Animatable(fill ?: 1f) }
    val slosh = remember { Animatable(0f) }
    val drop = remember { Animatable(0f) }
    val hops = remember { listOf(Animatable(0f), Animatable(0f)) }
    val shut = remember { listOf(Animatable(0f), Animatable(0f)) }
    var face by remember { mutableStateOf(mood) }
    val owner = LocalLifecycleOwner.current
    val busy by rememberUpdatedState(pulse != null || fill != null)
    val resting by rememberUpdatedState(mood)
    val petted by rememberUpdatedState(tickle)
    // Cambia espressione a occhi chiusi.
    LaunchedEffect(mood) {
        if (mood == face) return@LaunchedEffect
        yielding { lid.animateTo(0.1f, tween(100)) }
        face = mood
        feel.snapTo(0.35f)
        launch { lid.animateTo(1f, tween(150)) }
        feel.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = LIVELY))
    }
    LaunchedEffect(news) {
        if (news != null) {
            look.animateTo(Offset(-0.7f, 0f), tween(240))
            delay(750)
            look.animateTo(Offset.Zero, soft())
        }
    }
    LaunchedEffect(gaze) {
        snapshotFlow { gaze() }.drop(1).collectLatest {
            val target = Offset(it.x.coerceIn(-1f, 1f), it.y.coerceIn(0f, 1f))
            // Il dito cambia a ogni fotogramma e ogni volta la molla ripartirebbe da ferma: un passo subito, il resto poi.
            yielding {
                look.snapTo(look.value + (target - look.value) * 0.3f)
                look.animateTo(target, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
            }
        }
    }
    val stage = LocalEyeStage.current
    val touched = remember { tickle }
    LaunchedEffect(tickle) {
        // Mentre si riempiono restano un indicatore: il solletico aspetta.
        if (tickle == touched || fill != null) return@LaunchedEffect
        face = EyeMood.HAPPY
        feel.snapTo(1f)
        repeat(3) { tilt.animateTo(if (it % 2 == 0) 1f else -1f, tween(120)) }
        launch { stretch.boing(0.35f) }
        tilt.animateTo(0f, soft())
        delay(1350)
        yielding { lid.animateTo(0.1f, tween(90)) }
        face = resting
        lid.animateTo(1f, tween(150))
    }
    // Un accessorio per volta: quello del momento vince su quello che portano gia.
    var borrowed by remember { mutableStateOf<EyeProp?>(null) }
    var worn by remember { mutableStateOf<EyeProp?>(null) }
    val wear = remember { Animatable(0f) }
    // Dove sta la lente, -1 sull'occhio sinistro e 1 sul destro.
    val lens = remember { Animatable(-1f) }
    val wanted = if (pulse != null || fill != null || stage.discreet) null else borrowed ?: stage.steady
    LaunchedEffect(wanted) {
        val next = wanted.takeIf { ValueAnimator.areAnimatorsEnabled() }
        if (worn != next && worn != null) wear.animateTo(0f, tween(220))
        worn = next
        if (next != null) wear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = CALM))
    }
    val act = stage.act
    LaunchedEffect(act) {
        try {
            if (act == null || !act.fresh() || busy || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
            when (act.scene) {
                EyeScene.MORNING -> wakeUp(shut, stretch)
                EyeScene.DAZZLED -> dazzle(shut)
                EyeScene.SEARCH -> {
                    lens.snapTo(-1f)
                    borrowed = EyeProp.MAGNIFIER
                    delay(980)
                    lens.animateTo(1f, tween(1050))
                    delay(750)
                }
                EyeScene.DISGUISE -> {
                    borrowed = EyeProp.DISGUISE
                    delay(DISGUISED)
                }
                EyeScene.NOT_FOUND -> {
                    lens.snapTo(1f)
                    borrowed = EyeProp.DETECTIVE
                    delay(750)
                    yielding {
                    // Di qua no, di la nemmeno. Poco, perche la lente resti dentro la pillola.
                    look.animateTo(Offset(-0.5f, 0f), tween(260))
                    delay(210)
                    look.animateTo(Offset(0.4f, 0f), tween(360))
                    delay(210)
                    look.animateTo(Offset.Zero, soft())
                    }
                    delay(1050)
                }
            }
        } finally {
            borrowed = null
            // Interrotti a meta non devono restare chiusi.
            withContext(NonCancellable) { shut.forEach { it.snapTo(0f) } }
        }
    }
    // A ogni passo avanti cade una goccia, l'acqua ondeggia e il livello sale. Fra un passo e l'altro tutto fermo.
    val poured by rememberUpdatedState(fill)
    LaunchedEffect(Unit) {
        snapshotFlow { poured }.conflate().collect { to ->
            if (to == null) { level.snapTo(1f); return@collect }
            if (level.value > to) level.animateTo(to, tween(520))
            if (to == level.value) return@collect
            drop.snapTo(0f)
            drop.animateTo(1f, tween(390, easing = FastOutLinearInEasing))
            drop.snapTo(0f)
            launch { level.animateTo(to, tween(600)) }
            slosh.animateTo(1f, tween(140))
            slosh.animateTo(0f, spring(dampingRatio = 0.16f, stiffness = CALM))
        }
    }
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Senza animazioni di sistema: occhi aperti e fermi.
            if (!ValueAnimator.areAnimatorsEnabled()) { lid.snapTo(1f); return@repeatOnLifecycle }
            // Si svegliano di scatto, con un piccolo rimbalzo.
            launch { stretch.boing(0.3f) }
            yielding { lid.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = LIVELY)) }
            suspend fun blink() {
                lid.animateTo(0.08f, tween(100))
                lid.animateTo(1f, tween(160))
            }
            var alone = 0
            while (true) {
                delay(Random.nextLong(2_500L, 6_000L))
                if (gaze() != Offset.Zero) alone = 0
                // Dopo un minuto e mezzo senza compagnia si addormentano, e da li non si disegna piu nulla.
                if (++alone > NAP_AFTER) {
                    if (!busy) face = EyeMood.SLEEPY
                    val asleep = listOf(petted, resting, busy)
                    snapshotFlow { gaze() != Offset.Zero || listOf(petted, resting, busy) != asleep }.first { it }
                    if (face == EyeMood.SLEEPY) face = resting
                    alone = 0
                }
                yielding {
                // Chi dorme, balla o si riempie sbatte solo le palpebre.
                if (busy || face == EyeMood.SLEEPY || gaze() != Offset.Zero) { blink(); return@yielding }
                when (val whim = eyeWhim(Random.nextInt(100))) {
                    EyeWhim.BLINK -> blink()
                    EyeWhim.BLINK_TWICE -> { blink(); blink() }
                    EyeWhim.LOOK_AROUND -> {
                        val way = if (Random.nextBoolean()) 1f else -1f
                        look.animateTo(Offset(way * 0.9f, 0f), soft())
                        delay(750)
                        blink()
                        look.animateTo(Offset(-way * 0.9f, 0f), soft())
                        delay(600)
                        look.animateTo(Offset.Zero, soft())
                    }
                    EyeWhim.PEEK_DOWN -> {
                        look.animateTo(Offset(0f, 1f), soft())
                        delay(1050)
                        blink()
                        look.animateTo(Offset.Zero, soft())
                    }
                    EyeWhim.TILT -> {
                        tilt.animateTo(if (Random.nextBoolean()) 1f else -1f, soft())
                        delay(900)
                        blink()
                        tilt.animateTo(0f, soft())
                    }
                    EyeWhim.HOP -> hops.forEachIndexed { eye, hop ->
                        launch { delay(eye * 140L); hop.animateTo(1f, tween(160)); hop.animateTo(0f, tween(220)); if (eye == 1) stretch.boing(-0.25f) }
                    }
                    EyeWhim.WINK, EyeWhim.TENDER -> {
                        val before = face
                        val act = if (whim == EyeWhim.WINK) EyeMood.WINK else EyeMood.TENDER
                        face = act
                        feel.snapTo(0.3f)
                        feel.animateTo(1f, soft())
                        delay(if (act == EyeMood.WINK) 520 else 1_600)
                        if (face == act) face = before
                        feel.snapTo(1f)
                    }
                }
                }
            }
        }
    }
    LaunchedEffect(pulse, owner) {
        if (pulse == null || fill != null || !ValueAnimator.areAnimatorsEnabled()) return@LaunchedEffect
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val (wait, beat) = pulse.next(SystemClock.elapsedRealtime())
                delay(wait)
                // Il primo della misura lo saltano insieme, gli altri uno per volta.
                hops.forEachIndexed { eye, hop ->
                    if (beat == 0 || beat % 2 == eye) launch {
                        hop.animateTo(1f, tween(50))
                        hop.animateTo(0f, tween(130))
                    }
                }
            }
        }
    }
    val place: DrawScope.(Int) -> Offset = { side ->
        val away = holeWidth.toPx() / 2 + (if (scale < 0.75f) 12.dp else 17.dp).toPx()
        val gone = if (fill == null) look.value else Offset.Zero
        // Il berretto ha bisogno di un po' di posto sopra.
        val hat = if (worn == EyeProp.DETECTIVE) 2.5.dp.toPx() * scale * wear.value else 0f
        Offset(
            size.width / 2 + side * away + gone.x * 6.dp.toPx() * scale,
            size.height / 2 + hat - hops[if (side < 0) 0 else 1].value * 5.dp.toPx() + gone.y * 3.dp.toPx() * scale + side * tilt.value * 3.dp.toPx() * scale,
        )
    }
    val both: DrawScope.() -> Unit = {
        val water = if (fill == null) null else Water(level.value, slosh.value, drop.value)
        for (side in intArrayOf(-1, 1)) {
            val centre = place(side)
            // Chi guarda di lato ha l'occhio lontano un poco piu piccolo, chi salta si allunga.
            val tall = stretch.value + hops[if (side < 0) 0 else 1].value / 4
            val near = 1f + (if (fill == null) side * look.value.x else 0f) * 0.10f
            // Piega la testa: tutti e due gli occhi ruotano insieme.
            rotate(tilt.value * 13f + side * LEAN, centre) {
                scale(scale * near * (1f - tall * 0.5f), scale * near * (1f + tall), centre) { eye(centre, side, face, tint, (lid.value * (1f - shut[if (side < 0) 0 else 1].value)).coerceAtLeast(0.06f), feel.value, water) }
            }
        }
    }
    // Gli accessori stanno sopra la pillola e possono uscirne: li disegna [IslandGear], con le stesse misure.
    val gear: DrawScope.() -> Unit = gear@{
        val prop = worn ?: return@gear
        val left = place(-1)
        val right = place(1)
        wearBetween(prop, left, right, holeWidth.toPx(), scale, wear.value)
        for (side in intArrayOf(-1, 1)) (if (side < 0) left else right).let { centre ->
            rotate(tilt.value * 13f, centre) { scale(scale, scale, centre) { wearOn(prop, centre, side, wear.value) } }
        }
        if (prop == EyeProp.MAGNIFIER || prop == EyeProp.DETECTIVE) {
            val centre = left + (right - left) * ((lens.value + 1) / 2)
            magnifier(centre, lens.value, scale, wear.value.coerceIn(0f, 1.1f)) { scale(1.35f, 1.35f, centre, both) }
        }
    }
    SideEffect { stage.gear = EyeStage.Gear(wear, gear) }
    DisposableEffect(stage) { onDispose { if (stage.gear?.owner === wear) stage.gear = null } }
    Canvas(Modifier.fillMaxSize().clearAndSetSemantics { }) { both() }
}

/** Gli accessori degli occhi, sopra la pillola e senza ritaglio. Va messo grande quanto lei; non riceve tocchi. */
@Composable
internal fun IslandGear(modifier: Modifier) {
    val stage = LocalEyeStage.current
    Canvas(modifier.clearAndSetSemantics { }) { stage.gear?.draw?.invoke(this) }
}

internal class Water(val level: Float, val slosh: Float, val drop: Float)

/** Quanto sono rigide le molle: piu basso, piu calmo. */
private const val CALM = 200f
private const val LIVELY = 700f

/** Circa ottanta secondi di battiti di ciglia. */
private const val NAP_AFTER = 19

/** Due gesti sullo stesso occhio: vince l'ultimo, ma chi perde continua a vivere invece di fermarsi per sempre. */
private suspend inline fun yielding(act: () -> Unit) {
    try { act() } catch (_: CancellationException) { currentCoroutineContext().ensureActive() }
}

private fun <T> soft() = spring<T>(dampingRatio = 0.5f, stiffness = CALM)

private suspend fun Animatable<Float, AnimationVector1D>.boing(by: Float) {
    animateTo(by, tween(140))
    animateTo(0f, spring(dampingRatio = 0.3f, stiffness = LIVELY))
}

/** Quanto spazio tengono per se, per lato, quando dividono la pillola con altro. */
internal val EYES_ROOM = 20.dp
/** Appena inclinati all'infuori, in gradi: da soli bastano a renderli dolci. */
private const val LEAN = 5f
/** La stessa inclinazione, come pendenza: l'acqua resta in piano anche se l'occhio pende. */
private const val LEVEL = 0.0875f
internal const val EYES_SMALL = 0.68f
internal const val EYES_ALONE = 0.85f

internal fun DrawScope.eye(centre: Offset, side: Int, mood: EyeMood, tint: Color, lid: Float, feel: Float, water: Water? = null) {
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
        EyeMood.TENDER -> 0.14f
        EyeMood.HAPPY -> 0.22f
        EyeMood.WINK -> if (side < 0) 0.12f else 0.22f
        else -> 0f
    } * feel
    val width = 14.dp.toPx() * (1 + grow)
    // L'occhiolino e una palpebra chiusa, non mezzo sorriso.
    val shutting = if (mood == EyeMood.WINK && side > 0) 1f - 0.8f * on else 1f
    val height = 18.dp.toPx() * (1 + grow) * lid * shutting
    val paint = Brush.verticalGradient(listOf(lerp(color, Color.White, 0.45f), color), centre.y - 9.dp.toPx(), centre.y + 9.dp.toPx())
    // Un alone leggero: sembra uno schermo acceso.
    val halo = 17.dp.toPx()
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = if (water == null) 0.30f else 0.10f + 0.20f * water.level), Color.Transparent), centre, halo), halo, centre)

    if (mood == EyeMood.LOVE && on > 0.3f) {
        drawPath(heart(centre, 20.dp.toPx() * (0.55f + 0.45f * feel)), paint)
        return
    }
    // L'occhiolino: uno resta aperto, l'altro si chiude in un sorriso.
    val smiling = mood == EyeMood.HAPPY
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
    val box = Rect(Offset(centre.x - width / 2, centre.y - height / 2), Size(width, height))
    if (smiling && on > 0.3f) {
        // Contenti: resta l'occhio di sempre, spinto in su dalla guancia. Il contorno tondo ammorbidisce gli angoli.
        val soft = 1.8.dp.toPx()
        val inner = box.deflate(minOf(soft, box.height / 2.1f))
        val rise = inner.height * 0.42f * on
        val smile = Path.combine(
            PathOperation.Difference,
            Path().apply { addRoundRect(RoundRect(inner, CornerRadius(minOf(inner.width * 0.45f, inner.height / 2)))) },
            Path().apply { addOval(Rect(centre.x - inner.width * 0.8f, inner.bottom - rise, centre.x + inner.width * 0.8f, inner.bottom + rise)) },
        )
        drawPath(smile, paint)
        drawPath(smile, paint, style = Stroke(soft * 2, join = StrokeJoin.Round))
        return
    }
    var shape = Path().apply { addRoundRect(RoundRect(box, CornerRadius(minOf(width * 0.42f, height / 2)))) }
    when {
        // La palpebra scende a meta.
        mood == EyeMood.SLEEPY -> shape = Path.combine(PathOperation.Difference, shape, Path().apply {
            addRect(Rect(box.left, box.top, box.right, box.top + box.height * 0.56f * on))
        })
        // Palpebre oblique, sempre giu verso fuori: giu verso il naso sembrano cattivi.
        mood == EyeMood.TENDER -> {
            val outer = 0.46f
            val inner = 0.02f
            val (left, right) = if (side < 0) outer to inner else inner to outer
            shape = Path.combine(PathOperation.Difference, shape, Path().apply {
                moveTo(box.left - 1f, box.top - 1f)
                lineTo(box.right + 1f, box.top - 1f)
                lineTo(box.right + 1f, box.top + box.height * right * on)
                lineTo(box.left - 1f, box.top + box.height * left * on)
                close()
            })
        }
        else -> Unit
    }
    if (water == null) { drawPath(shape, paint); return }
    // Il vetro resta visibile anche da vuoto, cosi gli occhi ci sono sempre.
    drawPath(shape, color.copy(alpha = 0.26f))
    val surface = box.bottom - box.height * water.level
    // Pieno o vuoto non ondeggia: l'onda non deve scoprire il fondo ne uscire dal bordo.
    val wave = side * (water.slosh * 2.2.dp.toPx() + width / 2 * LEVEL) * minOf(1f, water.level * 5, (1 - water.level) * 5)
    clipPath(shape) {
        drawPath(Path().apply {
            moveTo(box.left, surface + wave)
            cubicTo(box.left + width * 0.35f, surface + wave, box.right - width * 0.35f, surface - wave, box.right, surface - wave)
            lineTo(box.right, box.bottom)
            lineTo(box.left, box.bottom)
            close()
        }, paint)
        if (water.drop > 0f) drawCircle(lerp(color, Color.White, 0.45f), 1.8.dp.toPx(), Offset(centre.x, box.top + (surface - box.top) * water.drop))
    }
}

private fun heart(c: Offset, s: Float) = Path().apply {
    val top = c.y - s * 0.20f
    moveTo(c.x, c.y + s * 0.42f)
    cubicTo(c.x - s * 0.85f, c.y - s * 0.10f, c.x - s * 0.38f, c.y - s * 0.68f, c.x, top)
    cubicTo(c.x + s * 0.38f, c.y - s * 0.68f, c.x + s * 0.85f, c.y - s * 0.10f, c.x, c.y + s * 0.42f)
    close()
}
