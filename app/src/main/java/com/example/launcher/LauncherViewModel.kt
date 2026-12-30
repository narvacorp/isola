package com.example.launcher

import com.example.R

import com.example.launcher.live.skyFor
import com.example.launcher.live.careDue
import com.example.launcher.live.alarmSoon
import com.example.launcher.live.IslandMood
import com.example.launcher.live.FocusSession
import kotlinx.coroutines.flow.map
import com.example.launcher.apps.QuickAction
import android.app.Application
import android.content.Intent
import android.graphics.Rect
import android.provider.AlarmClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.launcher.LiveNotification.Kind
import com.example.launcher.apps.AppShortcut
import com.example.launcher.apps.AppShortcuts
import com.example.launcher.apps.AppUsage
import com.example.launcher.apps.DOCK_SLOTS
import com.example.launcher.apps.DefaultDock
import com.example.launcher.apps.HOME_ROWS
import com.example.launcher.apps.PhoneUsage
import com.example.launcher.apps.assignDockKey
import com.example.launcher.apps.migrateKeys
import com.example.launcher.live.City
import com.example.launcher.live.MediaSessionController
import com.example.launcher.live.NowPlaying
import com.example.launcher.live.Weather
import com.example.launcher.live.NewsRepository
import com.example.launcher.live.NewsState
import com.example.launcher.live.NewsTopic
import com.example.launcher.live.WeatherRepository
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.SolarAmber
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class WidgetBoardTarget { HOME, HUB }

/** Menu della pressione lunga su un'app. */
data class AppMenuState(
    val app: AppEntry,
    val shortcuts: List<AppShortcut> = emptyList(),
    val onHome: Boolean,
    val inFolder: Boolean = false,
    val inDock: Boolean,
    val canUninstall: Boolean,
)

data class CitySearchState(
    val loading: Boolean = false,
    val results: List<City> = emptyList(),
    val message: String? = null,
)

data class LauncherUiState(
    val isLoadingApps: Boolean = true,
    val apps: List<AppEntry> = emptyList(),
    val usageRanking: List<String> = emptyList(),
    val badges: Map<String, Int> = emptyMap(),
    val prefs: LauncherPrefs = LauncherPrefs(),
    val prefsLoaded: Boolean = false,
    val battery: BatteryTelemetry = BatteryTelemetry(),
    val torchOn: Boolean = false,
    val networkLabel: String = "",
    val volumeFraction: Float = 0f,
    val notifAccessGranted: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val activities: List<IslandActivity> = emptyList(),
    val isIslandExpanded: Boolean = false,
    val nowPlaying: NowPlaying? = null,
    val weather: Weather? = null,
    val isEditMode: Boolean = false,
    val isControlCenterOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isAppDrawerOpen: Boolean = false,
    /** Raccolta con cui aprire il cassetto; null = tutte le app. */
    val drawerCategory: AppCategory? = null,
    val widgetPickerTarget: WidgetBoardTarget? = null,
    val editingDockSlot: Int? = null,
    val appMenu: AppMenuState? = null,
    val citySearch: CitySearchState? = null,
    val feedbackBanner: String? = null,
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val appsRepo = InstalledAppsRepository(application)
    private val usage = AppUsage(application)
    private val applicationContext = application
    private val shortcuts = AppShortcuts(application)
    private val prefsRepo = LauncherPreferencesRepository(application, ::showFeedback)
    private val hardware = DeviceHardwareController(application)
    private val media = MediaSessionController(application)
    private val weatherRepo = WeatherRepository(application)
    private val newsRepo = NewsRepository(application)
    private val wallpapers = WallpaperStore(application)
    private val _news = MutableStateFlow(NewsState())
    val news: StateFlow<NewsState> = _news.asStateFlow()
    private var newsJob: Job? = null

    private val _prefs = MutableStateFlow(LauncherPrefs())
    private val _prefsLoaded = MutableStateFlow(false)
    private val _weather = MutableStateFlow<Weather?>(null)
    private val _notifAccessGranted = MutableStateFlow(IsolaNotificationListener.isAccessEnabled(application))
    private val phoneUsage = PhoneUsage(application)
    private val phoneRanking = MutableStateFlow<List<String>>(emptyList())
    private val _usageAccessGranted = MutableStateFlow(phoneUsage.isGranted())
    private val _isDefaultLauncher = MutableStateFlow(hardware.isDefaultLauncher())

    private val _isIslandExpanded = MutableStateFlow(false)
    private val _isEditMode = MutableStateFlow(false)
    private val _isControlCenterOpen = MutableStateFlow(false)
    private val _isSettingsOpen = MutableStateFlow(false)
    private val _isAppDrawerOpen = MutableStateFlow(false)
    private val _drawerCategory = MutableStateFlow<AppCategory?>(null)
    private val _widgetPickerTarget = MutableStateFlow<WidgetBoardTarget?>(null)
    private val _editingDockSlot = MutableStateFlow<Int?>(null)
    private val _appMenu = MutableStateFlow<AppMenuState?>(null)
    private val _citySearch = MutableStateFlow<CitySearchState?>(null)
    private val _feedbackBanner = MutableStateFlow<String?>(null)

    /** Avvisi appena arrivati: restano nella Island pochi secondi, poi parlano solo i badge. */
    private val _fresh = MutableStateFlow<Set<String>>(emptySet())
    private val _dismissed = MutableStateFlow<Set<String>>(emptySet())
    private val _promoted = MutableStateFlow<String?>(null)
    private val _batteryFlash = MutableStateFlow<IslandActivity?>(null)
    private val seeded = MutableStateFlow(false)
    private var batteryJob: Job? = null
    private var menuJob: Job? = null
    private var cityJob: Job? = null
    private var weatherJob: Job? = null

    private val activitiesFlow = combine(
        combine(LiveNotifications.items, _fresh, _prefs.map { it.islandMask to it.islandModes }.distinctUntilChanged(), ::Triple),
        media.nowPlaying,
        _batteryFlash,
        _dismissed,
        _promoted,
    ) { (items, fresh, choices), playing, battery, dismissed, promoted ->
        val (mask, modes) = choices
        buildIslandActivities(items.filter { modeFor(it, modes) != IslandMode.OFF }, fresh, playing, battery, dismissed, promoted, mask)
    }.distinctUntilChanged().onEach { activities ->
        if (activities.isEmpty()) _isIslandExpanded.value = false
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val sortedApps = combine(appsRepo.apps, _prefs.map { it.categories }.distinctUntilChanged(), CategoryChoices::apply)

    private val content = combine(
        combine(appsRepo.loading, sortedApps, combine(phoneRanking, usage.ranking) { phone, own -> (phone + own).distinct() }, LiveNotifications.counts, combine(_prefs, _prefsLoaded, ::Pair)) {
                loading, apps, ranking, badges, (prefs, loaded) ->
            LauncherUiState(
                isLoadingApps = loading && apps.isEmpty(), apps = apps, usageRanking = ranking,
                badges = badges, prefs = if (loaded) _prefs.value else prefs, prefsLoaded = loaded,
            )
        },
        combine(hardware.battery, hardware.torchOn, hardware.networkLabel, hardware.volumeFraction, _weather) {
                battery, torch, network, volume, weather ->
            LauncherUiState(
                battery = battery, torchOn = torch, networkLabel = network,
                volumeFraction = volume, weather = weather,
            )
        },
        combine(activitiesFlow, _isIslandExpanded, media.nowPlaying,
            combine(_notifAccessGranted, _usageAccessGranted, ::Pair), _isDefaultLauncher) {
                activities, expanded, playing, (access, usageAccess), default ->
            LauncherUiState(
                activities = activities, isIslandExpanded = expanded && activities.isNotEmpty(),
                nowPlaying = playing, notifAccessGranted = access, usageAccessGranted = usageAccess,
                isDefaultLauncher = default,
            )
        },
    ) { base, device, live ->
        base.copy(
            battery = device.battery, torchOn = device.torchOn, networkLabel = device.networkLabel,
            volumeFraction = device.volumeFraction, weather = device.weather,
            activities = live.activities, isIslandExpanded = live.isIslandExpanded, nowPlaying = live.nowPlaying,
            notifAccessGranted = live.notifAccessGranted, usageAccessGranted = live.usageAccessGranted,
            isDefaultLauncher = live.isDefaultLauncher,
        )
    }

    private val panels = combine(
        combine(_isEditMode, _isControlCenterOpen, _isSettingsOpen,
            combine(_isAppDrawerOpen, _drawerCategory, ::Pair), _feedbackBanner) {
                edit, control, settings, (drawer, category), banner ->
            LauncherUiState(
                isEditMode = edit, isControlCenterOpen = control, isSettingsOpen = settings,
                isAppDrawerOpen = drawer, drawerCategory = category, feedbackBanner = banner,
            )
        },
        _widgetPickerTarget, _editingDockSlot, _appMenu, _citySearch,
    ) { base, picker, slot, menu, city ->
        base.copy(widgetPickerTarget = picker, editingDockSlot = slot, appMenu = menu, citySearch = city)
    }

    val uiState: StateFlow<LauncherUiState> = combine(content, panels) { c, p ->
        c.copy(
            isEditMode = p.isEditMode, isControlCenterOpen = p.isControlCenterOpen,
            isSettingsOpen = p.isSettingsOpen, isAppDrawerOpen = p.isAppDrawerOpen, drawerCategory = p.drawerCategory,
            feedbackBanner = p.feedbackBanner, widgetPickerTarget = p.widgetPickerTarget,
            editingDockSlot = p.editingDockSlot, appMenu = p.appMenu, citySearch = p.citySearch,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LauncherUiState())

    init {
        appsRepo.start()
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect {
                val cityChanged = it.weatherCity != _prefs.value.weatherCity
                _prefs.value = it
                _prefsLoaded.value = true
                if (cityChanged) refreshWeather()
            }
        }
        viewModelScope.launch {
            _prefsLoaded.first { it }
            prepareSetup()
            seedLayout()
        }
        viewModelScope.launch { observeArrivals() }
        viewModelScope.launch { observeCharging() }
    }

    /** La home diventa visibile: solo da qui in poi si ascoltano sensori e sessioni. */
    private var visible = false

    fun onStart() {
        visible = true
        refreshIslandMood()
        hardware.register()
        media.start()
        _notifAccessGranted.value = IsolaNotificationListener.isAccessEnabled(getApplication())
        _isDefaultLauncher.value = hardware.isDefaultLauncher()
        val usageGranted = phoneUsage.isGranted()
        val justGranted = usageGranted && !_usageAccessGranted.value
        _usageAccessGranted.value = usageGranted
        refreshHealth()
        refreshHomeApps(force = justGranted, fromScratch = justGranted)
        refreshWeather()
    }

    fun onStop() {
        visible = false
        _fresh.value = emptySet()
        hardware.unregister()
        media.stop()
        _isIslandExpanded.value = false
    }

    override fun onCleared() {
        hardware.unregister()
        media.stop()
        appsRepo.stop()
    }

    /** Tasto Home: chiude tutto. La pagina iniziale la ripristina l'interfaccia. */
    fun onHomePressed() {
        _isIslandExpanded.value = false
        _isEditMode.value = false
        _isControlCenterOpen.value = false
        _isSettingsOpen.value = false
        _isAppDrawerOpen.value = false
        _widgetPickerTarget.value = null
        _editingDockSlot.value = null
        closeAppMenu()
        closeCitySearch()
    }

    /** Prima configurazione e conversione delle vecchie chiavi (solo pacchetto) in chiavi univoche. */
    private suspend fun seedLayout() {
        _prefsLoaded.first { it }
        // Con un elenco ancora parziale la barra verrebbe riempita con app a caso.
        appsRepo.loading.first { !it }
        val apps = appsRepo.apps.first { it.isNotEmpty() }
        while (!seeded.value) {
            val prefs = _prefs.value
            val dock = prefs.dockPackages
            val dockKeys = if (dock == null) {
                withContext(Dispatchers.IO) { DefaultDock(getApplication()).resolveDefaultDock(apps) }
            } else migrateKeys(dock, apps)
            if (dockKeys != dock && !prefsRepo.setDockPackages(dockKeys)) {
                delay(5_000L)
                continue
            }
            val home = prefs.homeApps
            if (home != null) {
                val keys = migrateKeys(home, apps)
                if (keys != home && !prefsRepo.setHomeApps(keys)) {
                    delay(5_000L)
                    continue
                }
            }
            seeded.value = true
        }
    }

    private var homeJob: Job? = null
    private var homeRefreshedAt = 0L

    /** Al massimo ogni 12 ore, salvo cambi espliciti: la memoria visiva conta piu della classifica del momento. */
    private fun refreshHomeApps(force: Boolean = false, fromScratch: Boolean = false) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && homeRefreshedAt != 0L && now - homeRefreshedAt < 12 * 60 * 60 * 1000L) return
        homeJob?.cancel()
        homeJob = viewModelScope.launch {
            seeded.first { it }
            appsRepo.loading.first { !it }
            val previousHome = _prefs.value.homeApps
            val apps = appsRepo.apps.value
            val byPhone = withContext(Dispatchers.IO) { phoneUsage.ranking(apps) }
            phoneRanking.value = byPhone
            val fallback = usage.ranking.value + COMMON_APPS.mapNotNull { pkg ->
                apps.firstOrNull { it.packageName == pkg && !it.isWorkProfile }?.uniqueKey
            }
            if (prefsRepo.refreshHomeApps(
                ranking = byPhone + fallback,
                available = apps.mapTo(mutableSetOf()) { it.uniqueKey },
                fromScratch = fromScratch,
                previousHome = previousHome,
            )) homeRefreshedAt = now
        }
    }

    fun setHomeAuto(enabled: Boolean) {
        viewModelScope.launch {
            if (prefsRepo.setHomeAuto(enabled) && enabled) refreshHomeApps(force = true)
        }
    }

    fun openUsageAccessSettings() {
        val action = android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS
        // Dove si puo, dritti alla riga di Isola: niente elenchi in cui perdersi.
        val direct = Intent(action, android.net.Uri.fromParts("package", getApplication<Application>().packageName, null))
        if (!startSystem(direct)) openSystemScreen(action)
    }

    private suspend fun observeArrivals() {
        var known: Set<String>? = null
        combine(LiveNotifications.connected, LiveNotifications.items, ::Pair).collect { (connected, items) ->
            if (!connected) {
                known = null
                _fresh.value = emptySet()
                return@collect
            }
            // Le app riusano gli stessi identificativi: finito un timer, il prossimo deve ricomparire.
            _dismissed.update { stillDismissed(it, items) }
            val signatures = items.associateBy { "${it.key}\u0000${it.title}\u0000${it.text}" }
            val before = known
            known = signatures.keys
            if (before == null) return@collect
            for ((signature, item) in signatures) {
                if (signature in before) continue
                if (item.kind.returnsWhenUpdated) _dismissed.update { it - item.key }
                if (item.kind != Kind.MESSAGE && item.kind != Kind.ALERT && item.kind != Kind.CALL_INCOMING) continue
                // A home nascosta parlano gia le notifiche: qui non si avvia nulla.
                if (!visible) continue
                val mode = modeFor(item, _prefs.value.islandModes)
                if (mode == IslandMode.OFF) continue
                if (item.kind == Kind.CALL_INCOMING && item.banner) {
                    // Il banner di una chiamata resta finche squilla e ha gia i pulsanti: la Island rimane una pillola.
                    collapseIsland()
                    continue
                }
                viewModelScope.launch {
                    // Il banner di Android copre la Island e ha gia testo e risposta: prima lui, poi lei, compatta.
                    if (item.banner) {
                        delay(BANNER_MS)
                        if (!visible || LiveNotifications.items.value.none { it.key == item.key }) return@launch
                    } else if (_prefs.value.islandAutoExpand && mode == IslandMode.NORMAL && item.kind != Kind.ALERT && !_isIslandExpanded.value) {
                        if (item.kind == Kind.MESSAGE && _prefs.value.islandLively) {
                            // Prima gli occhi, poi la scheda; se nel frattempo e sparita non si apre nulla.
                            _fresh.update { it + item.key }
                            delay(EYES_MS)
                            if (!visible || LiveNotifications.items.value.none { it.key == item.key }) {
                                _fresh.update { it - item.key }
                                return@launch
                            }
                        }
                        _isIslandExpanded.value = true
                        openedFor = item.key.takeIf { item.kind != Kind.CALL_INCOMING }
                    }
                    // Una chiamata resta aperta finche squilla, anche se sotto c'era un messaggio.
                    if (item.kind == Kind.CALL_INCOMING) openedFor = null
                    _fresh.update { it + item.key }
                    delay(FRESH_MS)
                    // Aperta da sola e mai toccata: si richiude da sola.
                    if (openedFor == item.key) collapseIsland()
                    // Non sparire sotto le dita di chi sta leggendo o rispondendo.
                    _isIslandExpanded.first { !it }
                    _fresh.update { it - item.key }
                }
            }
        }
    }

    private suspend fun observeCharging() {
        var previous: Boolean? = null
        hardware.battery.collect { battery ->
            val changed = previous != null && previous != battery.isCharging
            previous = battery.isCharging
            if (changed) flashBattery(battery)
        }
    }

    private fun flashBattery(battery: BatteryTelemetry) {
        flash(IslandActivity(
            id = BATTERY_ID,
            type = IslandType.BATTERY,
            title = if (battery.isCharging) applicationContext.getString(R.string.battery_charging) else applicationContext.getString(R.string.battery_on_battery),
            subtitle = listOf(hardware.networkLabel.value).filter { it.isNotBlank() }.joinToString(),
            badgeText = battery.label(getApplication<Application>()),
            accent = if (battery.isCharging) EmeraldMint else if (battery.isLow) SolarAmber else AuroraCyan,
            batteryPercent = battery.percent,
            isCharging = battery.isCharging,
            progress = (battery.percent / 100f).takeIf { it >= 0f },
        ))
    }

    private fun flash(activity: IslandActivity) {
        _batteryFlash.value = activity
        batteryJob?.cancel()
        batteryJob = viewModelScope.launch {
            delay(FRESH_MS)
            _isIslandExpanded.first { !it }
            _batteryFlash.value = null
        }
    }

    // ---- Dynamic Island ----

    private val nextAlarm = MutableStateFlow<Long?>(null)

    val islandMood = combine(
        combine(_prefs, hardware.battery, ::Pair), LiveNotifications.quiet, FocusSession.endsAt, nextAlarm, _weather,
    ) { (prefs, battery), quiet, focus, alarm, weather ->
        val now = System.currentTimeMillis()
        IslandMood(
            lively = prefs.islandLively, quiet = quiet, focusEndsAt = focus,
            charge = (battery.percent / 100f).takeIf { battery.isCharging && it >= 0f },
            nextAlarmAt = alarmSoon(alarm, now), sky = skyFor(weather, now),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, IslandMood())

    private val careStore by lazy { getApplication<Application>().getSharedPreferences("isola_care", android.content.Context.MODE_PRIVATE) }

    /** A ogni ritorno alla home: qui si leggono le cose che cambiano di rado, senza processi in sottofondo. */
    private fun refreshIslandMood() {
        FocusSession.restore(getApplication())
        nextAlarm.value = runCatching {
            getApplication<Application>().getSystemService(android.app.AlarmManager::class.java).nextAlarmClock?.triggerTime
        }.getOrNull()
        val now = System.currentTimeMillis()
        val last = careStore.getLong("last", 0L)
        if (!_prefs.value.islandCare || _batteryFlash.value != null) return
        if (!careDue(last, now, java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))) return
        val water = !careStore.getBoolean("water", false)
        careStore.edit().putLong("last", now).putBoolean("water", water).apply()
        flash(IslandActivity(
            id = BATTERY_ID, type = IslandType.HINT, accent = AuroraCyan,
            title = if (water) applicationContext.getString(R.string.time_for_a_glass_of_water) else applicationContext.getString(R.string.relax_your_shoulders_and_sit_up_straight),
            subtitle = applicationContext.getString(R.string.reminder_every_two_hours_turn_it_off),
            isWaterReminder = water,
            badgeText = if (water) applicationContext.getString(R.string.water) else applicationContext.getString(R.string.posture),
        ))
    }

    fun toggleQuiet() {
        if (LiveNotifications.setQuiet(!LiveNotifications.quiet.value)) return
        showFeedback(applicationContext.getString(R.string.notification_access_required))
        openNotificationAccessSettings()
    }

    fun startFocus(minutes: Int) {
        showFeedback(if (FocusSession.start(getApplication(), minutes)) applicationContext.resources.getQuantityString(R.plurals.focus_for_minutes, minutes, minutes) else applicationContext.getString(R.string.notification_access_required))
    }

    fun stopFocus() = FocusSession.stop(getApplication())

    fun toggleIslandExpanded() {
        if (activitiesFlow.value.isEmpty()) {
            flashBattery(hardware.battery.value)
            _isIslandExpanded.value = true
        } else {
            _isIslandExpanded.value = !_isIslandExpanded.value
        }
    }

    /** La notifica che ha aperto la scheda, finche nessuno la tocca. */
    private var openedFor: String? = null

    fun onIslandTouched() {
        openedFor = null
    }

    fun collapseIsland() {
        openedFor = null
        _isIslandExpanded.value = false
    }

    fun cyclePrimaryActivity(forward: Boolean) {
        neighbour(uiState.value.activities, forward)?.let { _promoted.value = it }
    }

    fun promoteActivity(id: String) {
        if (activitiesFlow.value.none { it.id == id }) return
        _promoted.value = id
        _isIslandExpanded.value = true
    }

    fun dismissActivity(id: String) {
        if (uiState.value.activities.none { it.id == id }) return
        // La batteria si mostra a richiesta: chiuderla non deve nasconderla la volta dopo.
        if (id == BATTERY_ID) {
            _batteryFlash.value = null
            if (uiState.value.activities.size <= 1) _isIslandExpanded.value = false
            return
        }
        // Solo dalla Island: l'avviso originale resta nella tendina di Android.
        _dismissed.update { it + id }
        if (uiState.value.activities.size <= 1) _isIslandExpanded.value = false
    }

    fun toggleMusicPlayPause() {
        _dismissed.update { it - MUSIC_ID }
        if (!media.playPause()) showFeedback(applicationContext.getString(R.string.no_active_media_player))
    }

    fun skipTrack(delta: Int) {
        if (!(if (delta > 0) media.next() else media.previous())) showFeedback(applicationContext.getString(R.string.action_unavailable_in_this_app))
    }

    fun seekMusic(positionMs: Long) {
        media.seekTo(positionMs)
    }

    fun openPlayer() {
        val pkg = media.nowPlaying.value?.packageName
        if (!media.openApp() && (pkg == null || !appsRepo.launchByPackage(pkg))) showFeedback(applicationContext.getString(R.string.no_active_media_player))
        _isIslandExpanded.value = false
    }

    fun replyToMessage(recipient: ReplyRecipient, text: String) {
        val item = LiveNotifications.items.value.firstOrNull { it.key == recipient.key && it.replyRecipient == recipient }
        if (item == null) {
            showFeedback(applicationContext.getString(R.string.reply_not_sent_recipient_changed_or_is))
            return
        }
        if (LiveNotifications.reply(getApplication(), recipient, text)) {
            showFeedback(applicationContext.getString(R.string.reply_handed_to, item.appLabel))
            _isIslandExpanded.value = false
            _fresh.update { it - item.key }
        } else {
            showFeedback(applicationContext.getString(R.string.reply_not_sent_recipient_changed_or_is))
        }
    }

    fun answerCall(activityId: String) = callAction(activityId) { it.answerAction }

    fun endCall(activityId: String) = callAction(activityId) { it.declineAction ?: it.hangUpAction }

    private fun callAction(activityId: String, pick: (LiveNotification) -> android.app.PendingIntent?) {
        val activity = uiState.value.activities.firstOrNull { it.id == activityId } ?: return
        val action = activity.notification?.let(pick)
        if (action != null && LiveNotifications.send(getApplication(), action)) return
        openIslandActivity(activity)
    }

    fun runLiveAction(action: LiveAction) {
        if (!LiveNotifications.send(getApplication(), action.target)) showFeedback(applicationContext.getString(R.string.action_no_longer_available))
    }

    fun openIslandActivity(activity: IslandActivity) {
        _isIslandExpanded.value = false
        if (activity.type == IslandType.MUSIC) return openPlayer()
        if (LiveNotifications.send(getApplication(), activity.notification?.contentIntent)) return
        val pkg = activity.packageName ?: return
        val notification = activity.notification
        val opened = if (notification != null) {
            notification.user?.let { appsRepo.launchByPackage(pkg, it) } == true
        } else appsRepo.launchByPackage(pkg)
        if (!opened) showFeedback(applicationContext.getString(R.string.couldn_t_open, activity.badgeText))
    }

    /** Timer vero, affidato all'app Orologio: suona anche se la home viene chiusa. */
    fun startTimer(seconds: Int) {
        val started = startSystem(
            Intent(AlarmClock.ACTION_SET_TIMER)
                .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true),
        )
        showFeedback(if (started) applicationContext.getString(R.string.min_timer_sent_to_clock, seconds / 60) else applicationContext.getString(R.string.clock_app_unavailable))
    }

    fun openTimers() {
        if (!startSystem(Intent(AlarmClock.ACTION_SHOW_TIMERS))) showFeedback(applicationContext.getString(R.string.clock_app_unavailable))
    }

    fun openSystemScreen(action: String) {
        if (!startSystem(Intent(action))) showFeedback(applicationContext.getString(R.string.screen_unavailable_on_this_phone))
    }

    /** Apre la tendina di sistema: gesto standard dei launcher, senza API pubblica. */
    @Suppress("WrongConstant")
    fun openNotificationShade() {
        runCatching {
            val service = getApplication<Application>().getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(service)
        }.onFailure { showFeedback(applicationContext.getString(R.string.swipe_down_from_the_top_for_notifications)) }
    }

    private fun startSystem(intent: Intent): Boolean = runCatching {
        getApplication<Application>().startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    // ---- Meteo ----

    /** Chiamata solo quando la sezione notizie e sullo schermo: nessun aggiornamento in sottofondo. */
    fun showNews(topic: NewsTopic) = loadNews(topic, force = false)

    fun refreshNews() = loadNews(_news.value.topic, force = true)

    private fun loadNews(topic: NewsTopic, force: Boolean) {
        if (newsJob?.isActive == true && _news.value.topic == topic) return
        newsJob?.cancel()
        newsJob = viewModelScope.launch {
            val items = if (_news.value.topic == topic && _news.value.items.isNotEmpty()) _news.value.items else {
                _news.value = NewsState(topic, loading = true)
                newsRepo.cached(topic)
            }
            if (!force && items.isNotEmpty() && !newsRepo.isStale(topic)) {
                _news.value = NewsState(topic, items, updatedAt = newsRepo.updatedAt(topic))
                return@launch
            }
            _news.value = NewsState(topic, items, loading = true, updatedAt = newsRepo.updatedAt(topic))
            newsRepo.fetch(topic)
                .onSuccess { _news.value = NewsState(topic, it, updatedAt = newsRepo.updatedAt(topic)) }
                .onFailure { _news.value = NewsState(topic, items, failed = true, updatedAt = newsRepo.updatedAt(topic)) }
        }
    }

    private fun refreshWeather() {
        if (weatherJob?.isActive == true && _weather.value?.city == _prefs.value.weatherCity) return
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            _prefsLoaded.first { it }
            val city = _prefs.value.weatherCity
            if (city == null) {
                _weather.value = null
                return@launch
            }
            if (_weather.value?.city != city) {
                _weather.value = withContext(Dispatchers.IO) { weatherRepo.loadCached() }?.takeIf { it.city == city }
            }
            val shown = _weather.value
            if (shown == null || WeatherRepository.isStale(shown, System.currentTimeMillis())) {
                weatherRepo.fetch(city).onSuccess { _weather.value = it }
            }
        }
    }

    fun openCitySearch() {
        _isSettingsOpen.value = false
        _citySearch.value = CitySearchState()
    }

    fun closeCitySearch() {
        cityJob?.cancel()
        _citySearch.value = null
    }

    fun searchCity(query: String) {
        cityJob?.cancel()
        if (query.trim().length < 2) {
            _citySearch.value = CitySearchState()
            return
        }
        cityJob = viewModelScope.launch {
            delay(350L)
            _citySearch.value = CitySearchState(loading = true)
            _citySearch.value = weatherRepo.searchCity(query).fold(
                { CitySearchState(results = it, message = applicationContext.getString(R.string.no_locations_found).takeIf { _ -> it.isEmpty() }) },
                { CitySearchState(message = applicationContext.getString(R.string.search_failed_check_your_connection)) },
            )
        }
    }

    fun selectCity(city: City) {
        closeCitySearch()
        viewModelScope.launch { prefsRepo.setWeatherCity(city) }
    }

    // ---- App ----

    fun launchApp(app: AppEntry, bounds: Rect? = null) {
        if (!appsRepo.launchApp(app, bounds)) showFeedback(applicationContext.getString(R.string.couldn_t_open, app.label))
    }

    fun openAppMenu(app: AppEntry) {
        menuJob?.cancel()
        _appMenu.value = AppMenuState(
            app = app,
            onHome = _prefs.value.isOnHome(app.uniqueKey),
            inFolder = _prefs.value.homeFolders.any { app.uniqueKey in it.apps },
            inDock = app.uniqueKey in _prefs.value.dockPackages.orEmpty(),
            canUninstall = !appsRepo.isSystemApp(app),
        )
        menuJob = viewModelScope.launch {
            val list = shortcuts.shortcutsFor(app)
            _appMenu.update { if (it?.app?.uniqueKey == app.uniqueKey) it.copy(shortcuts = list) else it }
        }
    }

    fun closeAppMenu() {
        menuJob?.cancel()
        _appMenu.value = null
    }

    fun launchShortcut(shortcut: AppShortcut) {
        closeAppMenu()
        if (!shortcuts.start(shortcut, null)) showFeedback(applicationContext.getString(R.string.shortcut_unavailable))
    }

    fun openAppInfo(app: AppEntry) {
        closeAppMenu()
        if (!appsRepo.openAppInfo(app)) showFeedback(applicationContext.getString(R.string.app_info_unavailable))
    }

    fun uninstall(app: AppEntry) {
        closeAppMenu()
        if (!appsRepo.requestUninstall(app)) showFeedback(applicationContext.getString(R.string.can_t_be_uninstalled, app.label))
    }

    fun toggleHomeApp(app: AppEntry) {
        closeAppMenu()
        val key = app.uniqueKey
        val adding = !_prefs.value.isOnHome(key)
        val capacity = HOME_ROWS * _prefs.value.gridColumns
        viewModelScope.launch {
            if (!prefsRepo.setHomeChoice(key, adding)) return@launch
            if (!prefsRepo.editHome(byHand = false) { grid ->
                if (adding) grid.add(key, capacity) else grid.takeOut(key, toHome = false).let { it.copy(home = it.home - key) }
            }) return@launch
            refillHome()
            showFeedback(if (adding) applicationContext.getString(R.string.added_to_home, app.label) else applicationContext.getString(R.string.removed_from_home, app.label))
        }
    }

    private fun LauncherPrefs.isOnHome(key: String) = key in homeApps.orEmpty() || homeFolders.any { key in it.apps }

    private fun refillHome() {
        if (_prefs.value.homeAuto) refreshHomeApps(force = true)
    }

    fun mergeHomeApps(from: String, onto: String) {
        val categories = uiState.value.apps.filter { it.uniqueKey == from || it.uniqueKey == onto }.map { it.category }.distinct()
        val title = categories.singleOrNull()?.takeIf { it != AppCategory.OTHER }?.let { applicationContext.getString(it.labelRes) } ?: applicationContext.getString(R.string.folder)
        viewModelScope.launch { if (prefsRepo.editHome { it.merge(from, onto, title) }) refillHome() }
    }

    fun takeOutOfFolder(app: AppEntry) {
        closeAppMenu()
        viewModelScope.launch { if (prefsRepo.editHome { it.takeOut(app.uniqueKey, toHome = true) }) refillHome() }
    }

    fun dissolveFolder(id: String) {
        viewModelScope.launch { if (prefsRepo.editHome { it.dissolve(id) }) refillHome() }
    }

    fun renameFolder(id: String, title: String) {
        viewModelScope.launch { prefsRepo.editHome { it.rename(id, title) } }
    }

    fun toggleDockApp(app: AppEntry) {
        closeAppMenu()
        val key = app.uniqueKey
        val current = _prefs.value.dockPackages.orEmpty()
        if (key !in current && current.size >= DOCK_SLOTS) return showFeedback(applicationContext.getString(R.string.dock_full_remove_an_app_first))
        editDock { if (key in it) it - key else it + key }
    }

    fun moveHomeApp(fromKey: String, toKey: String) {
        viewModelScope.launch {
            prefsRepo.editHome { grid ->
                val from = grid.home.indexOf(fromKey)
                val to = grid.home.indexOf(toKey)
                if (from < 0 || to < 0) grid else grid.copy(home = grid.home.toMutableList().apply { add(to, removeAt(from)) })
            }
        }
    }

    fun swapDockSlots(fromSlot: Int, toSlot: Int) {
        viewModelScope.launch {
            prefsRepo.editDock { dock ->
                if (fromSlot !in dock.indices || toSlot !in dock.indices) dock
                else dock.toMutableList().apply { add(toSlot, removeAt(fromSlot)) }
            }
        }
    }

    fun assignDockSlot(slotIndex: Int, key: String) {
        _editingDockSlot.value = null
        editDock { assignDockKey(it, slotIndex, key) }
    }

    private fun editDock(change: (List<String>) -> List<String>) {
        viewModelScope.launch { if (prefsRepo.editDock(change)) refreshHomeApps(force = true) }
    }

    // ---- Google Section Actions (Pixel / Motorola style) ----

    fun openGoogleSearch(query: String) {
        val ctx = getApplication<Application>()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            if (appsRepo.launchByPackage("com.google.android.googlequicksearchbox")) return
            openWebUrl("https://www.google.com", applicationContext.getString(R.string.google))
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
            openWebUrl("https://www.google.com/search?q=$encoded", applicationContext.getString(R.string.google_search))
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
                showFeedback(applicationContext.getString(R.string.voice_search_unavailable))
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
            openWebUrl("https://lens.google.com", applicationContext.getString(R.string.google_lens))
        }
    }

    fun openGoogleDiscover() {
        if (appsRepo.launchByPackage("com.google.android.googlequicksearchbox")) return
        openWebUrl("https://www.google.com", applicationContext.getString(R.string.google_discover))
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
        val edition = com.example.launcher.live.NewsEdition.of(applicationContext)
        val url = if (trimmed.isEmpty()) {
            edition.homeUrl
        } else {
            "https://news.google.com/search?q=${android.net.Uri.encode(trimmed)}&${edition.query}"
        }
        openWebUrl(url, applicationContext.getString(R.string.google_news))
    }

    private fun openWebUrl(url: String, label: String) {
        val ctx = getApplication<Application>()
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
        } catch (_: Exception) {
            showFeedback(applicationContext.getString(R.string.couldn_t_open, label))
        }
    }

    // ---- Dispositivo ----

    fun toggleTorch() {
        if (!hardware.toggleTorch()) showFeedback(applicationContext.getString(R.string.flashlight_currently_unavailable))
    }

    fun setVolume(fraction: Float) = hardware.setVolume(fraction)

    fun openNotificationAccessSettings() {
        if (!IsolaNotificationListener.openAccessSettings(getApplication())) showFeedback(applicationContext.getString(R.string.setting_unavailable))
    }

    fun homeRoleRequest() = hardware.homeRoleRequest()

    fun openHomeSettings() = hardware.openHomeSettings()

    // ---- Overlays ----

    fun setEditMode(enabled: Boolean) {
        _isEditMode.value = enabled
        if (enabled) {
            _isControlCenterOpen.value = false
            _isSettingsOpen.value = false
        }
    }

    fun setControlCenterOpen(open: Boolean) {
        _isControlCenterOpen.value = open
        if (open) {
            hardware.refreshTelemetry()
            _isIslandExpanded.value = false
        }
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
        if (open) {
            _isControlCenterOpen.value = false
            _isAppDrawerOpen.value = false
            _isEditMode.value = false
        }
    }

    fun setAppDrawerOpen(open: Boolean, category: AppCategory? = null) {
        if (open) _drawerCategory.value = category
        _isAppDrawerOpen.value = open
        if (open) {
            _isControlCenterOpen.value = false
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

    // ---- Preferenze ----

    fun setWallpaper(preset: WallpaperPreset, customUri: String = "") {
        viewModelScope.launch { prefsRepo.setWallpaper(preset, customUri) }
    }

    fun setWallpaperPhoto(source: android.net.Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { wallpapers.import(source) }
            if (saved == null) return@launch showFeedback(applicationContext.getString(R.string.couldn_t_read_this_photo))
            if (!prefsRepo.setWallpaper(WallpaperPreset.CUSTOM, saved)) return@launch
            withContext(Dispatchers.IO) { wallpapers.keepOnly(saved) }
        }
    }

    fun setGridColumns(columns: Int) {
        viewModelScope.launch { if (prefsRepo.setGridColumns(columns)) refreshHomeApps(force = true) }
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
        viewModelScope.launch { prefsRepo.setThematicPage(page, enabled) }
    }

    fun setIslandMode(app: AppEntry, mode: IslandMode) {
        viewModelScope.launch { prefsRepo.setIslandMode(app.packageName, mode) }
    }

    /** Qui si spegne il banner di un'app: Isola non puo farlo da sola. */
    fun openAppNotifications(app: AppEntry) {
        closeAppMenu()
        val opened = startSystem(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, app.packageName))
        if (!opened) showFeedback(applicationContext.getString(R.string.settings_unavailable))
    }

    fun setIslandMask(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setIslandMask(enabled) }
    }

    fun savePage(page: CustomPage) {
        viewModelScope.launch {
            prefsRepo.editPages { pages -> if (pages.any { it.id == page.id }) pages.map { if (it.id == page.id) page else it } else pages + page }
        }
    }

    fun setPageApps(id: String, apps: List<String>) {
        viewModelScope.launch { prefsRepo.editPages { pages -> pages.map { if (it.id == id) it.copy(apps = apps) else it } } }
    }

    fun deletePage(id: String) {
        viewModelScope.launch {
            if (!prefsRepo.editPages { pages -> pages.filterNot { it.id == id } }) return@launch
            showFeedback(applicationContext.getString(R.string.page_deleted))
        }
    }

    suspend fun layoutHistory(): List<LayoutSnapshot> = prefsRepo.layoutHistory()

    fun restoreLayout(snapshot: LayoutSnapshot) {
        viewModelScope.launch { if (prefsRepo.restoreLayout(snapshot)) showFeedback(applicationContext.getString(R.string.layout_restored)) }
    }

    fun editQuickLinks(page: String, change: (List<QuickLink>?) -> List<QuickLink>?) {
        viewModelScope.launch { prefsRepo.editQuickLinks(page, change) }
    }

    fun setIslandLively(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setIslandLively(enabled) }
    }

    fun setIslandCare(enabled: Boolean) {
        if (enabled) careStore.edit().putLong("last", System.currentTimeMillis()).apply()
        viewModelScope.launch { prefsRepo.setIslandCare(enabled) }
    }

    fun setNightDim(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setNightDim(enabled) }
    }

    fun setAppCategory(app: AppEntry, category: AppCategory) {
        closeAppMenu()
        viewModelScope.launch {
            if (prefsRepo.setCategory(app.packageName, category)) showFeedback(applicationContext.getString(R.string.moved_to, app.label, applicationContext.getString(category.labelRes)))
        }
    }

    fun setInstantSearch(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setInstantSearch(enabled) }
    }

    fun exportConfig(target: android.net.Uri) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val text = prefsRepo.exportConfig() ?: return@withContext false
                runCatching {
                    checkNotNull(getApplication<Application>().contentResolver.openOutputStream(target, "wt"))
                        .use { it.write(text.encodeToByteArray()) }
                }.isSuccess
            }
            showFeedback(if (saved) applicationContext.getString(R.string.configuration_saved) else applicationContext.getString(R.string.backup_failed))
        }
    }

    fun importConfig(source: android.net.Uri) {
        viewModelScope.launch {
            val done = withContext(Dispatchers.IO) {
                val text = runCatching {
                    checkNotNull(getApplication<Application>().contentResolver.openInputStream(source)).bufferedReader().use {
                        val buffer = CharArray(ConfigBackup.MAX_CHARS + 1)
                        var size = 0
                        while (size < buffer.size) { val read = it.read(buffer, size, buffer.size - size); if (read < 0) break; size += read }
                        String(buffer, 0, size)
                    }
                }.getOrNull()
                text != null && prefsRepo.importConfig(text)
            }
            showFeedback(if (done) applicationContext.getString(R.string.configuration_restored) else applicationContext.getString(R.string.this_file_isn_t_a_valid_isola))
        }
    }

    fun runQuickAction(action: QuickAction) {
        setAppDrawerOpen(false)
        when (action) {
            QuickAction.TORCH -> toggleTorch()
            QuickAction.ISOLA -> setSettingsOpen(true)
            else -> action.screen?.let(::openSystemScreen)
        }
    }

    fun setSystemStatusBar(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSystemStatusBar(enabled) }
    }

    fun setWallpaperAccent(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setWallpaperAccent(enabled) }
    }

    fun addSystemWidget(widget: SystemWidget, info: android.appwidget.AppWidgetProviderInfo, onFailed: () -> Unit) {
        viewModelScope.launch {
            val weather = info.provider.packageName == "com.Meteosolutions.Meteo3b"
            if (!prefsRepo.editSystemWidgets { it + if (weather) widget.copy(heightDp = 380) else widget }) {
                onFailed()
                return@launch
            }
            // 3B Meteo mostra gia ora e previsioni: quelli di Isola sarebbero doppioni.
            if (weather && widget.page == HOME_PAGE) {
                prefsRepo.editHomeWidgets { list -> list.filterNot { it.kind == WidgetKind.CLOCK_DATE || it.kind == WidgetKind.WEATHER } }
            }
        }
    }

    fun resizeSystemWidget(id: Int, heightDp: Int) {
        viewModelScope.launch {
            prefsRepo.editSystemWidgets { list -> list.map { if (it.id == id) it.copy(heightDp = heightDp.coerceIn(60, 600)) else it } }
        }
    }

    fun removeSystemWidget(id: Int, onRemoved: () -> Unit) {
        viewModelScope.launch { if (prefsRepo.editSystemWidgets { list -> list.filterNot { it.id == id } }) onRemoved() }
    }

    fun addWidget(target: WidgetBoardTarget, kind: WidgetKind, size: WidgetSize = WidgetSize.COMPACT) {
        viewModelScope.launch {
            val newItem = WidgetItem(
                id = "${target.name.lowercase()}_${kind.name.lowercase()}_${UUID.randomUUID().toString().take(5)}",
                kind = kind,
                size = size,
            )
            if (!editWidgets(target) { it + newItem }) return@launch
            _widgetPickerTarget.value = null
            showFeedback(applicationContext.getString(R.string.widget_added))
        }
    }

    private suspend fun editWidgets(target: WidgetBoardTarget, change: (List<WidgetItem>) -> List<WidgetItem>): Boolean = when (target) {
        WidgetBoardTarget.HOME -> prefsRepo.editHomeWidgets(change)
        WidgetBoardTarget.HUB -> prefsRepo.editHubWidgets(change)
    }

    fun removeWidget(target: WidgetBoardTarget, widgetId: String) {
        viewModelScope.launch { editWidgets(target) { list -> list.filterNot { it.id == widgetId } } }
    }

    fun cycleWidgetSize(target: WidgetBoardTarget, widgetId: String) {
        viewModelScope.launch {
            editWidgets(target) { list -> list.map { if (it.id == widgetId) it.copy(size = it.size.next()) else it } }
        }
    }

    fun moveTile(page: String, tile: String, delta: Int) {
        viewModelScope.launch { prefsRepo.moveTile(page, tile, delta) }
    }

    fun movePage(id: String, delta: Int) {
        viewModelScope.launch { prefsRepo.movePage(id, delta) }
    }

    fun setIslandTune(tune: IslandTune) {
        viewModelScope.launch { if (prefsRepo.setIslandTune(tune)) showFeedback(applicationContext.getString(R.string.island_position_saved)) }
    }

    // ---- Prima configurazione ----

    private val setup = SetupState(application)
    private val _setupOpen = MutableStateFlow(false)
    val setupOpen: StateFlow<Boolean> = _setupOpen
    private val _health = MutableStateFlow<HealthIssue?>(null)
    val health: StateFlow<HealthIssue?> = _health

    private suspend fun prepareSetup() {
        val prefs = _prefs.value
        if (setup[SetupState.DONE]) return
        val fresh = setup.isFreshInstall()
        // Chi usava gia Isola non deve ripartire da capo dopo un aggiornamento.
        if (!fresh && !setup[SetupState.STARTED] && !prefsRepo.isUntouched()) {
            setup[SetupState.DONE] = true
            return
        }
        if (fresh && prefs.dockPackages != null && !setup[SetupState.STARTED]) prefsRepo.forgetOldPhone()
        setup[SetupState.STARTED] = true
        _setupOpen.value = true
    }

    /** Un solo passo da rifare, per esempio un consenso tolto; null per il giro completo. */
    var setupOnly: Boolean = false
        private set
    var setupStep: Int = setup.step
        set(value) {
            if (field == value) return
            field = value
            if (!setupOnly) setup.step = value
        }

    fun openSetup(only: HealthIssue? = null) {
        setupOnly = only != null
        setupStep = when (only) { null -> 0; HealthIssue.NOTIFICATIONS -> 2; HealthIssue.USAGE -> 3 }
        _isSettingsOpen.value = false
        _isControlCenterOpen.value = false
        _setupOpen.value = true
    }

    fun finishSetup() {
        setup[SetupState.DONE] = true
        _setupOpen.value = false
    }

    private fun refreshHealth() {
        _health.value = setup.check(_notifAccessGranted.value, _usageAccessGranted.value)
    }

    /** Si passa dalla guida, che sa cosa dire se Android si mette di traverso. */
    fun fixHealth(issue: HealthIssue) = openSetup(issue)

    /** L'utente ha tolto il consenso apposta: non si insiste. */
    fun ignoreHealth(issue: HealthIssue) {
        setup[issue.name] = false
        refreshHealth()
    }

    fun openOwnAppInfo() {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", getApplication<Application>().packageName, null))
        if (!startSystem(intent)) showFeedback(applicationContext.getString(R.string.screen_unavailable_on_this_phone))
    }

    fun addReminder(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val item = ReminderItem(id = "rem_${UUID.randomUUID().toString().take(6)}", text = clean, isDone = false)
            prefsRepo.editReminders { listOf(item) + it }
        }
    }

    fun addNote(text: String) {
        viewModelScope.launch {
            val item = ReminderItem(id = "rem_${UUID.randomUUID().toString().take(6)}", text = text, isDone = false)
            if (prefsRepo.editReminders { listOf(item) + it }) showFeedback(applicationContext.getString(R.string.note_saved))
        }
    }

    fun toggleReminder(id: String) {
        viewModelScope.launch {
            prefsRepo.editReminders { list -> list.map { if (it.id == id) it.copy(isDone = !it.isDone) else it } }
        }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch {
            prefsRepo.editReminders { list -> list.filterNot { it.id == id } }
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

    private companion object {
        const val FRESH_MS = 7_000L
        const val BANNER_MS = 6_000L
        const val EYES_MS = 2_300L
        val COMMON_APPS = listOf(
            "com.google.android.apps.maps", "com.google.android.calendar", "com.google.android.gm",
            "com.google.android.apps.photos", "com.google.android.youtube", "com.spotify.music",
            "org.telegram.messenger", "com.google.android.apps.docs", "com.google.android.deskclock",
            "com.android.vending", "com.android.settings",
            "com.google.android.contacts", "com.google.android.googlequicksearchbox", "com.google.android.keep",
        )
    }
}
