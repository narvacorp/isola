package com.example.launcher.apps

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

private const val PREFIX = "folder:"
const val FOLDER_NAME_MAX = 30

@Immutable
data class HomeFolder(val id: String, val title: String, val apps: List<String>)

/** Le caselle della home (app e cartelle) con il contenuto delle cartelle: cambiano sempre insieme. */
data class HomeGrid(val home: List<String>, val folders: List<HomeFolder>) {

    /** Un'app lasciata sopra un'altra crea la cartella al suo posto; sopra una cartella ci entra. */
    fun merge(from: String, onto: String, title: String): HomeGrid {
        if (from == onto || from.startsWith(PREFIX) || from !in home || onto !in home) return this
        val rest = home - from
        folders.firstOrNull { it.id == onto }?.let { folder ->
            return HomeGrid(rest, folders.map { if (it.id == folder.id) it.copy(apps = (it.apps + from).distinct()) else it })
        }
        if (onto.startsWith(PREFIX)) return this
        val number = folders.mapNotNull { it.id.removePrefix(PREFIX).toIntOrNull() }.maxOrNull() ?: 0
        val folder = HomeFolder("$PREFIX${number + 1}", title, listOf(onto, from))
        return HomeGrid(rest.map { if (it == onto) folder.id else it }, folders + folder)
    }

    /** Toglie un'app dalla sua cartella; con [toHome] torna nella casella accanto. Una cartella da una sola app si scioglie. */
    fun takeOut(key: String, toHome: Boolean): HomeGrid {
        val folder = folders.firstOrNull { key in it.apps } ?: return this
        val left = folder.apps - key
        val back = if (toHome) listOf(key) else emptyList()
        return if (left.size > 1) HomeGrid(
            replace(folder.id, listOf(folder.id) + back), folders.map { if (it.id == folder.id) it.copy(apps = left) else it },
        ) else HomeGrid(replace(folder.id, left + back), folders - folder)
    }

    fun dissolve(id: String): HomeGrid {
        val folder = folders.firstOrNull { it.id == id } ?: return this
        return HomeGrid(replace(id, folder.apps), folders - folder)
    }

    fun rename(id: String, title: String): HomeGrid {
        val clean = title.trim().take(FOLDER_NAME_MAX).ifEmpty { return this }
        return copy(folders = folders.map { if (it.id == id) it.copy(title = clean) else it })
    }

    /** Aggiunge un'app; se la home e piena lascia il posto l'app piu vecchia, mai una cartella. */
    fun add(key: String, capacity: Int): HomeGrid {
        val list = (home + key).distinct().toMutableList()
        while (list.size > capacity) list.remove(list.firstOrNull { !it.startsWith(PREFIX) && it != key } ?: break)
        return copy(home = list)
    }

    private fun replace(id: String, with: List<String>) = home.flatMap { if (it == id) with else listOf(it) }.distinct()
}

internal fun encodeFolders(folders: List<HomeFolder>): String = JSONArray().apply {
    for (folder in folders) put(JSONObject().put("id", folder.id).put("title", folder.title).put("apps", JSONArray(folder.apps)))
}.toString()

/** Ogni app sta in una cartella sola; le voci rovinate si saltano. */
internal fun decodeFolders(text: String?): List<HomeFolder> {
    val array = runCatching { JSONArray(text.orEmpty()) }.getOrNull() ?: return emptyList()
    val seen = mutableSetOf<String>()
    return (0 until array.length()).mapNotNull { index ->
        runCatching {
            val item = array.getJSONObject(index)
            val id = item.getString("id")
            val apps = item.getJSONArray("apps")
            val keys = (0 until apps.length()).map(apps::getString).filter { it.isNotBlank() && '|' !in it && seen.add(it) }
            if (id.removePrefix(PREFIX).toIntOrNull() == null || !id.startsWith(PREFIX) || !seen.add(id) || keys.isEmpty()) null
            else HomeFolder(id, item.getString("title").take(FOLDER_NAME_MAX), keys)
        }.getOrNull()
    }
}
