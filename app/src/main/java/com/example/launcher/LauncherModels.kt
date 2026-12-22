package com.example.launcher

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

enum class AppCategory(val label: String, val accent: Color) {
    COMMUNICATION("Comunicazione", EmeraldMint),
    SOCIAL("Social", IrisViolet),
    AI("Intelligenza artificiale", AuroraCyan),
    MEDIA("Musica, video e foto", DuskCoral),
    PRODUCTIVITY("Lavoro e studio", Color(0xFF7FB2FF)),
    FINANCE("Banca e pagamenti", Color(0xFF6FE3C1)),
    PUBLIC_SERVICES("Servizi pubblici e utenze", Color(0xFF9FC3E8)),
    TRAVEL("Viaggi e mobilità", SolarAmber),
    SHOPPING("Acquisti e cibo", Color(0xFFFFA26B)),
    HEALTH("Salute e sport", Color(0xFFFF8FA8)),
    HOME_DEVICES("Casa e dispositivi", Color(0xFFB5E48C)),
    NEWS("Notizie e meteo", Color(0xFF90CAF9)),
    TOOLS("Strumenti", Color(0xFFC9D1E3)),
    GAMES("Giochi", Color(0xFFFF8F5E)),
    OTHER("Altre app", Color(0xFF8EA1C7)),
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

enum class WidgetKind(val title: String, val description: String) {
    CLOCK_DATE("Orologio & Data", "Ora digitale in stile pulito con giorno corrente"),
    WEATHER("Meteo", "Temperatura e previsioni orarie rapide"),
    BATTERY_CONTROLS("Batteria & Rete", "Stato batteria reale, ricarica e torcia"),
    MUSIC("Musica Live", "Controllo brano sincronizzato con la Island"),
    TIMER("Timer Rapido", "Avvia conto alla rovescia nella Dynamic Island"),
    REMINDERS("Promemoria", "Lista interattiva salvata sul dispositivo"),
}

enum class WidgetSize(val label: String, val columnSpan: Int) {
    COMPACT("Compatto", 1),
    MEDIUM("Medio", 2),
    LARGE("Grande", 2);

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

enum class WallpaperPreset(val id: String, val label: String) {
    AURORA("aurora", "Aurora"),
    DUSK("dusk", "Tramonto"),
    EMERALD("emerald", "Smeraldo"),
    CUSTOM("custom", "Galleria"),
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
    val label: String get() = if (percent >= 0) "$percent%" else "–"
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

enum class ThematicPage(val id: String, val label: String, val subtitle: String) {
    COLLECTIONS("collections", "Raccolte", "Tutte le app raggruppate per tema"),
    GOOGLE("google", "Google", "Ricerca, Voice, Lens e Discover"),
    AI_TOOLS("ai_tools", "Tool AI", "Assistenti e strumenti AI rapidi"),
    NEWS("news", "Notizie", "Testate italiane, tech e ricerca news"),
    MEDIA("media", "Media & Relax", "Musica, streaming, video e foto"),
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
