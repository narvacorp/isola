package com.example.launcher

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.DuskCoral
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class WidgetBoardTarget { HOME, HUB }

data class MusicPlaybackState(
    val trackIndex: Int = 0,
    val isPlaying: Boolean = true,
    val elapsedSec: Int = 46,
)

data class LauncherUiState(
    val isLoadingApps: Boolean = true,
    val apps: List<AppEntry> = emptyList(),
    val prefs: LauncherPrefs = LauncherPrefs(),
    val battery: BatteryTelemetry = BatteryTelemetry(),
    val torchOn: Boolean = false,
    val networkLabel: String = "Wi-Fi",
    val volumeFraction: Float = 0.6f,
    val notifAccessGranted: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val activities: List<IslandActivity> = emptyList(),
    val isIslandExpanded: Boolean = false,
    val musicState: MusicPlaybackState = MusicPlaybackState(),
    val currentTrack: MusicTrack = DEMO_TRACKS.first(),
    val isEditMode: Boolean = false,
    val isSpotlightOpen: Boolean = false,
    val isControlCenterOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isAppDrawerOpen: Boolean = false,
    val widgetPickerTarget: WidgetBoardTarget? = null,
    val editingDockSlot: Int? = null,
    val feedbackBanner: String? = null,
)

val DEMO_TRACKS = listOf(
    MusicTrack("Notte di Vetro", "Luce & Onde", 214),
    MusicTrack("Orizzonte Blu", "Sonia Mori", 189),
    MusicTrack("Eco d'Inverno", "Marco Valli", 242),
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val appsRepo = InstalledAppsRepository(application)
    private val prefsRepo = LauncherPreferencesRepository(application)
    private val hardware = DeviceHardwareController(application)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    private val _isLoadingApps = MutableStateFlow(true)
    private val _prefs = MutableStateFlow(LauncherPrefs())

    private val _notifAccessGranted = MutableStateFlow(IsolaNotificationListener.isAccessEnabled(application))
    private val _isDefaultLauncher = MutableStateFlow(hardware.isDefaultLauncher())

    private val _activities = MutableStateFlow<List<IslandActivity>>(initialActivities())
    private val _isIslandExpanded = MutableStateFlow(false)
    private val _musicState = MutableStateFlow(MusicPlaybackState())

    private val _isEditMode = MutableStateFlow(false)
    private val _isSpotlightOpen = MutableStateFlow(false)
    private val _isControlCenterOpen = MutableStateFlow(false)
    private val _isSettingsOpen = MutableStateFlow(false)
    private val _isAppDrawerOpen = MutableStateFlow(false)
    private val _widgetPickerTarget = MutableStateFlow<WidgetBoardTarget?>(null)
    private val _editingDockSlot = MutableStateFlow<Int?>(null)
    private val _feedbackBanner = MutableStateFlow<String?>(null)

    private var lastChargingState: Boolean? = null

    private val overlayFlow = combine(
        _isEditMode,
        _isSpotlightOpen,
        _isControlCenterOpen,
        _isSettingsOpen,
        _isAppDrawerOpen,
    ) { edit, spotlight, control, settings, drawer ->
        OverlayBundle(edit, spotlight, control, settings, drawer)
    }

    private val baseFlow = combine(
        _isLoadingApps,
        _apps,
        _prefs,
        hardware.battery,
        hardware.torchOn,
    ) { loading, apps, prefs, battery, torch ->
        BaseBundle(loading, apps, prefs, battery, torch)
    }

    private val statusFlow = combine(
        hardware.networkLabel,
        hardware.volumeFraction,
        _notifAccessGranted,
        _isDefaultLauncher,
        _editingDockSlot,
    ) { net, vol, notif, isDefault, dockSlot ->
        StatusBundle(net, vol, notif, isDefault, dockSlot)
    }

    private val islandFlow = combine(
        _activities,
        _isIslandExpanded,
        _musicState,
        _feedbackBanner,
    ) { activities, expanded, music, banner ->
        IslandBundle(activities, expanded, music, banner)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        baseFlow,
        statusFlow,
        islandFlow,
        overlayFlow,
        _widgetPickerTarget,
    ) { base, status, island, overlay, widgetTarget ->
        LauncherUiState(
            isLoadingApps = base.loading,
            apps = base.apps,
            prefs = base.prefs,
            battery = base.battery,
            torchOn = base.torch,
            networkLabel = status.network,
            volumeFraction = status.volume,
            notifAccessGranted = status.notifAccess,
            isDefaultLauncher = status.isDefaultLauncher,
            activities = island.activities,
            isIslandExpanded = island.expanded,
            musicState = island.music,
            currentTrack = DEMO_TRACKS[island.music.trackIndex.mod(DEMO_TRACKS.size)],
            isEditMode = overlay.editMode,
            isSpotlightOpen = overlay.spotlight,
            isControlCenterOpen = overlay.controlCenter,
            isSettingsOpen = overlay.settings,
            isAppDrawerOpen = overlay.appDrawer,
            widgetPickerTarget = widgetTarget,
            editingDockSlot = status.editingDockSlot,
            feedbackBanner = island.feedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(),
    )

    init {
        hardware.register()
        observePreferences()
        loadApps()
        observeRealNotifications()
        observeBatteryChanges()
        startLiveActivityTicker()
    }

    override fun onCleared() {
        super.onCleared()
        hardware.unregister()
    }

    fun onResumeRefresh() {
        hardware.refreshTelemetry()
        _notifAccessGranted.value = IsolaNotificationListener.isAccessEnabled(getApplication())
        _isDefaultLauncher.value = hardware.isDefaultLauncher()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { loaded ->
                _prefs.value = loaded
                if (loaded.dockPackages.isEmpty() && _apps.value.isNotEmpty()) {
                    val defaults = appsRepo.pickDefaultDockApps(_apps.value)
                    if (defaults.isNotEmpty()) prefsRepo.setDockPackages(defaults)
                }
            }
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            _isLoadingApps.value = true
            val list = appsRepo.loadInstalledApps()
            _apps.value = list
            if (_prefs.value.dockPackages.isEmpty() && list.isNotEmpty()) {
                val defaults = appsRepo.pickDefaultDockApps(list)
                if (defaults.isNotEmpty()) prefsRepo.setDockPackages(defaults)
            }
            _isLoadingApps.value = false
        }
    }

    private fun observeRealNotifications() {
        viewModelScope.launch {
            LiveNotificationBus.events.collect { event ->
                when (event) {
                    is LiveNotificationEvent.Posted -> {
                        val current = _activities.value.filterNot { it.id == event.activity.id }
                        _activities.value = listOf(event.activity) + current.take(4)
                        if (_prefs.value.islandAutoExpand) {
                            _isIslandExpanded.value = true
                        }
                    }
                    is LiveNotificationEvent.Removed -> {
                        _activities.value = _activities.value.filterNot { it.id == event.id }
                        if (_activities.value.isEmpty()) _isIslandExpanded.value = false
                    }
                }
            }
        }
    }

    private fun observeBatteryChanges() {
        viewModelScope.launch {
            hardware.battery.collect { telemetry ->
                val prev = lastChargingState
                lastChargingState = telemetry.isCharging
                if (prev != null && prev != telemetry.isCharging) {
                    pushIslandActivity(
                        IslandActivity(
                            id = "battery_live",
                            type = IslandType.BATTERY,
                            title = if (telemetry.isCharging) "In carica" else "Alimentazione scollegata",
                            subtitle = "${telemetry.percent}% batteria disponibile",
                            badgeText = "${telemetry.percent}%",
                            accent = if (telemetry.isCharging) EmeraldMint else SolarAmber,
                            batteryPercent = telemetry.percent,
                            isCharging = telemetry.isCharging,
                            progress = telemetry.percent / 100f,
                        ),
                        autoExpand = _prefs.value.islandAutoExpand,
                    )
                }
            }
        }
    }

    private fun startLiveActivityTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                val m = _musicState.value
                val track = DEMO_TRACKS[m.trackIndex.mod(DEMO_TRACKS.size)]
                if (m.isPlaying) {
                    val nextElapsed = m.elapsedSec + 1
                    val updatedMusic = if (nextElapsed >= track.durationSec) {
                        m.copy(trackIndex = (m.trackIndex + 1) % DEMO_TRACKS.size, elapsedSec = 0)
                    } else {
                        m.copy(elapsedSec = nextElapsed)
                    }
                    _musicState.value = updatedMusic
                    val currentTrack = DEMO_TRACKS[updatedMusic.trackIndex.mod(DEMO_TRACKS.size)]
                    updateMusicActivity(updatedMusic, currentTrack)
                }

                val currentList = _activities.value
                if (currentList.isNotEmpty()) {
                    var changed = false
                    val nextList = currentList.mapNotNull { item ->
                        when (item.type) {
                            IslandType.TIMER -> {
                                if (item.isPlaying && item.remainingSec > 0) {
                                    changed = true
                                    val rem = item.remainingSec - 1
                                    if (rem == 0) {
                                        showFeedback("Timer terminato!")
                                        item.copy(
                                            remainingSec = 0,
                                            isPlaying = false,
                                            progress = 1f,
                                            subtitle = "Tempo scaduto",
                                            accent = DuskCoral,
                                        )
                                    } else {
                                        val frac = 1f - (rem.toFloat() / item.totalSec.coerceAtLeast(1))
                                        item.copy(remainingSec = rem, progress = frac)
                                    }
                                } else {
                                    item
                                }
                            }
                            IslandType.ACTIVE_CALL -> {
                                changed = true
                                item.copy(callDurationSec = item.callDurationSec + 1)
                            }
                            IslandType.DELIVERY -> {
                                if (item.progress < 0.99f) {
                                    changed = true
                                    val np = (item.progress + 0.015f).coerceAtMost(1f)
                                    val mins = ((1f - np) * 12).toInt().coerceAtLeast(0)
                                    item.copy(
                                        progress = np,
                                        subtitle = if (mins > 0) "Arrivo stimato: $mins min" else "Il corriere è sotto casa",
                                    )
                                } else {
                                    item
                                }
                            }
                            else -> item
                        }
                    }
                    if (changed) _activities.value = nextList
                }
            }
        }
    }

    private fun initialActivities(): List<IslandActivity> {
        val track = DEMO_TRACKS.first()
        return listOf(
            IslandActivity(
                id = "music_live",
                type = IslandType.MUSIC,
                title = track.title,
                subtitle = track.artist,
                badgeText = "Musica",
                accent = IrisViolet,
                isPlaying = true,
                progress = 46f / track.durationSec.toFloat(),
            )
        )
    }

    private fun updateMusicActivity(state: MusicPlaybackState, track: MusicTrack) {
        val current = _activities.value
        val existingIdx = current.indexOfFirst { it.id == "music_live" }
        if (existingIdx < 0) return
        val updated = current[existingIdx].copy(
            title = track.title,
            subtitle = track.artist,
            isPlaying = state.isPlaying,
            progress = (state.elapsedSec.toFloat() / track.durationSec.coerceAtLeast(1)).coerceIn(0f, 1f),
        )
        _activities.value = current.toMutableList().apply { set(existingIdx, updated) }
    }

    // ---- Dynamic Island Controls ----

    fun toggleIslandExpanded() {
        if (_activities.value.isEmpty()) {
            val b = hardware.battery.value
            pushIslandActivity(
                IslandActivity(
                    id = "battery_live",
                    type = IslandType.BATTERY,
                    title = if (b.isCharging) "In carica" else "Stato batteria",
                    subtitle = "${b.percent}% • ${hardware.networkLabel.value}",
                    badgeText = "${b.percent}%",
                    accent = if (b.isCharging) EmeraldMint else AuroraCyan,
                    batteryPercent = b.percent,
                    isCharging = b.isCharging,
                    progress = b.percent / 100f,
                ),
                autoExpand = true,
            )
        } else {
            _isIslandExpanded.value = !_isIslandExpanded.value
        }
    }

    fun collapseIsland() {
        _isIslandExpanded.value = false
    }

    fun cyclePrimaryActivity(forward: Boolean) {
        val list = _activities.value
        if (list.size <= 1) return
        _activities.value = if (forward) {
            list.drop(1) + list.first()
        } else {
            listOf(list.last()) + list.dropLast(1)
        }
    }

    fun promoteActivity(id: String) {
        val list = _activities.value
        val target = list.firstOrNull { it.id == id } ?: return
        _activities.value = listOf(target) + list.filterNot { it.id == id }
        _isIslandExpanded.value = true
    }

    fun dismissActivity(id: String) {
        val next = _activities.value.filterNot { it.id == id }
        _activities.value = next
        if (id == "music_live") {
            _musicState.value = _musicState.value.copy(isPlaying = false)
        }
        if (next.isEmpty()) _isIslandExpanded.value = false
    }

    fun toggleMusicPlayPause() {
        val next = _musicState.value.copy(isPlaying = !_musicState.value.isPlaying)
        _musicState.value = next
        val track = DEMO_TRACKS[next.trackIndex.mod(DEMO_TRACKS.size)]
        val exists = _activities.value.any { it.id == "music_live" }
        if (!exists) {
            pushIslandActivity(
                IslandActivity(
                    id = "music_live",
                    type = IslandType.MUSIC,
                    title = track.title,
                    subtitle = track.artist,
                    badgeText = "Musica",
                    accent = IrisViolet,
                    isPlaying = next.isPlaying,
                    progress = next.elapsedSec.toFloat() / track.durationSec.coerceAtLeast(1),
                ),
                autoExpand = false,
            )
        } else {
            updateMusicActivity(next, track)
        }
    }

    fun skipTrack(delta: Int) {
        val nextIndex = (_musicState.value.trackIndex + delta).mod(DEMO_TRACKS.size)
        val next = MusicPlaybackState(trackIndex = nextIndex, isPlaying = true, elapsedSec = 0)
        _musicState.value = next
        val track = DEMO_TRACKS[nextIndex]
        val exists = _activities.value.any { it.id == "music_live" }
        if (!exists) {
            pushIslandActivity(
                IslandActivity(
                    id = "music_live",
                    type = IslandType.MUSIC,
                    title = track.title,
                    subtitle = track.artist,
                    badgeText = "Musica",
                    accent = IrisViolet,
                    isPlaying = true,
                    progress = 0f,
                ),
                autoExpand = false,
            )
        } else {
            updateMusicActivity(next, track)
        }
    }

    fun seekMusic(fraction: Float) {
        val track = DEMO_TRACKS[_musicState.value.trackIndex.mod(DEMO_TRACKS.size)]
        val sec = (fraction.coerceIn(0f, 1f) * track.durationSec).toInt()
        val next = _musicState.value.copy(elapsedSec = sec)
        _musicState.value = next
        updateMusicActivity(next, track)
    }

    fun startTimer(seconds: Int, autoExpand: Boolean = false) {
        pushIslandActivity(
            IslandActivity(
                id = "timer_live",
                type = IslandType.TIMER,
                title = "Timer",
                subtitle = "In corso",
                badgeText = "Timer",
                accent = SolarAmber,
                isPlaying = true,
                remainingSec = seconds,
                totalSec = seconds,
                progress = 0f,
            ),
            autoExpand = autoExpand,
        )
        showFeedback("Timer avviato nella Dynamic Island")
    }

    fun toggleTimerPause() {
        _activities.value = _activities.value.map { item ->
            if (item.id == "timer_live") {
                val running = !item.isPlaying
                item.copy(
                    isPlaying = running,
                    subtitle = if (running) "In corso" else "In pausa",
                )
            } else {
                item
            }
        }
    }

    fun addMinuteToTimer() {
        _activities.value = _activities.value.map { item ->
            if (item.id == "timer_live") {
                val newRem = item.remainingSec + 60
                val newTotal = maxOf(item.totalSec, newRem)
                item.copy(
                    remainingSec = newRem,
                    totalSec = newTotal,
                    isPlaying = true,
                    subtitle = "In corso",
                    accent = SolarAmber,
                )
            } else {
                item
            }
        }
    }

    fun triggerLivePreview(type: IslandType) {
        _isControlCenterOpen.value = false
        when (type) {
            IslandType.MESSAGE -> pushIslandActivity(
                IslandActivity(
                    id = "msg_${UUID.randomUUID()}",
                    type = IslandType.MESSAGE,
                    title = "Giulia Conti",
                    subtitle = "Sei libero per un caffè alle 17:30 in centro?",
                    badgeText = "Messaggi",
                    accent = EmeraldMint,
                    supportsReply = true,
                ),
                autoExpand = true,
            )
            IslandType.INCOMING_CALL -> pushIslandActivity(
                IslandActivity(
                    id = "call_live",
                    type = IslandType.INCOMING_CALL,
                    title = "Lorenzo Ferri",
                    subtitle = "Chiamata vocale in arrivo",
                    badgeText = "Telefono",
                    accent = EmeraldMint,
                ),
                autoExpand = true,
            )
            IslandType.DELIVERY -> pushIslandActivity(
                IslandActivity(
                    id = "delivery_live",
                    type = IslandType.DELIVERY,
                    title = "Consegna in arrivo",
                    subtitle = "Arrivo stimato: 9 min",
                    badgeText = "Live",
                    accent = AuroraCyan,
                    progress = 0.28f,
                ),
                autoExpand = true,
            )
            IslandType.TIMER -> startTimer(seconds = 300, autoExpand = true)
            IslandType.BATTERY -> {
                val b = hardware.battery.value
                pushIslandActivity(
                    IslandActivity(
                        id = "battery_live",
                        type = IslandType.BATTERY,
                        title = if (b.isCharging) "Ricarica rapida attiva" else "Livello batteria",
                        subtitle = "${b.percent}% rimanente • Modalità bilanciata",
                        badgeText = "${b.percent}%",
                        accent = if (b.isCharging) EmeraldMint else SolarAmber,
                        batteryPercent = b.percent,
                        isCharging = b.isCharging,
                        progress = b.percent / 100f,
                    ),
                    autoExpand = true,
                )
            }
            IslandType.MUSIC -> {
                val track = DEMO_TRACKS[_musicState.value.trackIndex.mod(DEMO_TRACKS.size)]
                _musicState.value = _musicState.value.copy(isPlaying = true)
                pushIslandActivity(
                    IslandActivity(
                        id = "music_live",
                        type = IslandType.MUSIC,
                        title = track.title,
                        subtitle = track.artist,
                        badgeText = "Musica",
                        accent = IrisViolet,
                        isPlaying = true,
                        progress = _musicState.value.elapsedSec.toFloat() / track.durationSec.coerceAtLeast(1),
                    ),
                    autoExpand = true,
                )
            }
            else -> {}
        }
    }

    fun replyToMessage(activityId: String, replyText: String) {
        if (replyText.isBlank()) return
        dismissActivity(activityId)
        showFeedback("Risposta inviata: \"$replyText\"")
    }

    fun answerCall(activityId: String) {
        _activities.value = _activities.value.map {
            if (it.id == activityId) {
                it.copy(
                    type = IslandType.ACTIVE_CALL,
                    subtitle = "Chiamata attiva",
                    callDurationSec = 0,
                    accent = EmeraldMint,
                )
            } else {
                it
            }
        }
    }

    fun openIslandActivity(activity: IslandActivity) {
        try {
            if (activity.contentIntent != null) {
                activity.contentIntent.send()
                _isIslandExpanded.value = false
                return
            }
            val pkg = activity.packageName
            if (pkg != null && appsRepo.launchByPackage(pkg)) {
                _isIslandExpanded.value = false
                return
            }
        } catch (_: Exception) {
            // Fall through to feedback
        }
        dismissActivity(activity.id)
        showFeedback("Notifica aperta: ${activity.title}")
    }

    private fun pushIslandActivity(activity: IslandActivity, autoExpand: Boolean) {
        val current = _activities.value.filterNot { it.id == activity.id }
        _activities.value = listOf(activity) + current.take(4)
        if (autoExpand) _isIslandExpanded.value = true
    }

    // ---- Apps & Launch ----

    fun launchApp(app: AppEntry) {
        _isSpotlightOpen.value = false
        val launched = appsRepo.launchApp(app)
        if (!launched) {
            showFeedback("Impossibile aprire ${app.label}")
        }
    }

    // ---- Google Section Actions (Pixel / Motorola style) ----

    fun openGoogleSearch(query: String) {
        val ctx = getApplication<Application>()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            if (appsRepo.launchByPackage("com.google.android.googlequicksearchbox")) return
            openWebUrl("https://www.google.com", "Google")
            return
        }
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_WEB_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, trimmed)
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
        } catch (_: Exception) {
            val encoded = android.net.Uri.encode(trimmed)
            openWebUrl("https://www.google.com/search?q=$encoded", "Ricerca Google")
        }
    }

    fun openGoogleVoiceSearch() {
        val ctx = getApplication<Application>()
        try {
            val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH).apply {
                putExtra(
                    android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    android.speech.RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH,
                )
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
        } catch (_: Exception) {
            if (!appsRepo.launchByPackage("com.google.android.googlequicksearchbox")) {
                showFeedback("Ricerca vocale non disponibile")
            }
        }
    }

    fun openGoogleLens() {
        if (appsRepo.launchByPackage("com.google.ar.lens")) return
        val ctx = getApplication<Application>()
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("google://lens")).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
        } catch (_: Exception) {
            openWebUrl("https://lens.google.com", "Google Lens")
        }
    }

    fun openGoogleDiscover() {
        if (appsRepo.launchByPackage("com.google.android.googlequicksearchbox")) return
        openWebUrl("https://www.google.com", "Google Discover")
    }

    fun openGoogleService(packageName: String?, fallbackUrl: String, label: String) {
        if (packageName != null && appsRepo.launchByPackage(packageName)) return
        openWebUrl(fallbackUrl, label)
    }

    fun openAiPrompt(baseUrl: String, queryParam: String, prompt: String, label: String) {
        val trimmed = prompt.trim()
        val url = if (trimmed.isEmpty()) {
            baseUrl
        } else {
            val sep = if (baseUrl.contains("?")) "&" else "?"
            "$baseUrl$sep$queryParam=${android.net.Uri.encode(trimmed)}"
        }
        openWebUrl(url, label)
    }

    fun openNewsSearch(query: String) {
        val trimmed = query.trim()
        val url = if (trimmed.isEmpty()) {
            "https://news.google.com/?hl=it&gl=IT"
        } else {
            "https://news.google.com/search?q=${android.net.Uri.encode(trimmed)}&hl=it&gl=IT"
        }
        openWebUrl(url, "Google News")
    }

    private fun openWebUrl(url: String, label: String) {
        val ctx = getApplication<Application>()
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
        } catch (_: Exception) {
            showFeedback("Impossibile aprire $label")
        }
    }

    // ---- Hardware Actions ----

    fun toggleTorch() {
        val hw = hardware.toggleTorch()
        val nowOn = hardware.torchOn.value
        if (!hw) {
            showFeedback(if (nowOn) "Torcia attivata (nessun flash fisico)" else "Torcia disattivata")
        }
    }

    fun setVolume(fraction: Float) {
        hardware.setVolume(fraction)
    }

    fun openNotificationAccessSettings() {
        IsolaNotificationListener.openAccessSettings(getApplication())
    }

    fun requestDefaultLauncher() {
        hardware.requestDefaultLauncher()
    }

    // ---- Overlays ----

    fun setEditMode(enabled: Boolean) {
        _isEditMode.value = enabled
        if (enabled) {
            _isSpotlightOpen.value = false
            _isControlCenterOpen.value = false
            _isSettingsOpen.value = false
        }
    }

    fun setSpotlightOpen(open: Boolean) {
        _isSpotlightOpen.value = open
        if (open) {
            _isControlCenterOpen.value = false
            _isIslandExpanded.value = false
        }
    }

    fun setControlCenterOpen(open: Boolean) {
        _isControlCenterOpen.value = open
        if (open) {
            hardware.refreshTelemetry()
            _isSpotlightOpen.value = false
            _isIslandExpanded.value = false
        }
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
        if (open) {
            _isControlCenterOpen.value = false
            _isSpotlightOpen.value = false
            _isAppDrawerOpen.value = false
            _isEditMode.value = false
        }
    }

    fun setAppDrawerOpen(open: Boolean) {
        _isAppDrawerOpen.value = open
        if (open) {
            _isControlCenterOpen.value = false
            _isSpotlightOpen.value = false
            _isSettingsOpen.value = false
            _isIslandExpanded.value = false
            _isEditMode.value = false
        }
    }

    fun openWidgetPicker(target: WidgetBoardTarget?) {
        _widgetPickerTarget.value = target
    }

    fun openDockSlotEditor(slot: Int?) {
        _editingDockSlot.value = slot
    }

    // ---- Persistence Updates ----

    fun setWallpaper(preset: WallpaperPreset, customUri: String = "") {
        viewModelScope.launch { prefsRepo.setWallpaper(preset, customUri) }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch { prefsRepo.setGridColumns(columns) }
    }

    fun setShowLabels(show: Boolean) {
        viewModelScope.launch { prefsRepo.setShowLabels(show) }
    }

    fun setIconCornerPercent(percent: Int) {
        viewModelScope.launch { prefsRepo.setIconCornerPercent(percent) }
    }

    fun setEdgeSafeMarginDp(marginDp: Int) {
        viewModelScope.launch { prefsRepo.setEdgeSafeMarginDp(marginDp) }
    }

    fun pinAppToDock(app: AppEntry) {
        viewModelScope.launch {
            val current = _prefs.value.dockPackages.toMutableList()
            if (app.packageName in current) {
                showFeedback("${app.label} è già nel Dock")
                return@launch
            }
            if (current.size >= 4) current.removeAt(current.lastIndex)
            current.add(app.packageName)
            prefsRepo.setDockPackages(current.take(4))
            showFeedback("${app.label} fissata nel Dock")
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkTheme(dark) }
    }

    fun setIslandAlwaysVisible(always: Boolean) {
        viewModelScope.launch { prefsRepo.setIslandAlwaysVisible(always) }
    }

    fun setIslandAutoExpand(autoExpand: Boolean) {
        viewModelScope.launch { prefsRepo.setIslandAutoExpand(autoExpand) }
    }

    fun setIslandHaptics(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setIslandHaptics(enabled) }
    }

    fun setDockHeightDp(heightDp: Int) {
        viewModelScope.launch { prefsRepo.setDockHeightDp(heightDp) }
    }

    fun setDockBottomOffsetDp(offsetDp: Int) {
        viewModelScope.launch { prefsRepo.setDockBottomOffsetDp(offsetDp) }
    }

    fun toggleThematicPage(page: ThematicPage, enabled: Boolean) {
        val next = _prefs.value.enabledThematicPages.toMutableSet()
        if (enabled) next.add(page) else next.remove(page)
        _prefs.value = _prefs.value.copy(enabledThematicPages = next)
        viewModelScope.launch { prefsRepo.setEnabledThematicPages(next) }
    }

    fun swapHomeApps(orderedKeys: List<String>, fromPkg: String, toPkg: String) {
        if (fromPkg == toPkg) return
        val mutable = orderedKeys.toMutableList()
        val fromIdx = mutable.indexOf(fromPkg)
        val toIdx = mutable.indexOf(toPkg)
        if (fromIdx < 0 || toIdx < 0) return
        val item = mutable.removeAt(fromIdx)
        mutable.add(toIdx, item)
        _prefs.value = _prefs.value.copy(homeAppOrder = mutable)
        viewModelScope.launch { prefsRepo.setHomeAppOrder(mutable) }
    }

    fun swapDockSlots(fromSlot: Int, toSlot: Int) {
        val current = _prefs.value.dockPackages.toMutableList()
        if (fromSlot == toSlot || fromSlot !in current.indices || toSlot !in current.indices) return
        val item = current.removeAt(fromSlot)
        current.add(toSlot, item)
        _prefs.value = _prefs.value.copy(dockPackages = current)
        viewModelScope.launch { prefsRepo.setDockPackages(current) }
    }

    fun assignDockSlot(slotIndex: Int, packageName: String) {
        viewModelScope.launch {
            val current = _prefs.value.dockPackages.toMutableList()
            while (current.size <= slotIndex) current.add("")
            current[slotIndex] = packageName
            prefsRepo.setDockPackages(current.filter { it.isNotBlank() }.distinct().take(4))
            _editingDockSlot.value = null
            showFeedback("Dock aggiornato")
        }
    }

    fun addWidget(target: WidgetBoardTarget, kind: WidgetKind, size: WidgetSize = WidgetSize.COMPACT) {
        viewModelScope.launch {
            val newItem = WidgetItem(
                id = "${target.name.lowercase()}_${kind.name.lowercase()}_${UUID.randomUUID().toString().take(5)}",
                kind = kind,
                size = size,
            )
            when (target) {
                WidgetBoardTarget.HOME -> prefsRepo.setHomeWidgets(_prefs.value.homeWidgets + newItem)
                WidgetBoardTarget.HUB -> prefsRepo.setHubWidgets(_prefs.value.hubWidgets + newItem)
            }
            _widgetPickerTarget.value = null
            showFeedback("Widget aggiunto")
        }
    }

    fun removeWidget(target: WidgetBoardTarget, widgetId: String) {
        viewModelScope.launch {
            when (target) {
                WidgetBoardTarget.HOME -> prefsRepo.setHomeWidgets(_prefs.value.homeWidgets.filterNot { it.id == widgetId })
                WidgetBoardTarget.HUB -> prefsRepo.setHubWidgets(_prefs.value.hubWidgets.filterNot { it.id == widgetId })
            }
        }
    }

    fun cycleWidgetSize(target: WidgetBoardTarget, widgetId: String) {
        viewModelScope.launch {
            val mapper: (List<WidgetItem>) -> List<WidgetItem> = { list ->
                list.map { if (it.id == widgetId) it.copy(size = it.size.next()) else it }
            }
            when (target) {
                WidgetBoardTarget.HOME -> prefsRepo.setHomeWidgets(mapper(_prefs.value.homeWidgets))
                WidgetBoardTarget.HUB -> prefsRepo.setHubWidgets(mapper(_prefs.value.hubWidgets))
            }
        }
    }

    fun moveWidget(target: WidgetBoardTarget, widgetId: String, delta: Int) {
        viewModelScope.launch {
            val list = when (target) {
                WidgetBoardTarget.HOME -> _prefs.value.homeWidgets.toMutableList()
                WidgetBoardTarget.HUB -> _prefs.value.hubWidgets.toMutableList()
            }
            val idx = list.indexOfFirst { it.id == widgetId }
            val nextIdx = idx + delta
            if (idx !in list.indices || nextIdx !in list.indices) return@launch
            val item = list.removeAt(idx)
            list.add(nextIdx, item)
            when (target) {
                WidgetBoardTarget.HOME -> prefsRepo.setHomeWidgets(list)
                WidgetBoardTarget.HUB -> prefsRepo.setHubWidgets(list)
            }
        }
    }

    fun addReminder(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val item = ReminderItem(id = "rem_${UUID.randomUUID().toString().take(6)}", text = clean, isDone = false)
            prefsRepo.setReminders(listOf(item) + _prefs.value.reminders)
        }
    }

    fun toggleReminder(id: String) {
        viewModelScope.launch {
            prefsRepo.setReminders(_prefs.value.reminders.map {
                if (it.id == id) it.copy(isDone = !it.isDone) else it
            })
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            prefsRepo.setReminders(_prefs.value.reminders.filterNot { it.id == id })
        }
    }

    fun showFeedback(message: String) {
        _feedbackBanner.value = message
        viewModelScope.launch {
            delay(2_600L)
            if (_feedbackBanner.value == message) _feedbackBanner.value = null
        }
    }

    fun dismissFeedback() {
        _feedbackBanner.value = null
    }

    private data class BaseBundle(
        val loading: Boolean,
        val apps: List<AppEntry>,
        val prefs: LauncherPrefs,
        val battery: BatteryTelemetry,
        val torch: Boolean,
    )

    private data class StatusBundle(
        val network: String,
        val volume: Float,
        val notifAccess: Boolean,
        val isDefaultLauncher: Boolean,
        val editingDockSlot: Int?,
    )

    private data class IslandBundle(
        val activities: List<IslandActivity>,
        val expanded: Boolean,
        val music: MusicPlaybackState,
        val feedback: String?,
    )

    private data class OverlayBundle(
        val editMode: Boolean,
        val spotlight: Boolean,
        val controlCenter: Boolean,
        val settings: Boolean,
        val appDrawer: Boolean,
    )
}
