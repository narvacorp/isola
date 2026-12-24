package com.example.launcher

import com.example.R

import com.example.launcher.apps.HomeFolder
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.example.launcher.live.City
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DuskCoral
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SolarAmber

enum class AppCategory(@androidx.annotation.StringRes val labelRes: Int, val accent: Color) {
    COMMUNICATION(R.string.communication, EmeraldMint),
    SOCIAL(R.string.social, IrisViolet),
    AI(R.string.artificial_intelligence, AuroraCyan),
    MEDIA(R.string.music_video_photos, DuskCoral),
    PRODUCTIVITY(R.string.work_study, Color(0xFF7FB2FF)),
    FINANCE(R.string.banking_payments, Color(0xFF6FE3C1)),
    PUBLIC_SERVICES(R.string.public_services_utilities, Color(0xFF9FC3E8)),
    TRAVEL(R.string.travel_transport, SolarAmber),
    SHOPPING(R.string.shopping_food, Color(0xFFFFA26B)),
    HEALTH(R.string.health_fitness, Color(0xFFFF8FA8)),
    HOME_DEVICES(R.string.home_devices, Color(0xFFB5E48C)),
    NEWS(R.string.news_weather, Color(0xFF90CAF9)),
    TOOLS(R.string.tools, Color(0xFFC9D1E3)),
    GAMES(R.string.games, Color(0xFFFF8F5E)),
    OTHER(R.string.other_apps, Color(0xFF8EA1C7)),
}

fun badgeKey(packageName: String, userSerial: Long): String = "$packageName#$userSerial"

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val icon: ImageBitmap?,
    val user: android.os.UserHandle? = null,
    val userSerial: Long = 0L,
    val isWorkProfile: Boolean = false,
    val installedAt: Long = 0L,
) {
    val uniqueKey: String = "$packageName/$activityName" +
        if (isWorkProfile || (user != null && user != android.os.Process.myUserHandle())) "#$userSerial" else ""
}

enum class WidgetKind(@androidx.annotation.StringRes val titleRes: Int, @androidx.annotation.StringRes val descriptionRes: Int) {
    CLOCK_DATE(R.string.clock_date, R.string.simple_digital_clock_with_today_date),
    WEATHER(R.string.weather, R.string.temperature_and_hourly_forecast_at_a_glance),
    BATTERY_CONTROLS(R.string.battery_network, R.string.battery_status_charging_and_flashlight),
    MUSIC(R.string.now_playing, R.string.playback_controls_synced_with_the_island),
    TIMER(R.string.quick_timer, R.string.start_a_countdown_in_the_dynamic_island),
    REMINDERS(R.string.reminders, R.string.interactive_list_saved_on_this_device),
}

enum class WidgetSize(@androidx.annotation.StringRes val labelRes: Int, val columnSpan: Int) {
    COMPACT(R.string.compact, 1),
    MEDIUM(R.string.medium, 2),
    LARGE(R.string.large, 2);

    fun next(): WidgetSize = when (this) {
        COMPACT -> MEDIUM
        MEDIUM -> LARGE
        LARGE -> COMPACT
    }
}

@Immutable
data class WidgetItem(
    val id: String,
    val kind: WidgetKind,
    val size: WidgetSize,
)

enum class WallpaperPreset(val id: String, @androidx.annotation.StringRes val labelRes: Int) {
    AURORA("aurora", R.string.aurora),
    DUSK("dusk", R.string.sunset),
    EMERALD("emerald", R.string.emerald),
    CUSTOM("custom", R.string.gallery),
}

@Immutable
data class ReminderItem(
    val id: String,
    val text: String,
    val isDone: Boolean,
)

@Immutable
data class BatteryTelemetry(
    /** Negativo = il sistema non ha ancora risposto. */
    val percent: Int = -1,
    val isCharging: Boolean = false,
) {
    fun label(context: android.content.Context): String =
        if (percent >= 0) context.getString(R.string.percentage, percent) else context.getString(R.string.unavailable_value)
    val isLow: Boolean get() = percent in 0..20
}

/** Una voce della Dynamic Island. Nasce solo da dati reali: notifiche, sessioni multimediali, batteria. */
@Immutable
data class IslandActivity(
    val id: String,
    val type: IslandType,
    val title: String,
    val subtitle: String,
    val badgeText: String = "",
    val isWaterReminder: Boolean = false,
    val accent: Color = AuroraCyan,
    /** null = avanzamento sconosciuto. */
    val progress: Float? = null,
    val isPlaying: Boolean = false,
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val packageName: String? = null,
    val icon: ImageBitmap? = null,
    val notification: LiveNotification? = null,
    val chronometerBase: Long? = null,
    val countDown: Boolean = false,
) {
    val canReply: Boolean get() = notification?.replyRecipient != null
}

enum class IslandType {
    INCOMING_CALL,
    ACTIVE_CALL,
    MESSAGE,
    TIMER,
    NAVIGATION,
    MUSIC,
    PROGRESS,
    BATTERY,
    HINT,
    REAL_NOTIFICATION,
}

enum class ThematicPage(val id: String, @androidx.annotation.StringRes val labelRes: Int, @androidx.annotation.StringRes val subtitleRes: Int) {
    COLLECTIONS("collections", R.string.collections, R.string.all_apps_grouped_by_category),
    GOOGLE("google", R.string.google, R.string.search_voice_lens_and_discover),
    AI_TOOLS("ai_tools", R.string.ai_tools, R.string.quick_access_to_ai_assistants_and_tools),
    NEWS("news", R.string.news, R.string.italian_outlets_tech_news_and_search),
    MEDIA("media", R.string.media_relax, R.string.music_streaming_video_and_photos),
}

@Immutable
data class LauncherPrefs(
    /** Sfondo attenuato quando il telefono e nel tema scuro; icone e widget restano pieni. */
    val nightDim: Boolean = true,
    /** Raccolte scelte a mano, per pacchetto. */
    val categories: Map<String, AppCategory> = emptyMap(),
    /** Elenco app con la tastiera gia aperta. */
    val instantSearch: Boolean = true,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.AURORA,
    val customWallpaperUri: String = "",
    val gridColumns: Int = 4,
    val showLabels: Boolean = true,
    val iconCornerPercent: Int = 28, // 18% = squadrata, 28% = morbida, 50% = tonda
    val edgeSafeMarginDp: Int = 20, // Margine laterale per display curvo 6.67" 20:9
    val islandAlwaysVisible: Boolean = true,
    val islandAutoExpand: Boolean = false,
    /** false: barra pulita di Isola, con la Island toccabile. true: barra di sistema. */
    val systemStatusBar: Boolean = false,
    val wallpaperAccent: Boolean = true,
    val weatherCity: City? = null,
    val islandHaptics: Boolean = true,
    /** Scorciatoie personalizzate, per pagina; se manca valgono quelle iniziali. */
    val quickLinks: Map<String, List<QuickLink>> = emptyMap(),
    /** Luna, anello di carica, occhi e cielo: solo a evento. */
    val islandLively: Boolean = true,
    /** Codici usa e getta e importi bancari coperti nella Island. */
    val islandMask: Boolean = true,
    /** Per pacchetto: quanto si fa vedere nella Island. */
    val islandModes: Map<String, IslandMode> = emptyMap(),
    val customPages: List<CustomPage> = emptyList(),
    val pageOrder: List<String> = emptyList(),
    /** Per pagina: ordine dei widget, di Isola e delle altre app insieme. */
    val tileOrder: Map<String, List<String>> = emptyMap(),
    val islandTune: IslandTune = IslandTune(),
    /** Acqua e postura: solo se richiesti. */
    val islandCare: Boolean = false,
    val dockPackages: List<String>? = null,
    val dockHeightDp: Int = 74, // Altezza/spessore barra applicazioni (60..104 dp)
    val dockBottomOffsetDp: Int = 10, // Distanza dal bordo inferiore (0..120 dp)
    /** Chiavi delle app sulla home; null = mai configurata. */
    val homeApps: List<String>? = null,
    val homeFolders: List<HomeFolder> = emptyList(),
    /** true: le tre righe seguono le app piu usate. */
    val homeAuto: Boolean = true,
    val homePinned: Set<String> = emptySet(),
    val homeHidden: Set<String> = emptySet(),
    val enabledThematicPages: Set<ThematicPage> = ThematicPage.entries.toSet(),
    val homeWidgets: List<WidgetItem> = defaultHomeWidgets(),
    val systemWidgets: List<SystemWidget> = emptyList(),
    val hubWidgets: List<WidgetItem> = defaultHubWidgets(),
    val reminders: List<ReminderItem> = defaultReminders(),
)

fun defaultHomeWidgets(): List<WidgetItem> = listOf(
    WidgetItem("home_clock", WidgetKind.CLOCK_DATE, WidgetSize.COMPACT),
    WidgetItem("home_weather", WidgetKind.WEATHER, WidgetSize.COMPACT),
)

fun defaultHubWidgets(): List<WidgetItem> = listOf(
    WidgetItem("hub_music", WidgetKind.MUSIC, WidgetSize.MEDIUM),
    WidgetItem("hub_battery", WidgetKind.BATTERY_CONTROLS, WidgetSize.COMPACT),
    WidgetItem("hub_timer", WidgetKind.TIMER, WidgetSize.COMPACT),
    WidgetItem("hub_reminders", WidgetKind.REMINDERS, WidgetSize.LARGE),
)

fun defaultReminders(): List<ReminderItem> = emptyList()
