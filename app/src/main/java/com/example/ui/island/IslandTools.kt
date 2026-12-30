package com.example.ui.island

import androidx.compose.foundation.layout.absoluteOffset
import com.example.R
import com.example.localizedContext

import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.LifecycleStartEffect
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.launcher.live.IslandMood
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IslandObsidian
import com.example.ui.theme.SolarAmber
import kotlinx.coroutines.delay
import kotlin.random.Random

enum class IslandTool(@androidx.annotation.StringRes val titleRes: Int) {
    MENU(R.string.quick_controls), TIMER(R.string.timer), NOTE(R.string.note), FOCUS(R.string.focus), BREATH(R.string.label_4_4_breathing), METRONOME(R.string.metronome), LUCK(R.string.die_coin)
}

/** I comandi della Island, aperti tenendola premuta. Vive sopra la Island normale e sparisce del tutto quando si chiude. */
@Composable
fun IslandToolsOverlay(
    tool: IslandTool?,
    onTool: (IslandTool?) -> Unit,
    mood: IslandMood,
    torchOn: Boolean,
    haptics: Boolean,
    geometry: IslandGeometry,
    onToggleTorch: () -> Unit,
    onToggleQuiet: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onStartFocus: (Int) -> Unit,
    onStopFocus: () -> Unit,
    onNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    BackHandler(tool != null) { onTool(if (tool == IslandTool.MENU) null else IslandTool.MENU) }
    AnimatedVisibility(tool != null, modifier, enter = fadeIn(tween(120)), exit = fadeOut(tween(150))) {
        // Durante l'uscita resta disegnato l'ultimo pannello.
        var shown by remember { mutableStateOf(tool ?: IslandTool.MENU) }
        if (tool != null) shown = tool
        val breath = remember(shown) { Animatable(0f) }
        val grow = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
        val full = minOf(356.dp, LocalConfiguration.current.screenWidthDp.dp - 16.dp)
        var opened by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { opened = true }
        val inset = geometry.headerHeight
        val ears = remember(geometry, full) { geometry.ears(full) }
        val body = when (shown) {
            IslandTool.MENU -> 176.dp
            IslandTool.BREATH -> 96.dp
            IslandTool.METRONOME -> 128.dp
            IslandTool.LUCK -> 122.dp
            else -> 108.dp
        } * grow
        val spec = spring<Dp>(dampingRatio = 0.78f, stiffness = 420f)
        val width by animateDpAsState(if (!opened) geometry.idleWidth else if (shown == IslandTool.BREATH) 236.dp else full, spec, label = "w")
        val height by animateDpAsState(if (opened) body + inset else geometry.height, spec, label = "h")
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.34f))
                .clickable(remember { MutableInteractionSource() }, null) { onTool(null) },
            contentAlignment = Alignment.TopCenter,
        ) {
            val shape = RoundedCornerShape(36.dp)
            Column(
                Modifier.absoluteOffset { IntOffset(geometry.offsetFor(width + (full - 236.dp) * breath.value).roundToPx(), geometry.compactTop.roundToPx()) }
                    .width(width + (full - 236.dp) * breath.value).height(height + 70.dp * breath.value)
                    .clip(shape).background(IslandObsidian).border(1.dp, Color.White.copy(alpha = 0.16f), shape)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .padding(horizontal = 18.dp).testTag("island_tools"),
            ) {
                Row(Modifier.fillMaxWidth().height(inset).padding(start = ears.start, end = ears.end), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(
                        textContext.getString(shown.titleRes), color = AuroraCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(if (shown == IslandTool.BREATH) 76.dp else ears.text).clickable { onTool(IslandTool.MENU) },
                    )
                    IconButton({ onTool(null) }) { Icon(Icons.Rounded.Close, textContext.getString(R.string.close), Modifier.size(18.dp), Color.White.copy(alpha = 0.7f)) }
                }
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(top = 6.dp, bottom = 12.dp), Arrangement.spacedBy(10.dp)) {
                    when (shown) {
                        IslandTool.MENU -> Menu(mood, torchOn, onTool, onToggleTorch, onToggleQuiet)
                        IslandTool.TIMER -> Choices(textContext.getString(R.string.how_many_minutes), listOf(1, 5, 10, 25), SolarAmber) { onStartTimer(it * 60); onTool(null) }
                        IslandTool.NOTE -> Note { onNote(it); onTool(null) }
                        IslandTool.FOCUS -> Focus(mood.focusEndsAt, { onStartFocus(it); onTool(null) }, { onStopFocus(); onTool(null) })
                        IslandTool.BREATH -> Breath(breath, haptics)
                        IslandTool.METRONOME -> Metronome(haptics)
                        IslandTool.LUCK -> Luck(haptics)
                    }
                }
            }
        }
    }
}

@Composable
private fun Menu(mood: IslandMood, torchOn: Boolean, onTool: (IslandTool) -> Unit, onToggleTorch: () -> Unit, onToggleQuiet: () -> Unit) {
    val textContext = localizedContext()
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Tile(textContext.getString(R.string.flashlight_label), Icons.Rounded.FlashlightOn, SolarAmber, torchOn, onToggleTorch)
        Tile(textContext.getString(R.string.silence), Icons.Rounded.Bedtime, IrisViolet, mood.quiet, onToggleQuiet)
        Tile(textContext.getString(R.string.timer), Icons.Rounded.Timer, SolarAmber) { onTool(IslandTool.TIMER) }
        Tile(textContext.getString(R.string.note), Icons.Rounded.EditNote, AuroraCyan) { onTool(IslandTool.NOTE) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        Tile(textContext.getString(R.string.focus), Icons.Rounded.CenterFocusStrong, SolarAmber, mood.focusEndsAt != null) { onTool(IslandTool.FOCUS) }
        Tile(textContext.getString(R.string.breathe), Icons.Rounded.Air, AuroraCyan) { onTool(IslandTool.BREATH) }
        Tile(textContext.getString(R.string.metronome), Icons.Rounded.MusicNote, EmeraldMint) { onTool(IslandTool.METRONOME) }
        Tile(textContext.getString(R.string.die), Icons.Rounded.Casino, IrisViolet) { onTool(IslandTool.LUCK) }
    }
}

@Composable
private fun RowScope.Tile(label: String, icon: ImageVector, accent: Color, active: Boolean = false, onClick: () -> Unit) {
    val textContext = localizedContext()
    Column(
        Modifier.weight(1f).heightIn(min = 72.dp).clip(RoundedCornerShape(20.dp))
            .background(if (active) accent else Color.White.copy(alpha = 0.09f)).clickable(onClick = onClick)
            .semantics { if (active) contentDescription = textContext.getString(R.string.on, label) }.padding(vertical = 10.dp, horizontal = 2.dp),
        Arrangement.spacedBy(5.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, Modifier.size(24.dp), if (active) Color.Black else accent)
        Text(label, color = if (active) Color.Black else Color.White, fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun RowScope.Key(text: String, accent: Color, onClick: () -> Unit) = Box(
    Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape).background(accent.copy(alpha = 0.2f)).clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
) { Text(text, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1) }

@Composable
private fun Caption(text: String) = Text(text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)

@Composable
private fun ColumnScope.Choices(title: String, minutes: List<Int>, accent: Color, onPick: (Int) -> Unit) {
    val textContext = localizedContext()
    Caption(title)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for (m in minutes) Key(textContext.getString(R.string.integer, m), accent) { onPick(m) } }
}

@Composable
private fun ColumnScope.Focus(endsAt: Long?, onStart: (Int) -> Unit, onStop: () -> Unit) {
    val textContext = localizedContext()
    if (endsAt == null) return Choices(textContext.getString(R.string.how_long_should_the_phone_stay_silent), listOf(15, 25, 45, 60), SolarAmber, onStart)
    Caption(textContext.getString(R.string.until_min_left, clockText(endsAt), rememberMinutesLeft(endsAt)))
    Row(Modifier.fillMaxWidth()) { Key(textContext.getString(R.string.end_now), SolarAmber, onStop) }
}

@Composable
private fun Note(onSave: (String) -> Unit) {
    val textContext = localizedContext()
    var text by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(250); runCatching { focus.requestFocus() } }
    val save = { if (text.isNotBlank()) onSave(text.trim()) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        BasicTextField(
            text, { text = it }, singleLine = true, textStyle = TextStyle(Color.White, 15.sp), cursorBrush = SolidColor(AuroraCyan),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }), modifier = Modifier.weight(3f).focusRequester(focus).testTag("island_note"),
            decorationBox = { field ->
                Box(Modifier.heightIn(min = 48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.1f)).padding(horizontal = 18.dp), Alignment.CenterStart) {
                    if (text.isEmpty()) Text(textContext.getString(R.string.jot_something_down), color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
                    field()
                }
            },
        )
        Key(textContext.getString(R.string.save), AuroraCyan) { save() }
    }
    Text(textContext.getString(R.string.saved_in_reminders_on_the_widgets_page), color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
}

private const val BREATH_CYCLES = 8

/** La Island stessa si allarga mentre si inspira e si raccoglie mentre si espira. */
@Composable
private fun ColumnScope.Breath(size: Animatable<Float, AnimationVector1D>, haptics: Boolean) {
    val textContext = localizedContext()
    val view = LocalView.current
    var round by remember { mutableIntStateOf(0) }
    var step by remember { mutableStateOf(textContext.getString(R.string.get_comfortable)) }
    KeepAwake(step != textContext.getString(R.string.done_3))
    LaunchedEffect(Unit) {
        delay(1_500)
        repeat(BREATH_CYCLES) {
            round = it + 1
            for ((name, target) in listOf(textContext.getString(R.string.breathe_in) to 1f, textContext.getString(R.string.breathe_out) to 0f)) {
                step = name
                if (haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                size.animateTo(target, tween(4_000, easing = FastOutSlowInEasing))
            }
        }
        step = textContext.getString(R.string.done_3)
    }
    Column(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Text(step, color = AuroraCyan, fontSize = 24.sp, fontWeight = FontWeight.Light, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        Text(if (round == 0) textContext.getString(R.string.about_a_minute) else textContext.getString(R.string.breathing_progress, round, BREATH_CYCLES), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
    }
}

@Composable
private fun KeepAwake(on: Boolean) {
    val view = LocalView.current
    DisposableEffect(on) {
        view.keepScreenOn = on
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun ColumnScope.Metronome(haptics: Boolean) {
    val textContext = localizedContext()
    val view = LocalView.current
    var bpm by rememberSaveable { mutableIntStateOf(90) }
    var playing by remember { mutableStateOf(false) }
    var sound by rememberSaveable { mutableStateOf(false) }
    var beat by remember { mutableIntStateOf(-1) }
    val tempo by rememberUpdatedState(bpm)
    val loud by rememberUpdatedState(sound)
    KeepAwake(playing)
    // Fuori dalla home il metronomo tace.
    LifecycleStartEffect(Unit) { onStopOrDispose { playing = false } }
    LaunchedEffect(playing) {
        beat = -1
        if (!playing) return@LaunchedEffect
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull()
        try {
            // Ogni battito si calcola dal precedente previsto, non da "adesso": cosi il tempo non scivola.
            var next = SystemClock.uptimeMillis()
            while (true) {
                beat = (beat + 1) % 4
                if (loud) tone?.startTone(if (beat == 0) ToneGenerator.TONE_DTMF_D else ToneGenerator.TONE_DTMF_1, 35)
                if (haptics) view.performHapticFeedback(if (beat == 0) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.CLOCK_TICK)
                next += beatMillis(tempo)
                delay((next - SystemClock.uptimeMillis()).coerceAtLeast(0L))
            }
        } finally {
            tone?.release()
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(textContext.getString(R.string.integer, bpm), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light)
            Text(textContext.getString(R.string.beats_per_minute_unit), color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(4) {
                Box(Modifier.size(18.dp).clip(CircleShape).background(if (it == beat) (if (it == 0) SolarAmber else EmeraldMint) else Color.White.copy(alpha = 0.14f)))
            }
            IconButton({ sound = !sound }) {
                Icon(if (sound) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, if (sound) textContext.getString(R.string.sound_on) else textContext.getString(R.string.sound_off), Modifier.size(22.dp), Color.White)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
        fun shift(by: Int) { bpm = (bpm + by).coerceIn(40, 220) }
        Key("−5", EmeraldMint) { shift(-5) }
        Key("−1", EmeraldMint) { shift(-1) }
        Key(if (playing) textContext.getString(R.string.stop) else textContext.getString(R.string.start), SolarAmber) { playing = !playing }
        Key("+1", EmeraldMint) { shift(1) }
        Key("+5", EmeraldMint) { shift(5) }
    }
}

internal fun beatMillis(bpm: Int): Long = 60_000L / bpm.coerceIn(40, 220)

@Composable
private fun ColumnScope.Luck(haptics: Boolean) {
    val textContext = localizedContext()
    val view = LocalView.current
    var shown by remember { mutableStateOf(textContext.getString(R.string.try_your_luck)) }
    var coin by remember { mutableStateOf<Boolean?>(null) }
    var throws by remember { mutableIntStateOf(0) }
    LaunchedEffect(throws) {
        val isCoin = coin ?: return@LaunchedEffect
        repeat(7) {
            shown = if (isCoin) listOf(textContext.getString(R.string.heads), textContext.getString(R.string.tails))[Random.nextInt(2)] else "⚀⚁⚂⚃⚄⚅"[Random.nextInt(6)].let { face -> textContext.getString(R.string.die_result, face, face - '⚀' + 1) }
            if (haptics) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            delay(60L + it * 18L)
        }
    }
    Text(shown, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.CenterHorizontally))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Key(textContext.getString(R.string.die), IrisViolet) { coin = false; throws++ }
        Key(textContext.getString(R.string.coin), SolarAmber) { coin = true; throws++ }
    }
}
