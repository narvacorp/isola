package com.example.ui.island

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

/** Posizione reale del foro della fotocamera: la Island gli si costruisce attorno. */
@Immutable
data class IslandGeometry(
    val centerY: Dp,
    /** Scostamento orizzontale del foro dal centro dello schermo. */
    val offsetX: Dp,
    /** Larghezza da lasciare libera al centro della pillola; zero se non c'e un foro centrale. */
    val holeWidth: Dp,
    val statusBarHeight: Dp,
) {
    val compactTop: Dp get() = (centerY - COMPACT_HEIGHT / 2).coerceAtLeast(2.dp)

    companion object {
        val COMPACT_HEIGHT = 38.dp
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun rememberIslandGeometry(verticalNudgeDp: Int = 0): IslandGeometry {
    val view = LocalView.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val statusPx = WindowInsets.statusBarsIgnoringVisibility.getTop(density)
    return remember(view, density, configuration, statusPx, verticalNudgeDp) {
        val screenWidth = view.rootView.width.takeIf { it > 0 } ?: view.resources.displayMetrics.widthPixels
        val exact = cameraHoleFromSystem(view.context)?.takeIf { it.centerX() < screenWidth && it.bottom < statusPx * 2 }
        val hole = exact ?: ViewCompat.getRootWindowInsets(view)?.displayCutout?.boundingRects
            ?.firstOrNull { it.top <= statusPx / 2 && it.left < screenWidth * 2 / 3 && it.right > screenWidth / 3 }
            ?.let(::RectF)
        with(density) {
            IslandGeometry(
                centerY = (hole?.centerY() ?: (statusPx / 2f)).toDp() + verticalNudgeDp.dp,
                offsetX = hole?.let { (it.centerX() - screenWidth / 2f).toDp() } ?: 0.dp,
                holeWidth = hole?.width()?.toDp() ?: 0.dp,
                statusBarHeight = statusPx.toDp(),
            )
        }
    }
}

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
