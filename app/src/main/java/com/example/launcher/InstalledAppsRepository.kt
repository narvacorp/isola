package com.example.launcher

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.launcher.apps.AppUsage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.Collator
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

class InstalledAppsRepository(context: Context) {
    private val context = context.applicationContext
    private val launcher = checkNotNull(context.getSystemService(LauncherApps::class.java))
    private val users = checkNotNull(context.getSystemService(UserManager::class.java))
    private val primary = Process.myUserHandle()
    private val usage by lazy { AppUsage(context) }
    private val cache by lazy { File(context.cacheDir, "icons-168-v1").apply { mkdirs() } }
    private val workers = Dispatchers.IO.limitedParallelism(4)
    private val mutex = Mutex()
    private val entries = MutableStateFlow<List<AppEntry>>(emptyList())
    private val busy = MutableStateFlow(false)
    private val failure = MutableStateFlow<Exception?>(null)
    val apps: StateFlow<List<AppEntry>> = entries.asStateFlow()
    val loading: StateFlow<Boolean> = busy.asStateFlow()
    val error: StateFlow<Exception?> = failure.asStateFlow()

    private var session: Session? = null

    @Synchronized
    fun start(): Boolean {
        if (session != null) return true
        val current = Session()
        session = current
        return try {
            launcher.registerCallback(current, Handler(Looper.getMainLooper()))
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_MANAGED_PROFILE_ADDED)
                addAction(Intent.ACTION_MANAGED_PROFILE_REMOVED)
                addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
                addAction(Intent.ACTION_MANAGED_PROFILE_UNLOCKED)
            }
            if (Build.VERSION.SDK_INT >= 33) {
                context.registerReceiver(current.receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(current.receiver, filter)
            }
            busy.value = true
            current.job = CoroutineScope(Dispatchers.IO).launch {
                refresh(current, null)
                for (change in current.events) refresh(current, change)
            }
            true
        } catch (e: RuntimeException) {
            stop()
            failure.value = e
            false
        }
    }

    @Synchronized
    fun stop() {
        val current = session ?: return
        session = null
        current.job?.cancel()
        current.events.close()
        try {
            launcher.unregisterCallback(current)
        } catch (e: RuntimeException) {
            failure.value = e
        }
        try {
            context.unregisterReceiver(current.receiver)
        } catch (e: RuntimeException) {
            failure.value = e
        }
        busy.value = false
    }

    // packages == null indica un evento del profilo intero.
    private data class Change(val user: UserHandle, val packages: Set<String>?, val remove: Boolean)

    private class Session : LauncherApps.Callback() {
        var job: Job? = null
        val events = Channel<Change>(Channel.UNLIMITED)
        private fun send(user: UserHandle, packages: Array<out String>, remove: Boolean = false) {
            events.trySend(Change(user, packages.toSet(), remove))
        }

        override fun onPackageAdded(pkg: String, user: UserHandle) = send(user, arrayOf(pkg))
        override fun onPackageChanged(pkg: String, user: UserHandle) = send(user, arrayOf(pkg))
        override fun onPackageRemoved(pkg: String, user: UserHandle) = send(user, arrayOf(pkg), true)
        override fun onPackagesAvailable(pkgs: Array<out String>, user: UserHandle, replacing: Boolean) =
            send(user, pkgs)
        override fun onPackagesUnavailable(pkgs: Array<out String>, user: UserHandle, replacing: Boolean) =
            send(user, pkgs, true)
        override fun onPackagesSuspended(pkgs: Array<out String>, user: UserHandle) = send(user, pkgs, true)
        override fun onPackagesUnsuspended(pkgs: Array<out String>, user: UserHandle) = send(user, pkgs)

        val receiver = object : BroadcastReceiver() {
            @Suppress("DEPRECATION")
            override fun onReceive(context: Context, intent: Intent) {
                val user = intent.getParcelableExtra<UserHandle>(Intent.EXTRA_USER) ?: return
                val remove = intent.action == Intent.ACTION_MANAGED_PROFILE_REMOVED ||
                    intent.action == Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE
                events.trySend(Change(user, null, remove))
            }
        }
    }

    private suspend fun refresh(owner: Session?, change: Change?): List<AppEntry> = mutex.withLock {
        fun publish(list: List<AppEntry>) = synchronized(this) {
            if (owner == null || owner === session) entries.value = list
        }
        try {
            if (owner == null) busy.value = true
            failure.value = null
            val kept = if (change == null) emptyList() else entries.value.filterNot {
                it.user == change.user && (change.packages == null || it.packageName in change.packages)
            }
            val profiles = when {
                change != null -> listOf(change.user)
                Build.VERSION.SDK_INT >= 26 -> launcher.profiles
                else -> users.userProfiles
            }
            val pending = if (change?.remove == true) emptyList() else profiles.flatMap { user ->
                try {
                    readProfile(user, change?.packages)
                } catch (e: SecurityException) {
                    failure.value = e
                    emptyList()
                }
            }.distinctBy { it.entry.uniqueKey }
            val collator = Collator.getInstance(Locale.ITALIAN)
            val order = compareBy<AppEntry, String>(collator) { it.label }.thenBy { it.uniqueKey }
            val list = (kept + pending.map { it.entry }).sortedWith(order)
            val missing = pending.filter { it.entry.icon == null }
            if (list.size > 200 && missing.isNotEmpty()) publish(list)
            val completed = mutableMapOf<String, AppEntry>()
            for (batch in missing.chunked(32)) {
                parallelMap(batch) { item ->
                    val icon = try {
                        val bitmap = drawIcon(item.info.getIcon(0))
                        item.file?.let { saveIcon(it, bitmap) }
                        bitmap.asImageBitmap()
                    } catch (e: RuntimeException) {
                        failure.value = e
                        null
                    }
                    item.entry.copy(icon = icon)
                }.forEach { completed[it.uniqueKey] = it }
                publish(list.map { completed[it.uniqueKey] ?: it })
            }
            if (missing.isEmpty()) publish(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure.value = e
        } finally {
            if (change == null) synchronized(this) {
                if (owner == null || owner === session) busy.value = false
            }
        }
        entries.value
    }

    private data class Pending(val entry: AppEntry, val info: LauncherActivityInfo, val file: File?)

    private suspend fun readProfile(user: UserHandle, packages: Set<String>?): List<Pending> {
        val serial = users.getSerialNumberForUser(user)
        if (serial < 0 || (user != primary && users.isQuietModeEnabled(user))) return emptyList()
        val work = user != primary && (Build.VERSION.SDK_INT < 35 ||
            launcher.getLauncherUserInfo(user)?.userType == UserManager.USER_TYPE_PROFILE_MANAGED)
        val activities = packages?.flatMap { launcher.getActivityList(it, user) }
            ?: launcher.getActivityList(null, user)
        val groups = activities.filter {
            it.componentName.packageName != context.packageName &&
                it.applicationInfo.flags and ApplicationInfo.FLAG_SUSPENDED == 0
        }.groupBy { it.componentName.packageName }
        return parallelMap(groups.entries.toList()) { (pkg, group) ->
            val metadata = try {
                context.packageManager.getPackageInfo(pkg, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                // Il PackageManager personale può non vedere un'app esclusiva del lavoro.
                null
            }
            val version = metadata?.let {
                @Suppress("DEPRECATION")
                val code = if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong()
                "$code-${it.lastUpdateTime}"
            }
            val installed = metadata?.firstInstallTime?.takeIf { user == primary }
                ?: runCatching { group.first().firstInstallTime }.getOrDefault(0L)
            group.map { info ->
                val name = info.componentName.className
                val label = runCatching { info.label.toString().trim() }.getOrNull().orEmpty().ifBlank { pkg }
                val entry = AppEntry(pkg, name, label, classifyApp(info.applicationInfo, pkg, label),
                    null, user, serial, work, installed)
                val file = version?.let {
                    val id = UUID.nameUUIDFromBytes(entry.uniqueKey.encodeToByteArray())
                    File(cache, "$id-$it.png")
                }
                // Una modifica di componente può cambiare l'icona anche a parità di versione.
                val icon = file?.takeIf { packages == null && it.isFile }?.let {
                    BitmapFactory.decodeFile(it.path)?.takeIf { b -> b.width == SIZE && b.height == SIZE }
                }
                Pending(entry.copy(icon = icon?.asImageBitmap()), info, file)
            }
        }.flatten()
    }

    private suspend fun <T, R> parallelMap(input: List<T>, transform: (T) -> R): List<R> = coroutineScope {
        input.map { async(workers) { transform(it) } }.awaitAll()
    }

    private fun saveIcon(file: File, bitmap: Bitmap) {
        try {
            val tmp = File.createTempFile("icon", ".tmp", cache)
            try {
                val encoded = tmp.outputStream().buffered().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                if (!encoded || !tmp.renameTo(file)) {
                    throw IOException("Salvataggio dell’icona non riuscito")
                }
            } finally {
                tmp.delete()
            }
        } catch (e: IOException) {
            failure.value = e
        }
    }

    fun launchApp(app: AppEntry, sourceBounds: Rect? = null, options: Bundle? = null): Boolean {
        val user = app.user ?: if (app.isWorkProfile) return false else primary
        return launch(ComponentName(app.packageName, app.activityName), user, app.uniqueKey, sourceBounds, options)
    }

    fun launchByPackage(pkg: String): Boolean {
        if (pkg.isBlank() || pkg == context.packageName) return false
        val component = try {
            val candidates = launcher.getActivityList(pkg, primary)
            val preferred = context.packageManager.getLaunchIntentForPackage(pkg)?.component
            (candidates.find { it.componentName == preferred } ?: candidates.firstOrNull())
                ?.componentName ?: return false
        } catch (_: RuntimeException) {
            return false
        }
        return launch(component, primary, component.flattenToString(), null, null)
    }

    private fun launch(
        component: ComponentName, user: UserHandle, key: String, bounds: Rect?, options: Bundle?,
    ): Boolean {
        if (component.packageName == context.packageName) return false
        try {
            launcher.startMainActivity(component, user, bounds, options)
        } catch (_: RuntimeException) {
            return false
        }
        usage.record(key)
        return true
    }

    fun openAppInfo(app: AppEntry): Boolean {
        val user = app.user ?: if (app.isWorkProfile) return false else primary
        return try {
            launcher.startAppDetailsActivity(ComponentName(app.packageName, app.activityName), user, null, null)
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun systemFlag(app: AppEntry): Boolean? {
        val user = app.user ?: if (app.isWorkProfile) return null else primary
        return try {
            val info = if (Build.VERSION.SDK_INT >= 26) {
                launcher.getApplicationInfo(app.packageName, 0, user)
            } else {
                launcher.getActivityList(app.packageName, user).firstOrNull()?.applicationInfo ?: return null
            }
            info.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        } catch (_: Exception) {
            null
        }
    }

    fun isSystemApp(app: AppEntry): Boolean = systemFlag(app) == true

    // true indica solo che Android ha ricevuto la richiesta di conferma.
    fun requestUninstall(app: AppEntry): Boolean {
        if (app.packageName == context.packageName || systemFlag(app) != false) return false
        if (Build.VERSION.SDK_INT >= 26 &&
            context.checkSelfPermission(android.Manifest.permission.REQUEST_DELETE_PACKAGES) !=
            PackageManager.PERMISSION_GRANTED) return false
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .putExtra(Intent.EXTRA_USER, app.user ?: primary)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: RuntimeException) {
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
}

private const val SIZE = 168

internal fun renderIcon(drawable: Drawable): ImageBitmap = drawIcon(drawable).asImageBitmap()

private fun drawIcon(drawable: Drawable): Bitmap {
    val result = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val icon = drawable.mutate()
    if (Build.VERSION.SDK_INT >= 26 && icon is AdaptiveIconDrawable) {
        // 108 dp per livello, finestra visibile di 72 dp. La maschera spetta alla UI.
        val inset = (SIZE * 108 / 72 - SIZE) / 2
        for (layer in listOfNotNull(icon.background, icon.foreground)) {
            layer.setBounds(-inset, -inset, SIZE + inset, SIZE + inset)
            layer.draw(canvas)
        }
    } else {
        // Un quadrato inscritto rimane intero anche con la maschera circolare.
        val w = icon.intrinsicWidth.coerceAtLeast(1)
        val h = icon.intrinsicHeight.coerceAtLeast(1)
        val scale = SIZE * 0.70f / maxOf(w, h)
        val width = (w * scale).roundToInt().coerceAtLeast(1)
        val height = (h * scale).roundToInt().coerceAtLeast(1)
        val left = (SIZE - width) / 2
        val top = (SIZE - height) / 2
        icon.setBounds(left, top, left + width, top + height)
        icon.draw(canvas)
        canvas.drawColor(edgeTint(result), android.graphics.PorterDuff.Mode.DST_OVER)
    }
    return result
}

private fun edgeTint(bitmap: Bitmap): Int {
    val pixels = IntArray(SIZE * SIZE)
    bitmap.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
    var red = 0
    var green = 0
    var blue = 0
    var count = 0
    fun sample(start: Int, step: Int) {
        for (i in 0 until SIZE) {
            val color = pixels[start + step * i]
            if (Color.alpha(color) < 128) continue
            red += Color.red(color)
            green += Color.green(color)
            blue += Color.blue(color)
            count++
            break
        }
    }
    for (i in 0 until SIZE step 3) {
        sample(i * SIZE, 1)
        sample(i * SIZE + SIZE - 1, -1)
        sample(i, SIZE)
        sample(pixels.lastIndex - i, -SIZE)
    }
    if (count == 0) return Color.WHITE
    // Mantiene leggibili anche i glifi a tinta unita.
    val base = if ((red + green + blue) / (3 * count) > 160) 0 else 255
    fun channel(sum: Int) = (sum / count + base) / 2
    return Color.rgb(channel(red), channel(green), channel(blue))
}
