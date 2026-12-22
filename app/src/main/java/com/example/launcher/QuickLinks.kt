package com.example.launcher

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI

/** Una scorciatoia delle pagine a tema. [id] resta uguale quando cambia il nome, cosi conserva la sua icona. */
@Immutable
data class QuickLink(val id: String, val title: String, val subtitle: String, val url: String, val packageName: String? = null)

/** Modifica i collegamenti di una pagina; null vuol dire "quelli iniziali". */
typealias EditLinks = (page: String, change: (List<QuickLink>?) -> List<QuickLink>?) -> Unit

internal fun encodeLinks(pages: Map<String, List<QuickLink>>): String = JSONObject().apply {
    for ((page, links) in pages) put(page, JSONArray().apply {
        for (link in links) put(JSONObject().put("id", link.id).put("t", link.title).put("s", link.subtitle).put("u", link.url).putOpt("p", link.packageName))
    })
}.toString()

internal fun decodeLinks(raw: String?): Map<String, List<QuickLink>> = runCatching {
    val root = JSONObject(raw.orEmpty().ifBlank { "{}" })
    root.keys().asSequence().associateWith { page ->
        val list = root.getJSONArray(page)
        (0 until list.length()).mapNotNull { i ->
            val o = list.getJSONObject(i)
            val url = webAddress(o.optString("u")) ?: return@mapNotNull null
            QuickLink(o.getString("id"), o.getString("t"), o.optString("s"), url, o.optString("p").ifBlank { null })
        }.distinctBy { it.id }
    }
}.getOrDefault(emptyMap())

/** "ansa.it" diventa "https://ansa.it"; null se non e un indirizzo web. */
internal fun webAddress(text: String): String? {
    // Molte tastiere aggiungono uno spazio dopo il punto.
    val clean = text.trim().replace(Regex("\\s*\\.\\s*"), ".")
    if (clean.isEmpty() || clean.any(Char::isWhitespace)) return null
    val full = if ("://" in clean) clean else "https://$clean"
    val uri = runCatching { URI(full) }.getOrNull() ?: return null
    if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
    val host = uri.host ?: return null
    return full.takeIf { '.' in host.trim('.') }
}

internal fun hostOf(url: String): String = runCatching { URI(url).host }.getOrNull().orEmpty().removePrefix("www.")

/** Se cambia l'indirizzo non si deve piu aprire l'app di prima. */
internal fun QuickLink.edited(title: String, url: String): QuickLink =
    if (url == this.url) copy(title = title) else copy(title = title, url = url, subtitle = hostOf(url), packageName = null)

internal fun moveLink(links: List<QuickLink>, id: String, delta: Int): List<QuickLink> {
    val from = links.indexOfFirst { it.id == id }
    if (from < 0 || from + delta !in links.indices) return links
    return links.toMutableList().apply { add(from + delta, removeAt(from)) }
}
