package com.example

import com.example.ui.island.EyeStage
import com.example.ui.island.LocalCarriedIcon
import com.example.ui.island.LocalEyeStage
import com.example.ui.island.WatchScenes
import com.example.ui.island.CarriedIcon
import androidx.compose.runtime.CompositionLocalProvider
import kotlin.math.abs
import com.example.localizedContext

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalWindowInfo
import android.os.Build
import com.example.ui.screens.SetupGuide
import com.example.ui.island.IslandTuner
import com.example.launcher.tiles
import com.example.launcher.activePages
import com.example.launcher.WIDGETS_PAGE
import com.example.launcher.IslandTune
import kotlinx.coroutines.delay
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.launcher.live.eyeCue
import com.example.launcher.live.EyeCue
import com.example.launcher.IslandMode
import androidx.compose.ui.platform.LocalConfiguration
import com.example.ui.screens.pageIcon
import com.example.ui.screens.CustomPageView
import com.example.ui.screens.CustomPageEditor
import com.example.launcher.CustomPage
import com.example.launcher.IslandType
import com.example.ui.island.IslandToolsOverlay
import com.example.ui.island.IslandTool
import com.example.ui.components.PageWidgetControls
import com.example.launcher.HOME_PAGE
import com.example.ui.screens.FolderOverlay
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.mutableIntStateOf
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.launcher.LauncherUiState
import com.example.launcher.LauncherViewModel
import com.example.launcher.ThematicPage
import com.example.launcher.WidgetBoardTarget
import com.example.ui.components.FloatingGlassDock
import androidx.activity.result.contract.ActivityResultContracts
import com.example.launcher.SafeStart
import com.example.launcher.SystemWidget
import com.example.launcher.SystemWidgets
import com.example.ui.components.SuspendedWidgets
import com.example.ui.components.NewsFeed
import com.example.ui.components.SystemWidgetBoard
import com.example.ui.components.SystemWidgetPicker
import com.example.ui.components.WallpaperBackdrop
import com.example.ui.island.DynamicIslandOverlay
import com.example.ui.island.IslandStatusStrip
import com.example.ui.island.rememberIslandGeometry
import androidx.compose.material.icons.rounded.GridView
import com.example.ui.screens.AppMenuSheet
import com.example.ui.screens.CollectionsPage
import com.example.ui.screens.CitySearchSheet
import com.example.ui.screens.WidgetActions
import com.example.ui.theme.rememberWallpaperAccent
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.screens.AiToolsPage
import com.example.ui.screens.ControlCenterOverlay
import com.example.ui.screens.DockSlotPickerSheet
import com.example.ui.screens.GoogleFeedPage
import com.example.ui.screens.HomeMainPage
import com.example.ui.screens.MediaHubPage
import com.example.ui.screens.NewsHubPage
import com.example.ui.screens.SettingsBottomSheet
import com.example.ui.screens.SwipeAppDrawerOverlay
import com.example.ui.screens.WidgetHubPage
import com.example.ui.screens.WidgetPickerSheet
import com.example.ui.theme.IsolaLauncherTheme
import com.example.ui.theme.IsolaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val homePresses = mutableIntStateOf(0)
    private val systemWidgets: SystemWidgets = SystemWidgets(this) { widget, info -> addWidget(widget, info) }
    private val safeStart by lazy { SafeStart(this) }
    private var recovering = false
    private val widgetsSuspended = mutableStateOf(false)
    private val markStable = Runnable { safeStart.stable() }
    private val homeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onStart()
        // Con «Non chiedere più» Android risponde no senza mostrare nulla: resta la strada delle impostazioni.
        if (it.resultCode != RESULT_OK && android.os.SystemClock.elapsedRealtime() - homeAskedAt < 700) viewModel.openHomeSettings()
    }
    private var homeAskedAt = 0L

    private fun addWidget(widget: SystemWidget, info: android.appwidget.AppWidgetProviderInfo) {
        viewModel.addSystemWidget(widget, info) { systemWidgets.delete(widget.id) }
    }

    private fun requestDefaultLauncher() {
        val request = viewModel.homeRoleRequest() ?: return viewModel.openHomeSettings()
        homeAskedAt = android.os.SystemClock.elapsedRealtime()
        runCatching { homeRole.launch(request) }.onFailure { viewModel.openHomeSettings() }
    }

    // La configurazione dei widget passa ancora dal vecchio meccanismo dei risultati.
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        systemWidgets.onActivityResult(requestCode, resultCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        recovering = safeStart.begin()
        if (recovering) {
            setContentView(
                recoveryHome(
                    this,
                    onRetry = { safeStart.stable(); recreate() },
                    onRetryWithoutWidgets = { safeStart.stable(); safeStart.widgetsSuspended = true; recreate() },
                ),
            )
            return
        }
        widgetsSuspended.value = safeStart.widgetsSuspended
        systemWidgets.restore()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val accent = rememberWallpaperAccent(
                enabled = uiState.prefs.wallpaperAccent,
                preset = uiState.prefs.wallpaperPreset,
                customUri = uiState.prefs.customWallpaperUri,
            )
            IsolaLauncherTheme(accent = accent) {
                CompositionLocalProvider(LocalCarriedIcon provides remember { CarriedIcon() }, LocalEyeStage provides remember { EyeStage() }) { IsolaLauncherRoot(
                    state = uiState,
                    viewModel = viewModel,
                    homePresses = homePresses.intValue,
                    widgetHost = systemWidgets,
                    widgetsSuspended = widgetsSuspended.value,
                    onResumeWidgets = {
                        safeStart.widgetsSuspended = false
                        widgetsSuspended.value = false
                        systemWidgets.start()
                    },
                    onRequestDefaultLauncher = ::requestDefaultLauncher,
                ) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (recovering) return
        viewModel.onStart()
        if (!widgetsSuspended.value) systemWidgets.start()
        window.decorView.postDelayed(markStable, SafeStart.STABLE_AFTER_MS)
    }

    override fun onStop() {
        if (!recovering) {
            window.decorView.removeCallbacks(markStable)
            safeStart.stable()
            viewModel.onStop()
            systemWidgets.stop()
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (recovering) return
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomePressed()
            homePresses.intValue++
        }
    }
}

private enum class LauncherPage { GOOGLE, HOME, COLLECTIONS, WIDGETS, AI_TOOLS, NEWS, MEDIA }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IsolaLauncherRoot(
    state: LauncherUiState,
    viewModel: LauncherViewModel,
    homePresses: Int,
    widgetHost: SystemWidgets,
    widgetsSuspended: Boolean,
    onResumeWidgets: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
) {
    val textContext = localizedContext()
    val customPages = state.prefs.customPages
    val activePages = remember(state.prefs.pageOrder, state.prefs.enabledThematicPages, customPages) { state.prefs.activePages() }
    val homePageIndex = remember(activePages) {
        activePages.indexOf(LauncherPage.HOME.name).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = homePageIndex, pageCount = { activePages.size })
    val scope = rememberCoroutineScope()
    val glass = IsolaTheme.glass

    LaunchedEffect(state.prefsLoaded) {
        if (state.prefsLoaded) pagerState.scrollToPage(homePageIndex)
    }

    // Identificativi rimasti da aggiunte interrotte: si liberano una volta, a preferenze lette.
    LaunchedEffect(state.prefsLoaded, widgetsSuspended) {
        if (state.prefsLoaded && !widgetsSuspended) widgetHost.reconcile(state.prefs.systemWidgets)
    }

    LaunchedEffect(activePages.size) {
        if (pagerState.currentPage >= activePages.size) {
            pagerState.scrollToPage(homePageIndex)
        }
    }

    var openFolder by remember { mutableStateOf<String?>(null) }
    var editingPage by remember { mutableStateOf<CustomPage?>(null) }
    var goToPage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(goToPage, activePages) {
        val index = activePages.indexOf(goToPage)
        if (index >= 0) { goToPage = null; pagerState.scrollToPage(index) }
    }
    editingPage?.let { page ->
        val isNew = customPages.none { it.id == page.id }
        CustomPageEditor(
            page, isNew,
            onSave = { viewModel.savePage(it); if (isNew) { viewModel.setSettingsOpen(false); goToPage = it.id }; editingPage = null },
            onDelete = { viewModel.deletePage(page.id); editingPage = null },
            onDismiss = { editingPage = null },
        )
    }
    val mood by viewModel.islandMood.collectAsStateWithLifecycle()
    var islandTool by remember { mutableStateOf<IslandTool?>(null) }
    // Una chiamata passa davanti a tutto.
    val ringing = state.activities.any { it.type == IslandType.INCOMING_CALL }
    LaunchedEffect(ringing) { if (ringing) islandTool = null }
    // Gli occhi si affacciano quando si torna alla home e quando si cambia pagina, mai da soli.
    var eyes by remember { mutableStateOf<EyeCue?>(null) }
    val peek = { look: Int ->
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        eyeCue(eyes?.at ?: 0L, android.os.SystemClock.elapsedRealtime(), hour, look, kotlin.random.Random.nextInt(4))?.let { eyes = it }
    }
    LifecycleStartEffect(Unit) {
        val hello = scope.launch { delay(450); peek(0) }
        onStopOrDispose { hello.cancel() }
    }
    WatchScenes(LocalEyeStage.current, state.torchOn, reading = activePages.getOrNull(pagerState.settledPage) == LauncherPage.NEWS.name)
    // Dove guardano gli occhi: la pagina che arriva oppure il dito, ovunque sia sulla home.
    var finger by remember { mutableStateOf<Offset?>(null) }
    val gaze = remember(pagerState) { {
        val turn = pagerState.currentPage + pagerState.currentPageOffsetFraction - pagerState.settledPage
        if (abs(turn) > 0.02f) Offset(turn * 1.3f, 0f) else finger ?: if (openFolder != null) Offset(0f, 0.8f) else Offset.Zero
    } }
    LaunchedEffect(pagerState) {
        var before = pagerState.settledPage
        snapshotFlow { pagerState.targetPage }.collect { page ->
            // Solo i gesti: lo spostamento iniziale sulla home non conta.
            if (page != before && pagerState.isScrollInProgress) peek(if (page > before) 1 else -1)
            before = page
        }
    }
    var pickingAppWidget by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(homePresses) {
        openFolder = null
        editingPage = null
        pickingAppWidget = null
        islandTool = null
        if (homePresses > 0 && pagerState.currentPage != homePageIndex) pagerState.animateScrollToPage(homePageIndex)
    }
    // Un launcher non si chiude con Indietro; se e aperto come semplice app, invece, si puo uscire.
    BackHandler(
        enabled = state.isDefaultLauncher || state.isEditMode || state.isIslandExpanded ||
            pagerState.currentPage != homePageIndex,
    ) {
        when {
            state.isIslandExpanded -> viewModel.collapseIsland()
            state.isEditMode -> viewModel.setEditMode(false)
            pagerState.currentPage != homePageIndex -> scope.launch { pagerState.animateScrollToPage(homePageIndex) }
        }
    }
    val dockApps = remember(state.apps, state.prefs.dockPackages) {
        val byKey = state.apps.associateBy { it.uniqueKey }
        state.prefs.dockPackages.orEmpty().map(byKey::get)
    }
    fun widgetActions(target: WidgetBoardTarget) = WidgetActions(
        onToggleTorch = viewModel::toggleTorch,
        onPlayPause = viewModel::toggleMusicPlayPause,
        onSkipNext = { viewModel.skipTrack(1) },
        onSkipPrev = { viewModel.skipTrack(-1) },
        onOpenPlayer = viewModel::openPlayer,
        onStartTimer = viewModel::startTimer,
        onOpenTimers = viewModel::openTimers,
        onChooseCity = viewModel::openCitySearch,
        onOpenClock = { viewModel.openSystemScreen(android.provider.AlarmClock.ACTION_SHOW_ALARMS) },
        onAddReminder = viewModel::addReminder,
        onToggleReminder = viewModel::toggleReminder,
        onDeleteReminder = viewModel::deleteReminder,
        onCycleWidgetSize = { viewModel.cycleWidgetSize(target, it) },
        onRemoveWidget = { viewModel.removeWidget(target, it) },
        onMoveWidget = { id, delta -> viewModel.moveTile(if (target == WidgetBoardTarget.HOME) HOME_PAGE else WIDGETS_PAGE, "i$id", delta) },
    )
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(viewModel::setWallpaperPhoto) }
    val pickPhoto: () -> Unit = {
        runCatching { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
            .onFailure { viewModel.showFeedback(textContext.getString(R.string.gallery_unavailable)) }
    }
    val appWidgets: @Composable (String, List<Int>, Boolean, Boolean) -> Unit = { page, ids, first, last ->
        if (widgetsSuspended) SuspendedWidgets(onResumeWidgets) else SystemWidgetBoard(
            widgets = ids.mapNotNull { id -> state.prefs.systemWidgets.firstOrNull { it.id == id } },
            host = widgetHost,
            isEditMode = state.isEditMode,
            onEnterEditMode = { viewModel.setEditMode(true) },
            onResize = viewModel::resizeSystemWidget,
            onRemove = { id -> viewModel.removeSystemWidget(id) { widgetHost.delete(id) } },
            onMove = { id, delta -> viewModel.moveTile(page, "s$id", delta) },
            isFirst = first,
            isLast = last,
        )
    }
    val themedWidgets: @Composable (String) -> Unit = { page ->
        val ids = state.prefs.tiles(page).map { it.drop(1).toInt() }
        if (ids.isNotEmpty()) appWidgets(page, ids, true, true)
        PageWidgetControls(
            hasWidgets = state.prefs.systemWidgets.any { it.page == page },
            isEditMode = state.isEditMode,
            onAdd = { pickingAppWidget = page },
            onToggleEdit = { viewModel.setEditMode(!state.isEditMode) },
        )
    }
    val newsContent: @Composable () -> Unit = {
        val news by viewModel.news.collectAsStateWithLifecycle()
        NewsFeed(news, viewModel::showNews, viewModel::refreshNews, onOpen = { viewModel.openGoogleService(null, it.link, textContext.getString(R.string.news)) })
    }
    val homeActions = remember(viewModel) { widgetActions(WidgetBoardTarget.HOME) }
    val hubActions = remember(viewModel) { widgetActions(WidgetBoardTarget.HUB) }
    // Regolazione in corso: non null finche il pannello e aperto.
    var tuning by remember { mutableStateOf<IslandTune?>(null) }
    LaunchedEffect(homePresses) { tuning = null }
    val islandGeometry = rememberIslandGeometry(tuning ?: state.prefs.islandTune)
    val setupOpen by viewModel.setupOpen.collectAsStateWithLifecycle()
    val health by viewModel.health.collectAsStateWithLifecycle()
    // Con la Island aperta orologio e icone di sistema si sovrapporrebbero alla scheda.
    val view = LocalView.current
    val hideSystemBar = !state.prefs.systemStatusBar || state.isIslandExpanded || islandTool != null
    // Prima di Android 11 la barra ricompare tornando da un'altra schermata: si ripete la richiesta quando Isola e di nuovo davanti.
    val inFront = LocalWindowInfo.current.isWindowFocused || Build.VERSION.SDK_INT >= 30
    // Se la barra di sistema e comunque visibile (tastiera), quella di Isola si fa da parte: mai due orologi sovrapposti.
    var systemBarForced by remember { mutableStateOf(false) }
    if (Build.VERSION.SDK_INT < 30) DisposableEffect(view) {
        @Suppress("DEPRECATION")
        view.setOnSystemUiVisibilityChangeListener { systemBarForced = it and android.view.View.SYSTEM_UI_FLAG_FULLSCREEN == 0 }
        @Suppress("DEPRECATION")
        onDispose { view.setOnSystemUiVisibilityChangeListener(null) }
    }
    LaunchedEffect(hideSystemBar, inFront, state.isAppDrawerOpen) {
        val window = (view.context as? android.app.Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideSystemBar) {
            if (Build.VERSION.SDK_INT < 30) bars.show(WindowInsetsCompat.Type.statusBars())
            bars.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            bars.show(WindowInsetsCompat.Type.statusBars())
        }
    }
    var dockSwipeDragY by remember { mutableFloatStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize().pointerInput(Unit) {
        // Solo uno sguardo: il tocco prosegue intatto verso chi lo aspetta.
        awaitPointerEventScope {
            while (true) {
                val touch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.pressed }
                finger = touch?.let { Offset(it.position.x / size.width * 2 - 1, it.position.y / size.height) }
            }
        }
    }) {
        WallpaperBackdrop(
            preset = state.prefs.wallpaperPreset,
            customUri = state.prefs.customWallpaperUri,
            dimmed = state.prefs.nightDim && isSystemInDarkTheme(),
        )

        if (!state.prefs.systemStatusBar && !systemBarForced) {
            IslandStatusStrip(
                geometry = islandGeometry,
                battery = state.battery,
                networkLabel = state.networkLabel,
                notificationCount = state.badges.values.sum(),
                modifier = Modifier
                    .zIndex(20f)
                    .graphicsLayer { alpha = if (state.isIslandExpanded || state.appMenu != null || state.citySearch != null) 0f else 1f },
            )
        }

        // Google non concede Discover dentro i launcher esterni: oltre la prima pagina si apre la sua app.
        val pullLimit = with(LocalDensity.current) { 90.dp.toPx() }
        val firstIsGoogle by rememberUpdatedState(activePages.firstOrNull() == LauncherPage.GOOGLE.name)
        // L'effetto elastico assorbe il ritorno del dito: lo spostamento netto si legge dal dito stesso.
        val fingerTravel = remember { floatArrayOf(0f) }
        val discoverPull = remember(pagerState, pullLimit) {
            object : NestedScrollConnection {
                var pulled = 0f
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput) return Offset.Zero
                    val atEdge = firstIsGoogle && pagerState.currentPage == 0 && consumed.x <= 0f
                    pulled = if (atEdge) pulled + available.x else 0f
                    return Offset.Zero
                }
                override suspend fun onPreFling(available: Velocity): Velocity {
                    // Chi torna indietro ha cambiato idea.
                    val open = pulled > pullLimit && fingerTravel[0] > pullLimit
                    pulled = 0f
                    if (open) viewModel.openGoogleDiscover()
                    return Velocity.Zero
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = islandGeometry.contentTop),
        ) {
            HorizontalPager(
                state = pagerState,
                key = { activePages[it] },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val start = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            fingerTravel[0] = 0f
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.firstOrNull { it.id == start.id }?.let { fingerTravel[0] = it.position.x - start.position.x }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    .nestedScroll(discoverPull),
            ) { pageIndex ->
                val pageId = activePages.getOrNull(pageIndex)
                val own = customPages.firstOrNull { it.id == pageId }
                if (own != null) CustomPageView(
                    page = own,
                    state = state,
                    onLaunchApp = viewModel::launchApp,
                    onOpenAppMenu = viewModel::openAppMenu,
                    onOpenService = viewModel::openGoogleService,
                    onEditLinks = viewModel::editQuickLinks,
                    onSetApps = { viewModel.setPageApps(own.id, it) },
                    onEditPage = { editingPage = own },
                    widgets = { themedWidgets(own.id) },
                ) else when (LauncherPage.entries.firstOrNull { it.name == pageId } ?: LauncherPage.HOME) {
                    LauncherPage.GOOGLE -> GoogleFeedPage(
                        state = state,
                        badges = state.badges,
                        onLaunchApp = viewModel::launchApp,
                        onOpenAppMenu = viewModel::openAppMenu,
                        onSearch = viewModel::openGoogleSearch,
                        onVoiceSearch = viewModel::openGoogleVoiceSearch,
                        onOpenLens = viewModel::openGoogleLens,
                        onOpenDiscover = viewModel::openGoogleDiscover,
                        onOpenService = viewModel::openGoogleService,
                        onEditLinks = viewModel::editQuickLinks,
                        refreshing = viewModel.news.collectAsStateWithLifecycle().value.let { it.loading && it.items.isNotEmpty() },
                        onRefresh = viewModel::refreshNews,
                        newsContent = newsContent,
                    )
                    LauncherPage.HOME -> HomeMainPage(
                        state = state,
                        badges = state.badges,
                        widgetActions = homeActions,
                        onLaunchApp = viewModel::launchApp,
                        onOpenAppMenu = viewModel::openAppMenu,
                        onMoveHomeApp = viewModel::moveHomeApp,
                        onMergeHomeApps = viewModel::mergeHomeApps,
                        onOpenFolder = { openFolder = it },
                        onOpenNotifications = viewModel::openNotificationShade,
                        onOpenDrawer = { viewModel.setAppDrawerOpen(true) },
                        onSetIconCorner = viewModel::setIconCornerPercent,
                        onSelectWallpaper = { viewModel.setWallpaper(it) },
                        onPickPhoto = pickPhoto,
                        systemWidgets = { ids, first, last -> appWidgets(HOME_PAGE, ids, first, last) },
                        health = health,
                        onFixHealth = viewModel::fixHealth,
                        onIgnoreHealth = viewModel::ignoreHealth,
                        onIslandTools = { islandTool = IslandTool.MENU },
                        onEnterEditMode = { viewModel.setEditMode(true) },
                        onExitEditMode = { viewModel.setEditMode(false) },
                        onOpenWidgetPicker = { viewModel.openWidgetPicker(WidgetBoardTarget.HOME) },
                        onOpenSettings = { viewModel.setSettingsOpen(true) },
                    )
                    LauncherPage.COLLECTIONS -> CollectionsPage(
                        apps = state.apps,
                        usageRanking = state.usageRanking,
                        iconCornerPercent = state.prefs.iconCornerPercent,
                        edgeSafeMarginDp = state.prefs.edgeSafeMarginDp,
                        onLaunchApp = viewModel::launchApp,
                        onOpenAppMenu = viewModel::openAppMenu,
                        onOpenCategory = { viewModel.setAppDrawerOpen(true, it) },
                    )
                    LauncherPage.WIDGETS -> WidgetHubPage(
                        state = state,
                        widgetActions = hubActions,
                        onOpenWidgetPicker = { viewModel.openWidgetPicker(WidgetBoardTarget.HUB) },
                        onToggleEditMode = { viewModel.setEditMode(!state.isEditMode) },
                        widgets = { ids, first, last -> appWidgets(WIDGETS_PAGE, ids, first, last) },
                    )
                    LauncherPage.AI_TOOLS -> AiToolsPage(
                        widgets = { themedWidgets(LauncherPage.AI_TOOLS.name) },
                        state = state,
                        badges = state.badges,
                        onLaunchApp = viewModel::launchApp,
                        onOpenAppMenu = viewModel::openAppMenu,
                        onOpenService = viewModel::openGoogleService,
                        onEditLinks = viewModel::editQuickLinks,
                        onOpenAiPrompt = viewModel::openAiPrompt,
                    )
                    LauncherPage.NEWS -> NewsHubPage(
                        widgets = { themedWidgets(LauncherPage.NEWS.name) },
                        state = state,
                        badges = state.badges,
                        onLaunchApp = viewModel::launchApp,
                        onOpenAppMenu = viewModel::openAppMenu,
                        onSearchNews = viewModel::openNewsSearch,
                        onOpenService = viewModel::openGoogleService,
                        onEditLinks = viewModel::editQuickLinks,
                    )
                    LauncherPage.MEDIA -> MediaHubPage(
                        widgets = { themedWidgets(LauncherPage.MEDIA.name) },
                        state = state,
                        badges = state.badges,
                        onLaunchApp = viewModel::launchApp,
                        onOpenAppMenu = viewModel::openAppMenu,
                        onOpenService = viewModel::openGoogleService,
                        onEditLinks = viewModel::editQuickLinks,
                    )
                }
            }

            // Bottom area stacked cleanly below HorizontalPager so icons NEVER overlap indicators or Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(state.isEditMode) {
                        if (!state.isEditMode) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dockSwipeDragY < -48f) {
                                        viewModel.setAppDrawerOpen(true)
                                    }
                                    dockSwipeDragY = 0f
                                },
                                onDragCancel = { dockSwipeDragY = 0f },
                                onVerticalDrag = { _, dragAmount -> dockSwipeDragY += dragAmount },
                            )
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .testTag("page_indicator_bar"),
                ) {
                    IconButton(
                        onClick = { viewModel.setControlCenterOpen(true) },
                        modifier = Modifier.testTag("open_control_center_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = textContext.getString(R.string.open_control_center),
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(17.dp),
                        )
                    }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Con molte pagine gli indicatori si stringono invece di uscire dallo schermo.
                    val slot = minOf(40.dp, (LocalConfiguration.current.screenWidthDp.dp - 112.dp) / activePages.size)
                    activePages.forEachIndexed { index, page ->
                        val selected = pagerState.currentPage == index
                        val tint = if (selected) Color.White else Color.White.copy(alpha = 0.44f)
                        val own = customPages.firstOrNull { it.id == page }
                        if (own != null) Box(
                            Modifier.size(slot, 48.dp).clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                            contentAlignment = Alignment.Center,
                        ) { Icon(pageIcon(own), own.title, tint = tint, modifier = Modifier.size(13.dp)) }
                        else when (LauncherPage.entries.firstOrNull { it.name == page }) {
                            LauncherPage.GOOGLE -> Box(
                                modifier = Modifier
                                    .size(slot, 48.dp)
                                    .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = textContext.getString(R.string.g),
                                    color = tint,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                )
                            }
                            LauncherPage.AI_TOOLS -> Box(
                                modifier = Modifier
                                    .size(slot, 48.dp)
                                    .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, textContext.getString(R.string.ai_tools), tint = tint, modifier = Modifier.size(13.dp))
                            }
                            LauncherPage.COLLECTIONS -> Box(
                                modifier = Modifier
                                    .size(slot, 48.dp)
                                    .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.GridView, textContext.getString(R.string.collections), tint = tint, modifier = Modifier.size(13.dp))
                            }
                            LauncherPage.NEWS -> Box(
                                modifier = Modifier
                                    .size(slot, 48.dp)
                                    .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Newspaper, textContext.getString(R.string.news), tint = tint, modifier = Modifier.size(13.dp))
                            }
                            LauncherPage.MEDIA -> Box(
                                modifier = Modifier
                                    .size(slot, 48.dp)
                                    .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.PlayCircle, textContext.getString(R.string.media), tint = tint, modifier = Modifier.size(13.dp))
                            }
                            else -> {
                                val dotWidth by animateDpAsState(if (selected) minOf(18.dp, slot - 4.dp) else 6.dp, spring(), label = "dotW")
                                val dotColor by animateColorAsState(tint, label = "dotC")
                                Box(
                                    modifier = Modifier
                                        .size(slot, 48.dp)
                                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(dotWidth)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                }
                            }
                        }
                    }
                }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { viewModel.setAppDrawerOpen(true) }
                            .semantics { contentDescription = textContext.getString(R.string.swipe_or_tap_to_open_all_apps) }
                            .testTag("open_app_drawer_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                FloatingGlassDock(
                    dockApps = dockApps,
                    badges = state.badges,
                    iconCornerPercent = state.prefs.iconCornerPercent,
                    edgeSafeMarginDp = state.prefs.edgeSafeMarginDp,
                    dockHeightDp = state.prefs.dockHeightDp,
                    dockBottomOffsetDp = state.prefs.dockBottomOffsetDp,
                    isEditMode = state.isEditMode,
                    onLaunchApp = viewModel::launchApp,
                    onOpenAppMenu = viewModel::openAppMenu,
                    onEditSlot = { slot -> viewModel.openDockSlotEditor(slot) },
                    onSwapSlots = viewModel::swapDockSlots,
                    onChangeHeight = viewModel::setDockHeightDp,
                    onChangeBottomOffset = viewModel::setDockBottomOffsetDp,
                )
            }
        }

        state.prefs.homeFolders.firstOrNull { it.id == openFolder }?.let { folder ->
            val inside = remember(folder, state.apps) { state.apps.associateBy { it.uniqueKey }.let { folder.apps.mapNotNull(it::get) } }
            FolderOverlay(
                folder = folder,
                apps = inside,
                corner = state.prefs.iconCornerPercent,
                badges = state.badges,
                onDismiss = { openFolder = null },
                onLaunch = { app, bounds -> openFolder = null; viewModel.launchApp(app, bounds) },
                onMenu = viewModel::openAppMenu,
                onRename = { viewModel.renameFolder(folder.id, it) },
                onDissolve = { openFolder = null; viewModel.dissolveFolder(folder.id) },
                modifier = Modifier.zIndex(11f),
            )
        }

        // Unified Swipe-Up App Drawer (search, category filters, full A-Z grid)
        SwipeAppDrawerOverlay(
            visible = state.isAppDrawerOpen,
            apps = state.apps,
            gridColumns = state.prefs.gridColumns,
            iconCornerPercent = state.prefs.iconCornerPercent,
            showLabels = state.prefs.showLabels,
            edgeSafeMarginDp = state.prefs.edgeSafeMarginDp,
            badges = state.badges,
            onDismiss = { viewModel.setAppDrawerOpen(false) },
            usageRanking = state.usageRanking,
            initialCategory = state.drawerCategory,
            newsContent = newsContent,
            onLaunchApp = { app, bounds ->
                viewModel.launchApp(app, bounds)
                viewModel.setAppDrawerOpen(false)
            },
            onOpenAppMenu = viewModel::openAppMenu,
            onSearchGoogle = viewModel::openGoogleSearch,
            instantSearch = state.prefs.instantSearch,
            onQuickAction = viewModel::runQuickAction,
            onStartTimer = { viewModel.startTimer(it * 60); viewModel.setAppDrawerOpen(false) },
            modifier = Modifier.zIndex(12f),
        )

        // Feedback Banner Toast above Dock
        AnimatedVisibility(
            visible = state.feedbackBanner != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = (state.prefs.dockBottomOffsetDp + state.prefs.dockHeightDp + 64).dp)
                .zIndex(14f),
        ) {
            state.feedbackBanner?.let { msg ->
                Surface(
                    onClick = viewModel::dismissFeedback,
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xEB0A0D16),
                    modifier = Modifier.border(1.dp, glass.accentCyan.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }

        // Full-screen edge-to-edge dimmed scrim when Dynamic Island is expanded
        AnimatedVisibility(
            visible = state.isIslandExpanded && state.activities.isNotEmpty(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.zIndex(18f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = viewModel::collapseIsland,
                    ),
            )
        }

        IslandToolsOverlay(
            tool = islandTool.takeUnless { ringing },
            onTool = { islandTool = it },
            mood = mood,
            torchOn = state.torchOn,
            haptics = state.prefs.islandHaptics,
            geometry = islandGeometry,
            onToggleTorch = viewModel::toggleTorch,
            onToggleQuiet = viewModel::toggleQuiet,
            onStartTimer = viewModel::startTimer,
            onStartFocus = viewModel::startFocus,
            onStopFocus = viewModel::stopFocus,
            onNote = viewModel::addNote,
            modifier = Modifier.zIndex(25f),
        )

        // Centered pure-OLED Dynamic Island hugging front punch-hole camera
        DynamicIslandOverlay(
            activities = if (tuning != null) emptyList() else state.activities,
            isExpanded = state.isIslandExpanded && tuning == null,
            tuning = tuning != null,
            alwaysVisible = state.prefs.islandAlwaysVisible,
            hapticsEnabled = state.prefs.islandHaptics,
            nowPlaying = state.nowPlaying,
            mood = mood,
            cue = eyes,
            gaze = gaze,
            homeFree = pagerState.settledPage == homePageIndex && !state.isAppDrawerOpen && !state.isControlCenterOpen && !state.isEditMode &&
                !state.isIslandExpanded && islandTool == null && openFolder == null && !state.isSettingsOpen && !setupOpen &&
                state.appMenu == null && state.citySearch == null && state.editingDockSlot == null && state.widgetPickerTarget == null &&
                pickingAppWidget == null && editingPage == null && LocalWindowInfo.current.isWindowFocused,
            onTools = { viewModel.collapseIsland(); islandTool = IslandTool.MENU },
            onTouched = viewModel::onIslandTouched,
            onToggleExpand = viewModel::toggleIslandExpanded,
            onCollapse = viewModel::collapseIsland,
            onCycleActivity = viewModel::cyclePrimaryActivity,
            onPromoteActivity = viewModel::promoteActivity,
            onDismiss = viewModel::dismissActivity,
            onPlayPause = viewModel::toggleMusicPlayPause,
            onSkipNext = { viewModel.skipTrack(1) },
            onSkipPrev = { viewModel.skipTrack(-1) },
            onSeekMusic = viewModel::seekMusic,
            onReplyMessage = viewModel::replyToMessage,
            onAnswerCall = viewModel::answerCall,
            onEndCall = viewModel::endCall,
            onOpenActivity = viewModel::openIslandActivity,
            onAction = viewModel::runLiveAction,
            geometry = islandGeometry,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(24f),
        )

        tuning?.let {
            IslandTuner(
                saved = state.prefs.islandTune,
                geometry = islandGeometry,
                onPreview = { tuning = it },
                onSave = { viewModel.setIslandTune(it); tuning = null },
                onCancel = { tuning = null },
                modifier = Modifier.zIndex(23f),
            )
        }
        if (setupOpen && tuning == null) SetupGuide(
            state = state,
            topSpace = islandGeometry.contentTop,
            firstStep = viewModel.setupStep,
            single = viewModel.setupOnly,
            onStep = { viewModel.setupStep = it },
            onRequestHome = onRequestDefaultLauncher,
            onOpenNotifications = viewModel::openNotificationAccessSettings,
            onOpenUsage = viewModel::openUsageAccessSettings,
            onChooseCity = viewModel::openCitySearch,
            onTuneIsland = { tuning = state.prefs.islandTune },
            onAppInfo = viewModel::openOwnAppInfo,
            onFinish = viewModel::finishSetup,
            modifier = Modifier.zIndex(22f),
        )

        ControlCenterOverlay(
            visible = state.isControlCenterOpen,
            state = state,
            onDismiss = { viewModel.setControlCenterOpen(false) },
            onToggleTorch = viewModel::toggleTorch,
            onVolumeChange = viewModel::setVolume,
            onOpenSystem = viewModel::openSystemScreen,
            onOpenUsageAccess = viewModel::openUsageAccessSettings,
            onOpenNotifAccess = viewModel::openNotificationAccessSettings,
            onRequestDefaultLauncher = onRequestDefaultLauncher,
            onOpenSettings = { viewModel.setSettingsOpen(true) },
        )

        if (state.isSettingsOpen) {
            SettingsBottomSheet(
                state = state,
                onDismiss = { viewModel.setSettingsOpen(false) },
                onSelectWallpaper = viewModel::setWallpaper,
                onPickPhoto = pickPhoto,
                onSetGridColumns = viewModel::setGridColumns,
                onSetShowLabels = viewModel::setShowLabels,
                onSetIconCorner = viewModel::setIconCornerPercent,
                onSetEdgeMargin = viewModel::setEdgeSafeMarginDp,
                onSetDockHeight = viewModel::setDockHeightDp,
                onSetDockBottomOffset = viewModel::setDockBottomOffsetDp,
                onToggleThematicPage = viewModel::toggleThematicPage,
                onSetIslandAlways = viewModel::setIslandAlwaysVisible,
                onSetIslandAutoExpand = viewModel::setIslandAutoExpand,
                onSetIslandHaptics = viewModel::setIslandHaptics,
                onSetHomeAuto = viewModel::setHomeAuto,
                onSetSystemStatusBar = viewModel::setSystemStatusBar,
                onSetInstantSearch = viewModel::setInstantSearch,
                onSetNightDim = viewModel::setNightDim,
                onSetIslandLively = viewModel::setIslandLively,
                onSetIslandCare = viewModel::setIslandCare,
                onSetIslandMask = viewModel::setIslandMask,
                onCreatePage = { editingPage = CustomPage("p_" + java.util.UUID.randomUUID().toString().take(8), "") },
                onEditPage = { editingPage = it },
                loadHistory = viewModel::layoutHistory,
                onRestoreLayout = viewModel::restoreLayout,
                onMovePage = viewModel::movePage,
                onTuneIsland = { viewModel.setSettingsOpen(false); tuning = state.prefs.islandTune },
                onOpenSetup = { viewModel.openSetup() },
                onChangeLauncher = viewModel::openHomeSettings,
                onExportConfig = viewModel::exportConfig,
                onImportConfig = viewModel::importConfig,
                onSetWallpaperAccent = viewModel::setWallpaperAccent,
                onChooseCity = viewModel::openCitySearch,
                onOpenUsageAccess = viewModel::openUsageAccessSettings,
                onOpenNotifAccess = viewModel::openNotificationAccessSettings,
                onRequestDefaultLauncher = onRequestDefaultLauncher,
            )
        }

        state.widgetPickerTarget?.let { target ->
            WidgetPickerSheet(
                onDismiss = { viewModel.openWidgetPicker(null) },
                onPick = { kind, size -> viewModel.addWidget(target, kind, size) },
                onOpenAppWidgets = {
                    viewModel.openWidgetPicker(null)
                    pickingAppWidget = if (target == WidgetBoardTarget.HOME) HOME_PAGE else LauncherPage.WIDGETS.name
                },
            )
        }
        pickingAppWidget?.let { page ->
            SystemWidgetPicker(widgetHost, onDismiss = { pickingAppWidget = null }) {
                pickingAppWidget = null
                widgetHost.add(it, page)
            }
        }

        state.appMenu?.let { menu ->
            AppMenuSheet(
                menu = menu,
                iconCornerPercent = state.prefs.iconCornerPercent,
                onDismiss = viewModel::closeAppMenu,
                onLaunchShortcut = viewModel::launchShortcut,
                onToggleHome = viewModel::toggleHomeApp,
                onToggleDock = viewModel::toggleDockApp,
                onTakeOut = viewModel::takeOutOfFolder,
                onSetCategory = viewModel::setAppCategory,
                islandMode = state.prefs.islandModes[menu.app.packageName] ?: IslandMode.NORMAL,
                onSetIslandMode = viewModel::setIslandMode,
                onNotifications = viewModel::openAppNotifications,
                onAppInfo = viewModel::openAppInfo,
                onUninstall = viewModel::uninstall,
            )
        }

        state.citySearch?.let { search ->
            CitySearchSheet(
                state = search,
                onQuery = viewModel::searchCity,
                onPick = viewModel::selectCity,
                onDismiss = viewModel::closeCitySearch,
            )
        }

        state.editingDockSlot?.let { slot ->
            DockSlotPickerSheet(
                apps = state.apps,
                iconCornerPercent = state.prefs.iconCornerPercent,
                onDismiss = { viewModel.openDockSlotEditor(null) },
                onPickApp = { key -> viewModel.assignDockSlot(slot, key) },
            )
        }
    }
}
