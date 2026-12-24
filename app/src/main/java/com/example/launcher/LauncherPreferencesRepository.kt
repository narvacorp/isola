package com.example.launcher

import com.example.launcher.apps.encodeFolders
import com.example.launcher.apps.decodeFolders
import com.example.launcher.apps.HomeGrid
import kotlinx.coroutines.flow.first
import android.content.Context
import com.example.R
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.launcher.apps.refreshedHome
import com.example.launcher.live.City
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen

private val Context.isolaDataStore by preferencesDataStore(
    name = "isola_launcher_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class LauncherPreferencesRepository(private val context: Context, private val onProblem: (String) -> Unit = {}) {

    @Volatile private var readable = false

    private object Keys {
        val WALLPAPER = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val ICON_CORNER = intPreferencesKey("icon_corner_percent")
        val EDGE_SAFE_MARGIN = intPreferencesKey("edge_safe_margin_dp")
        val ISLAND_ALWAYS_VISIBLE = booleanPreferencesKey("island_always_visible")
        val ISLAND_AUTO_EXPAND = booleanPreferencesKey("island_auto_expand")
        val ISLAND_HAPTICS = booleanPreferencesKey("island_haptics")
        val DOCK_PACKAGES = stringPreferencesKey("dock_apps_v2") // le voci del prototipo erano scelte automatiche errate
        val DOCK_HEIGHT_DP = intPreferencesKey("dock_height_dp")
        val DOCK_BOTTOM_OFFSET_DP = intPreferencesKey("dock_bottom_offset_dp")
        val HOME_APPS = stringPreferencesKey("home_apps")
        val SYSTEM_STATUS_BAR = booleanPreferencesKey("system_status_bar")
        val HOME_AUTO = booleanPreferencesKey("home_auto")
        val HOME_PINNED = stringPreferencesKey("home_pinned")
        val HOME_HIDDEN = stringPreferencesKey("home_hidden")
        val WALLPAPER_ACCENT = booleanPreferencesKey("wallpaper_accent")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val ENABLED_THEMATIC_PAGES = stringPreferencesKey("enabled_thematic_pages")
        val SYSTEM_WIDGETS = stringPreferencesKey("system_widgets")
        val HOME_WIDGETS = stringPreferencesKey("home_widgets")
        val HUB_WIDGETS = stringPreferencesKey("hub_widgets")
        val REMINDERS = stringPreferencesKey("reminders")
        val INSTANT_SEARCH = booleanPreferencesKey("instant_search")
        val NIGHT_DIM = booleanPreferencesKey("night_dim")
        val QUICK_LINKS = stringPreferencesKey("quick_links")
        val ISLAND_LIVELY = booleanPreferencesKey("island_lively")
        val ISLAND_CARE = booleanPreferencesKey("island_care")
        val ISLAND_MASK = booleanPreferencesKey("island_mask")
        val ISLAND_MODES = stringPreferencesKey("island_modes")
        /** Solo per questo telefono: fuori dal file di configurazione. */
        val LAYOUT_HISTORY = stringPreferencesKey("layout_history")
        val PAGE_ORDER = stringPreferencesKey("page_order")
        val TILE_ORDER = stringPreferencesKey("tile_order")
        /** Regolazione a mano della Island: vale solo per questo schermo. */
        val ISLAND_TUNE = stringPreferencesKey("island_tune")
        val CUSTOM_PAGES = stringPreferencesKey("custom_pages")
        val HOME_FOLDERS = stringPreferencesKey("home_folders")
        val APP_CATEGORIES = stringPreferencesKey("app_categories")

        val TEXTS = listOf(WALLPAPER, DOCK_PACKAGES, HOME_APPS, HOME_PINNED, HOME_HIDDEN, WEATHER_CITY,
            ENABLED_THEMATIC_PAGES, HOME_WIDGETS, HUB_WIDGETS, REMINDERS, APP_CATEGORIES, HOME_FOLDERS, QUICK_LINKS, CUSTOM_PAGES, ISLAND_MODES, PAGE_ORDER, TILE_ORDER).associateBy { it.name }
        /** Cio che l'utente sistema a mano: e quello che la cronologia sa riportare indietro. */
        val LAYOUT = listOf(HOME_APPS, HOME_FOLDERS, HOME_PINNED, HOME_HIDDEN, DOCK_PACKAGES, HOME_WIDGETS, HUB_WIDGETS,
            QUICK_LINKS, ENABLED_THEMATIC_PAGES, CUSTOM_PAGES, PAGE_ORDER, TILE_ORDER)
        val NUMBERS = listOf(GRID_COLUMNS, ICON_CORNER, EDGE_SAFE_MARGIN, DOCK_HEIGHT_DP, DOCK_BOTTOM_OFFSET_DP).associateBy { it.name }
        val SWITCHES = listOf(SHOW_LABELS, ISLAND_ALWAYS_VISIBLE, ISLAND_AUTO_EXPAND, ISLAND_HAPTICS,
            SYSTEM_STATUS_BAR, HOME_AUTO, WALLPAPER_ACCENT, INSTANT_SEARCH, NIGHT_DIM, ISLAND_LIVELY, ISLAND_CARE, ISLAND_MASK).associateBy { it.name }
    }

    val preferencesFlow: Flow<LauncherPrefs> = context.isolaDataStore.data
        .map(::decode)
        .onEach { readable = true }
        .retryWhen { cause, attempt ->
            if (cause !is IOException) return@retryWhen false
            if (attempt == 0L) onProblem(context.getString(R.string.preferences_read_failed))
            readable = false
            delay(2_000L)
            true
        }

    private fun decode(prefs: Preferences): LauncherPrefs {
        val wallpaper = WallpaperPreset.entries.firstOrNull {
            it.id == prefs[Keys.WALLPAPER]
        } ?: WallpaperPreset.AURORA

        return LauncherPrefs(
            instantSearch = prefs[Keys.INSTANT_SEARCH] ?: true,
            nightDim = prefs[Keys.NIGHT_DIM] ?: true,
            categories = CategoryChoices.decode(prefs[Keys.APP_CATEGORIES]),
            wallpaperPreset = wallpaper,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI].orEmpty(),
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            iconCornerPercent = (prefs[Keys.ICON_CORNER] ?: 28).coerceIn(6, 50),
            edgeSafeMarginDp = (prefs[Keys.EDGE_SAFE_MARGIN] ?: 20).coerceIn(12, 28),
            islandAlwaysVisible = prefs[Keys.ISLAND_ALWAYS_VISIBLE] ?: true,
            islandAutoExpand = prefs[Keys.ISLAND_AUTO_EXPAND] ?: false,
            islandHaptics = prefs[Keys.ISLAND_HAPTICS] ?: true,
            quickLinks = decodeLinks(prefs[Keys.QUICK_LINKS]),
            islandLively = prefs[Keys.ISLAND_LIVELY] ?: true,
            islandCare = prefs[Keys.ISLAND_CARE] ?: false,
            islandMask = prefs[Keys.ISLAND_MASK] ?: true,
            islandModes = decodeModes(prefs[Keys.ISLAND_MODES]),
            pageOrder = decodePageOrder(prefs[Keys.PAGE_ORDER]),
            tileOrder = decodeOrder(prefs[Keys.TILE_ORDER]),
            islandTune = IslandTune.decode(prefs[Keys.ISLAND_TUNE]),
            customPages = decodePages(prefs[Keys.CUSTOM_PAGES]),
            dockPackages = prefs[Keys.DOCK_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() },
            dockHeightDp = (prefs[Keys.DOCK_HEIGHT_DP] ?: 74).coerceIn(60, 104),
            dockBottomOffsetDp = (prefs[Keys.DOCK_BOTTOM_OFFSET_DP] ?: 10).coerceIn(0, 120),
            homeApps = prefs[Keys.HOME_APPS]?.split("|")?.filter { it.isNotBlank() },
            systemStatusBar = prefs[Keys.SYSTEM_STATUS_BAR] ?: false,
            homeAuto = prefs[Keys.HOME_AUTO] ?: true,
            homeFolders = decodeFolders(prefs[Keys.HOME_FOLDERS]),
            homePinned = prefs[Keys.HOME_PINNED].orEmpty().split("|").filter { it.isNotBlank() }.toSet(),
            homeHidden = prefs[Keys.HOME_HIDDEN].orEmpty().split("|").filter { it.isNotBlank() }.toSet(),
            wallpaperAccent = prefs[Keys.WALLPAPER_ACCENT] ?: true,
            weatherCity = prefs[Keys.WEATHER_CITY]?.let(::decodeCity),
            enabledThematicPages = prefs[Keys.ENABLED_THEMATIC_PAGES]?.let { raw ->
                raw.split("|")
                    .mapNotNull { id -> ThematicPage.entries.firstOrNull { it.id == id } }
                    .toSet()
            } ?: ThematicPage.entries.toSet(),
            systemWidgets = decodeSystemWidgets(prefs[Keys.SYSTEM_WIDGETS]),
            homeWidgets = prefs[Keys.HOME_WIDGETS]?.let(::decodeWidgets) ?: defaultHomeWidgets(),
            hubWidgets = prefs[Keys.HUB_WIDGETS]?.let(::decodeWidgets) ?: defaultHubWidgets(),
            reminders = prefs[Keys.REMINDERS]?.let(::decodeReminders) ?: defaultReminders(),
        )
    }

    suspend fun layoutHistory(): List<LayoutSnapshot> =
        runCatching { LayoutHistory.decode(context.isolaDataStore.data.first()[Keys.LAYOUT_HISTORY]) }.getOrDefault(emptyList())

    private fun layoutOf(prefs: Preferences) = buildMap {
        for (key in Keys.LAYOUT) prefs[key]?.let { put(key.name, it) }
        // Non i widget, che non si possono ricreare, ma la pagina in cui stavano.
        val widgets = decodeSystemWidgets(prefs[Keys.SYSTEM_WIDGETS])
        if (widgets.isNotEmpty()) put(WIDGET_PAGES, widgets.joinToString("|") { "${it.id}:${it.page}" })
    }

    /** Come [edit], ma prima ricorda com'era: ogni scelta fatta a mano si puo annullare. */
    private suspend fun editLayout(change: LayoutChange, transform: suspend (MutablePreferences) -> Unit): Boolean = edit { prefs ->
        val before = layoutOf(prefs)
        transform(prefs)
        prefs[Keys.SYSTEM_WIDGETS]?.let {
            prefs[Keys.SYSTEM_WIDGETS] = encodeSystemWidgets(rehomeWidgets(decodeSystemWidgets(it), decodePages(prefs[Keys.CUSTOM_PAGES])))
        }
        // Disposizione e ricordo nella stessa scrittura: l'ordine non si puo mescolare.
        if (layoutOf(prefs) != before) prefs[Keys.LAYOUT_HISTORY] = LayoutHistory.encode(
            LayoutHistory.remember(LayoutHistory.decode(prefs[Keys.LAYOUT_HISTORY]), LayoutSnapshot(System.currentTimeMillis(), change.storageId, before)))
    }

    suspend fun restoreLayout(snapshot: LayoutSnapshot): Boolean = editLayout(LayoutChange.RESTORE) { prefs ->
        for (key in Keys.LAYOUT) snapshot.values[key.name].let { if (it == null) prefs.remove(key) else prefs[key] = it }
        val pages = snapshot.values[WIDGET_PAGES].orEmpty().split("|").associate { it.substringBefore(':') to it.substringAfter(':', "") }
        prefs[Keys.SYSTEM_WIDGETS]?.let { raw ->
            prefs[Keys.SYSTEM_WIDGETS] = encodeSystemWidgets(decodeSystemWidgets(raw).map { w -> pages["${w.id}"]?.ifBlank { null }?.let { w.copy(page = it) } ?: w })
        }
    }

    suspend fun setIslandMask(enabled: Boolean): Boolean = edit { it[Keys.ISLAND_MASK] = enabled }

    suspend fun setIslandTune(tune: IslandTune): Boolean = edit { it[Keys.ISLAND_TUNE] = tune.encode() }

    suspend fun movePage(id: String, delta: Int): Boolean = editLayout(LayoutChange.PAGE_ORDER) {
        val prefs = decode(it)
        it[Keys.PAGE_ORDER] = movedIds(prefs.orderedPages(), prefs.activePages().toSet(), id, delta).joinToString("|")
    }

    suspend fun moveTile(page: String, tile: String, delta: Int): Boolean = editLayout(LayoutChange.WIDGET_ORDER) {
        val prefs = decode(it)
        val tiles = prefs.tiles(page)
        it[Keys.TILE_ORDER] = encodeOrder(prefs.tileOrder + (page to movedIds(tiles, tiles.toSet(), tile, delta)))
    }

    /** Su un telefono nuovo arrivano le scelte, ma non gli identificativi dei widget ne le misure dello schermo. */
    suspend fun forgetOldPhone(): Boolean = edit { prefs ->
        prefs.remove(Keys.SYSTEM_WIDGETS)
        prefs.remove(Keys.ISLAND_TUNE)
        prefs.remove(Keys.LAYOUT_HISTORY)
        prefs[Keys.TILE_ORDER]?.let { prefs[Keys.TILE_ORDER] = portableOrder(it) }
    }

    /** Nessuna scelta mai salvata: chi la usa per la prima volta. */
    suspend fun isUntouched(): Boolean = runCatching { context.isolaDataStore.data.first().asMap().isEmpty() }.getOrDefault(false)

    suspend fun setIslandMode(packageName: String, mode: IslandMode): Boolean =
        edit { it[Keys.ISLAND_MODES] = encodeModes(decodeModes(it[Keys.ISLAND_MODES]) + (packageName to mode)) }

    suspend fun editPages(change: (List<CustomPage>) -> List<CustomPage>): Boolean = editLayout(LayoutChange.PAGES) {
        val pages = change(decodePages(it[Keys.CUSTOM_PAGES])).take(MAX_CUSTOM_PAGES)
        it[Keys.CUSTOM_PAGES] = encodePages(pages)
        val alive = pages.map { page -> page.id }.toSet()
        it[Keys.QUICK_LINKS] = encodeLinks(decodeLinks(it[Keys.QUICK_LINKS]).filterKeys { id -> !id.startsWith("p_") || id in alive })
    }

    private suspend fun edit(transform: suspend (MutablePreferences) -> Unit): Boolean {
        // Senza una lettura valida, l'interfaccia puo mostrare valori provvisori.
        if (!readable) {
            onProblem(context.getString(R.string.preferences_save_failed))
            return false
        }
        return try {
            context.isolaDataStore.edit(transform)
            true
        } catch (_: IOException) {
            onProblem(context.getString(R.string.preferences_save_failed))
            false
        }
    }

    suspend fun exportConfig(): String? = runCatching {
        val known = Keys.TEXTS.keys + Keys.NUMBERS.keys + Keys.SWITCHES.keys
        val stored = context.isolaDataStore.data.first().asMap().mapKeys { it.key.name }.filterKeys(known::contains)
        // La foto scelta come sfondo resta su questo telefono.
        val portable = if (stored[Keys.WALLPAPER.name] == WallpaperPreset.CUSTOM.id) stored - Keys.WALLPAPER.name else stored
        ConfigBackup.encode(portable.mapValues { (name, value) -> if (name == Keys.TILE_ORDER.name) portableOrder(value as String) else value })
    }.getOrNull()

    /** Tutto o niente: se un valore non si lascia leggere, resta la configurazione attuale. */
    suspend fun importConfig(text: String): Boolean {
        val types = Keys.TEXTS.mapValues { String::class.java } + Keys.NUMBERS.mapValues { Int::class.javaObjectType } +
            Keys.SWITCHES.mapValues { Boolean::class.javaObjectType }
        val values = ConfigBackup.decode(text, types) ?: return false
        return runCatching {
            editLayout(LayoutChange.IMPORT) { prefs ->
                // Un file di prima non li contiene: tenere quelli attuali mescolerebbe due disposizioni.
                prefs.remove(Keys.PAGE_ORDER)
                prefs.remove(Keys.TILE_ORDER)
                for ((name, value) in values) {
                    Keys.TEXTS[name]?.let { prefs[it] = value as String }
                    Keys.NUMBERS[name]?.let { prefs[it] = value as Int }
                    Keys.SWITCHES[name]?.let { prefs[it] = value as Boolean }
                }
                readPages(prefs[Keys.CUSTOM_PAGES])
                prefs[Keys.PAGE_ORDER]?.let { prefs[Keys.PAGE_ORDER] = decodePageOrder(it).joinToString("|") }
                prefs[Keys.TILE_ORDER]?.let { prefs[Keys.TILE_ORDER] = portableOrder(it) }
                decode(prefs)
            }
        }.getOrDefault(false)
    }

    suspend fun editQuickLinks(page: String, change: (List<QuickLink>?) -> List<QuickLink>?): Boolean = editLayout(LayoutChange.SHORTCUTS) {
        val pages = decodeLinks(it[Keys.QUICK_LINKS])
        val links = change(pages[page])
        it[Keys.QUICK_LINKS] = encodeLinks(if (links == null) pages - page else pages + (page to links))
    }

    suspend fun setIslandLively(enabled: Boolean): Boolean = edit { it[Keys.ISLAND_LIVELY] = enabled }

    suspend fun setIslandCare(enabled: Boolean): Boolean = edit { it[Keys.ISLAND_CARE] = enabled }

    suspend fun setNightDim(enabled: Boolean): Boolean = edit { it[Keys.NIGHT_DIM] = enabled }

    suspend fun setCategory(packageName: String, category: AppCategory): Boolean = edit {
        it[Keys.APP_CATEGORIES] = CategoryChoices.encode(CategoryChoices.decode(it[Keys.APP_CATEGORIES]) + (packageName to category))
    }

    suspend fun setInstantSearch(enabled: Boolean): Boolean = edit { it[Keys.INSTANT_SEARCH] = enabled }

    suspend fun refreshHomeApps(
        ranking: List<String>, available: Set<String>, fromScratch: Boolean, previousHome: List<String>?,
    ): Boolean = edit { stored ->
        val prefs = decode(stored)
        val keys = refreshedHome(prefs, ranking, available, fromScratch, previousHome)
        if (keys != null && keys != prefs.homeApps) stored[Keys.HOME_APPS] = keys.joinToString("|")
    }

    suspend fun setWallpaper(preset: WallpaperPreset, customUri: String = ""): Boolean {
        return edit {
            it[Keys.WALLPAPER] = preset.id
            if (customUri.isNotEmpty()) it[Keys.CUSTOM_WALLPAPER_URI] = customUri
        }
    }

    suspend fun setGridColumns(columns: Int): Boolean {
        return edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun setShowLabels(show: Boolean): Boolean {
        return edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun setIconCornerPercent(percent: Int): Boolean {
        return edit { it[Keys.ICON_CORNER] = percent.coerceIn(6, 50) }
    }

    suspend fun setEdgeSafeMarginDp(marginDp: Int): Boolean {
        return edit { it[Keys.EDGE_SAFE_MARGIN] = marginDp.coerceIn(12, 28) }
    }

    suspend fun setIslandAlwaysVisible(always: Boolean): Boolean {
        return edit { it[Keys.ISLAND_ALWAYS_VISIBLE] = always }
    }

    suspend fun setIslandAutoExpand(autoExpand: Boolean): Boolean {
        return edit { it[Keys.ISLAND_AUTO_EXPAND] = autoExpand }
    }

    suspend fun setIslandHaptics(enabled: Boolean): Boolean {
        return edit { it[Keys.ISLAND_HAPTICS] = enabled }
    }

    suspend fun setDockPackages(packages: List<String>): Boolean {
        return edit { it[Keys.DOCK_PACKAGES] = packages.take(5).joinToString("|") }
    }

    suspend fun setDockHeightDp(heightDp: Int): Boolean {
        return edit { it[Keys.DOCK_HEIGHT_DP] = heightDp.coerceIn(60, 104) }
    }

    suspend fun setDockBottomOffsetDp(offsetDp: Int): Boolean {
        return edit { it[Keys.DOCK_BOTTOM_OFFSET_DP] = offsetDp.coerceIn(0, 120) }
    }

    /** Caselle e cartelle si scrivono insieme, partendo sempre da cio che e salvato. */
    suspend fun editHome(byHand: Boolean = true, change: (HomeGrid) -> HomeGrid): Boolean =
        if (byHand) editLayout(LayoutChange.HOME) { writeHome(it, change) } else edit { writeHome(it, change) }

    private fun writeHome(stored: MutablePreferences, change: (HomeGrid) -> HomeGrid) {
        val prefs = decode(stored)
        val grid = change(HomeGrid(prefs.homeApps.orEmpty(), prefs.homeFolders))
        stored[Keys.HOME_APPS] = grid.home.joinToString("|")
        stored[Keys.HOME_FOLDERS] = encodeFolders(grid.folders)
    }

    suspend fun setHomeApps(keys: List<String>): Boolean {
        return edit { it[Keys.HOME_APPS] = keys.joinToString("|") }
    }

    suspend fun setSystemStatusBar(enabled: Boolean): Boolean {
        return edit { it[Keys.SYSTEM_STATUS_BAR] = enabled }
    }

    suspend fun setHomeAuto(enabled: Boolean): Boolean {
        return edit { it[Keys.HOME_AUTO] = enabled }
    }

    /** Scelta esplicita dell'utente su una singola app: prevale sempre sulla classifica d'uso. */
    suspend fun setHomeChoice(key: String, onHome: Boolean): Boolean {
        return editLayout(LayoutChange.HOME_APPS) { prefs ->
            fun read(k: androidx.datastore.preferences.core.Preferences.Key<String>) =
                prefs[k].orEmpty().split("|").filter { it.isNotBlank() }.toSet()
            prefs[Keys.HOME_PINNED] = read(Keys.HOME_PINNED).let { if (onHome) it + key else it - key }.joinToString("|")
            prefs[Keys.HOME_HIDDEN] = read(Keys.HOME_HIDDEN).let { if (onHome) it - key else it + key }.joinToString("|")
        }
    }

    suspend fun setWallpaperAccent(enabled: Boolean): Boolean {
        return edit { it[Keys.WALLPAPER_ACCENT] = enabled }
    }

    suspend fun setWeatherCity(city: City): Boolean {
        return edit {
            it[Keys.WEATHER_CITY] = listOf(city.latitude, city.longitude, city.name, city.region).joinToString("~")
        }
    }

    private fun decodeCity(raw: String): City? = runCatching {
        val fields = raw.split("~", limit = 4)
        City(fields[2], fields.getOrElse(3) { "" }, fields[0].toDouble(), fields[1].toDouble())
    }.getOrNull()

    suspend fun setThematicPage(page: ThematicPage, enabled: Boolean): Boolean = editLayout(LayoutChange.PAGES) {
        val pages = decode(it).enabledThematicPages
        it[Keys.ENABLED_THEMATIC_PAGES] = (if (enabled) pages + page else pages - page).joinToString("|") { p -> p.id }
    }

    suspend fun editSystemWidgets(change: (List<SystemWidget>) -> List<SystemWidget>): Boolean {
        return edit { prefs ->
            prefs[Keys.SYSTEM_WIDGETS] = encodeSystemWidgets(change(decodeSystemWidgets(prefs[Keys.SYSTEM_WIDGETS])))
        }
    }

    // Ogni modifica parte da cio che e salvato in quel momento: due tocchi ravvicinati non si cancellano a vicenda.
    suspend fun editHomeWidgets(change: (List<WidgetItem>) -> List<WidgetItem>): Boolean =
        editLayout(LayoutChange.WIDGET) { it[Keys.HOME_WIDGETS] = encodeWidgets(change(decode(it).homeWidgets)) }

    suspend fun editHubWidgets(change: (List<WidgetItem>) -> List<WidgetItem>): Boolean =
        editLayout(LayoutChange.WIDGET) { it[Keys.HUB_WIDGETS] = encodeWidgets(change(decode(it).hubWidgets)) }

    suspend fun editReminders(change: (List<ReminderItem>) -> List<ReminderItem>): Boolean =
        edit { it[Keys.REMINDERS] = encodeReminders(change(decode(it).reminders)) }

    suspend fun editDock(change: (List<String>) -> List<String>): Boolean =
        editLayout(LayoutChange.DOCK) { it[Keys.DOCK_PACKAGES] = change(decode(it).dockPackages.orEmpty()).take(5).joinToString("|") }

    private fun encodeWidgets(widgets: List<WidgetItem>): String =
        widgets.joinToString(";") { "${it.id}~${it.kind.name}~${it.size.name}" }

    private fun decodeWidgets(raw: String): List<WidgetItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { part ->
            val fields = part.split("~")
            if (fields.size != 3) return@mapNotNull null
            val kind = WidgetKind.entries.firstOrNull { it.name == fields[1] } ?: return@mapNotNull null
            val size = WidgetSize.entries.firstOrNull { it.name == fields[2] } ?: WidgetSize.COMPACT
            WidgetItem(id = fields[0], kind = kind, size = size)
        }
    }

    private fun encodeReminders(items: List<ReminderItem>): String =
        items.joinToString("\n") { rem ->
            val clean = rem.text.replace("\n", " ").replace("||", " ")
            "${rem.id}||${if (rem.isDone) "1" else "0"}||$clean"
        }

    private fun decodeReminders(raw: String): List<ReminderItem> {
        if (raw.isBlank()) return emptyList()
        return raw.split("\n").mapNotNull { line ->
            val fields = line.split("||")
            if (fields.size < 3) return@mapNotNull null
            ReminderItem(id = fields[0], isDone = fields[1] == "1", text = fields[2])
        }
    }
}

private const val WIDGET_PAGES = "widget_pages"
