package com.example.ui.components

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.geometry.Offset
import com.example.ui.island.LocalCarriedIcon
import com.example.localizedContext

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.animation.core.tween
import android.graphics.Rect
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.R
import com.example.launcher.AppEntry
import com.example.launcher.badgeKey
import com.example.launcher.WallpaperPreset
import com.example.launcher.apps.DOCK_SLOTS
import com.example.ui.theme.IsolaTheme
import kotlin.math.roundToInt

@Composable
fun WallpaperBackdrop(
    preset: WallpaperPreset,
    customUri: String,
    dimmed: Boolean,
    modifier: Modifier = Modifier,
) {
    val dim by animateFloatAsState(if (dimmed) 0.5f else 0f, tween(800), label = "nightDim")
    Box(modifier = modifier.fillMaxSize().drawWithContent { drawContent(); if (dim > 0f) drawRect(Color.Black, alpha = dim) }) {
        if (preset == WallpaperPreset.CUSTOM && customUri.isNotBlank()) {
            AsyncImage(
                model = customUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                error = painterResource(R.drawable.img_wallpaper_aurora),
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val resId = when (preset) {
                WallpaperPreset.DUSK -> R.drawable.img_wallpaper_dusk
                WallpaperPreset.EMERALD -> R.drawable.img_wallpaper_emerald
                else -> R.drawable.img_wallpaper_aurora
            }
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x5A050812), Color(0x1C060913), Color(0x70050812)),
                    )
                ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppEntry,
    iconSize: Dp,
    iconCornerPercent: Int,
    showLabel: Boolean,
    isEditMode: Boolean,
    isDragging: Boolean = false,
    badgeCount: Int = 0,
    onClick: (Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBoundsChanged: ((Rect) -> Unit)? = null,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        when { isDragging -> 1.08f; pressed -> 0.94f; else -> 1f },
        spring(stiffness = Spring.StiffnessMedium), label = "iconScale",
    )
    // La posizione non e stato UI: serve solo quando si avvia l'app.
    val sourceBounds = remember(app.uniqueKey) { arrayOfNulls<Rect>(1) }
    val shape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(6, 50))
    Column(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .combinedClickable(interactionSource = interaction, indication = null,
                onClick = { onClick(sourceBounds[0]) }, onLongClick = onLongClick)
            .semantics { contentDescription = app.label }
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("app_icon_${app.uniqueKey}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(iconSize).graphicsLayer { scaleX = scale; scaleY = scale }
                .onGloballyPositioned { coordinates ->
                    val b = coordinates.boundsInWindow()
                    val rect = Rect(b.left.roundToInt(), b.top.roundToInt(), b.right.roundToInt(), b.bottom.roundToInt())
                    sourceBounds[0] = rect
                    onBoundsChanged?.invoke(rect)
                },
        ) {
            Box(
                Modifier.fillMaxSize().clip(shape)
                    .background(if (app.icon == null) glass.fillStrong else Color.Transparent)
                    .then(if (isEditMode) Modifier.border(1.dp, glass.border, shape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (app.icon != null) {
                    Image(app.icon, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                } else {
                    Icon(Icons.Rounded.Android, null, Modifier.size(iconSize * 0.55f), tint = Color.White)
                }
            }
            if (app.isWorkProfile) {
                Box(Modifier.align(Alignment.BottomEnd).size(18.dp).background(Color(0xFF172235), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Work, textContext.getString(R.string.work_profile), Modifier.size(11.dp), tint = Color.White)
                }
            }
            if (badgeCount > 0) CountBadge(badgeCount, Modifier.align(Alignment.TopEnd).offset(x = 7.dp, y = (-7).dp))
        }
        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(app.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                style = iconLabelStyle)
        }
    }
}

/** Contatore delle notifiche: un piccolo rimbalzo quando il numero cambia, poi resta fermo. */
@Composable
internal fun CountBadge(count: Int, modifier: Modifier) {
    val textContext = localizedContext()
    val scale = remember { Animatable(1f) }
    val shown = remember { intArrayOf(count) }
    LaunchedEffect(count) {
        if (shown[0] == count) return@LaunchedEffect
        shown[0] = count
        scale.snapTo(0.6f)
        scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f))
    }
    Box(
        modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .shadow(5.dp, CircleShape, ambientColor = BadgeRed, spotColor = BadgeRed)
            .background(Color.White, CircleShape).padding(1.5.dp)
            .background(BadgeBrush, CircleShape)
            .sizeIn(minWidth = 19.dp, minHeight = 19.dp).padding(horizontal = 5.dp)
            .semantics { contentDescription = textContext.resources.getQuantityString(R.plurals.notifications, count, count) },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 99) "99+" else count.toString(), color = Color.White, fontSize = 11.sp, lineHeight = 11.sp,
            fontWeight = FontWeight.Bold, style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        )
    }
}

/** Forme rapide delle icone: arrotondamento in percentuale e nome. */
val ICON_SHAPES = listOf(8 to R.string.square, 28 to R.string.rounded, 50 to R.string.round)

private val BadgeRed = Color(0xFFE11D48)
private val BadgeBrush = Brush.linearGradient(listOf(Color(0xFFFF7A59), Color(0xFFF43F5E), BadgeRed))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatingGlassDock(
    dockApps: List<AppEntry?>,
    badges: Map<String, Int>,
    iconCornerPercent: Int,
    edgeSafeMarginDp: Int = 20,
    dockHeightDp: Int = 74,
    dockBottomOffsetDp: Int = 10,
    isEditMode: Boolean,
    onLaunchApp: (AppEntry, Rect?) -> Unit,
    onOpenAppMenu: (AppEntry) -> Unit,
    onEditSlot: (Int) -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    onChangeHeight: (Int) -> Unit,
    onChangeBottomOffset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val apps = remember(dockApps, isEditMode) {
        val entries = dockApps.take(DOCK_SLOTS)
        if (isEditMode) entries else entries.filterNotNull()
    }
    val slots = if (isEditMode) DOCK_SLOTS else apps.size
    val currentApps by rememberUpdatedState(apps)
    val swap by rememberUpdatedState(onSwapSlots)
    val changeBottom by rememberUpdatedState(onChangeBottomOffset)
    val currentBottom by rememberUpdatedState(dockBottomOffsetDp)
    var draggingKey by remember { mutableStateOf<String?>(null) }
    val carried = LocalCarriedIcon.current
    DisposableEffect(isEditMode) { onDispose { if (draggingKey != null) { draggingKey = null; carried.drop() } } }
    val rootCenters = remember { mutableMapOf<String, Offset>() }
    var dragX by remember { mutableFloatStateOf(0f) }
    val centers = remember { mutableMapOf<String, Float>() }
    val shape = RoundedCornerShape((dockHeightDp * 0.42f).coerceIn(24f, 38f).dp)

    Column(modifier.fillMaxWidth().navigationBarsPadding()
        .padding(horizontal = edgeSafeMarginDp.dp).padding(bottom = dockBottomOffsetDp.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        if (isEditMode) {
            Surface(shape = RoundedCornerShape(20.dp), color = glass.fillStrong,
                modifier = Modifier.padding(bottom = 8.dp).testTag("dock_edit_bar")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onChangeHeight((dockHeightDp - 6).coerceIn(60, 104)) },
                        modifier = Modifier.testTag("dock_height_minus")) {
                        Icon(Icons.Rounded.Remove, textContext.getString(R.string.reduce_dock_height), tint = Color.White)
                    }
                    Box(Modifier.size(48.dp).pointerInput(density) {
                        var start = 0
                        var delta = 0f
                        detectVerticalDragGestures(onDragStart = { start = currentBottom; delta = 0f },
                            onVerticalDrag = { change, amount ->
                                change.consume(); delta -= amount
                                changeBottom((start + with(density) { delta.toDp().value }.roundToInt()).coerceIn(0, 120))
                            })
                    }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DragHandle, textContext.getString(R.string.move_the_dock), tint = glass.accentCyan)
                    }
                    Text(textContext.getString(R.string.dimension_dp, dockHeightDp), color = Color.White, fontSize = 12.sp)
                    IconButton(onClick = { onChangeHeight((dockHeightDp + 6).coerceIn(60, 104)) },
                        modifier = Modifier.testTag("dock_height_plus")) {
                        Icon(Icons.Rounded.Add, textContext.getString(R.string.increase_dock_height), tint = Color.White)
                    }
                }
            }
        }
        if (slots > 0) {
            BoxWithConstraints(Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
                val iconSize = minOf(56.dp, (dockHeightDp - 12).dp, (maxWidth - 16.dp) / slots - 4.dp).coerceAtLeast(32.dp)
                Row(Modifier.fillMaxWidth().height(dockHeightDp.dp).clip(shape)
                    // Trasparente: si vede solo mentre la si modifica.
                    .then(if (isEditMode) Modifier.background(glass.dockFill).border(1.dp, glass.accentCyan.copy(alpha = 0.5f), shape) else Modifier)
                    .padding(horizontal = 8.dp).testTag("launcher_dock"),
                    horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    repeat(slots) { slot ->
                        val app = apps.getOrNull(slot)
                        key(app?.uniqueKey ?: "empty_$slot") {
                            val dragging = app != null && draggingKey == app.uniqueKey
                            Box(Modifier.weight(1f).zIndex(if (dragging) 1f else 0f)
                                .then(if (app != null && isEditMode) Modifier
                                    .onGloballyPositioned {
                                        centers[app.uniqueKey] = it.positionInParent().x + it.size.width / 2f
                                        rootCenters[app.uniqueKey] = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)
                                    }
                                    .pointerInput(app.uniqueKey) {
                                        var origin = 0f
                                        detectHorizontalDragGestures(
                                            onDragStart = {
                                                origin = centers[app.uniqueKey] ?: 0f
                                                draggingKey = app.uniqueKey
                                                dragX = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onHorizontalDrag = { change, amount -> change.consume(); dragX += amount; carried.at = rootCenters[app.uniqueKey]?.plus(Offset(dragX, 0f)) },
                                            onDragEnd = {
                                                val x = origin + dragX
                                                val target = currentApps.filterNotNull().minByOrNull { kotlin.math.abs((centers[it.uniqueKey] ?: x) - x) }
                                                val from = currentApps.indexOfFirst { it?.uniqueKey == app.uniqueKey }
                                                val to = currentApps.indexOfFirst { it?.uniqueKey == target?.uniqueKey }
                                                if (from >= 0 && to >= 0 && from != to) swap(from, to)
                                                draggingKey = null; dragX = 0f; carried.drop()
                                            },
                                            onDragCancel = { draggingKey = null; dragX = 0f; carried.drop() },
                                        )
                                    } else Modifier)
                                .graphicsLayer { translationX = if (dragging) dragX else 0f },
                                contentAlignment = Alignment.Center) {
                                if (app != null) {
                                    AppIconTile(app, iconSize, iconCornerPercent, showLabel = false,
                                        isEditMode = isEditMode, isDragging = dragging, badgeCount = badges[badgeKey(app.packageName, app.userSerial)] ?: 0,
                                        onClick = { bounds -> if (isEditMode) onEditSlot(slot) else onLaunchApp(app, bounds) },
                                        onLongClick = { if (isEditMode) onEditSlot(slot) else onOpenAppMenu(app) })
                                } else if (isEditMode) {
                                    Box(Modifier.size(maxOf(48.dp, iconSize)).clip(RoundedCornerShape(16.dp))
                                        .background(glass.fill).combinedClickable(onClick = { onEditSlot(slot) }, onLongClick = { onEditSlot(slot) }),
                                        contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Add, textContext.getString(R.string.add_app_to_dock), tint = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal val iconLabelStyle = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.78f), blurRadius = 8f))
