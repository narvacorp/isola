package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.launcher.WallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Tinta piu presente tra i pixel saturi, resa luminosa quanto basta per testo e icone su fondo scuro. */
internal fun vividAccent(pixels: IntArray): Color? {
    val weight = FloatArray(24)
    val hueSum = FloatArray(24)
    val hsv = FloatArray(3)
    for (pixel in pixels) {
        android.graphics.Color.colorToHSV(pixel, hsv)
        val w = hsv[1] * hsv[2]
        if (w < 0.12f) continue
        val bin = (hsv[0] / 15f).toInt().coerceIn(0, 23)
        weight[bin] += w
        hueSum[bin] += w * hsv[0]
    }
    val best = weight.indices.maxBy { weight[it] }
    if (weight[best] < pixels.size * 0.01f) return null
    return Color.hsv((hueSum[best] / weight[best]).coerceIn(0f, 359.9f), 0.52f, 1f)
}

fun Bitmap.vividAccent(): Color? {
    val software = if (android.os.Build.VERSION.SDK_INT >= 26 && config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) ?: return null else this
    val small = Bitmap.createScaledBitmap(software, 48, 48, true)
    val pixels = IntArray(48 * 48)
    small.getPixels(pixels, 0, 48, 0, 0, 48, 48)
    return vividAccent(pixels)
}

@Composable
fun rememberWallpaperAccent(enabled: Boolean, preset: WallpaperPreset, customUri: String): Color? {
    val context = LocalContext.current.applicationContext
    return produceState<Color?>(null, enabled, preset, customUri) {
        value = if (!enabled) null else withContext(Dispatchers.IO) {
            runCatching { decodeSmall(context, preset, customUri)?.vividAccent() }.getOrNull()
        }
    }.value
}

@Composable
fun rememberArtAccent(art: ImageBitmap?, fallback: Color): Color =
    produceState(fallback, art) {
        value = art?.let { withContext(Dispatchers.Default) { runCatching { it.asAndroidBitmap().vividAccent() }.getOrNull() } }
            ?: fallback
    }.value

private fun decodeSmall(context: Context, preset: WallpaperPreset, customUri: String): Bitmap? {
    val options = BitmapFactory.Options().apply { inSampleSize = 8 }
    if (preset == WallpaperPreset.CUSTOM && customUri.isNotBlank()) {
        return context.contentResolver.openInputStream(Uri.parse(customUri))
            ?.use { BitmapFactory.decodeStream(it, null, options) }
    }
    val id = when (preset) {
        WallpaperPreset.DUSK -> R.drawable.img_wallpaper_dusk
        WallpaperPreset.EMERALD -> R.drawable.img_wallpaper_emerald
        else -> R.drawable.img_wallpaper_aurora
    }
    return BitmapFactory.decodeResource(context.resources, id, options)
}
