package com.example.ui.components

import com.example.localizedContext

import androidx.compose.foundation.interaction.MutableInteractionSource
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.launcher.BatteryTelemetry
import com.example.launcher.ReminderItem
import com.example.launcher.WidgetItem
import com.example.launcher.WidgetKind
import com.example.launcher.WidgetSize
import com.example.launcher.live.City
import com.example.launcher.live.NowPlaying
import com.example.launcher.live.Weather
import com.example.launcher.live.WeatherRepository
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.IsolaTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun WidgetBoard(
    widgets: List<WidgetItem>,
    isEditMode: Boolean,
    battery: BatteryTelemetry,
    networkLabel: String,
    torchOn: Boolean,
    nowPlaying: NowPlaying?,
    weather: Weather?,
    weatherCity: City?,
    reminders: List<ReminderItem>,
    onToggleTorch: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onOpenPlayer: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onOpenTimers: () -> Unit,
    onChooseCity: () -> Unit,
    onOpenClock: () -> Unit,
    onAddReminder: (String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onCycleWidgetSize: (String) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (String, Int) -> Unit,
    modifier: Modifier = Modifier,
    /** false se nella pagina c'e altro prima o dopo questo gruppo. */
    isFirst: Boolean = true,
    isLast: Boolean = true,
) {
    val rows = remember(widgets) {
        val result = mutableListOf<List<WidgetItem>>()
        var pending: WidgetItem? = null
        for (widget in widgets) {
            if (widget.size.columnSpan == 2) {
                pending?.let { result.add(listOf(it)) }
                pending = null
                result.add(listOf(widget))
            } else if (pending == null) {
                pending = widget
            } else {
                result.add(listOf(checkNotNull(pending), widget))
                pending = null
            }
        }
        pending?.let { result.add(listOf(it)) }
        result
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { widget ->
                    key(widget.id) {
                        GlassWidgetShell(
                            widget, isEditMode, !isFirst || widgets.indexOf(widget) > 0,
                            !isLast || widgets.indexOf(widget) < widgets.lastIndex,
                            { onCycleWidgetSize(widget.id) }, { onRemoveWidget(widget.id) },
                            { onMoveWidget(widget.id, -1) }, { onMoveWidget(widget.id, 1) },
                            Modifier.weight(1f),
                        ) {
                            when (widget.kind) {
                                WidgetKind.CLOCK_DATE -> ClockDateWidget(widget.size, onOpenClock)
                                WidgetKind.WEATHER -> WeatherWidget(widget.size, weather, weatherCity, onChooseCity)
                                WidgetKind.BATTERY_CONTROLS -> BatteryControlsWidget(battery, networkLabel, torchOn, onToggleTorch)
                                WidgetKind.MUSIC -> MusicWidget(widget.size, nowPlaying, onPlayPause, onSkipNext, onSkipPrev, onOpenPlayer)
                                WidgetKind.TIMER -> TimerQuickWidget(widget.size, onStartTimer, onOpenTimers)
                                WidgetKind.REMINDERS -> RemindersWidget(widget.size, reminders, onAddReminder, onToggleReminder, onDeleteReminder)
                            }
                        }
                    }
                }
                if (row.size == 1 && row.first().size.columnSpan == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassWidgetShell(
    widget: WidgetItem,
    isEditMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onCycleSize: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.clip(shape)
            .background(Brush.linearGradient(listOf(glass.fillStrong, glass.fill)))
            .border(1.dp, if (isEditMode) glass.accentCyan else glass.border, shape),
    ) {
        Box {
            Box(Modifier.fillMaxWidth().padding(12.dp)) { content() }
            // In modifica i tocchi non devono accendere la torcia o avviare un timer.
            if (isEditMode) Box(Modifier.matchParentSize().clickable(remember { MutableInteractionSource() }, null) {})
        }
        if (isEditMode) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().background(glass.fillStrong),
                horizontalArrangement = Arrangement.Center,
            ) {
                if (canMoveUp) IconButton(onClick = onMoveUp) {
                    Icon(Icons.Rounded.ArrowUpward, textContext.getString(R.string.move_earlier), tint = glass.content)
                }
                if (canMoveDown) IconButton(onClick = onMoveDown) {
                    Icon(Icons.Rounded.ArrowDownward, textContext.getString(R.string.move_later), tint = glass.content)
                }
                IconButton(onClick = onCycleSize, modifier = Modifier.testTag("widget_resize_${widget.id}")) {
                    Icon(Icons.Rounded.AspectRatio, textContext.getString(R.string.resize_widget, textContext.getString(widget.size.labelRes)), tint = glass.accentCyan)
                }
                IconButton(onClick = onRemove, modifier = Modifier.testTag("widget_remove_${widget.id}")) {
                    Icon(Icons.Rounded.Close, textContext.getString(R.string.remove_widget), tint = glass.accentCoral)
                }
            }
        }
    }
}

@Composable
private fun ClockDateWidget(size: WidgetSize, onOpenClock: () -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(60_000L - nowMs % 60_000L + 20L)
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onOpenClock),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(dateLabel(textContext, nowMs, "EEEE").replaceFirstChar { it.uppercase() }, color = glass.subContent, fontSize = 12.sp)
        Text(
            clockLabel(textContext, nowMs), color = glass.content,
            fontFamily = DisplayFontFamily, fontWeight = FontWeight.Normal,
            fontSize = if (size == WidgetSize.COMPACT) 30.sp else 52.sp,
            letterSpacing = (-1.5).sp, maxLines = 1,
        )
        Text(dateLabel(textContext, nowMs, "MMMMd"), color = glass.subContent, fontSize = 12.sp)
    }
}

private fun dateLabel(context: android.content.Context, epoch: Long, skeleton: String): String {
    val locale = context.resources.configuration.locales[0]
    val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton)
    return SimpleDateFormat(pattern, locale).format(Date(epoch))
}

private fun clockLabel(context: android.content.Context, epoch: Long): String =
    android.text.format.DateFormat.getTimeFormat(context).format(Date(epoch))
private fun degrees(context: android.content.Context, temp: Double) = context.getString(R.string.temperature_degrees, temp.roundToInt())

@Composable
private fun WeatherWidget(size: WidgetSize, weather: Weather?, city: City?, onChooseCity: () -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    val current = weather?.takeIf { it.city == city }
    Column(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onChooseCity),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (city == null) {
            Icon(Icons.Rounded.LocationOn, null, tint = glass.accentCyan)
            Text(textContext.getString(R.string.choose_your_city), color = glass.content, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        } else {
            Text(city.name, color = glass.subContent, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (current == null) {
                Text(textContext.getString(R.string.weather_unavailable), color = glass.content, fontSize = 14.sp)
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(degrees(textContext, current.temperature), color = glass.content, fontFamily = DisplayFontFamily,
                        fontSize = if (size == WidgetSize.COMPACT) 30.sp else 44.sp, fontWeight = FontWeight.Normal)
                    WeatherIcon(current.code, current.isDay, Modifier.size(26.dp))
                }
                Text(textContext.getString(WeatherRepository.descriptionRes(current.code)), color = glass.content, fontSize = 12.sp)
                Text(textContext.getString(R.string.low_high, degrees(textContext, current.min), degrees(textContext, current.max)), color = glass.subContent, fontSize = 11.sp)

                val owner = LocalLifecycleOwner.current
                var stale by remember(current.fetchedAt) { mutableStateOf(System.currentTimeMillis() - current.fetchedAt >= 3 * 60 * 60_000L) }
                LaunchedEffect(current.fetchedAt, owner) {
                    owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        val untilStale = current.fetchedAt + 3 * 60 * 60_000L - System.currentTimeMillis()
                        stale = untilStale <= 0
                        if (!stale) {
                            delay(untilStale)
                            stale = true
                        }
                    }
                }
                if (stale) Text(textContext.getString(R.string.updated_at, clockLabel(textContext, current.fetchedAt)), color = glass.accentAmber, fontSize = 10.sp)

                if (size != WidgetSize.COMPACT) {
                    val now = System.currentTimeMillis()
                    val hours = current.hourly.filter { it.epochMs >= now }
                        .filterIndexed { index, _ -> index % 3 == 0 }.take(5)
                    if (hours.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            hours.forEach { hour ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(clockLabel(textContext, hour.epochMs), color = glass.subContent, fontSize = 10.sp)
                                    WeatherIcon(hour.code, hour.isDay, Modifier.size(20.dp))
                                    Text(degrees(textContext, hour.temp), color = glass.content, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                if (size == WidgetSize.LARGE) {
                    current.daily.take(5).forEach { day ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(dateLabel(textContext, day.epochMs, "EEEE").replaceFirstChar { it.uppercase() },
                                color = glass.content, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            WeatherIcon(day.code, true, Modifier.size(20.dp))
                            Text(textContext.getString(R.string.temperature_pair, degrees(textContext, day.min), degrees(textContext, day.max)), color = glass.subContent, fontSize = 12.sp,
                                modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            }
        }
        if (size == WidgetSize.LARGE) Text(textContext.getString(R.string.open_meteo), color = glass.subContent, fontSize = 10.sp)
    }
}

@Composable
private fun WeatherIcon(code: Int, isDay: Boolean, modifier: Modifier) {
    val description = localizedContext().getString(WeatherRepository.descriptionRes(code))
    val glass = IsolaTheme.glass
    if (code == 2) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Icon(if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay, null,
                tint = if (isDay) glass.accentAmber else glass.subContent,
                modifier = Modifier.fillMaxSize(0.7f).align(Alignment.TopEnd))
            Icon(Icons.Rounded.WbCloudy, description, tint = glass.content,
                modifier = Modifier.fillMaxSize(0.8f).align(Alignment.BottomStart))
        }
        return
    }
    val icon = when (code) {
        0, 1 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
        3 -> Icons.Rounded.WbCloudy
        45, 48 -> Icons.Rounded.Water
        71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
        95, 96, 99 -> Icons.Rounded.Thunderstorm
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.Umbrella
        else -> Icons.Rounded.HelpOutline
    }
    Icon(icon, description, tint = if (code in 0..1 && isDay) glass.accentAmber else glass.subContent, modifier = modifier)
}

@Composable
private fun BatteryControlsWidget(battery: BatteryTelemetry, networkLabel: String, torchOn: Boolean, onToggleTorch: () -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Icon(if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                if (battery.isCharging) textContext.getString(R.string.battery_charging) else textContext.getString(R.string.battery_on_battery), tint = glass.accentMint)
            IconButton(onClick = onToggleTorch, modifier = Modifier.testTag("widget_torch_button")) {
                Icon(if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    if (torchOn) textContext.getString(R.string.turn_flashlight_off) else textContext.getString(R.string.turn_flashlight_on), tint = if (torchOn) glass.accentAmber else glass.content)
            }
        }
        Text(battery.label(textContext), color = glass.content, fontFamily = DisplayFontFamily, fontSize = 28.sp)
        LinearProgressIndicator(progress = { (battery.percent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(), color = glass.accentMint, trackColor = glass.border)
        Text(if (battery.isCharging) textContext.getString(R.string.battery_charging) else textContext.getString(R.string.battery_on_battery), color = glass.subContent, fontSize = 12.sp)
        if (networkLabel.isNotBlank()) Text(networkLabel, color = glass.subContent, fontSize = 11.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusicWidget(
    size: WidgetSize, playing: NowPlaying?, onPlayPause: () -> Unit,
    onSkipNext: () -> Unit, onSkipPrev: () -> Unit, onOpenPlayer: () -> Unit,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (playing == null) {
            Icon(Icons.Rounded.MusicNote, null, tint = glass.subContent)
            Text(textContext.getString(R.string.nothing_playing), color = glass.subContent, fontSize = 13.sp)
            return@Column
        }
        val cover: @Composable () -> Unit = {
            Box(Modifier.size(if (size == WidgetSize.COMPACT) 48.dp else 64.dp)
                .clip(RoundedCornerShape(14.dp)).background(glass.fillStrong), contentAlignment = Alignment.Center) {
                if (playing.art != null) {
                    Image(playing.art, textContext.getString(R.string.cover_art), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else Icon(Icons.Rounded.MusicNote, null, tint = glass.accentViolet)
            }
        }
        val track: @Composable () -> Unit = {
            Column {
                Text(playing.title.ifBlank { playing.appLabel }, color = glass.content, fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(playing.artist.ifBlank { playing.appLabel }, color = glass.subContent, fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (size == WidgetSize.COMPACT) {
            Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onOpenPlayer),
                verticalArrangement = Arrangement.spacedBy(6.dp)) { cover(); track() }
        } else {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onOpenPlayer),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                cover()
                Box(Modifier.weight(1f)) { track() }
            }
        }
        MusicPosition(playing)
        FlowRow(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            if (playing.canSkipPrev) IconButton(onClick = onSkipPrev) {
                Icon(Icons.Rounded.SkipPrevious, textContext.getString(R.string.previous), tint = glass.content)
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.testTag("widget_music_play_pause")) {
                Icon(if (playing.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (playing.isPlaying) textContext.getString(R.string.pause) else textContext.getString(R.string.play), tint = glass.accentViolet)
            }
            if (playing.canSkipNext) IconButton(onClick = onSkipNext) {
                Icon(Icons.Rounded.SkipNext, textContext.getString(R.string.next), tint = glass.content)
            }
        }
    }
}

@Composable
private fun MusicPosition(playing: NowPlaying) {
    if (playing.positionMs < 0) return
    val glass = IsolaTheme.glass
    var position by remember(playing) { mutableLongStateOf(playing.positionAt(SystemClock.elapsedRealtime())) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(playing, owner) {
        if (playing.isPlaying) owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                position = playing.positionAt(SystemClock.elapsedRealtime())
                delay(1_000L)
            }
        }
    }
    if (playing.durationMs > 0) {
        LinearProgressIndicator(progress = { (position.toFloat() / playing.durationMs).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(3.dp), color = glass.accentViolet, trackColor = glass.border)
    }
    Text(playbackTime(localizedContext(), position), color = glass.subContent, fontSize = 11.sp)
}

private fun playbackTime(context: android.content.Context, ms: Long): String {
    val seconds = ms / 1_000L
    return context.getString(R.string.duration_minutes_seconds, seconds / 60, seconds % 60)
}

@Composable
private fun TimerQuickWidget(size: WidgetSize, onStartTimer: (Int) -> Unit, onOpenTimers: () -> Unit) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Timer, null, tint = glass.accentAmber, modifier = Modifier.size(20.dp))
            Text(textContext.getString(R.string.timer), color = glass.content, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        listOf(1, 5, 10, 25).chunked(if (size == WidgetSize.COMPACT) 2 else 4).forEach { minutes ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                minutes.forEach { minute ->
                    Surface(onClick = { onStartTimer(minute * 60) }, shape = RoundedCornerShape(12.dp),
                        color = glass.accentAmber.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("widget_timer_${minute}m")) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(textContext.getString(R.string.min, minute), color = glass.accentAmber, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onOpenTimers), contentAlignment = Alignment.Center) {
            Text(textContext.getString(R.string.my_timers), color = glass.content, fontSize = 13.sp)
        }
    }
}

@Composable
private fun RemindersWidget(
    size: WidgetSize,
    reminders: List<ReminderItem>,
    onAdd: (String) -> Unit,
    onToggle: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    var draft by remember { mutableStateOf("") }
    val maxShown = if (size == WidgetSize.LARGE) 5 else 2

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = textContext.getString(R.string.reminders_2, reminders.count { !it.isDone }),
                color = glass.content,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (reminders.any { it.isDone }) {
                Text(
                    text = textContext.resources.getQuantityString(R.plurals.done, reminders.count { it.isDone }, reminders.count { it.isDone }),
                    color = glass.accentMint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        if (size != WidgetSize.COMPACT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (draft.isEmpty()) {
                        Text(
                            text = stringResource(R.string.reminder_add_hint),
                            color = glass.subContent.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        textStyle = TextStyle(color = glass.content, fontSize = 12.sp),
                        cursorBrush = SolidColor(glass.accentCyan),
                        decorationBox = { inner -> Box(contentAlignment = Alignment.CenterStart) { inner() } },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (draft.isNotBlank()) {
                                onAdd(draft)
                                draft = ""
                            }
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reminder_input")
                            .semantics { contentDescription = textContext.getString(R.string.new_reminder) },
                    )
                }
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onAdd(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier.testTag("reminder_add_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = textContext.getString(R.string.add_reminder),
                        tint = glass.accentCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (reminders.isEmpty()) {
            Text(
                text = stringResource(R.string.reminder_empty),
                color = glass.subContent,
                fontSize = 12.sp,
            )
        } else {
            reminders.take(maxShown).forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggle(item.id) }
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (item.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (item.isDone) textContext.getString(R.string.done_2) else textContext.getString(R.string.to_do),
                        tint = if (item.isDone) glass.accentMint else glass.subContent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.text,
                        color = if (item.isDone) glass.subContent.copy(alpha = 0.6f) else glass.content,
                        fontSize = 12.sp,
                        textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (size == WidgetSize.LARGE) {
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = textContext.getString(R.string.delete),
                                tint = glass.subContent.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

