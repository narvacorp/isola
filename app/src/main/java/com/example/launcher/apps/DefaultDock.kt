package com.example.launcher.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.Telephony
import com.example.launcher.AppCategory
import com.example.launcher.AppEntry

class DefaultDock(private val context: Context) {
    fun resolveDefaultDock(apps: List<AppEntry>): List<String> {
        val personal = apps.filter {
            '#' !in it.uniqueKey && it.packageName != "android" && it.packageName != context.packageName
        }
        if (personal.isEmpty()) return emptyList()
        val picked = mutableListOf<AppEntry>()
        fun choose(
            target: ActivityInfo?, hints: List<String>, pkg: String? = target?.packageName,
            eligible: (AppEntry) -> Boolean = { true },
        ) {
            val candidates = personal.filter { it.packageName == pkg && it !in picked && eligible(it) }
            val exact = candidates.firstOrNull {
                it.activityName == target?.name || it.activityName == target?.targetActivity
            }
            // Non usare il nome del pacchetto per distinguere Telefono da Contatti.
            val preferred = candidates.firstOrNull { it.label.lowercase() in hints }
                ?: candidates.firstOrNull { it.matches(hints) }
            val fallback = personal.firstOrNull { app ->
                picked.none { it.packageName == app.packageName } && eligible(app) && app.matches(hints)
            }
            val choice = exact ?: preferred ?: candidates.firstOrNull() ?: fallback
            if (choice != null) picked.add(choice)
        }

        val contacts = listOf("contacts", "contatti", "peopleactivity")
        choose(resolve(Intent(Intent.ACTION_DIAL)), listOf("dialer", "dialtacts", "telefono", "phone")) {
            !it.matches(contacts)
        }
        val sms = runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()
        choose(null, listOf("messagg", "messages", "messaging", "sms"), sms)
        choose(resolve(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)), listOf("camera", "fotocamera"))
        personal.firstOrNull { it.packageName == "com.whatsapp" }?.let(picked::add)
        val chrome = personal.firstOrNull { it.packageName == "com.android.chrome" }
        if (chrome != null) picked.add(chrome) else {
            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org/")).addCategory(Intent.CATEGORY_BROWSABLE)
            choose(resolve(web), listOf("browser", "firefox", "brave", "edge"))
        }

        if (picked.size < DOCK_SLOTS) {
            val preferred = listOf(AppCategory.COMMUNICATION, AppCategory.PRODUCTIVITY, AppCategory.MEDIA)
            for (app in personal.sortedBy { if (it.category in preferred) 0 else 1 }) {
                if (picked.none { it.packageName == app.packageName }) picked.add(app)
                if (picked.size == DOCK_SLOTS) break
            }
        }
        return picked.map { it.uniqueKey }
    }

    private fun AppEntry.matches(hints: List<String>): Boolean {
        val text = "$label ${activityName.substringAfterLast('.')}".lowercase()
        return hints.any { it in text }
    }

    private fun resolve(intent: Intent): ActivityInfo? = runCatching {
        val pm = context.packageManager
        val flags = PackageManager.MATCH_DEFAULT_ONLY
        val target = pm.resolveActivity(intent, flags)?.activityInfo ?: return null
        // Il selettore di sistema non è uno dei gestori effettivi dell'intent.
        target.takeIf {
            target.packageName != "android" && pm.queryIntentActivities(intent, flags).any {
                it.activityInfo.packageName == target.packageName && it.activityInfo.name == target.name
            }
        }
    }.getOrNull()
}
