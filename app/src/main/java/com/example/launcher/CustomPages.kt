package com.example.launcher

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/** Una pagina creata dall'utente. Strumenti e widget le sono legati tramite [id]. */
@Immutable
data class CustomPage(val id: String, val title: String, val icon: String = "star", val color: Int = 0, val apps: List<String> = emptyList())

internal const val MAX_CUSTOM_PAGES = 6

internal fun encodePages(pages: List<CustomPage>): String = JSONArray().apply {
    for (p in pages) put(JSONObject().put("id", p.id).put("t", p.title).put("i", p.icon).put("c", p.color).put("a", JSONArray(p.apps)))
}.toString()

internal fun decodePages(raw: String?): List<CustomPage> = runCatching { readPages(raw) }.getOrDefault(emptyList())

/** Come [decodePages], ma un testo rovinato e un errore: serve quando arriva da un file. */
internal fun readPages(raw: String?): List<CustomPage> {
    val array = JSONArray(raw.orEmpty().ifBlank { "[]" })
    return (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        val apps = o.getJSONArray("a")
        CustomPage(o.getString("id"), o.getString("t"), o.optString("i", "star"), o.optInt("c"), (0 until apps.length()).map(apps::getString).distinct())
    }.filter { it.id.startsWith("p_") }.distinctBy { it.id }.take(MAX_CUSTOM_PAGES)
}
