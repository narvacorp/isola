package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.AppCategory
import com.example.launcher.AppEntry
import com.example.ui.components.AppIconTile
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.IsolaTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full-height swipe-up App Drawer tailored for tall 20:9 quad-curved pOLED displays (Motorola Edge 60).
 * Supports smooth 1:1 vertical drag-to-close, category chips, instant search, and right-edge A-Z quick jump.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SwipeAppDrawerOverlay(
    visible: Boolean,
    apps: List<AppEntry>,
    gridColumns: Int,
    iconCornerPercent: Int,
    showLabels: Boolean,
    edgeSafeMarginDp: Int,
    activePackages: Set<String>,
    onDismiss: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onPinToDock: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (visible) BackHandler(onBack = onDismiss)

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val glass = IsolaTheme.glass
    val columns = gridColumns.coerceIn(4, 5)
    val edgePad = edgeSafeMarginDp.dp

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    val listState = rememberLazyListState()

    val filtered = remember(apps, query, selectedCategory) {
        apps.filter { app ->
            val matchesQuery = query.isBlank() || app.label.contains(query, ignoreCase = true)
            val matchesCat = selectedCategory == null || app.category == selectedCategory
            matchesQuery && matchesCat
        }
    }

    val groupedByLetter = remember(filtered) {
        filtered.groupBy { it.label.firstOrNull()?.uppercaseChar() ?: '#' }.toSortedMap()
    }
    val letters = remember(groupedByLetter) { groupedByLetter.keys.toList() }

    // Map each letter to its flat LazyColumn item index (header + chunked rows)
    val letterIndexMap = remember(groupedByLetter, columns) {
        val map = mutableMapOf<Char, Int>()
        var cursor = 0
        groupedByLetter.forEach { (letter, list) ->
            map[letter] = cursor
            cursor += 1 + list.chunked(columns).size
        }
        map
    }

    val offsetY = remember { Animatable(2400f) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }

        LaunchedEffect(visible, maxHeightPx) {
            if (visible) {
                offsetY.snapTo(if (offsetY.value > maxHeightPx) maxHeightPx else offsetY.value)
                offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow),
                )
            } else {
                offsetY.animateTo(
                    targetValue = maxHeightPx,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
                )
                query = ""
                selectedCategory = null
            }
        }

        val showContent = visible || offsetY.value < maxHeightPx * 0.98f

        if (showContent) {
            // Subtle OLED dim backdrop behind drawer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1f - (offsetY.value / maxHeightPx)).coerceIn(0f, 1f) * 0.68f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )

            val drawerShape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, offsetY.value.roundToInt().coerceAtLeast(0)) }
                    .statusBarsPadding()
                    .padding(top = 48.dp)
                    .clip(drawerShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xF50A0E19),
                                Color(0xFA04060B),
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.16f), drawerShape)
                    .navigationBarsPadding()
                    .testTag("swipe_app_drawer"),
            ) {
                // Interactive Drag Handle Header (swipe down to close!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(maxHeightPx) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (offsetY.value > maxHeightPx * 0.18f) {
                                            offsetY.animateTo(
                                                maxHeightPx,
                                                spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium),
                                            )
                                            onDismiss()
                                        } else {
                                            offsetY.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { offsetY.animateTo(0f, spring()) }
                                },
                                onVerticalDrag = { _, dragAmount ->
                                    scope.launch {
                                        val next = (offsetY.value + dragAmount).coerceAtLeast(0f)
                                        offsetY.snapTo(next)
                                    }
                                },
                            )
                        }
                        .padding(horizontal = edgePad, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.34f)),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Tutte le app",
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = DisplayFontFamily,
                            )
                            Text(
                                text = "${filtered.size} app",
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 11.sp,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("drawer_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Chiudi app drawer",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }

                // Instant Search Field
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = edgePad)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 14.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Search, null, tint = glass.accentCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 10.dp),
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Cerca tra le app installate…",
                                color = Color.White.copy(alpha = 0.5f),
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
                                .testTag("drawer_search_input"),
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Clear, "Pulisci", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Category Filter Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = edgePad),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("Tutte") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = glass.accentCyan.copy(alpha = 0.28f),
                                selectedLabelColor = Color.White,
                                labelColor = Color.White.copy(alpha = 0.78f),
                            ),
                        )
                    }
                    items(AppCategory.entries) { cat ->
                        val hasAny = remember(apps, cat) { apps.any { it.category == cat } }
                        if (hasAny) {
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cat.accent.copy(alpha = 0.3f),
                                    selectedLabelColor = Color.White,
                                    labelColor = Color.White.copy(alpha = 0.76f),
                                ),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // App Grid + Curved-Safe Right Alphabet Rail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    if (filtered.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = Color.White.copy(alpha = 0.45f), modifier = Modifier.size(44.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Nessuna app trovata", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Prova a cambiare ricerca o categoria.",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = edgePad,
                                end = (edgeSafeMarginDp + 22).dp, // Clearance for A-Z rail + curved edge!
                                top = 4.dp,
                                bottom = 28.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            groupedByLetter.forEach { (letter, appsInLetter) ->
                                item(key = "drawer_hdr_$letter") {
                                    Text(
                                        text = letter.toString(),
                                        color = glass.accentCyan,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 6.dp, top = 6.dp),
                                    )
                                }
                                items(
                                    items = appsInLetter.chunked(columns),
                                    key = { chunk -> "drawer_row_${letter}_${chunk.first().uniqueKey}" },
                                ) { rowApps ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        rowApps.forEach { app ->
                                            AppIconTile(
                                                app = app,
                                                iconSize = if (columns == 5) 50.dp else 56.dp,
                                                iconCornerPercent = iconCornerPercent,
                                                showLabel = showLabels,
                                                isEditMode = false,
                                                hasLiveDot = app.packageName in activePackages,
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = { onPinToDock(app) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(columns - rowApps.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        // Compact Alphabetical Quick-Jump Rail safely inset from right curved glass
                        if (letters.size >= 4) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = (edgeSafeMarginDp - 8).coerceAtLeast(6).dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(vertical = 6.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                letters.take(18).forEach { ch ->
                                    Text(
                                        text = ch.toString(),
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable {
                                                val idx = letterIndexMap[ch] ?: 0
                                                scope.launch { listState.animateScrollToItem(idx) }
                                            }
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
