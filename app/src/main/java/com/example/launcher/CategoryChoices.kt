package com.example.launcher

/** Raccolte scelte a mano: "pacchetto=CATEGORIA|pacchetto=CATEGORIA". Vincono sul catalogo. */
internal object CategoryChoices {
    fun decode(text: String?): Map<String, AppCategory> = text.orEmpty().split('|').mapNotNull { entry ->
        val category = AppCategory.entries.firstOrNull { it.name == entry.substringAfter('=', "") }
        category?.let { entry.substringBefore('=') to it }
    }.toMap()

    fun encode(choices: Map<String, AppCategory>): String = choices.entries.joinToString("|") { "${it.key}=${it.value.name}" }

    fun apply(apps: List<AppEntry>, choices: Map<String, AppCategory>): List<AppEntry> =
        if (choices.isEmpty()) apps
        else apps.map { app -> choices[app.packageName]?.takeIf { it != app.category }?.let { app.copy(category = it) } ?: app }
}
