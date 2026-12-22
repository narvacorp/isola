package com.example.launcher

/** Ordine scelto dall'utente: prima cio che ha sistemato, poi le voci nuove. Le voci sparite si ignorano. */
internal fun orderedIds(saved: List<String>, available: List<String>): List<String> {
    val exists = available.toSet()
    val known = saved.filter(exists::contains).distinct()
    val placed = known.toSet()
    return known + available.filterNot(placed::contains)
}

/** Sposta [id] oltre la prossima voce visibile: quelle nascoste non fanno sprecare tocchi. */
internal fun movedIds(order: List<String>, visible: Set<String>, id: String, delta: Int): List<String> {
    val shown = order.filter { it in visible || it == id }
    val target = shown.getOrNull(shown.indexOf(id) + delta) ?: return order
    if (id !in order || target == id) return order
    val rest = order - id
    val at = rest.indexOf(target) + if (delta > 0) 1 else 0
    return rest.take(at) + id + rest.drop(at)
}

internal fun allPageIds(custom: List<CustomPage>): List<String> = listOf(
    ThematicPage.GOOGLE.name, HOME_PAGE, ThematicPage.COLLECTIONS.name, WIDGETS_PAGE,
    ThematicPage.AI_TOOLS.name, ThematicPage.NEWS.name, ThematicPage.MEDIA.name,
) + custom.map { it.id }

internal fun LauncherPrefs.orderedPages(): List<String> = orderedIds(pageOrder, allPageIds(customPages))

/** Home e widget ci sono sempre; le altre solo se accese. */
internal fun LauncherPrefs.activePages(): List<String> {
    val hidden = ThematicPage.entries.filterNot { it in enabledThematicPages }.mapTo(mutableSetOf()) { it.name }
    return orderedPages().filterNot(hidden::contains)
}

// ---- Widget di Isola e delle altre app in un'unica lista ----

internal fun tileOf(widget: WidgetItem) = "i${widget.id}"
internal fun tileOf(widget: SystemWidget) = "s${widget.id}"

/** Tutti i widget di una pagina, nell'ordine scelto. Senza una scelta resta la disposizione di sempre. */
internal fun LauncherPrefs.tiles(page: String): List<String> {
    val own = when (page) { HOME_PAGE -> homeWidgets; WIDGETS_PAGE -> hubWidgets; else -> emptyList() }.map(::tileOf)
    val apps = systemWidgets.filter { it.page == page }.map(::tileOf)
    return orderedIds(tileOrder[page].orEmpty(), if (page == HOME_PAGE) apps + own else own + apps)
}

internal fun encodeOrder(order: Map<String, List<String>>): String =
    order.filterValues { it.isNotEmpty() }.entries.joinToString(";") { "${it.key}=${it.value.joinToString(",")}" }

/** Oltre questa misura non e una disposizione vera ma un file rovinato o ostile. */
private const val MAX_ORDER_CHARS = 20_000

internal fun decodeOrder(raw: String?): Map<String, List<String>> = raw.orEmpty().takeIf { it.length <= MAX_ORDER_CHARS }.orEmpty()
    .split(";").mapNotNull { entry ->
        val page = entry.substringBefore('=', "").ifBlank { return@mapNotNull null }
        page to entry.substringAfter('=').split(",").filter { it.length > 1 }
    }.toMap()

internal fun decodePageOrder(raw: String?): List<String> =
    raw.orEmpty().takeIf { it.length <= MAX_ORDER_CHARS }.orEmpty().split("|").filter { it.isNotBlank() }.distinct()

/** Senza i widget delle altre app: i loro numeri su un altro telefono indicano widget diversi. */
internal fun portableOrder(raw: String): String = encodeOrder(decodeOrder(raw).mapValues { (_, tiles) -> tiles.filter { it.startsWith("i") } })

/** Gruppi consecutivi dello stesso tipo: i widget di Isola possono stare a coppie sulla stessa riga. */
internal fun tileRuns(tiles: List<String>): List<List<String>> = buildList<MutableList<String>> {
    for (tile in tiles) if (lastOrNull()?.last()?.first() == tile.first()) last().add(tile) else add(mutableListOf(tile))
}
