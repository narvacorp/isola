package com.example.launcher

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.isolaDataStore by preferencesDataStore(name = "isola_launcher_prefs")

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val WALLPAPER = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val ICON_CORNER = intPreferencesKey("icon_corner_percent")
        val EDGE_SAFE_MARGIN = intPreferencesKey("edge_safe_margin_dp")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ISLAND_ALWAYS_VISIBLE = booleanPreferencesKey("island_always_visible")
        val ISLAND_AUTO_EXPAND = booleanPreferencesKey("island_auto_expand")
        val ISLAND_HAPTICS = booleanPreferencesKey("island_haptics")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages")
        val DOCK_HEIGHT_DP = intPreferencesKey("dock_height_dp")
        val DOCK_BOTTOM_OFFSET_DP = intPreferencesKey("dock_bottom_offset_dp")
        val HOME_APP_ORDER = stringPreferencesKey("home_app_order")
        val ENABLED_THEMATIC_PAGES = stringPreferencesKey("enabled_thematic_pages")
        val HOME_WIDGETS = stringPreferencesKey("home_widgets")
        val HUB_WIDGETS = stringPreferencesKey("hub_widgets")
        val REMINDERS = stringPreferencesKey("reminders")
    }

    val preferencesFlow: Flow<LauncherPrefs> = context.isolaDataStore.data.map { prefs ->
        val wallpaper = WallpaperPreset.entries.firstOrNull {
            it.id == prefs[Keys.WALLPAPER]
        } ?: WallpaperPreset.AURORA

        LauncherPrefs(
            wallpaperPreset = wallpaper,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI].orEmpty(),
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(4, 5),
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            iconCornerPercent = (prefs[Keys.ICON_CORNER] ?: 28).coerceIn(14, 50),
            edgeSafeMarginDp = (prefs[Keys.EDGE_SAFE_MARGIN] ?: 20).coerceIn(12, 28),
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            islandAlwaysVisible = prefs[Keys.ISLAND_ALWAYS_VISIBLE] ?: true,
            islandAutoExpand = prefs[Keys.ISLAND_AUTO_EXPAND] ?: true,
            islandHaptics = prefs[Keys.ISLAND_HAPTICS] ?: true,
            dockPackages = prefs[Keys.DOCK_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            dockHeightDp = (prefs[Keys.DOCK_HEIGHT_DP] ?: 74).coerceIn(60, 104),
            dockBottomOffsetDp = (prefs[Keys.DOCK_BOTTOM_OFFSET_DP] ?: 10).coerceIn(0, 120),
            homeAppOrder = prefs[Keys.HOME_APP_ORDER]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            enabledThematicPages = prefs[Keys.ENABLED_THEMATIC_PAGES]?.let { raw ->
                raw.split("|")
                    .mapNotNull { id -> ThematicPage.entries.firstOrNull { it.id == id } }
                    .toSet()
            } ?: setOf(ThematicPage.GOOGLE, ThematicPage.AI_TOOLS, ThematicPage.NEWS),
            homeWidgets = prefs[Keys.HOME_WIDGETS]?.let(::decodeWidgets) ?: defaultHomeWidgets(),
            hubWidgets = prefs[Keys.HUB_WIDGETS]?.let(::decodeWidgets) ?: defaultHubWidgets(),
            reminders = prefs[Keys.REMINDERS]?.let(::decodeReminders) ?: defaultReminders(),
        )
    }

    suspend fun setWallpaper(preset: WallpaperPreset, customUri: String = "") {
        context.isolaDataStore.edit {
            it[Keys.WALLPAPER] = preset.id
            if (customUri.isNotEmpty()) it[Keys.CUSTOM_WALLPAPER_URI] = customUri
        }
    }

    suspend fun setGridColumns(columns: Int) {
        context.isolaDataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(4, 5) }
    }

    suspend fun setShowLabels(show: Boolean) {
        context.isolaDataStore.edit { it[Keys.SHOW_LABELS] = show }
    }

    suspend fun setIconCornerPercent(percent: Int) {
        context.isolaDataStore.edit { it[Keys.ICON_CORNER] = percent.coerceIn(14, 50) }
    }

    suspend fun setEdgeSafeMarginDp(marginDp: Int) {
        context.isolaDataStore.edit { it[Keys.EDGE_SAFE_MARGIN] = marginDp.coerceIn(12, 28) }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.isolaDataStore.edit { it[Keys.DARK_THEME] = dark }
    }

    suspend fun setIslandAlwaysVisible(always: Boolean) {
        context.isolaDataStore.edit { it[Keys.ISLAND_ALWAYS_VISIBLE] = always }
    }

    suspend fun setIslandAutoExpand(autoExpand: Boolean) {
        context.isolaDataStore.edit { it[Keys.ISLAND_AUTO_EXPAND] = autoExpand }
    }

    suspend fun setIslandHaptics(enabled: Boolean) {
        context.isolaDataStore.edit { it[Keys.ISLAND_HAPTICS] = enabled }
    }

    suspend fun setDockPackages(packages: List<String>) {
        context.isolaDataStore.edit { it[Keys.DOCK_PACKAGES] = packages.take(4).joinToString("|") }
    }

    suspend fun setDockHeightDp(heightDp: Int) {
        context.isolaDataStore.edit { it[Keys.DOCK_HEIGHT_DP] = heightDp.coerceIn(60, 104) }
    }

    suspend fun setDockBottomOffsetDp(offsetDp: Int) {
        context.isolaDataStore.edit { it[Keys.DOCK_BOTTOM_OFFSET_DP] = offsetDp.coerceIn(0, 120) }
    }

    suspend fun setHomeAppOrder(order: List<String>) {
        context.isolaDataStore.edit { it[Keys.HOME_APP_ORDER] = order.joinToString("|") }
    }

    suspend fun setEnabledThematicPages(pages: Set<ThematicPage>) {
        context.isolaDataStore.edit {
            it[Keys.ENABLED_THEMATIC_PAGES] = pages.joinToString("|") { p -> p.id }
        }
    }

    suspend fun setHomeWidgets(widgets: List<WidgetItem>) {
        context.isolaDataStore.edit { it[Keys.HOME_WIDGETS] = encodeWidgets(widgets) }
    }

    suspend fun setHubWidgets(widgets: List<WidgetItem>) {
        context.isolaDataStore.edit { it[Keys.HUB_WIDGETS] = encodeWidgets(widgets) }
    }

    suspend fun setReminders(reminders: List<ReminderItem>) {
        context.isolaDataStore.edit { it[Keys.REMINDERS] = encodeReminders(reminders) }
    }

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
