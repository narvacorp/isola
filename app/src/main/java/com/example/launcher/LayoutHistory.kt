package com.example.launcher

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/** Com'erano home, barra e pagine prima di una modifica. */
@Immutable
data class LayoutSnapshot(val at: Long, val label: String, val values: Map<String, String>)

/** Le ultime disposizioni, dalla piu recente. Restano su questo telefono. */
internal object LayoutHistory {
    const val MAX = 12

    fun remember(list: List<LayoutSnapshot>, new: LayoutSnapshot): List<LayoutSnapshot> =
        if (list.firstOrNull()?.values == new.values) list else (listOf(new) + list).take(MAX)

    fun encode(list: List<LayoutSnapshot>): String = JSONArray().apply {
        for (s in list) put(JSONObject().put("t", s.at).put("l", s.label).put("v", JSONObject(s.values)))
    }.toString()

    fun decode(raw: String?): List<LayoutSnapshot> = runCatching {
        val array = JSONArray(raw.orEmpty().ifBlank { "[]" })
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val v = o.getJSONObject("v")
            LayoutSnapshot(o.getLong("t"), o.getString("l"), v.keys().asSequence().associateWith(v::getString))
        }
    }.getOrDefault(emptyList())
}
