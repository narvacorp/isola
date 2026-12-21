package com.example.launcher

import org.json.JSONObject

/** Copia leggibile della configurazione: nome -> valore, senza dati legati a questo telefono. */
internal object ConfigBackup {
    private const val FORMAT = 1
    const val MAX_CHARS = 1_000_000
    // Identificativi dei widget e permessi sulle foto non valgono altrove; il file non deve nemmeno poterli cambiare.
    val DEVICE_ONLY = setOf("system_widgets", "custom_wallpaper_uri")

    fun encode(values: Map<String, Any>): String = JSONObject()
        .put("isola", FORMAT)
        .put("config", JSONObject(values.filterKeys { it !in DEVICE_ONLY }))
        .toString(2)

    /** Solo voci conosciute e del tipo giusto; null se il file non e una copia di Isola. */
    fun decode(text: String, types: Map<String, Class<*>>): Map<String, Any>? = runCatching {
        val root = JSONObject(text)
        if (text.length > MAX_CHARS || root.getInt("isola") != FORMAT) return null
        val config = root.getJSONObject("config")
        config.keys().asSequence().filter { it !in DEVICE_ONLY }
            .mapNotNull { key -> config.get(key).takeIf { types[key]?.isInstance(it) == true }?.let { key to it } }
            .toMap().takeIf { it.isNotEmpty() }
    }.getOrNull()
}
