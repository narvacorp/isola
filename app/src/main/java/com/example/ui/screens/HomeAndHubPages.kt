package com.example.ui.screens

import com.example.ui.island.LocalCarriedIcon
import androidx.compose.runtime.DisposableEffect
import com.example.localizedContext

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.key
import com.example.launcher.tileOf
import com.example.launcher.tileRuns
import com.example.launcher.tiles
import com.example.launcher.HealthIssue
import com.example.launcher.WIDGETS_PAGE
import com.example.launcher.HOME_PAGE
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import com.example.launcher.WallpaperPreset
import com.example.R
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import com.example.ui.components.ICON_SHAPES
import android.graphics.Rect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import com.example.ui.components.detectHoldAndDrag
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.launcher.AppEntry
import com.example.launcher.badgeKey
import com.example.launcher.LauncherUiState
import com.example.launcher.WidgetItem
import com.example.launcher.apps.HOME_ROWS
import com.example.ui.components.AppIconTile
import com.example.ui.components.WidgetBoard
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.IsolaTheme

@Stable
class WidgetActions(
    val onToggleTorch: () -> Unit,
    val onPlayPause: () -> Unit,
    val onSkipNext: () -> Unit,
    val onSkipPrev: () -> Unit,
    val onOpenPlayer: () -> Unit,
    val onStartTimer: (Int) -> Unit,
    val onOpenTimers: () -> Unit,
    val onChooseCity: () -> Unit,
    val onOpenClock: () -> Unit,
    val onAddReminder: (String) -> Unit,
    val onToggleReminder: (String) -> Unit,
    val onDeleteReminder: (String) -> Unit,
    val onCycleWidgetSize: (String) -> Unit,
    val onRemoveWidget: (String) -> Unit,
    val onMoveWidget: (String, Int) -> Unit,
)

@Composable
private fun Tiles(state: LauncherUiState, page: String, actions: WidgetActions, appWidgets: AppWidgets) {
    val runs = remember(state.prefs) { tileRuns(state.prefs.tiles(page)) }
    val own = if (page == HOME_PAGE) state.prefs.homeWidgets else state.prefs.hubWidgets
    runs.forEachIndexed { index, run ->
        val first = index == 0
        val last = index == runs.lastIndex
        key(run.first()) {
            if (run.first().startsWith("s")) appWidgets(run.map { it.drop(1).toInt() }, first, last)
            else PageWidgetBoard(state, run.mapNotNull { tile -> own.firstOrNull { tileOf(it) == tile } }, actions, first, last)
        }
    }
}

/** Disegna i widget di altre app con questi identificativi; dice se il gruppo apre o chiude la pagina. */
typealias AppWidgets = @Composable (ids: List<Int>, isFirst: Boolean, isLast: Boolean) -> Unit

@Composable
private fun PageWidgetBoard(state: LauncherUiState, widgets: List<WidgetItem>, actions: WidgetActions, isFirst: Boolean, isLast: Boolean) {
    WidgetBoard(
        isFirst = isFirst,
        isLast = isLast,
        widgets = widgets,
        isEditMode = state.isEditMode,
        battery = state.battery,
        networkLabel = state.networkLabel,
        torchOn = state.torchOn,
        nowPlaying = state.nowPlaying,
        weather = state.weather,
        weatherCity = state.prefs.weatherCity,
        reminders = state.prefs.reminders,
        onToggleTorch = actions.onToggleTorch,
        onPlayPause = actions.onPlayPause,
        onSkipNext = actions.onSkipNext,
        onSkipPrev = actions.onSkipPrev,
        onOpenPlayer = actions.onOpenPlayer,
        onStartTimer = actions.onStartTimer,
        onOpenTimers = actions.onOpenTimers,
        onChooseCity = actions.onChooseCity,
        onOpenClock = actions.onOpenClock,
        onAddReminder = actions.onAddReminder,
        onToggleReminder = actions.onToggleReminder,
        onDeleteReminder = actions.onDeleteReminder,
        onCycleWidgetSize = actions.onCycleWidgetSize,
        onRemoveWidget = actions.onRemoveWidget,
        onMoveWidget = actions.onMoveWidget,
    )
}

@Composable
fun WidgetHubPage(
    state: LauncherUiState,
    widgetActions: WidgetActions,
    onOpenWidgetPicker: () -> Unit,
    onToggleEditMode: () -> Unit,
    widgets: AppWidgets,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .padding(horizontal = state.prefs.edgeSafeMarginDp.dp).padding(top = 6.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text(textContext.getString(R.string.widget_area), color = Color.White, fontSize = 26.sp,
                fontWeight = FontWeight.Bold, fontFamily = DisplayFontFamily)
            Surface(onClick = onToggleEditMode, shape = RoundedCornerShape(18.dp),
                color = if (state.isEditMode) glass.accentCyan else glass.fillStrong,
                modifier = Modifier.heightIn(min = 48.dp).testTag("hub_edit_toggle")) {
                Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Text(if (state.isEditMode) textContext.getString(R.string.edit_mode_done) else textContext.getString(R.string.edit_2),
                        color = if (state.isEditMode) Color(0xFF041C2B) else Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Tiles(state, WIDGETS_PAGE, widgetActions, widgets)
        Surface(onClick = onOpenWidgetPicker, shape = RoundedCornerShape(20.dp), color = glass.fill,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("hub_add_widget_button")) {
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Add, null, tint = glass.accentCyan)
                Spacer(Modifier.width(8.dp))
                Text(textContext.getString(R.string.add_widget), color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeMainPage(
    state: LauncherUiState,
    badges: Map<String, Int>,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onMoveHomeApp: (String, String) -> Unit,
    onMergeHomeApps: (String, String) -> Unit,
    onOpenFolder: (String) -> Unit,
    widgetActions: WidgetActions,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    systemWidgets: AppWidgets,
    health: HealthIssue? = null,
    onFixHealth: (HealthIssue) -> Unit = {},
    onIgnoreHealth: (HealthIssue) -> Unit = {},
    onSetIconCorner: (Int) -> Unit = {},
    onSelectWallpaper: (WallpaperPreset) -> Unit = {},
    onPickPhoto: () -> Unit = {},
    onIslandTools: () -> Unit = {},
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val haptic = LocalHapticFeedback.current
    val columns = state.prefs.gridColumns.coerceAtLeast(1)
    val homeApps = remember(state.apps, state.prefs.homeApps, state.prefs.homeFolders, columns) {
        val index = state.apps.associateBy { it.uniqueKey }
        val folders = state.prefs.homeFolders.associateBy { it.id }
        state.prefs.homeApps.orEmpty().distinct().mapNotNull { key ->
            val folder = folders[key]
            val apps = folder?.apps?.mapNotNull(index::get) ?: listOfNotNull(index[key])
            if (apps.isEmpty()) null else HomeItem(key, folder, apps)
        }.take(HOME_ROWS * columns)
    }
    val rows = remember(homeApps, columns) { homeApps.chunked(columns) }
    val scroll = rememberScrollState()
    var dragKey by remember { mutableStateOf<String?>(null) }
    var mergeKey by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    val centers = remember { mutableMapOf<String, Offset>() }
    val gridPosition = remember { arrayOf(Offset.Zero) }
    val rootPosition = remember { arrayOf(Offset.Zero) }
    val topBounds = remember { arrayOfNulls<ComposeRect>(1) }
    val tileBounds = remember { mutableMapOf<String, ComposeRect>() }
    val activeApps by rememberUpdatedState(homeApps)
    val moveApp by rememberUpdatedState(onMoveHomeApp)
    val mergeApps by rememberUpdatedState(onMergeHomeApps)
    val openMenu by rememberUpdatedState { app: AppEntry -> if (!state.isEditMode) onOpenAppMenu(app) }
    val touching = remember { booleanArrayOf(false) }
    val openNotifications by rememberUpdatedState(onOpenNotifications)
    val openDrawer by rememberUpdatedState(onOpenDrawer)

    BoxWithConstraints(modifier.fillMaxSize()
        .onGloballyPositioned { rootPosition[0] = it.positionInRoot() }
        .combinedClickable(interactionSource = remember { MutableInteractionSource() }, indication = null,
            onClick = { if (state.isEditMode) onExitEditMode() }, onLongClick = onEnterEditMode,
            // Con la barra di sistema visibile Android trattiene i tocchi in alto: da qui la Island si raggiunge sempre.
            onDoubleClick = if (state.isEditMode) null else onIslandTools)
        .pointerInput(state.isEditMode) {
            if (!state.isEditMode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val rootPoint = down.position + rootPosition[0]
                    if (topBounds[0]?.contains(rootPoint) == true ||
                        activeApps.any { tileBounds[it.key]?.contains(rootPoint - gridPosition[0]) == true }) return@awaitEachGesture
                    var distance = 0f
                    val drag = awaitVerticalTouchSlopOrCancellation(down.id) { change, overSlop ->
                        distance = overSlop
                        change.consume()
                    } ?: return@awaitEachGesture
                    val completed = verticalDrag(drag.id) { change ->
                        distance += change.positionChange().y
                        change.consume()
                    }
                    if (completed) {
                        if (distance > 48.dp.toPx()) openNotifications()
                        else if (distance < -48.dp.toPx()) openDrawer()
                    }
                }
            }
        }) {
        val viewport = maxHeight
        Column(Modifier.fillMaxWidth().verticalScroll(scroll, enabled = scroll.maxValue > 0 && dragKey == null)
            .heightIn(min = viewport).padding(horizontal = state.prefs.edgeSafeMarginDp.dp)
            .padding(top = 6.dp, bottom = 8.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.fillMaxWidth().onGloballyPositioned { topBounds[0] = it.boundsInRoot() },
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.isEditMode) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        // Con i nomi lunghi di alcune lingue i comandi scorrono: Fine resta sempre intero.
                        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            EditActionPill(textContext.getString(R.string.edit_mode_add_widget), Icons.Rounded.Widgets, onOpenWidgetPicker)
                            EditActionPill(textContext.getString(R.string.edit_mode_settings), Icons.Rounded.Tune, onOpenSettings)
                            EditActionPill(textContext.getString(R.string.island), Icons.Rounded.Bolt) { onExitEditMode(); onIslandTools() }
                        }
                        Surface(onClick = onExitEditMode, color = glass.accentCyan, shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("home_edit_done_button")) {
                            Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(textContext.getString(R.string.edit_mode_done), color = Color(0xFF041C2B), fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
                if (state.isEditMode) FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Text(textContext.getString(R.string.edit_mode_wallpaper), color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(end = 2.dp))
                    for ((preset, image) in WALLPAPERS) {
                        val active = state.prefs.wallpaperPreset == preset
                        Image(
                            painterResource(image), textContext.getString(R.string.wallpaper, textContext.getString(preset.labelRes)), contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                                .border(if (active) 2.5.dp else 1.dp, if (active) glass.accentCyan else glass.border, RoundedCornerShape(16.dp))
                                .clickable { onSelectWallpaper(preset) }.testTag("wallpaper_${preset.id}"),
                        )
                    }
                    val photo = state.prefs.wallpaperPreset == WallpaperPreset.CUSTOM
                    Surface(onClick = onPickPhoto, shape = RoundedCornerShape(18.dp), color = if (photo) glass.accentCyan else glass.fillStrong,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("wallpaper_photo")) {
                        val ink = if (photo) Color(0xFF041C2B) else Color.White
                        Row(Modifier.padding(horizontal = 8.dp), Arrangement.Center, Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = ink, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(textContext.getString(R.string.your_photos), color = ink, fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
                if (state.isEditMode) FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Text(textContext.getString(R.string.icons), color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(end = 2.dp))
                    for ((percent, name) in ICON_SHAPES) {
                        val active = kotlin.math.abs(state.prefs.iconCornerPercent - percent) <= 5
                        Surface(onClick = { onSetIconCorner(percent) }, shape = RoundedCornerShape(18.dp),
                            color = if (active) glass.accentCyan else glass.fillStrong,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("icon_shape_$percent")) {
                            val ink = if (active) Color(0xFF041C2B) else Color.White
                            Row(Modifier.padding(horizontal = 8.dp), Arrangement.Center, Alignment.CenterVertically) {
                                Box(Modifier.size(15.dp).background(ink, RoundedCornerShape(percent)))
                                Spacer(Modifier.width(6.dp))
                                Text(textContext.getString(name), color = ink, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
                Tiles(state, HOME_PAGE, widgetActions, systemWidgets)
                if (health != null) {
                    Surface(color = glass.fill, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(textContext.getString(health.textRes), color = Color.White, fontSize = 13.sp)
                                Surface(onClick = { onFixHealth(health) }, color = Color.Transparent,
                                    modifier = Modifier.heightIn(min = 48.dp)) {
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        Text(textContext.getString(R.string.re_enable), color = glass.accentCyan, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                }
                            }
                            IconButton(onClick = { onIgnoreHealth(health) }) {
                                Icon(Icons.Rounded.Close, textContext.getString(R.string.looks_good), tint = Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            if (state.isLoadingApps) {
                Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = glass.accentCyan, modifier = Modifier.size(24.dp))
                }
            } else if (homeApps.isNotEmpty()) {
                val carried = LocalCarriedIcon.current
                DisposableEffect(carried) { onDispose { if (dragKey != null) carried.drop() } }
                Column(Modifier.fillMaxWidth().onGloballyPositioned {
                    gridPosition[0] = it.positionInRoot()
                }
                    .pointerInput(Unit) {
                        var candidate: String? = null
                        var origin = Offset.Zero
                        fun reset() { candidate = null; dragKey = null; mergeKey = null; dragDelta = Offset.Zero; carried.drop() }
                        // Al centro di un'altra icona si crea la cartella; appena di lato si cambia solo posto.
                        fun nearest(point: Offset) = activeApps.minByOrNull { (centers[it.key]?.minus(point) ?: Offset(10000f, 10000f)).getDistance() }
                        detectHoldAndDrag(
                            onTouch = { touching[0] = it },
                            onHold = { start ->
                                candidate = activeApps.firstOrNull { tileBounds[it.key]?.contains(start) == true }?.key
                                origin = candidate?.let(centers::get) ?: start
                                if (candidate != null) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                candidate != null
                            },
                            onDrag = { delta ->
                                val from = candidate
                                if (dragKey == null && delta.getDistance() > viewConfiguration.touchSlop) dragKey = from
                                if (dragKey != null) {
                                    dragDelta = delta
                                    val point = origin + delta
                                    carried.at = gridPosition[0] + point
                                    val over = nearest(point)?.key?.takeIf { key ->
                                        key != from && activeApps.none { it.key == from && it.folder != null } &&
                                            centers[key]?.let { (it - point).getDistance() < 26.dp.toPx() } == true
                                    }
                                    if (over != mergeKey) {
                                        mergeKey = over
                                        carried.merging = over != null
                                        if (over != null) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onEnd = {
                                val from = dragKey
                                val over = mergeKey
                                val target = nearest(origin + dragDelta)?.key
                                val held = activeApps.firstOrNull { it.key == candidate }
                                when {
                                    // Rilasciata senza spostarla: menu dell'app.
                                    from == null -> if (held != null && held.folder == null) openMenu(held.apps.first())
                                    over != null -> { carried.join(); mergeApps(from, over) }
                                    target != null && target != from -> moveApp(from, target)
                                }
                                reset()
                            },
                            onCancel = { reset() },
                        )
                    }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(Modifier.fillMaxWidth().zIndex(if (row.any { it.key == dragKey }) 1f else 0f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { item -> key(item.key) {
                                val dragging = dragKey == item.key
                                val receiving = mergeKey == item.key
                                val grow by animateFloatAsState(if (receiving) 1.14f else 1f, label = "folderHint")
                                Box(Modifier.weight(1f).zIndex(if (dragging) 1f else 0f)
                                    .onGloballyPositioned { coordinates ->
                                        val position = coordinates.positionInRoot() - gridPosition[0]
                                        val width = coordinates.size.width.toFloat()
                                        val height = coordinates.size.height.toFloat()
                                        centers[item.key] = position + Offset(width / 2f, height / 2f)
                                        tileBounds[item.key] = ComposeRect(position.x, position.y, position.x + width, position.y + height)
                                    }.graphicsLayer {
                                        translationX = if (dragging) dragDelta.x else 0f
                                        translationY = if (dragging) dragDelta.y else 0f
                                        scaleX = grow
                                        scaleY = grow
                                    }.background(if (receiving) Color.White.copy(alpha = 0.18f) else Color.Transparent, RoundedCornerShape(22.dp))) {
                                    val app = item.apps.first()
                                    val size = if (columns >= 5) 50.dp else 58.dp
                                    if (item.folder != null) FolderTile(item.folder, item.apps, size, state.prefs.iconCornerPercent, state.prefs.showLabels,
                                        item.apps.distinctBy { badgeKey(it.packageName, it.userSerial) }.sumOf { badges[badgeKey(it.packageName, it.userSerial)] ?: 0 },
                                        onOpen = { if (!state.isEditMode) onOpenFolder(item.key) }, modifier = Modifier.fillMaxWidth())
                                    else
                                    AppIconTile(app, size, state.prefs.iconCornerPercent,
                                        state.prefs.showLabels, state.isEditMode, dragging, badges[badgeKey(app.packageName, app.userSerial)] ?: 0,
                                        onClick = { bounds -> if (!state.isEditMode) onLaunchApp(app, bounds) },
                                        // Col dito ci pensa il gesto della griglia; questo resta per TalkBack.
                                        onLongClick = { if (!touching[0]) openMenu(app) },
                                        modifier = Modifier.fillMaxWidth())
                                }
                            } }
                            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditActionPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, color = IsolaTheme.glass.fillStrong, shape = RoundedCornerShape(18.dp),
        modifier = Modifier.heightIn(min = 48.dp)) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private val WALLPAPERS = listOf(
    WallpaperPreset.AURORA to R.drawable.img_wallpaper_aurora,
    WallpaperPreset.DUSK to R.drawable.img_wallpaper_dusk,
    WallpaperPreset.EMERALD to R.drawable.img_wallpaper_emerald,
)
