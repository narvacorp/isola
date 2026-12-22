package com.example.ui.island

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.DisposableEffect
import android.view.ViewTreeObserver
import android.view.View
import android.graphics.Rect
import android.content.Context
import android.graphics.RectF
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import androidx.core.view.ViewCompat
import com.example.launcher.IslandTune
import kotlin.math.abs

/** Dove sta la Island e quanto spazio lascia alla fotocamera, su qualunque forma di schermo. */
@Immutable
data class IslandGeometry(
    val screenWidth: Dp,
    val statusBarHeight: Dp,
    val centerY: Dp,
    /** Scostamento orizzontale dal centro dello schermo. */
    val offsetX: Dp,
    /** Spazio da lasciare libero al centro della pillola; zero se la fotocamera non e li. */
    val holeWidth: Dp,
    /** Altezza della pillola chiusa. */
    val height: Dp,
    val extraWidth: Dp,
    /** Dove puo iniziare il contenuto delle pagine. */
    val contentTop: Dp,
    /** Riga di orologio e batteria disegnata da Isola, con i margini che evitano fotocamere laterali. */
    val stripY: Dp,
    val stripStart: Dp,
    val stripEnd: Dp,
    val cutouts: List<Cutout> = emptyList(),
) {
    val compactTop: Dp get() = centerY - height / 2
    val idleWidth: Dp get() = holeWidth + IDLE + extraWidth
    val compactWidth: Dp get() = holeWidth + COMPACT + extraWidth
    /** Fascia alta della scheda aperta, accanto alla fotocamera. */
    val headerHeight: Dp get() = maxOf(statusBarHeight - compactTop, height)

    /** Lo scostamento che tiene dentro lo schermo una pillola larga [width]. */
    fun offsetFor(width: Dp): Dp {
        val room = ((screenWidth - width) / 2 - MARGIN).coerceAtLeast(0.dp)
        return offsetX.coerceIn(-room, room)
    }

    /** Fascia alta di una scheda larga [card], nella posizione in cui si apre davvero: i ritagli non coprono mai i testi. */
    fun ears(card: Dp): IslandEars {
        val from = screenWidth.value / 2 + offsetFor(card).value - card.value / 2 + EDGE
        val to = from + card.value - 2 * EDGE
        var start = from
        var end = to
        var left = (from + to) / 2
        var right = left
        val low = compactTop.value + headerHeight.value
        for (c in cutouts.filter { it.right > from && it.left < to && it.top < low && it.bottom > compactTop.value }) when {
            c.left - from < SIDE -> start = maxOf(start, c.right + 6f)
            to - c.right < SIDE -> end = minOf(end, c.left - 6f)
            else -> { left = minOf(left, c.left - 4f); right = maxOf(right, c.right + 2f) }
        }
        return IslandEars(
            (start - from).dp, (to - end).dp, (left - start).coerceIn(40f, 120f).dp,
            ((end - right - 48f) / 24f).toInt().coerceIn(0, 4),
        )
    }

    companion object {
        private const val EDGE = 18f
        private const val SIDE = 72f
        internal val IDLE = 62.dp
        internal val COMPACT = 124.dp
        internal val MARGIN = 8.dp
    }
}

/** Margini in piu a inizio e fine, larghezza del testo a sinistra, miniature possibili a destra. */
@Immutable
data class IslandEars(val start: Dp, val end: Dp, val text: Dp, val slots: Int)

/** Un ritaglio dello schermo, in dp. */
@Immutable
data class Cutout(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val x get() = (left + right) / 2
    val y get() = (top + bottom) / 2
    val width get() = right - left
}

/**
 * Foro centrale: la pillola lo abbraccia. Foro o fori laterali: la pillola sta al centro, libera. Notch largo: sotto.
 * Nessun ritaglio: pillola sottile nella barra di stato. Le regolazioni a mano si sommano, ma la fotocamera resta
 * sempre in uno spazio vuoto e la pillola sempre dentro lo schermo.
 */
internal fun placeIsland(screen: Float, status: Float, cutouts: List<Cutout>, tune: IslandTune): IslandGeometry {
    val central = cutouts.filter { abs(it.x - screen / 2) < screen * 0.25f }.minByOrNull { abs(it.x - screen / 2) }
    val wide = central != null && central.width > screen * 0.3f
    val height = when {
        tune.height > 0 -> tune.height.toFloat()
        central != null && !wide -> (central.bottom - central.top + 8f).coerceIn(38f, IslandTune.MAX_HEIGHT.toFloat())
        else -> (status - 4f).coerceIn(30f, 38f)
    }
    val extra = tune.width.toFloat()
    val middle = when {
        central == null -> status / 2
        wide -> central.bottom + 4f + height / 2
        else -> central.y
    }
    var y = (middle + tune.dy).coerceAtLeast(height / 2 + 2f)
    val wanted = (if (central != null && !wide) central.x - screen / 2 else 0f) + tune.dx
    fun room(width: Float) = ((screen - width) / 2 - 8f).coerceAtLeast(0f)
    /** Spazio per la fotocamera a questa altezza; null se attorno non ci sta. */
    fun gapAt(y: Float): Float? {
        var gap = 0f
        // Allargandosi la pillola puo spostarsi o toccare un altro foro: si ripete finche non cambia piu nulla.
        while (gap + 124f + extra <= screen - 16f) {
            val width = gap + 124f + extra
            val x = screen / 2 + wanted.coerceIn(-room(width), room(width))
            val needed = cutouts.filter { it.right > x - width / 2 && it.left < x + width / 2 && it.bottom > y - height / 2 && it.top < y + height / 2 }
                .maxOfOrNull { 2 * maxOf(abs(it.left - x), abs(it.right - x)) } ?: 0f
            if (needed <= gap + 0.05f) return gap
            gap = needed
        }
        return null
    }
    val gap = gapAt(y) ?: 0f.also { y = maxOf(y, cutouts.maxOfOrNull { it.bottom + 4f + height / 2 } ?: y) }
    val width = gap + 124f + extra
    val inStrip = cutouts.filter { it.top < status }
    return IslandGeometry(
        screenWidth = screen.dp, statusBarHeight = status.dp, centerY = y.dp,
        offsetX = wanted.coerceIn(-room(width), room(width)).dp, holeWidth = gap.dp, height = height.dp, extraWidth = extra.dp,
        contentTop = maxOf(status + 8f, y + height / 2 + 6f).dp,
        stripY = (central?.takeIf { !wide }?.y ?: (status / 2)).coerceAtLeast(12f).dp,
        stripStart = maxOf(26f, inStrip.filter { it.x < screen * 0.25f }.maxOfOrNull { it.right + 8f } ?: 0f).dp,
        stripEnd = maxOf(26f, inStrip.filter { it.x > screen * 0.75f }.maxOfOrNull { screen - it.left + 8f } ?: 0f).dp,
        cutouts = cutouts,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun rememberIslandGeometry(tune: IslandTune): IslandGeometry {
    val view = LocalView.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val statusPx = WindowInsets.statusBarsIgnoringVisibility.getTop(density)
    // Le misure arrivano dopo il primo disegno e cambiano con pieghevoli, finestre e rotazioni: si rileggono a ogni impaginazione.
    var declared by remember(view) { mutableStateOf(readCutouts(view)) }
    DisposableEffect(view) {
        val refresh = ViewTreeObserver.OnGlobalLayoutListener { declared = readCutouts(view) }
        val observed = view.viewTreeObserver
        observed.addOnGlobalLayoutListener(refresh)
        refresh.onGlobalLayout()
        onDispose { (if (observed.isAlive) observed else view.viewTreeObserver).removeOnGlobalLayoutListener(refresh) }
    }
    val exact = remember(view, configuration) { cameraHoleFromSystem(view.context) }
    val cutouts = remember(declared, exact, density, statusPx) {
        val top = declared.rects.filter { it.top <= statusPx / 2 && !it.isEmpty }.map(::RectF)
        val hole = exact?.takeIf { it.right <= declared.width && it.bottom < statusPx * 2 }
        // Con una risoluzione ridotta il contorno del produttore e in altre misure: vale solo se combacia col ritaglio.
        val rects = when {
            hole == null -> top
            top.isEmpty() -> listOf(hole)
            else -> top.map { if (RectF.intersects(it, hole)) hole else it }.distinct()
        }
        with(density) { rects.map { Cutout(it.left.toDp().value, it.top.toDp().value, it.right.toDp().value, it.bottom.toDp().value) } }
    }
    val screen = with(density) { declared.width.toDp().value }
    val status = with(density) { statusPx.toDp().value }
    return remember(cutouts, screen, status, tune) { placeIsland(screen, status, cutouts, tune) }
}

private data class Declared(val width: Int, val rects: List<Rect>)

private fun readCutouts(view: View) = Declared(
    view.rootView.width.takeIf { it > 0 } ?: view.resources.displayMetrics.widthPixels,
    ViewCompat.getRootWindowInsets(view)?.displayCutout?.boundingRects.orEmpty().toList(),
)

/**
 * Contorno vero della fotocamera, lo stesso usato dal sistema per l'anello di protezione. Il ritaglio dichiarato
 * alle app e solo un rettangolo di sicurezza, spesso non centrato sul foro. null se il produttore non lo pubblica.
 */
private fun cameraHoleFromSystem(context: Context): RectF? = runCatching {
    val name = "com.android.systemui"
    val resources = context.packageManager.getResourcesForApplication(name)
    @Suppress("DiscouragedApi")
    val id = resources.getIdentifier("config_frontBuiltInDisplayCutoutProtection", "string", name)
    val path = resources.getString(id).takeIf { it.isNotBlank() } ?: return null
    RectF().also { PathParser.createPathFromPathData(path).computeBounds(it, true) }.takeIf { !it.isEmpty }
}.getOrNull()
