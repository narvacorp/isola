package com.example.ui.island

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SignalRed

@Composable
fun DynamicIslandExpandedCard(
    topInset: androidx.compose.ui.unit.Dp,
    activity: IslandActivity,
    totalCount: Int,
    musicState: MusicPlaybackState,
    currentTrack: MusicTrack,
    onCycleNext: () -> Unit,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeekMusic: (Float) -> Unit,
    onToggleTimerPause: () -> Unit,
    onAddMinuteTimer: () -> Unit,
    onReplyMessage: (String) -> Unit,
    onAnswerCall: () -> Unit,
    onOpenActivity: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = topInset, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (totalCount > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(totalCount.coerceAtMost(5)) { idx ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(3.dp)
                            .width(if (idx == 0) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (idx == 0) activity.accent else Color.White.copy(alpha = 0.28f)),
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                when (activity.type) {
                    IslandType.MUSIC -> ExpandedMusicContent(
                        track = currentTrack,
                        state = musicState,
                        accent = activity.accent,
                        onPlayPause = onPlayPause,
                        onSkipNext = onSkipNext,
                        onSkipPrev = onSkipPrev,
                        onSeekMusic = onSeekMusic,
                        hasOthers = totalCount > 1,
                        onCycleNext = onCycleNext,
                        onDismiss = onDismiss,
                    )
                    IslandType.TIMER -> ExpandedTimerContent(
                        activity = activity,
                        onTogglePause = onToggleTimerPause,
                        onAddMinute = onAddMinuteTimer,
                        onDismiss = onDismiss,
                    )
                    IslandType.MESSAGE -> ExpandedMessageContent(
                        activity = activity,
                        onReply = onReplyMessage,
                        onMarkRead = onDismiss,
                        onOpen = onOpenActivity,
                    )
                    IslandType.INCOMING_CALL -> ExpandedIncomingCallContent(
                        activity = activity,
                        onAnswer = onAnswerCall,
                        onDecline = onDismiss,
                    )
                    IslandType.ACTIVE_CALL -> ExpandedActiveCallContent(
                        activity = activity,
                        onEndCall = onDismiss,
                    )
                    IslandType.DELIVERY -> ExpandedDeliveryContent(
                        activity = activity,
                        onDismiss = onDismiss,
                    )
                    IslandType.BATTERY -> ExpandedBatteryContent(
                        activity = activity,
                        onCollapse = onCollapse,
                    )
                    IslandType.REAL_NOTIFICATION -> ExpandedRealNotifContent(
                        activity = activity,
                        onOpen = onOpenActivity,
                        onDismiss = onDismiss,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedMusicContent(
    track: MusicTrack,
    state: MusicPlaybackState,
    accent: Color,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeekMusic: (Float) -> Unit,
    hasOthers: Boolean,
    onCycleNext: () -> Unit,
    onDismiss: () -> Unit,
) {
    val coverScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.84f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "albumScale",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_album_cover),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(52.dp)
                .graphicsLayer {
                    scaleX = coverScale
                    scaleY = coverScale
                }
                .clip(RoundedCornerShape(14.dp)),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        EqualizerBars(isPlaying = state.isPlaying, accent = accent, barHeight = 20.dp)
        if (hasOthers) {
            IconButton(
                onClick = onCycleNext,
                modifier = Modifier.testTag("island_cycle_activity_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "Attività successiva",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Chiudi player",
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp),
            )
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = (state.elapsedSec.toFloat() / track.durationSec.coerceAtLeast(1)).coerceIn(0f, 1f),
            onValueChange = onSeekMusic,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatSeconds(state.elapsedSec),
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontFamily = MonoFontFamily,
            )
            Text(
                text = "-${formatSeconds(track.durationSec - state.elapsedSec)}",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontFamily = MonoFontFamily,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onSkipPrev, modifier = Modifier.testTag("island_prev_track")) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = "Brano precedente",
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        IconButton(
            onClick = onPlayPause,
            modifier = Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.28f))
                .testTag("island_play_pause"),
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (state.isPlaying) "Pausa" else "Riproduci",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        IconButton(onClick = onSkipNext, modifier = Modifier.testTag("island_next_track")) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "Brano successivo",
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun ExpandedTimerContent(
    activity: IslandActivity,
    onTogglePause: () -> Unit,
    onAddMinute: () -> Unit,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(Color.White.copy(alpha = 0.16f), 0f, 360f, false, style = stroke)
                    drawArc(activity.accent, -90f, activity.progress * 360f, false, style = stroke)
                }
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = activity.accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = activity.subtitle,
                    color = activity.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = formatSeconds(activity.remainingSec),
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MonoFontFamily,
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(activity.accent.copy(alpha = 0.24f))
                    .testTag("island_timer_pause"),
            ) {
                Icon(
                    imageVector = if (activity.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (activity.isPlaying) "Pausa timer" else "Riprendi timer",
                    tint = activity.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = onAddMinute,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Aggiungi 1 minuto",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Ferma timer",
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpandedMessageContent(
    activity: IslandActivity,
    onReply: (String) -> Unit,
    onMarkRead: () -> Unit,
    onOpen: () -> Unit,
) {
    var replyText by remember(activity.id) { mutableStateOf("") }
    val quickReplies = remember { listOf("Arrivo!", "Ok, perfetto", "Ti chiamo dopo") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(activity.accent.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ChatBubble,
                contentDescription = null,
                tint = activity.accent,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activity.badgeText,
                    color = activity.accent,
                    fontSize = 11.sp,
                )
            }
            Text(
                text = activity.subtitle,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    // One-tap quick reply chips
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        quickReplies.forEach { preset ->
            Surface(
                onClick = { onReply(preset) },
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.09f),
            ) {
                Text(
                    text = preset,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (replyText.isEmpty()) {
                Text(
                    text = stringResource(R.string.island_reply_placeholder),
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 13.sp,
                )
            }
            BasicTextField(
                value = replyText,
                onValueChange = { replyText = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                cursorBrush = SolidColor(activity.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (replyText.isNotBlank()) onReply(replyText)
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("island_reply_input"),
            )
        }
        IconButton(
            onClick = { onReply(replyText) },
            enabled = replyText.isNotBlank(),
            modifier = Modifier.testTag("island_send_reply_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.island_send),
                tint = if (replyText.isNotBlank()) activity.accent else Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            onClick = onMarkRead,
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.weight(1f),
        ) {
            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.island_mark_read),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        Surface(
            onClick = onOpen,
            shape = RoundedCornerShape(16.dp),
            color = activity.accent.copy(alpha = 0.24f),
            modifier = Modifier.weight(1f),
        ) {
            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.island_open),
                    color = activity.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ExpandedIncomingCallContent(
    activity: IslandActivity,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
) {
    val pulse = rememberInfiniteTransition(label = "callRing")
    val ringScale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(tween(880), RepeatMode.Reverse),
        label = "ringScale",
    )

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = EmeraldMint.copy(alpha = 0.24f),
                        radius = (size.minDimension / 2.2f) * ringScale,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(EmeraldMint.copy(alpha = 0.28f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = EmeraldMint,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = activity.subtitle,
                    color = EmeraldMint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = onDecline,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SignalRed)
                    .testTag("island_decline_call"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CallEnd,
                    contentDescription = stringResource(R.string.island_decline),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            IconButton(
                onClick = onAnswer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(EmeraldMint)
                    .testTag("island_answer_call"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = stringResource(R.string.island_answer),
                    tint = Color(0xFF042214),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpandedActiveCallContent(
    activity: IslandActivity,
    onEndCall: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EqualizerBars(isPlaying = true, accent = EmeraldMint, barHeight = 22.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = formatSeconds(activity.callDurationSec),
                    color = EmeraldMint,
                    fontSize = 13.sp,
                    fontFamily = MonoFontFamily,
                )
            }
        }
        IconButton(
            onClick = onEndCall,
            modifier = Modifier
                .clip(CircleShape)
                .background(SignalRed),
        ) {
            Icon(
                imageVector = Icons.Rounded.CallEnd,
                contentDescription = stringResource(R.string.island_end_call),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ExpandedDeliveryContent(
    activity: IslandActivity,
    onDismiss: () -> Unit,
) {
    val beacon = rememberInfiniteTransition(label = "deliveryBeacon")
    val beaconRadius by beacon.animateFloat(
        initialValue = 6f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "beaconRadius",
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AuroraCyan.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = AuroraCyan,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = activity.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = activity.subtitle,
                        color = AuroraCyan,
                        fontSize = 12.sp,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${(activity.progress * 100).toInt()}%",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Chiudi",
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Animated route progress track with pulsing courier beacon
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
        ) {
            val cy = size.height / 2f
            val startX = 12.dp.toPx()
            val endX = size.width - 12.dp.toPx()
            val progressX = startX + (endX - startX) * activity.progress.coerceIn(0f, 1f)
            drawLine(Color.White.copy(alpha = 0.2f), Offset(startX, cy), Offset(endX, cy), 5.dp.toPx(), StrokeCap.Round)
            drawLine(AuroraCyan, Offset(startX, cy), Offset(progressX, cy), 5.dp.toPx(), StrokeCap.Round)
            drawCircle(AuroraCyan.copy(alpha = 0.28f), radius = beaconRadius.dp.toPx(), center = Offset(progressX, cy))
            drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(progressX, cy))
            drawCircle(AuroraCyan, radius = 3.dp.toPx(), center = Offset(progressX, cy))
            drawCircle(EmeraldMint, radius = 4.5.dp.toPx(), center = Offset(endX, cy))
        }
    }
}

@Composable
private fun ExpandedBatteryContent(
    activity: IslandActivity,
    onCollapse: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable { onCollapse() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (activity.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = null,
                tint = activity.accent,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = activity.subtitle,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 12.sp,
                )
            }
        }
        Text(
            text = "${activity.batteryPercent}%",
            color = activity.accent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFontFamily,
        )
    }
}

@Composable
private fun ExpandedRealNotifContent(
    activity: IslandActivity,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(activity.accent.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = activity.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activity.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = activity.subtitle,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text(text = stringResource(R.string.island_mark_read), color = Color.White, fontSize = 12.sp)
                }
            }
            Surface(
                onClick = onOpen,
                shape = RoundedCornerShape(14.dp),
                color = activity.accent.copy(alpha = 0.24f),
                modifier = Modifier.weight(1f),
            ) {
                Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.island_open),
                        color = activity.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
