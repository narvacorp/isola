package com.example.ui.screens

import com.example.ui.island.EyeScene
import com.example.ui.island.LocalEyeStage
import kotlinx.coroutines.delay
import com.example.R
import com.example.launcher.apps.formatCalculation
import com.example.localizedContext

import com.example.launcher.apps.normalizedLabel
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import com.example.launcher.apps.searchHints
import com.example.launcher.apps.SearchHint
import com.example.launcher.apps.QuickAction
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.badgeKey
import com.example.launcher.apps.byUsage
import com.example.launcher.apps.search
import com.example.ui.components.AppIconTile
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.IsolaTheme

private sealed interface DrawerItem {
    val key: String
    data class Header(val letter: String) : DrawerItem { override val key = "header_$letter" }
    data class Apps(val apps: List<AppEntry>, val section: String, val slots: Int) : DrawerItem {
        override val key = "${section}_${apps.first().uniqueKey}"
    }
}

@Composable
fun SwipeAppDrawerOverlay(
    visible: Boolean,
    apps: List<AppEntry>,
    gridColumns: Int,
    iconCornerPercent: Int,
    showLabels: Boolean,
    edgeSafeMarginDp: Int,
    badges: Map<String, Int>,
    usageRanking: List<String>,
    onDismiss: () -> Unit,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onSearchGoogle: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialCategory: AppCategory? = null,
    newsContent: @Composable () -> Unit = {},
    instantSearch: Boolean = false,
    onQuickAction: (QuickAction) -> Unit = {},
    onStartTimer: (Int) -> Unit = {},
) {
    val textContext = localizedContext()
    if (!visible) return
    BackHandler(onBack = onDismiss)
    val glass = IsolaTheme.glass
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val columns = gridColumns.coerceIn(4, 5)
    val edgePad = edgeSafeMarginDp.dp
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var showNews by remember { mutableStateOf(false) }
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    val inCategory = remember(apps, category) { if (category == null) apps else apps.filter { it.category == category } }
    val filtered = remember(inCategory, query, usageRanking) { search(inCategory, query, usageRanking) }
    val mostUsed = remember(inCategory, usageRanking) {
        val index = inCategory.associateBy { it.uniqueKey }
        usageRanking.distinct().mapNotNull(index::get).take(columns)
    }
    val rows = remember(filtered, query.isBlank(), mostUsed, columns, category) {
        buildList<DrawerItem> {
            if (query.isBlank() && category != null) {
                // Una raccolta e breve: niente lettere, prima le piu usate.
                filtered.byUsage(usageRanking).chunked(columns).forEach { add(DrawerItem.Apps(it, "category", columns)) }
            } else if (query.isBlank()) {
                if (mostUsed.isNotEmpty()) {
                    add(DrawerItem.Header(textContext.getString(R.string.most_used)))
                    add(DrawerItem.Apps(mostUsed, "used", columns))
                }
                val grouped = filtered.sortedWith(compareBy<AppEntry> { normalizedLabel(it.label) }.thenBy { it.uniqueKey })
                    .groupBy { normalizedLabel(it.label).firstOrNull()?.takeIf { it in 'a'..'z' }?.uppercaseChar()?.toString() ?: "#" }
                    .toSortedMap()
                for ((letter, entries) in grouped) {
                    add(DrawerItem.Header(letter))
                    entries.chunked(columns).forEach { add(DrawerItem.Apps(it, letter, columns)) }
                }
            } else {
                filtered.chunked(columns).forEach { add(DrawerItem.Apps(it, "search", columns)) }
            }
        }
    }
    val letterIndex = remember(rows) {
        rows.mapIndexedNotNull { index, row ->
            (row as? DrawerItem.Header)?.letter?.takeIf { it.length == 1 }?.let { it to index }
        }.toMap()
    }
    val letters = remember(letterIndex) { letterIndex.keys.toList() }
    val iconBounds = remember { mutableMapOf<String, Rect>() }
    val firstRow = remember(rows) { rows.filterIsInstance<DrawerItem.Apps>().firstOrNull() }
    LaunchedEffect(query) { listState.scrollToItem(0) }
    val hints = remember(query) { searchHints(query) }
    // Una ricerca a vuoto: gli occhi cercano anche loro, una volta, quando chi scrive si ferma.
    val stage = LocalEyeStage.current
    val nothing = query.isNotBlank() && filtered.isEmpty() && hints.isEmpty()
    LaunchedEffect(nothing) { if (nothing) { delay(500); stage.play(EyeScene.NOT_FOUND) } }
    // Chi cerca ancora dopo un secondo si merita un aiuto. Chi trova subito non vede nulla.
    val searching = query.isNotBlank()
    DisposableEffect(searching) { onDispose { stage.stopSearching() } }
    val inVain by rememberUpdatedState(nothing)
    LaunchedEffect(searching) { if (searching) { delay(1_000); if (!inVain) stage.play(EyeScene.SEARCH) } }
    val searchFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        if (instantSearch && initialCategory == null) runCatching {
            searchFocus.requestFocus()
            keyboard?.show()
        }
    }
    // Chi scorre vuole vedere le app: la tastiera si fa da parte.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress && query.isEmpty() }.collect { if (it) keyboard?.hide() }
    }
    fun run(hint: SearchHint) = when (hint) {
        is SearchHint.Command -> onQuickAction(hint.action)
        is SearchHint.StartTimer -> onStartTimer(hint.minutes)
        is SearchHint.Result -> Unit
    }

    var dragOffset by remember { mutableFloatStateOf(0f) }
    val dismiss by rememberUpdatedState(onDismiss)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val heightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val closeThreshold = with(density) { 100.dp.toPx() }
        val velocityThreshold = with(density) { 700.dp.toPx() }
        suspend fun settle(velocity: Float) {
            if (dragOffset > closeThreshold || (dragOffset > 0f && velocity > velocityThreshold)) {
                dismiss()
            } else if (dragOffset > 0f) {
                animate(dragOffset, 0f, animationSpec = spring()) { value, _ -> dragOffset = value.coerceAtLeast(0f) }
            }
        }
        val connection = remember(listState, heightPx, closeThreshold, velocityThreshold) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput || (dragOffset == 0f && (available.y <= 0f || listState.canScrollBackward))) return Offset.Zero
                    val old = dragOffset
                    dragOffset = (old + available.y).coerceIn(0f, heightPx)
                    return Offset(0f, dragOffset - old)
                }
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (source != NestedScrollSource.UserInput || available.y <= 0f || listState.canScrollBackward) return Offset.Zero
                    val old = dragOffset
                    dragOffset = (old + available.y).coerceAtMost(heightPx)
                    return Offset(0f, dragOffset - old)
                }
                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (dragOffset <= 0f) return Velocity.Zero
                    settle(available.y)
                    return Velocity(0f, available.y)
                }
            }
        }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = (1f - dragOffset / heightPx).coerceIn(0f, 1f) }
            .background(Color.Black.copy(alpha = 0.68f)))
        val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        Column(Modifier.fillMaxSize().graphicsLayer { translationY = dragOffset }
            .statusBarsPadding().padding(top = 48.dp).clip(shape).background(Color(0xFA0A0E19))
            .border(1.dp, glass.border, shape).navigationBarsPadding().imePadding().testTag("swipe_app_drawer")) {
            Column(Modifier.fillMaxWidth().draggable(
                state = rememberDraggableState { amount -> dragOffset = (dragOffset + amount).coerceIn(0f, heightPx) },
                orientation = Orientation.Vertical, onDragStopped = { settle(it) },
            ).padding(horizontal = edgePad, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(42.dp).height(4.dp).background(Color.White.copy(alpha = 0.35f), CircleShape))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        if (category == null) Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            DrawerTab(textContext.getString(R.string.apps), !showNews) { showNews = false }
                            DrawerTab(textContext.getString(R.string.news), showNews) { showNews = true }
                        } else {
                            Text(textContext.getString(category!!.labelRes), fontFamily = DisplayFontFamily, fontSize = 24.sp,
                                color = Color.White, fontWeight = FontWeight.Bold)
                            Text(textContext.resources.getQuantityString(R.plurals.apps_2, filtered.size, filtered.size), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                    }
                    if (category != null) TextButton(onClick = { category = null }) {
                        Text(textContext.getString(R.string.show_all), color = glass.accentCyan)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("drawer_close_button")) {
                        Icon(Icons.Rounded.KeyboardArrowDown, textContext.getString(R.string.close_app_list), tint = Color.White)
                    }
                }
            }
            if (!showNews && hints.isNotEmpty()) HintRows(hints, Modifier.padding(horizontal = edgePad), ::run)
            if (showNews) {
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = edgePad).padding(bottom = 24.dp)) { newsContent() }
            } else if (filtered.isEmpty()) {
                Column(Modifier.fillMaxWidth().weight(1f).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.Search, null, tint = glass.accentCyan, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(12.dp))
                    if (hints.isEmpty()) Text(textContext.getString(R.string.no_apps_found), color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Surface(onClick = { onSearchGoogle(query) }, shape = RoundedCornerShape(18.dp), color = glass.fillStrong,
                        modifier = Modifier.heightIn(min = 48.dp)) {
                        Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                            Text(textContext.getString(R.string.search_google), color = glass.accentCyan, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().weight(1f).padding(start = edgePad,
                    end = if (letters.isEmpty()) edgePad else 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxHeight().nestedScroll(connection),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(rows, key = { it.key }, contentType = { if (it is DrawerItem.Header) "header" else "apps" }) { row ->
                            when (row) {
                                is DrawerItem.Header -> Text(row.letter, color = glass.accentCyan,
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
                                is DrawerItem.Apps -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    row.apps.forEach { app -> key(app.uniqueKey) {
                                        AppIconTile(app, if (columns == 5) 48.dp else 54.dp, iconCornerPercent, showLabels,
                                            isEditMode = false, badgeCount = badges[badgeKey(app.packageName, app.userSerial)] ?: 0,
                                            onClick = { onLaunchApp(app, it) }, onLongClick = { onOpenAppMenu(app) },
                                            modifier = Modifier.weight(1f),
                                            onBoundsChanged = { iconBounds[app.uniqueKey] = it })
                                    } }
                                    repeat(row.slots - row.apps.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    if (letters.isNotEmpty()) {
                        Column(Modifier.width(48.dp).fillMaxHeight(0.94f).clip(RoundedCornerShape(18.dp))
                            .semantics {
                                contentDescription = textContext.getString(R.string.alphabetical_app_index)
                                customActions = letters.map { letter -> CustomAccessibilityAction(textContext.getString(R.string.jump_to, letter)) {
                                    listState.requestScrollToItem(letterIndex.getValue(letter)); true
                                } }
                            }.pointerInput(letters, letterIndex) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    var last = -1
                                    fun select(y: Float) {
                                        val index = (y / size.height * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                        if (index != last) {
                                            last = index
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            listState.requestScrollToItem(letterIndex.getValue(letters[index]))
                                        }
                                    }
                                    select(down.position.y)
                                    down.consume()
                                    do {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.pressed) select(change.position.y)
                                        change.consume()
                                    } while (change.pressed)
                                }
                            }, horizontalAlignment = Alignment.CenterHorizontally) {
                            letters.forEach { letter -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(letter, color = Color.White.copy(alpha = 0.72f), fontSize = 10.sp, fontWeight = FontWeight.Medium)
                            } }
                        }
                    }
                }
            }
            if (!showNews) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(horizontal = edgePad).heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(22.dp)).background(glass.fillStrong).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, null, tint = glass.accentCyan)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f).heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(textContext.getString(R.string.search_apps_run_commands_or_calculate), color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                        BasicTextField(query, { query = it }, singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(glass.accentCyan),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                val first = firstRow?.apps?.firstOrNull()
                                if (first != null) {
                                    val bounds = iconBounds[first.uniqueKey]?.takeIf {
                                        listState.layoutInfo.visibleItemsInfo.any { item -> item.key == firstRow?.key }
                                    }
                                    onLaunchApp(first, bounds)
                                }
                                else hints.firstOrNull()?.let(::run)
                                // Mai sul web da solo: serve il tasto "Cerca su Google".
                            }),
                            decorationBox = { inner ->
                                Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { inner() }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).focusRequester(searchFocus).semantics { contentDescription = textContext.getString(R.string.search_apps) }.testTag("drawer_search_input"))
                    }
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Clear, textContext.getString(R.string.clear_search), tint = Color.White)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun DrawerTab(label: String, active: Boolean, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clickable(role = Role.Tab, onClick = onClick).semantics { selected = active },
        contentAlignment = Alignment.Center) {
        Text(label, fontFamily = DisplayFontFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = if (active) 1f else 0.45f))
    }
}


@Composable
private fun HintRows(hints: List<SearchHint>, modifier: Modifier, onRun: (SearchHint) -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    Column(modifier.fillMaxWidth().padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (hint in hints) {
            val (icon, text) = when (hint) {
                is SearchHint.Command -> (if (hint.action == QuickAction.TORCH) Icons.Rounded.FlashlightOn else Icons.Rounded.Tune) to textContext.getString(hint.action.titleRes)
                is SearchHint.StartTimer -> Icons.Rounded.Timer to textContext.getString(R.string.start_a_min_timer, hint.minutes)
                is SearchHint.Result -> Icons.Rounded.Calculate to textContext.getString(R.string.calculator_result, formatCalculation(hint.value, textContext.resources.configuration.locales[0]))
            }
            Surface(onClick = { onRun(hint) }, enabled = hint !is SearchHint.Result, shape = RoundedCornerShape(18.dp), color = glass.fillStrong,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("search_hint")) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = glass.accentCyan)
                    Spacer(Modifier.width(14.dp))
                    Text(text, color = Color.White, fontSize = if (hint is SearchHint.Result) 22.sp else 15.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
