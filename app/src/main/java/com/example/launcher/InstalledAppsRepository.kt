package com.example.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class InstalledAppsRepository(private val context: Context) {

    private val iconCache = mutableMapOf<String, ImageBitmap>()

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPackage = context.packageName

        val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val entries = resolved
            .filter { info ->
                val pkg = info.activityInfo?.packageName ?: return@filter false
                pkg != selfPackage
            }
            .mapNotNull { info ->
                val ai = info.activityInfo ?: return@mapNotNull null
                val pkg = ai.packageName
                val act = ai.name
                val key = "$pkg/$act"
                val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: pkg.substringAfterLast('.')
                val icon = iconCache.getOrPut(key) {
                    val drawable = try {
                        info.loadIcon(pm)
                    } catch (_: Exception) {
                        pm.defaultActivityIcon
                    }
                    drawableToBitmap(drawable, 144).asImageBitmap()
                }
                val category = classifyApp(ai.applicationInfo, pkg, label)
                AppEntry(
                    packageName = pkg,
                    activityName = act,
                    label = label,
                    category = category,
                    icon = icon,
                )
            }
            .distinctBy { it.uniqueKey }
            .sortedBy { it.label.lowercase() }

        entries
    }

    fun pickDefaultDockApps(apps: List<AppEntry>): List<String> {
        if (apps.isEmpty()) return emptyList()
        val preferredHints = listOf(
            listOf("dialer", "phone", "telecom", "contatti", "telefono"),
            listOf("mms", "messag", "whatsapp", "telegram", "sms", "mail", "gmail"),
            listOf("chrome", "browser", "firefox", "edge", "brave"),
            listOf("camera", "fotocamera", "gallery", "photos", "foto"),
        )
        val picked = mutableListOf<String>()
        for (hints in preferredHints) {
            val match = apps.firstOrNull { app ->
                app.packageName !in picked &&
                    hints.any { hint ->
                        app.packageName.lowercase().contains(hint) ||
                            app.label.lowercase().contains(hint)
                    }
            }
            if (match != null) picked.add(match.packageName)
        }
        if (picked.size < 4) {
            for (app in apps) {
                if (picked.size >= 4) break
                if (app.packageName !in picked) picked.add(app.packageName)
            }
        }
        return picked.take(4)
    }

    fun launchApp(app: AppEntry): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.activityName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            launchByPackage(app.packageName)
        }
    }

    fun launchByPackage(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun classifyApp(appInfo: ApplicationInfo?, pkg: String, label: String): AppCategory {
        val text = "${pkg.lowercase()} ${label.lowercase()}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
                else -> {}
            }
        }
        return when {
            listOf("dialer", "phone", "telecom", "mms", "sms", "messag", "whatsapp", "telegram", "gmail", "mail", "contacts", "telefono", "chat").any { text.contains(it) } ->
                AppCategory.COMMUNICATION
            listOf("camera", "photo", "gallery", "music", "spotify", "youtube", "video", "netflix", "audio", "foto", "musica", "fotocamera").any { text.contains(it) } ->
                AppCategory.MEDIA
            listOf("instagram", "tiktok", "facebook", "twitter", "x.", "reddit", "snap", "linkedin", "social").any { text.contains(it) } ->
                AppCategory.SOCIAL
            listOf("chrome", "browser", "docs", "drive", "calendar", "note", "keep", "maps", "office", "pdf", "calendario", "mappe").any { text.contains(it) } ->
                AppCategory.PRODUCTIVITY
            listOf("game", "play", "chess", "puzzle", "gioc").any { text.contains(it) } ->
                AppCategory.GAMES
            listOf("setting", "clock", "alarm", "calc", "file", "store", "weather", "impostaz", "orolog", "meteo", "calcol").any { text.contains(it) } ->
                AppCategory.TOOLS
            else -> AppCategory.OTHER
        }
    }

    private fun drawableToBitmap(drawable: Drawable, targetSize: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            if (bmp.width == targetSize && bmp.height == targetSize) return bmp
            return Bitmap.createScaledBitmap(bmp, targetSize, targetSize, true)
        }
        val bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
