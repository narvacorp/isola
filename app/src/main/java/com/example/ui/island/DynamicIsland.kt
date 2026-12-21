package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val primary = activities.firstOrNull()
    val secondary = activities.getOrNull(1)
    val shouldShow = alwaysVisible || primary != null

    val targetWidth = when {
        isExpanded && primary != null -> 356.dp
        primary != null && secondary != null -> 166.dp
        primary != null -> 182.dp
        else -> 114.dp
    }
    val targetHeight = when {
        isExpanded && primary != null -> expandedHeightFor(primary.type)
        primary != null -> 36.dp
        else -> 32.dp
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

    // Subtle pulsing halo when an urgent live alert is active (call/message)
    val alertPulse = rememberInfiniteTransition(label = "islandAlertPulse")
    val haloAlpha by alertPulse.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloAlpha",
    )
    val isUrgent = primary?.type == IslandType.INCOMING_CALL || primary?.type == IslandType.MESSAGE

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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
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
                            CompactIslandPill(primary = primary)
                        } else {
                            IdleIslandPill()
                        }
                    }
                }

                // Detached trailing mini-bubble when 2+ activities exist in compact mode
                AnimatedVisibility(
                    visible = !isExpanded && secondary != null && activities.size >= 2,
                    enter = scaleIn(spring(dampingRatio = 0.62f)) + fadeIn(),
                    exit = scaleOut(tween(140)) + fadeOut(tween(100)),
                ) {
                    if (secondary != null) {
                        Box(
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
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

@Composable
private fun IdleIslandPill() {
    val pulse = rememberInfiniteTransition(label = "idlePulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow",
    )
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(AuroraCyan.copy(alpha = glowAlpha)),
        )
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(Color(0xFF141925))
                .border(1.dp, Color(0x36FFFFFF), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(IrisViolet.copy(alpha = glowAlpha * 0.85f)),
        )
    }
}

@Composable
private fun CompactIslandPill(primary: IslandActivity) {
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

        Spacer(modifier = Modifier.width(6.dp))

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
    val transition = rememberInfiniteTransition(label = "eq")
    val f1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1",
    )
    val f2 by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "b2",
    )
    val f3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(370), RepeatMode.Reverse),
        label = "b3",
    )
    val f4 by transition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(610), RepeatMode.Reverse),
        label = "b4",
    )
    val vals = if (isPlaying) listOf(f1, f2, f3, f4) else listOf(0.22f, 0.22f, 0.22f, 0.22f)

    Canvas(
        modifier = modifier
            .width(18.dp)
            .height(barHeight),
    ) {
        val barWidth = size.width / 7f
        val gap = (size.width - barWidth * 4) / 3f
        vals.forEachIndexed { i, fraction ->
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
