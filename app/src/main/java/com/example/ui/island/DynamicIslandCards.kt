package com.example.ui.island

import com.example.R
import com.example.localizedContext

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.graphicsLayer
import com.example.launcher.steady
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.launcher.IslandActivity
import com.example.launcher.IslandType
import com.example.launcher.LiveAction
import com.example.launcher.ReplyRecipient
import com.example.launcher.live.NowPlaying
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.SignalRed
import kotlinx.coroutines.delay

private val Soft = Color.White.copy(alpha = 0.68f)

@Composable
fun DynamicIslandExpandedCard(
    activity: IslandActivity,
    all: List<IslandActivity>,
    onShow: (String) -> Unit,
    geometry: IslandGeometry,
    nowPlaying: NowPlaying?,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeekMusic: (Long) -> Unit,
    onReply: (ReplyRecipient, String) -> Unit,
    onAnswerCall: () -> Unit,
    onEndCall: () -> Unit,
    onOpen: () -> Unit,
    onAction: (LiveAction) -> Unit,
) {
    val textContext = localizedContext()
    val actions = activity.notification?.actions.orEmpty().take(2)
    val card = minOf(356.dp, geometry.screenWidth - 16.dp)
    val ears = remember(geometry, card) { geometry.ears(card) }
    Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, bottom = 14.dp)) {
        // Le "orecchie" accanto alla fotocamera: app a sinistra, conteggio e chiusura a destra.
        Row(
            modifier = Modifier.fillMaxWidth().height(geometry.headerHeight).padding(start = ears.start, end = ears.end),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                activity.badgeText, color = activity.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(ears.text),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Le altre attivita in corso: un tocco le porta avanti, oppure si scorre di lato.
                if (all.size > 1) for (other in steady(all).take(ears.slots)) {
                    val current = other.id == activity.id
                    Box(
                        Modifier.size(24.dp).clip(CircleShape)
                            .background(if (current) other.accent.copy(alpha = 0.32f) else Color.Transparent)
                            .clickable(enabled = !current) { onShow(other.id) }
                            .semantics { contentDescription = if (current) textContext.getString(R.string.in_foreground) else textContext.getString(R.string.show, other.badgeText.ifBlank { other.title }) },
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.graphicsLayer { alpha = if (current) 1f else 0.55f }) { IslandMiniVisual(other, sizeDp = 15) } }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, textContext.getString(R.string.remove_from_the_island), tint = Soft, modifier = Modifier.size(18.dp))
                }
            }
        }
        when (activity.type) {
            IslandType.MUSIC -> if (nowPlaying != null) {
                MusicCard(activity, nowPlaying, onPlayPause, onSkipNext, onSkipPrev, onSeekMusic, onOpen)
            }
            IslandType.MESSAGE -> MessageCard(activity, onReply, onOpen)
            IslandType.INCOMING_CALL, IslandType.ACTIVE_CALL -> CallCard(activity, onAnswerCall, onEndCall, onOpen)
            IslandType.TIMER -> {
                Header(activity, Modifier.weight(1f), onOpen) {
                    (rememberChronometer(activity.chronometerBase, activity.countDown) ?: activity.notification?.critical)
                        ?.let { BigValue(it, activity.accent) }
                }
                if (actions.isNotEmpty()) ActionRow(actions, activity.accent, onAction)
            }
            IslandType.BATTERY -> Header(activity, Modifier.weight(1f), onClick = null) {
                BigValue(textContext.getString(R.string.percentage, activity.batteryPercent), activity.accent)
            }
            IslandType.HINT -> Header(activity, Modifier.weight(1f), onClick = null)
            IslandType.PROGRESS, IslandType.NAVIGATION, IslandType.REAL_NOTIFICATION -> {
                Header(activity, Modifier.weight(1f), onOpen)
                activity.progress?.let {
                    LinearProgressIndicator(
                        progress = { it }, color = activity.accent, trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).height(5.dp).clip(CircleShape),
                    )
                }
                if (actions.isEmpty()) Row(Modifier.fillMaxWidth()) { Pill(textContext.getString(R.string.island_open), activity.accent, onOpen) }
                else ActionRow(actions, activity.accent, onAction)
            }
        }
    }
}

/** I comandi dell'app stessa: "Pausa", "Aggiungi 1 min". Per aprirla basta toccare la scheda. */
@Composable
private fun ActionRow(actions: List<LiveAction>, accent: Color, onAction: (LiveAction) -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (action in actions) Pill(action.title, accent) { onAction(action) }
    }

@Composable
private fun Header(
    activity: IslandActivity,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)?,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IslandMiniVisual(activity, sizeDp = 46)
        Column(Modifier.weight(1f)) {
            Text(
                activity.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (activity.subtitle.isNotBlank()) {
                Text(
                    activity.subtitle, color = Soft, fontSize = 13.sp, lineHeight = 17.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

@Composable
private fun BigValue(text: String, color: Color) =
    Text(text, color = color, fontSize = 28.sp, fontWeight = FontWeight.Light, maxLines = 1)

@Composable
private fun RowScope.Pill(text: String, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier.weight(1f).height(40.dp).clip(CircleShape)
            .background(accent.copy(alpha = 0.2f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun RoundAction(icon: ImageVector, label: String, color: Color, tint: Color, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp).clip(CircleShape).background(color)) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun CallCard(activity: IslandActivity, onAnswer: () -> Unit, onEnd: () -> Unit, onOpen: () -> Unit) {
    val textContext = localizedContext()
    val call = activity.notification
    Header(activity, Modifier.height(64.dp), onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (activity.type == IslandType.ACTIVE_CALL) {
                rememberChronometer(activity.chronometerBase, activity.countDown)?.let {
                    Text(it, color = EmeraldMint, fontSize = 15.sp)
                }
            }
            // Solo i comandi che l'app della chiamata offre davvero: senza, si tocca la scheda e si apre la chiamata.
            if (call?.declineAction != null || call?.hangUpAction != null) {
                RoundAction(Icons.Rounded.CallEnd, textContext.getString(R.string.end_call), SignalRed, Color.White, onEnd)
            }
            if (activity.type == IslandType.INCOMING_CALL && call?.answerAction != null) {
                RoundAction(Icons.Rounded.Call, textContext.getString(R.string.island_answer), EmeraldMint, Color(0xFF042214), onAnswer)
            }
        }
    }
}

@Composable
private fun MessageCard(activity: IslandActivity, onReply: (ReplyRecipient, String) -> Unit, onOpen: () -> Unit) {
    val textContext = localizedContext()
    val recipient = activity.notification?.replyRecipient
    var text by remember(activity.id, recipient) { mutableStateOf("") }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Header(activity, onClick = onOpen)
        if (recipient == null) {
            Row(Modifier.fillMaxWidth()) { Pill(textContext.getString(R.string.island_open), activity.accent, onOpen) }
            return@Column
        }
        // Due tocchi veloci su Invia non devono far partire due messaggi.
        val sent = remember(activity.id, recipient) { longArrayOf(0L) }
        fun send() {
            val now = SystemClock.elapsedRealtime()
            if (text.isBlank() || now - sent[0] < 1_500L) return
            sent[0] = now
            onReply(recipient, text.trim())
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (preset in listOf(textContext.getString(R.string.ok_perfect), textContext.getString(R.string.on_my_way), textContext.getString(R.string.i_ll_call_you_later))) {
                // Compila il campo: l'invio resta un gesto separato, niente messaggi partiti per sbaglio.
                Pill(preset, activity.accent) { text = preset }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp).clip(CircleShape)
                .background(Color.White.copy(alpha = 0.1f)).padding(start = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(activity.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send() }),
                modifier = Modifier.weight(1f).testTag("island_reply_input"),
                decorationBox = { field ->
                    if (text.isEmpty()) Text(textContext.getString(R.string.reply_2), color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                    field()
                },
            )
            IconButton(onClick = ::send, enabled = text.isNotBlank()) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send, textContext.getString(R.string.island_send), modifier = Modifier.size(20.dp),
                    tint = activity.accent.copy(alpha = if (text.isBlank()) 0.35f else 1f),
                )
            }
        }
    }
}

@Composable
private fun MusicCard(
    activity: IslandActivity,
    playing: NowPlaying,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpen: () -> Unit,
) {
    val textContext = localizedContext()
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(playing.isPlaying, playing.positionUpdatedAtElapsed, owner) {
        now = SystemClock.elapsedRealtime()
        if (playing.isPlaying) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = SystemClock.elapsedRealtime()
                delay(1_000L)
            }
        }
    }
    val duration = playing.durationMs
    val position = dragging?.let { (it * duration).toLong() } ?: playing.positionAt(now)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Header(activity, onClick = onOpen) { EqualizerBars(playing.isPlaying, activity.accent, barHeight = 22.dp) }
        if (duration > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(formatSeconds(textContext, (position / 1000).toInt()), color = Soft, fontSize = 11.sp)
                Slider(
                    value = (position.toFloat() / duration).coerceIn(0f, 1f),
                    onValueChange = { dragging = it },
                    onValueChangeFinished = {
                        dragging?.let { onSeek((it * duration).toLong()) }
                        dragging = null
                    },
                    enabled = playing.canSeek,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = activity.accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.18f),
                        disabledThumbColor = Color.Transparent,
                        disabledActiveTrackColor = activity.accent,
                        disabledInactiveTrackColor = Color.White.copy(alpha = 0.18f),
                    ),
                    modifier = Modifier.weight(1f).height(28.dp),
                )
                Text(textContext.getString(R.string.remaining_playback, formatSeconds(textContext, ((duration - position) / 1000).toInt())), color = Soft, fontSize = 11.sp)
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onSkipPrev, enabled = playing.canSkipPrev) {
                Icon(Icons.Rounded.SkipPrevious, textContext.getString(R.string.previous_track), tint = Color.White.copy(alpha = if (playing.canSkipPrev) 1f else 0.3f), modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(22.dp))
            RoundAction(
                if (playing.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (playing.isPlaying) textContext.getString(R.string.pause) else textContext.getString(R.string.play),
                activity.accent, Color(0xFF0A0D14), onPlayPause,
            )
            Spacer(Modifier.width(22.dp))
            IconButton(onSkipNext, enabled = playing.canSkipNext) {
                Icon(Icons.Rounded.SkipNext, textContext.getString(R.string.next_track), tint = Color.White.copy(alpha = if (playing.canSkipNext) 1f else 0.3f), modifier = Modifier.size(30.dp))
            }
        }
    }
}
