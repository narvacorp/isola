package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.IslandActivity
import com.example.launcher.IslandType
import com.example.launcher.MusicPlaybackState
import com.example.launcher.MusicTrack
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IslandObsidian
import com.example.ui.theme.IslandRimGlow
import com.example.ui.theme.MonoFontFamily

@Composable
fun DynamicIslandOverlay(
    activities: List<IslandActivity>,
    isExpanded: Boolean,
    alwaysVisible: Boolean,
    hapticsEnabled: Boolean,
    musicState: MusicPlaybackState,
    currentTrack: MusicTrack,
    onToggleExpand: () -> Unit,
    onCollapse: () -> Unit,
    onCycleActivity: (Boolean) -> Unit,
    onPromoteActivity: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeekMusic: (Float) -> Unit,
    onToggleTimerPause: () -> Unit,
    onAddMinuteTimer: () -> Unit,
    onReplyMessage: (String, String) -> Unit,
    onAnswerCall: (String) -> Unit,
    onOpenActivity: (IslandActivity) -> Unit,
    geometry: IslandGeometry,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val primary = activities.firstOrNull()
    val secondary = activities.getOrNull(1)
    val shouldShow = alwaysVisible || primary != null

    val targetWidth = when {
        isExpanded && primary != null -> 356.dp
        primary != null -> geometry.holeWidth + 124.dp
        else -> geometry.holeWidth + 62.dp
    }
    val targetHeight = when {
        isExpanded && primary != null -> expandedHeightFor(primary.type) + geometry.statusBarHeight - geometry.compactTop
        primary != null -> IslandGeometry.COMPACT_HEIGHT
        else -> IslandGeometry.COMPACT_HEIGHT - 4.dp
    }
    val targetCorner = when {
        isExpanded && primary != null -> 36.dp
        else -> 24.dp
    }

    val morphSpring = spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMediumLow,
    )
    val animWidth by animateDpAsState(targetWidth, morphSpring, label = "islandWidth")
    val animHeight by animateDpAsState(targetHeight, morphSpring, label = "islandHeight")
    val animCorner by animateDpAsState(targetCorner, morphSpring, label = "islandCorner")

    val isUrgent = primary?.type == IslandType.INCOMING_CALL || primary?.type == IslandType.MESSAGE
    // Alone finito: richiama l'occhio per qualche secondo e poi si ferma, senza tenere sveglio lo schermo.
    val halo = remember { Animatable(0.3f) }
    LaunchedEffect(isUrgent, primary?.id) {
        halo.snapTo(0.3f)
        if (isUrgent) {
            repeat(4) {
                halo.animateTo(0.75f, tween(700, easing = FastOutSlowInEasing))
                halo.animateTo(0.3f, tween(700, easing = FastOutSlowInEasing))
            }
        }
    }
    val haloAlpha = halo.value

    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = shouldShow,
            enter = scaleIn(spring(dampingRatio = 0.68f)) + fadeIn(),
            exit = scaleOut(tween(150)) + fadeOut(tween(120)),
        ) {
            val shape = RoundedCornerShape(animCorner)
            val rimAlpha = if (isUrgent) haloAlpha else if (isExpanded) 0.5f else 0.3f
            val rimBrush = remember(primary?.accent, isExpanded, isUrgent, rimAlpha) {
                if (primary != null) {
                    Brush.horizontalGradient(
                        listOf(
                            primary.accent.copy(alpha = rimAlpha),
                            IslandRimGlow.copy(alpha = if (isExpanded) 0.45f else 0.26f),
                            primary.accent.copy(alpha = rimAlpha * 0.8f),
                        )
                    )
                } else {
                    Brush.linearGradient(listOf(IslandRimGlow, Color(0x16FFFFFF)))
                }
            }

            Box(contentAlignment = Alignment.TopCenter) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 382.dp)
                        .width(animWidth)
                        .height(animHeight)
                        .shadow(
                            elevation = if (isExpanded) 30.dp else 14.dp,
                            shape = shape,
                            ambientColor = (primary?.accent ?: Color.Black).copy(alpha = if (isUrgent) 0.55f else 0.35f),
                            spotColor = Color.Black.copy(alpha = 0.8f),
                        )
                        .clip(shape)
                        .background(IslandObsidian)
                        .drawBehind {
                            // Subtle top specular highlight & inner ambient glow
                            if (primary != null && isExpanded) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            primary.accent.copy(alpha = 0.14f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(size.width * 0.2f, 0f),
                                        radius = size.width * 0.72f,
                                    ),
                                    radius = size.width * 0.72f,
                                    center = Offset(size.width * 0.2f, 0f),
                                )
                            }
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.White.copy(alpha = 0.08f),
                                    0.18f to Color.Transparent,
                                )
                            )
                        }
                        .border(width = if (isUrgent) 1.25.dp else 1.dp, brush = rimBrush, shape = shape)
                        .semantics {
                            contentDescription = primary?.let { "Dynamic Island: ${it.title}" }
                                ?: "Dynamic Island"
                        }
                        .testTag("dynamic_island_container")
                        .pointerInput(activities.size, isExpanded) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragY < -36f && isExpanded) {
                                        onCollapse()
                                    } else if (dragY > 36f && !isExpanded && primary != null) {
                                        onToggleExpand()
                                    }
                                    dragY = 0f
                                },
                                onDragCancel = { dragY = 0f },
                                onVerticalDrag = { _, dragAmount -> dragY += dragAmount },
                            )
                        }
                        .pointerInput(activities.size) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (kotlin.math.abs(dragX) > 42f && activities.size > 1) {
                                        if (hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onCycleActivity(dragX < 0)
                                    }
                                    dragX = 0f
                                },
                                onDragCancel = { dragX = 0f },
                                onHorizontalDrag = { _, dragAmount -> dragX += dragAmount },
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggleExpand()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = Triple(isExpanded && primary != null, primary?.id, primary?.type),
                        transitionSpec = {
                            (fadeIn(tween(190)) + scaleIn(
                                initialScale = 0.9f,
                                animationSpec = spring(dampingRatio = 0.76f),
                            )) togetherWith fadeOut(tween(110))
                        },
                        label = "islandInnerContent",
                    ) { (expanded, _, _) ->
                        if (expanded && primary != null) {
                            DynamicIslandExpandedCard(
                                topInset = geometry.statusBarHeight - geometry.compactTop,
                                activity = primary,
                                totalCount = activities.size,
                                musicState = musicState,
                                currentTrack = currentTrack,
                                onCycleNext = { onCycleActivity(true) },
                                onCollapse = onCollapse,
                                onDismiss = { onDismiss(primary.id) },
                                onPlayPause = onPlayPause,
                                onSkipNext = onSkipNext,
                                onSkipPrev = onSkipPrev,
                                onSeekMusic = onSeekMusic,
                                onToggleTimerPause = onToggleTimerPause,
                                onAddMinuteTimer = onAddMinuteTimer,
                                onReplyMessage = { text -> onReplyMessage(primary.id, text) },
                                onAnswerCall = { onAnswerCall(primary.id) },
                                onOpenActivity = { onOpenActivity(primary) },
                            )
                        } else if (primary != null) {
                            CompactIslandPill(primary = primary, holeWidth = geometry.holeWidth)
                        } else {
                            IdleIslandPill()
                        }
                    }
                }

                // Detached trailing mini-bubble when 2+ activities exist in compact mode
                AnimatedVisibility(
                    visible = !isExpanded && secondary != null && activities.size >= 2,
                    modifier = Modifier.offset(x = (geometry.holeWidth + 124.dp) / 2 + 20.dp),
                    enter = scaleIn(spring(dampingRatio = 0.62f)) + fadeIn(),
                    exit = scaleOut(tween(140)) + fadeOut(tween(100)),
                ) {
                    if (secondary != null) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .shadow(12.dp, CircleShape)
                                .clip(CircleShape)
                                .background(IslandObsidian)
                                .border(1.dp, secondary.accent.copy(alpha = 0.55f), CircleShape)
                                .semantics {
                                    contentDescription = "Seconda attività: ${secondary.title}"
                                }
                                .testTag("dynamic_island_secondary_bubble")
                                .clickable {
                                    if (hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onPromoteActivity(secondary.id)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (secondary.type == IslandType.TIMER || secondary.type == IslandType.BATTERY) {
                                MiniProgressRing(progress = secondary.progress, color = secondary.accent)
                            } else {
                                IslandMiniVisual(activity = secondary, sizeDp = 17)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun expandedHeightFor(type: IslandType) = when (type) {
    IslandType.MUSIC -> 196.dp
    IslandType.MESSAGE -> 238.dp
    IslandType.INCOMING_CALL -> 148.dp
    IslandType.ACTIVE_CALL -> 134.dp
    IslandType.TIMER -> 152.dp
    IslandType.DELIVERY -> 156.dp
    IslandType.BATTERY -> 122.dp
    IslandType.REAL_NOTIFICATION -> 164.dp
}

/** A riposo la Island e solo nero OLED attorno al foro: elegante e a costo zero. */
@Composable
private fun IdleIslandPill() = Box(Modifier.fillMaxSize())

@Composable
private fun CompactIslandPill(primary: IslandActivity, holeWidth: androidx.compose.ui.unit.Dp) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            IslandMiniVisual(activity = primary, sizeDp = 21)
            Text(
                text = compactLabel(primary),
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (primary.type == IslandType.TIMER || primary.type == IslandType.ACTIVE_CALL || primary.type == IslandType.BATTERY) {
                    MonoFontFamily
                } else {
                    null
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(holeWidth + 6.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {

        when (primary.type) {
            IslandType.MUSIC -> EqualizerBars(
                isPlaying = primary.isPlaying,
                accent = primary.accent,
                barHeight = 14.dp,
            )
            IslandType.TIMER, IslandType.BATTERY, IslandType.DELIVERY -> MiniProgressRing(
                progress = primary.progress,
                color = primary.accent,
            )
            else -> Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(primary.accent),
            )
        }
        }
    }
}

@Composable
private fun IslandMiniVisual(activity: IslandActivity, sizeDp: Int) {
    when (activity.type) {
        IslandType.MUSIC -> Image(
            painter = painterResource(id = R.drawable.img_album_cover),
            contentDescription = activity.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(6.dp)),
        )
        IslandType.TIMER -> Icon(
            imageVector = Icons.Rounded.Timer,
            contentDescription = null,
            tint = activity.accent,
            modifier = Modifier.size(sizeDp.dp),
        )
        IslandType.MESSAGE -> Icon(
            imageVector = Icons.Rounded.ChatBubble,
            contentDescription = null,
            tint = activity.accent,
            modifier = Modifier.size((sizeDp - 2).dp),
        )
        IslandType.INCOMING_CALL, IslandType.ACTIVE_CALL -> Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = null,
            tint = EmeraldMint,
            modifier = Modifier.size((sizeDp - 2).dp),
        )
        IslandType.DELIVERY -> Icon(
            imageVector = Icons.Rounded.LocalShipping,
            contentDescription = null,
            tint = activity.accent,
            modifier = Modifier.size((sizeDp - 2).dp),
        )
        IslandType.BATTERY -> Icon(
            imageVector = if (activity.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            contentDescription = null,
            tint = activity.accent,
            modifier = Modifier.size((sizeDp - 2).dp),
        )
        IslandType.REAL_NOTIFICATION -> Icon(
            imageVector = Icons.Rounded.Notifications,
            contentDescription = null,
            tint = activity.accent,
            modifier = Modifier.size((sizeDp - 2).dp),
        )
    }
}

private fun compactLabel(activity: IslandActivity): String = when (activity.type) {
    IslandType.TIMER -> formatSeconds(activity.remainingSec)
    IslandType.ACTIVE_CALL -> formatSeconds(activity.callDurationSec)
    IslandType.BATTERY -> "${activity.batteryPercent}%"
    IslandType.DELIVERY -> activity.subtitle.substringAfter(": ").ifBlank { "Live" }
    else -> activity.title
}

@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    accent: Color,
    barHeight: androidx.compose.ui.unit.Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    // Circa 8 passi al secondo invece di 120 fotogrammi, e zero quando la musica e in pausa.
    val step = remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(isPlaying, lifecycleOwner) {
        if (isPlaying) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(125L)
                    step.intValue++
                }
            }
        }
    }

    Canvas(
        modifier = modifier
            .width(18.dp)
            .height(barHeight),
    ) {
        val barWidth = size.width / 7f
        val gap = (size.width - barWidth * 4) / 3f
        val t = step.intValue
        repeat(4) { i ->
            val fraction = if (isPlaying) 0.28f + 0.72f * abs(sin(t * (0.55f + i * 0.17f) + i * 1.3f)) else 0.22f
            val h = size.height * fraction
            val top = (size.height - h) / 2f
            drawRoundRect(
                color = accent,
                topLeft = Offset(i * (barWidth + gap), top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth, barWidth),
            )
        }
    }
}

@Composable
fun MiniProgressRing(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(18.dp)) {
        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = Color.White.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke,
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = progress.coerceIn(0f, 1f) * 360f,
            useCenter = false,
            style = stroke,
        )
    }
}

fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val m = safe / 60
    val s = safe % 60
    return "%d:%02d".format(m, s)
}
