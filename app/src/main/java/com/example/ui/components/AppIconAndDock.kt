package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.launcher.WallpaperPreset
import com.example.ui.theme.IsolaTheme
import com.example.ui.theme.MonoFontFamily

@Composable
fun WallpaperBackdrop(
    preset: WallpaperPreset,
    customUri: String,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (preset == WallpaperPreset.CUSTOM && customUri.isNotBlank()) {
            AsyncImage(
                model = customUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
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
                        if (darkTheme) {
                            listOf(
                                Color(0x5A050812),
                                Color(0x1C060913),
                                Color(0x70050812),
                            )
                        } else {
                            listOf(
                                Color(0x3DFFFFFF),
                                Color(0x14FFFFFF),
                                Color(0x4F0E1629),
                            )
                        }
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
    hasLiveDot: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.14f
            pressed -> 0.88f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "iconPressScale",
    )

    val wiggle = rememberInfiniteTransition(label = "appWiggle")
    val angle by wiggle.animateFloat(
        initialValue = -1.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(150, easing = LinearEasing), RepeatMode.Reverse),
        label = "angle",
    )
    val iconShape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(14, 50))

    Column(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (isEditMode && !isDragging) angle else 0f
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("app_icon_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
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
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = app.label,
                    tint = Color.White,
                    modifier = Modifier.size(iconSize * 0.55f),
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = TextStyle(
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.78f), blurRadius = 8f),
                ),
            )
        }
        if (hasLiveDot) {
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(IsolaTheme.glass.accentCyan),
            )
        }
    }
}

@Composable
fun FloatingGlassDock(
    dockApps: List<AppEntry?>,
    activePackages: Set<String>,
    iconCornerPercent: Int,
    edgeSafeMarginDp: Int = 20,
    dockHeightDp: Int = 74,
    dockBottomOffsetDp: Int = 10,
    isEditMode: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onEditSlot: (Int) -> Unit,
    onSwapSlots: (Int, Int) -> Unit,
    onChangeHeight: (Int) -> Unit,
    onChangeBottomOffset: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = IsolaTheme.glass
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val animHeight by animateDpAsState(dockHeightDp.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dockH")
    val animBottom by animateDpAsState(dockBottomOffsetDp.dp, spring(stiffness = Spring.StiffnessMediumLow), label = "dockBottom")
    val iconSize = (dockHeightDp - 20).coerceIn(42, 68).dp
    val dockShape = RoundedCornerShape((dockHeightDp * 0.42f).coerceIn(24f, 38f).dp)
    val dockBorderBrush = if (isEditMode) {
        Brush.verticalGradient(
            listOf(
                glass.accentCyan.copy(alpha = 0.36f),
                glass.accentCyan.copy(alpha = 0.14f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.04f),
                Color.White.copy(alpha = 0.02f),
            )
        )
    }
    val dockFillBrush = Brush.verticalGradient(
        listOf(
            glass.dockFill.copy(alpha = glass.dockFill.alpha * 0.62f),
            glass.dockFill.copy(alpha = glass.dockFill.alpha * 0.78f),
        )
    )

    var draggingSlot by remember { mutableIntStateOf(-1) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val slotCenters = remember { mutableStateMapOf<Int, Float>() }
    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    val currentBottomOffset by rememberUpdatedState(dockBottomOffsetDp)
    val currentOnChangeBottom by rememberUpdatedState(onChangeBottomOffset)
    val currentDockSize by rememberUpdatedState(dockApps.size)
    val currentOnSwapSlots by rememberUpdatedState(onSwapSlots)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = (edgeSafeMarginDp + 2).dp)
            .padding(top = 2.dp, bottom = animBottom),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Edit Mode Dock Height & Vertical Position Bar
        AnimatedVisibility(
            visible = isEditMode,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xBA0E1422),
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .border(0.6.dp, glass.accentCyan.copy(alpha = 0.28f), RoundedCornerShape(20.dp))
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { verticalDragAccum = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                verticalDragAccum += dragAmount
                                val dpPx = with(density) { 1.dp.toPx() }.coerceAtLeast(1f)
                                val deltaDp = -(verticalDragAccum / dpPx).toInt()
                                if (deltaDp != 0) {
                                    val next = (currentBottomOffset + deltaDp).coerceIn(0, 120)
                                    if (next != currentBottomOffset) currentOnChangeBottom(next)
                                    verticalDragAccum += deltaDp * dpPx
                                }
                            },
                        )
                    }
                    .testTag("dock_edit_bar"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    IconButton(
                        onClick = { onChangeHeight((dockHeightDp - 6).coerceIn(60, 104)) },
                        modifier = Modifier.testTag("dock_height_minus"),
                    ) {
                        Icon(Icons.Rounded.Remove, "Riduci altezza barra", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = "Trascina per spostare in alto o in basso",
                        tint = glass.accentCyan,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${dockHeightDp}dp",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = { onChangeHeight((dockHeightDp + 6).coerceIn(60, 104)) },
                        modifier = Modifier.testTag("dock_height_plus"),
                    ) {
                        Icon(Icons.Rounded.Add, "Aumenta altezza barra", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .height(animHeight)
                .clip(dockShape)
                .background(dockFillBrush)
                .border(
                    width = if (isEditMode) 0.8.dp else 0.5.dp,
                    brush = dockBorderBrush,
                    shape = dockShape,
                )
                .padding(horizontal = 12.dp)
                .testTag("launcher_dock"),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (slot in 0 until 4) {
                val app = dockApps.getOrNull(slot)
                val isThisDragging = draggingSlot == slot
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .zIndex(if (isThisDragging) 10f else 0f)
                        .onGloballyPositioned { coords ->
                            slotCenters[slot] = coords.positionInParent().x + coords.size.width / 2f
                        }
                        .graphicsLayer {
                            translationX = if (isThisDragging) dragOffsetX else 0f
                        }
                        .then(
                            if (isEditMode && app != null) {
                                Modifier.pointerInput(slot) {
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            draggingSlot = slot
                                            dragOffsetX = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragEnd = {
                                            draggingSlot = -1
                                            dragOffsetX = 0f
                                        },
                                        onDragCancel = {
                                            draggingSlot = -1
                                            dragOffsetX = 0f
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetX += dragAmount
                                            val active = draggingSlot
                                            if (active < 0) return@detectHorizontalDragGestures
                                            val startCenter = slotCenters[active] ?: return@detectHorizontalDragGestures
                                            val currentX = startCenter + dragOffsetX
                                            val hoveredSlot = slotCenters.entries.minByOrNull {
                                                kotlin.math.abs(it.value - currentX)
                                            }?.key
                                            if (hoveredSlot != null && hoveredSlot != active && hoveredSlot < currentDockSize) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val prevCenter = slotCenters[hoveredSlot] ?: startCenter
                                                currentOnSwapSlots(active, hoveredSlot)
                                                dragOffsetX -= (prevCenter - startCenter)
                                                draggingSlot = hoveredSlot
                                            }
                                        },
                                    )
                                }
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (app != null) {
                        AppIconTile(
                            app = app,
                            iconSize = iconSize,
                            iconCornerPercent = iconCornerPercent,
                            showLabel = false,
                            isEditMode = isEditMode,
                            isDragging = isThisDragging,
                            hasLiveDot = app.packageName in activePackages,
                            onClick = {
                                if (isEditMode) onEditSlot(slot) else onLaunchApp(app)
                            },
                            onLongClick = { onEditSlot(slot) },
                        )
                    } else {
                        val shape = RoundedCornerShape(percent = iconCornerPercent.coerceIn(14, 50))
                        Box(
                            modifier = Modifier
                                .size(iconSize)
                                .clip(shape)
                                .background(Color.White.copy(alpha = 0.06f))
                                .combinedClickable(onClick = { onEditSlot(slot) }, onLongClick = { onEditSlot(slot) }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Aggiungi app al dock",
                                tint = Color.White.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }
        }
    }
}
