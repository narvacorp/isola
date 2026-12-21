package com.example.launcher

import kotlin.math.ceil
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.File
import kotlin.math.max

/** La foto scelta come sfondo, copiata dentro Isola: cancellarla dalla galleria non lascia la home al buio. */
internal class WallpaperStore(private val context: Context) {
    private val folder = File(context.filesDir, "wallpaper")

    /** Da chiamare fuori dal thread principale; null se il file non e un'immagine leggibile. */
    fun import(source: Uri): String? = runCatching {
        val metrics = context.resources.displayMetrics
        val bitmap = read(source, metrics.widthPixels, metrics.heightPixels)
        folder.mkdirs()
        // Nome sempre nuovo: cosi lo sfondo si aggiorna anche scegliendo due volte la stessa foto.
        val target = File(folder, "photo-${System.currentTimeMillis()}.jpg")
        val saved = target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        bitmap.recycle()
        if (saved) Uri.fromFile(target).toString() else null
    }.getOrNull()

    /** Le copie precedenti si tolgono solo dopo che la nuova scelta e stata salvata. */
    fun keepOnly(uri: String) {
        val name = Uri.parse(uri).lastPathSegment
        folder.listFiles()?.filter { it.name != name }?.forEach { it.delete() }
    }

    private fun read(source: Uri, width: Int, height: Int): Bitmap {
        if (Build.VERSION.SDK_INT >= 28) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, source)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = coverScale(info.size.width, info.size.height, width, height)
                decoder.setTargetSize(ceil(info.size.width * scale).toInt(), ceil(info.size.height * scale).toInt())
            }
        }
        fun open() = checkNotNull(context.contentResolver.openInputStream(source))
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, options) }
        val scale = coverScale(options.outWidth, options.outHeight, width, height)
        val sample = BitmapFactory.Options().apply { inSampleSize = max(1, (1 / scale).toInt()) }
        return checkNotNull(open().use { BitmapFactory.decodeStream(it, null, sample) })
    }
}

/** Quanto ridurre per coprire ancora tutto lo schermo; mai ingrandire. */
internal fun coverScale(imageWidth: Int, imageHeight: Int, width: Int, height: Int): Float =
    max(width / imageWidth.toFloat(), height / imageHeight.toFloat()).coerceAtMost(1f)
