package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.launcher.IslandType
import com.example.launcher.LauncherUiState
import com.example.ui.components.AppIconTile
import com.example.ui.components.WidgetBoard
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.IsolaTheme
import java.util.Calendar

@Composable
fun WidgetHubPage(
    state: LauncherUiState,
    onToggleTorch: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onToggleTimerPause: () -> Unit,
    onStopTimer: () -> Unit,
    onTriggerIsland: (IslandType) -> Unit,
    onAddReminder: (String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onCycleWidgetSize: (String) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String, Int) -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onToggleEditMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    val timerActivity = remember(state.activities) {
        state.activities.firstOrNull { it.type == IslandType.TIMER }
    }
    val greeting = remember {
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            h < 12 -> "Buongiorno"
            h < 18 -> "Buon pomeriggio"
            else -> "Buonasera"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = state.prefs.edgeSafeMarginDp.dp)
            .padding(top = 6.dp, bottom = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = greeting,
                    color = glass.accentCyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Spazio Widget",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = DisplayFontFamily,
                )
            }
            Surface(
                onClick = onToggleEditMode,
                shape = RoundedCornerShape(18.dp),
                color = if (state.isEditMode) glass.accentCyan else glass.fillStrong,
                modifier = Modifier.testTag("hub_edit_toggle"),
            ) {
                Text(
                    text = if (state.isEditMode) stringResource(R.string.edit_mode_done) else "Modifica",
                    color = if (state.isEditMode) Color(0xFF041C2B) else Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        WidgetBoard(
            widgets = state.prefs.hubWidgets,
            isEditMode = state.isEditMode,
            battery = state.battery,
            networkLabel = state.networkLabel,
            torchOn = state.torchOn,
            musicState = state.musicState,
            currentTrack = state.currentTrack,
            timerActivity = timerActivity,
            reminders = state.prefs.reminders,
            onToggleTorch = onToggleTorch,
            onPlayPause = onPlayPause,
            onSkipNext = onSkipNext,
            onSkipPrev = onSkipPrev,
            onStartTimer = onStartTimer,
            onToggleTimerPause = onToggleTimerPause,
            onStopTimer = onStopTimer,
            onTriggerIsland = onTriggerIsland,
            onAddReminder = onAddReminder,
            onToggleReminder = onToggleReminder,
            onDeleteReminder = onDeleteReminder,
            onCycleWidgetSize = onCycleWidgetSize,
            onRemoveWidget = onRemoveWidget,
            onMoveWidget = onMoveWidget,
        )

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            onClick = onOpenWidgetPicker,
            shape = RoundedCornerShape(20.dp),
            color = glass.fill,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, glass.border, RoundedCornerShape(20.dp))
                .testTag("hub_add_widget_button"),
        ) {
            Row(
                modifier = Modifier.padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = glass.accentCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Aggiungi widget",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeMainPage(
    state: LauncherUiState,
    activePackages: Set<String>,
    onLaunchApp: (AppEntry) -> Unit,
    onSwapHomeApps: (List<String>, String, String) -> Unit,
    onToggleTorch: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onToggleTimerPause: () -> Unit,
    onStopTimer: () -> Unit,
    onTriggerIsland: (IslandType) -> Unit,
    onAddReminder: (String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onCycleWidgetSize: (String) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String, Int) -> Unit,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val columns = state.prefs.gridColumns.coerceIn(4, 5)
    val dockSet = remember(state.prefs.dockPackages) { state.prefs.dockPackages.toSet() }
    val timerActivity = remember(state.activities) {
        state.activities.firstOrNull { it.type == IslandType.TIMER }
    }
    val homeApps = remember(state.apps, dockSet, state.prefs.homeAppOrder) {
        val eligible = state.apps.filterNot { it.packageName in dockSet }
        val orderMap = state.prefs.homeAppOrder.withIndex().associate { (i, pkg) -> pkg to i }
        eligible.sortedWith(
            compareBy<AppEntry> { orderMap[it.packageName] ?: Int.MAX_VALUE }
                .thenBy { it.label.lowercase() }
        ).take(20)
    }
    val homeKeys = remember(homeApps) { homeApps.map { it.packageName } }

    var draggingPkg by remember { mutableStateOf<String?>(null) }
    var dragDelta by remember { mutableStateOf(Offset.Zero) }
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    val slotCenters = remember { mutableStateMapOf<String, Offset>() }
    val currentHomeKeys by rememberUpdatedState(homeKeys)
    val currentOnSwapHomeApps by rememberUpdatedState(onSwapHomeApps)
    val swapThresholdPx = with(LocalDensity.current) { 38.dp.toPx() }
    val pickThresholdPx = with(LocalDensity.current) { 52.dp.toPx() }

    val dynamicBottomPad = 6.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (state.isEditMode) onExitEditMode() },
                onLongClick = onEnterEditMode,
            ),
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState(), enabled = draggingPkg == null)
                .heightIn(min = viewportHeight)
                .padding(horizontal = state.prefs.edgeSafeMarginDp.dp)
                .padding(top = 6.dp, bottom = dynamicBottomPad),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top section: Edit Mode bar + Home Widgets (keeps app icons anchored cleanly at the bottom)
            Column(modifier = Modifier.fillMaxWidth()) {
                if (state.isEditMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EditActionPill("+ Widget", Icons.Rounded.Widgets, glass.fillStrong) {
                            onOpenWidgetPicker()
                        }
                        EditActionPill("Opzioni", Icons.Rounded.Tune, glass.fillStrong) {
                            onOpenSettings()
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            onClick = onExitEditMode,
                            shape = RoundedCornerShape(18.dp),
                            color = glass.accentCyan,
                            modifier = Modifier.testTag("home_edit_done_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Check, null, tint = Color(0xFF041C2B), modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(R.string.edit_mode_done),
                                    color = Color(0xFF041C2B),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                if (state.prefs.homeWidgets.isNotEmpty()) {
                    WidgetBoard(
                        widgets = state.prefs.homeWidgets,
                        isEditMode = state.isEditMode,
                        battery = state.battery,
                        networkLabel = state.networkLabel,
                        torchOn = state.torchOn,
                        musicState = state.musicState,
                        currentTrack = state.currentTrack,
                        timerActivity = timerActivity,
                        reminders = state.prefs.reminders,
                        onToggleTorch = onToggleTorch,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrev = onSkipPrev,
                        onStartTimer = onStartTimer,
                        onToggleTimerPause = onToggleTimerPause,
                        onStopTimer = onStopTimer,
                        onTriggerIsland = onTriggerIsland,
                        onAddReminder = onAddReminder,
                        onToggleReminder = onToggleReminder,
                        onDeleteReminder = onDeleteReminder,
                        onCycleWidgetSize = onCycleWidgetSize,
                        onRemoveWidget = onRemoveWidget,
                        onMoveWidget = onMoveWidget,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }

        when {
            state.isLoadingApps -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = glass.accentCyan)
            }
            homeApps.isEmpty() -> Surface(
                shape = RoundedCornerShape(24.dp),
                color = glass.fillStrong,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Android, null, tint = glass.accentCyan, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Nessuna app trovata", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Esplora lo Spazio Widget o il Centro Controllo.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                    )
                }
            }
            else -> {
                val rows = remember(homeApps, columns) { homeApps.chunked(columns) }
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { gridOrigin = it.positionInRoot() }
                        .pointerInput(state.isEditMode) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startOffset ->
                                    val hit = currentHomeKeys
                                        .mapNotNull { pkg ->
                                            val c = slotCenters[pkg] ?: return@mapNotNull null
                                            pkg to (c - startOffset).getDistance()
                                        }
                                        .minByOrNull { it.second }
                                    if (hit != null && hit.second <= pickThresholdPx) {
                                        if (!state.isEditMode) onEnterEditMode()
                                        draggingPkg = hit.first
                                        dragDelta = Offset.Zero
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDragEnd = {
                                    draggingPkg = null
                                    dragDelta = Offset.Zero
                                },
                                onDragCancel = {
                                    draggingPkg = null
                                    dragDelta = Offset.Zero
                                },
                                onDrag = { change, amount ->
                                    val curPkg = draggingPkg ?: return@detectDragGesturesAfterLongPress
                                    change.consume()
                                    dragDelta += amount
                                    val originCenter = slotCenters[curPkg] ?: return@detectDragGesturesAfterLongPress
                                    val fingerCenter = originCenter + dragDelta
                                    val nearest = currentHomeKeys
                                        .filter { it != curPkg }
                                        .mapNotNull { pkg ->
                                            val c = slotCenters[pkg] ?: return@mapNotNull null
                                            val dist = (c - fingerCenter).getDistance()
                                            pkg to (dist to c)
                                        }
                                        .minByOrNull { it.second.first }
                                    if (nearest != null && nearest.second.first < swapThresholdPx) {
                                        val targetPkg = nearest.first
                                        val targetCenter = nearest.second.second
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnSwapHomeApps(currentHomeKeys, curPkg, targetPkg)
                                        slotCenters[curPkg] = targetCenter
                                        slotCenters[targetPkg] = originCenter
                                        dragDelta -= (targetCenter - originCenter)
                                    }
                                },
                            )
                        },
                ) {
                    rows.forEach { rowApps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowApps.forEach { app ->
                                val isThisDragging = draggingPkg == app.packageName
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .zIndex(if (isThisDragging) 20f else 0f)
                                        .onGloballyPositioned { coords ->
                                            val pos = coords.positionInRoot() - gridOrigin
                                            slotCenters[app.packageName] = Offset(
                                                pos.x + coords.size.width / 2f,
                                                pos.y + coords.size.height / 2f,
                                            )
                                        }
                                        .graphicsLayer {
                                            translationX = if (isThisDragging) dragDelta.x else 0f
                                            translationY = if (isThisDragging) dragDelta.y else 0f
                                        },
                                ) {
                                    AppIconTile(
                                        app = app,
                                        iconSize = if (columns == 5) 50.dp else 58.dp,
                                        iconCornerPercent = state.prefs.iconCornerPercent,
                                        showLabel = state.prefs.showLabels,
                                        isEditMode = state.isEditMode,
                                        isDragging = isThisDragging,
                                        hasLiveDot = app.packageName in activePackages,
                                        onClick = { if (!state.isEditMode) onLaunchApp(app) },
                                        onLongClick = onEnterEditMode,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            repeat(columns - rowApps.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun EditActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun AppLibraryPage(
    state: LauncherUiState,
    onLaunchApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    var query by remember { mutableStateOf("") }
    var listMode by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val filtered = remember(state.apps, query) {
        if (query.isBlank()) state.apps
        else state.apps.filter { it.label.contains(query, ignoreCase = true) }
    }
    val groupedByCategory = remember(filtered) {
        filtered.groupBy { it.category }.toSortedMap(compareBy { it.ordinal })
    }
    val listSource = remember(filtered, selectedCategory) {
        if (selectedCategory != null) filtered.filter { it.category == selectedCategory } else filtered
    }
    val groupedAlpha = remember(listSource) {
        listSource.groupBy { it.label.firstOrNull()?.uppercaseChar() ?: '#' }.toSortedMap()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = state.prefs.edgeSafeMarginDp.dp)
            .padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = stringResource(R.string.library_title),
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = DisplayFontFamily,
            )
            Text(
                text = "${state.apps.size} app",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(glass.fillStrong)
                .border(1.dp, glass.border, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_hint),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 14.sp,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(glass.accentCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(Icons.Rounded.Clear, "Pulisci", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !listMode && selectedCategory == null,
                onClick = {
                    listMode = false
                    selectedCategory = null
                },
                label = { Text(stringResource(R.string.library_mode_categories)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = glass.accentCyan.copy(alpha = 0.28f),
                    selectedLabelColor = Color.White,
                    labelColor = Color.White.copy(alpha = 0.78f),
                ),
            )
            FilterChip(
                selected = listMode,
                onClick = {
                    listMode = true
                    selectedCategory = null
                },
                label = { Text(stringResource(R.string.library_mode_list)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = glass.accentCyan.copy(alpha = 0.28f),
                    selectedLabelColor = Color.White,
                    labelColor = Color.White.copy(alpha = 0.78f),
                ),
            )
            if (selectedCategory != null) {
                FilterChip(
                    selected = true,
                    onClick = { selectedCategory = null },
                    label = { Text("${selectedCategory!!.label} ×") },
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            filtered.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(stringResource(R.string.empty_search_title), color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.empty_search_desc), color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                }
            }
            listMode || query.isNotBlank() || selectedCategory != null -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    groupedAlpha.forEach { (letter, appsInLetter) ->
                        item(key = "header_$letter") {
                            Text(
                                text = letter.toString(),
                                color = glass.accentCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 2.dp),
                            )
                        }
                        items(appsInLetter, key = { it.uniqueKey }) { app ->
                            AppListRow(
                                app = app,
                                iconCornerPercent = state.prefs.iconCornerPercent,
                                onClick = { onLaunchApp(app) },
                            )
                        }
                    }
                }
            }
            else -> {
                val categoryEntries = groupedByCategory.entries.toList()
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 120.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(categoryEntries.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { (category, apps) ->
                                CategoryFolderCard(
                                    category = category,
                                    apps = apps,
                                    iconCornerPercent = state.prefs.iconCornerPercent,
                                    onLaunchApp = onLaunchApp,
                                    onOpenCategory = { selectedCategory = category },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryFolderCard(
    category: AppCategory,
    apps: List<AppEntry>,
    iconCornerPercent: Int,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenCategory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    val shape = RoundedCornerShape(26.dp)
    val overflow = (apps.size - 4).coerceAtLeast(0)

    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        glass.fillStrong,
                        category.accent.copy(alpha = 0.14f),
                    )
                )
            )
            .border(1.dp, category.accent.copy(alpha = 0.28f), shape)
            .clickable { onOpenCategory() }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val top4 = apps.take(4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniAppSlot(top4.getOrNull(0), iconCornerPercent, onLaunchApp, null, Modifier.weight(1f))
                MiniAppSlot(top4.getOrNull(1), iconCornerPercent, onLaunchApp, null, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniAppSlot(top4.getOrNull(2), iconCornerPercent, onLaunchApp, null, Modifier.weight(1f))
                MiniAppSlot(
                    app = top4.getOrNull(3),
                    iconCornerPercent = iconCornerPercent,
                    onLaunchApp = if (overflow > 0) ({ onOpenCategory() }) else onLaunchApp,
                    overflowBadge = if (overflow > 0) "+$overflow" else null,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = category.label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniAppSlot(
    app: AppEntry?,
    iconCornerPercent: Int,
    onLaunchApp: (AppEntry) -> Unit,
    overflowBadge: String?,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(14, 50))
    if (app == null) {
        Spacer(modifier = modifier.height(50.dp))
        return
    }
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(Color.Transparent)
            .clickable { onLaunchApp(app) },
        contentAlignment = Alignment.Center,
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(Icons.Rounded.Android, app.label, tint = Color.White)
        }
        if (overflowBadge != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(overflowBadge, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AppListRow(
    app: AppEntry,
    iconCornerPercent: Int,
    onClick: () -> Unit,
) {
    val glass = IsolaTheme.glass
    val iconShape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(14, 50))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(glass.fill)
            .border(0.75.dp, glass.border, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(iconShape)
                .background(Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(Icons.Rounded.Android, app.label, tint = Color.White)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.category.label,
                color = app.category.accent.copy(alpha = 0.9f),
                fontSize = 11.sp,
            )
        }
    }
}
