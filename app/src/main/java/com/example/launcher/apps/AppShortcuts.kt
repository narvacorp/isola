package com.example.launcher.apps

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.LauncherApps.ShortcutQuery
import android.graphics.Rect
import android.os.Build
import android.os.Process
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import com.example.launcher.AppEntry
import com.example.launcher.renderIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppShortcut(
    val id: String,
    val label: String,
    val icon: ImageBitmap?,
    val packageName: String,
    val user: UserHandle,
    val appKey: String,
)

class AppShortcuts(context: Context) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val usage = AppUsage(context)

    suspend fun shortcutsFor(app: AppEntry): List<AppShortcut> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < 25 || launcher == null) return@withContext emptyList()
        val user = app.user ?: if (app.isWorkProfile) return@withContext emptyList() else Process.myUserHandle()
        try {
            if (!launcher.hasShortcutHostPermission()) return@withContext emptyList()
            val query = ShortcutQuery().setPackage(app.packageName).setQueryFlags(
                ShortcutQuery.FLAG_MATCH_DYNAMIC or ShortcutQuery.FLAG_MATCH_MANIFEST or
                    ShortcutQuery.FLAG_MATCH_PINNED
            )
            launcher.getShortcuts(query, user).orEmpty().asSequence()
                .filter { it.isEnabled && (it.activity == null || it.activity?.className == app.activityName) }
                .distinctBy { it.id }
                .sortedBy { it.rank }
                .mapNotNull { info ->
                    val label = (info.shortLabel ?: info.longLabel)?.toString()
                        ?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val icon = runCatching { launcher.getShortcutIconDrawable(info, 0)?.let(::renderIcon) }
                        .getOrNull()
                    AppShortcut(info.id, label, icon, app.packageName, user, app.uniqueKey)
                }.take(5).toList()
        } catch (_: RuntimeException) {
            emptyList()
        }
    }

    fun start(shortcut: AppShortcut, sourceBounds: Rect? = null): Boolean {
        if (Build.VERSION.SDK_INT < 25 || launcher == null || shortcut.appKey.isBlank()) return false
        try {
            if (!launcher.hasShortcutHostPermission()) return false
            launcher.startShortcut(shortcut.packageName, shortcut.id, sourceBounds, null, shortcut.user)
        } catch (_: RuntimeException) {
            return false
        }
        usage.record(shortcut.appKey)
        return true
    }
}
