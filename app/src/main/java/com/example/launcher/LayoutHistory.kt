package com.example.launcher

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import org.json.JSONArray
import org.json.JSONObject

/** Com'erano home, barra e pagine prima di una modifica. */
@Immutable
data class LayoutSnapshot(val at: Long, val label: String, val values: Map<String, String>) {
    fun displayLabel(context: Context): String =
        LayoutChange.entries.firstOrNull { it.storageId == label }?.let { context.getString(it.labelRes) } ?: label
}

// I valori storici sul disco restano identificativi, indipendenti dalla lingua dell'app.
internal enum class LayoutChange(val storageId: String, @StringRes val labelRes: Int) {
    RESTORE("Ripristino", R.string.restore),
    PAGE_ORDER("Ordine delle pagine", R.string.page_order),
    WIDGET_ORDER("Ordine dei widget", R.string.widget_order),
    PAGES("Pagine", R.string.pages),
    IMPORT("Configurazione da file", R.string.configuration_import),
    SHORTCUTS("Strumenti rapidi", R.string.quick_shortcuts),
    HOME("Home", R.string.page_home),
    HOME_APPS("App in home", R.string.home_apps),
    WIDGET("Widget", R.string.edit_mode_add_widget),
    DOCK("Barra", R.string.dock),
}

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
