package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.launcher.BatteryTelemetry
import com.example.launcher.IslandActivity
import com.example.launcher.IslandType
import com.example.launcher.MusicPlaybackState
import com.example.launcher.MusicTrack
import com.example.launcher.ReminderItem
import com.example.launcher.WidgetItem
import com.example.launcher.WidgetKind
import com.example.launcher.WidgetSize
import com.example.ui.island.EqualizerBars
import com.example.ui.island.MiniProgressRing
import com.example.ui.island.formatSeconds
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.IsolaTheme
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun WidgetBoard(
    widgets: List<WidgetItem>,
    isEditMode: Boolean,
    battery: BatteryTelemetry,
    networkLabel: String,
    torchOn: Boolean,
    musicState: MusicPlaybackState,
    currentTrack: MusicTrack,
    timerActivity: IslandActivity?,
    reminders: List<ReminderItem>,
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
    modifier: Modifier = Modifier,
) {
    val rows = remember(widgets) {
        val result = mutableListOf<List<WidgetItem>>()
        var pendingCompact: WidgetItem? = null
        for (item in widgets) {
            if (item.size.columnSpan == 2) {
                if (pendingCompact != null) {
                    result.add(listOf(pendingCompact))
                    pendingCompact = null
                }
                result.add(listOf(item))
            } else {
                if (pendingCompact == null) {
                    pendingCompact = item
                } else {
                    result.add(listOf(pendingCompact, item))
                    pendingCompact = null
                }
            }
        }
        if (pendingCompact != null) result.add(listOf(pendingCompact))
        result
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { widget ->
                    GlassWidgetShell(
                        widget = widget,
                        isEditMode = isEditMode,
                        canMoveUp = widgets.indexOf(widget) > 0,
                        canMoveDown = widgets.indexOf(widget) < widgets.lastIndex,
                        onCycleSize = { onCycleWidgetSize(widget.id) },
                        onRemove = { onRemoveWidget(widget.id) },
                        onMoveUp = { onMoveWidget(widget.id, -1) },
                        onMoveDown = { onMoveWidget(widget.id, 1) },
                        modifier = Modifier.weight(1f),
                    ) {
                        when (widget.kind) {
                            WidgetKind.CLOCK_DATE -> ClockDateWidget(widget.size)
                            WidgetKind.WEATHER -> WeatherWidget(widget.size)
                            WidgetKind.BATTERY_CONTROLS -> BatteryControlsWidget(
                                size = widget.size,
                                battery = battery,
                                networkLabel = networkLabel,
                                torchOn = torchOn,
                                onToggleTorch = onToggleTorch,
                            )
                            WidgetKind.MUSIC -> MusicWidget(
                                size = widget.size,
                                track = currentTrack,
                                state = musicState,
                                onPlayPause = onPlayPause,
                                onSkipNext = onSkipNext,
                                onSkipPrev = onSkipPrev,
                                onOpenIsland = { onTriggerIsland(IslandType.MUSIC) },
                            )
                            WidgetKind.TIMER -> TimerQuickWidget(
                                size = widget.size,
                                activeTimer = timerActivity,
                                onStartTimer = onStartTimer,
                                onTogglePause = onToggleTimerPause,
                                onStop = onStopTimer,
                            )
                            WidgetKind.REMINDERS -> RemindersWidget(
                                size = widget.size,
                                reminders = reminders,
                                onAdd = onAddReminder,
                                onToggle = onToggleReminder,
                                onDelete = onDeleteReminder,
                            )
                            WidgetKind.ISLAND_LAB -> IslandLabWidget(
                                onTriggerIsland = onTriggerIsland,
                            )
                        }
                    }
                }
                if (rowItems.size == 1 && rowItems.first().size.columnSpan == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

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
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val glass = IsolaTheme.glass
    val wiggleTransition = rememberInfiniteTransition(label = "widgetWiggle")
    val wiggleDeg by wiggleTransition.animateFloat(
        initialValue = -0.65f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(200, easing = LinearEasing), RepeatMode.Reverse),
        label = "deg",
    )
    val shape = RoundedCornerShape(26.dp)
    val sizeBadge = when (widget.size) {
        WidgetSize.COMPACT -> "1×1"
        WidgetSize.MEDIUM -> "2×1"
        WidgetSize.LARGE -> "2×2"
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (isEditMode) wiggleDeg else 0f
            }
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(glass.fillStrong, glass.fill)
                )
            )
            .border(
                width = if (isEditMode) 1.25.dp else 1.dp,
                color = if (isEditMode) glass.accentCyan.copy(alpha = 0.7f) else glass.border,
                shape = shape,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            content()
        }

        // Clean non-overlapping Edit Mode toolbar docked at the bottom of the widget
        if (isEditMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = glass.accentCyan.copy(alpha = 0.22f),
                    modifier = Modifier.padding(start = 6.dp),
                ) {
                    Text(
                        text = sizeBadge,
                        color = glass.accentCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MonoFontFamily,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canMoveUp) {
                        IconButton(onClick = onMoveUp) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Sposta prima",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    if (canMoveDown) {
                        IconButton(onClick = onMoveDown) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Sposta dopo",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onCycleSize,
                        modifier = Modifier.testTag("widget_resize_${widget.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = "Ridimensiona widget (${widget.size.label})",
                            tint = glass.accentCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("widget_remove_${widget.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Rimuovi widget",
                            tint = glass.accentCoral,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClockDateWidget(size: WidgetSize) {
    val glass = IsolaTheme.glass
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(10_000L)
        }
    }
    val blink = rememberInfiniteTransition(label = "colonBlink")
    val colonAlpha by blink.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "colon",
    )

    val date = remember(nowMs) { Date(nowMs) }
    val hourText = remember(nowMs) { SimpleDateFormat("HH", Locale.ITALY).format(date) }
    val minText = remember(nowMs) { SimpleDateFormat("mm", Locale.ITALY).format(date) }
    val dayName = remember(nowMs) {
        SimpleDateFormat("EEEE", Locale.ITALY).format(date).replaceFirstChar { it.uppercase() }
    }
    val dayDate = remember(nowMs) {
        SimpleDateFormat("d MMMM", Locale.ITALY).format(date).replaceFirstChar { it.uppercase() }
    }
    val greeting = remember(nowMs) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Buongiorno"
            hour < 18 -> "Buon pomeriggio"
            else -> "Buonasera"
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (size == WidgetSize.COMPACT) dayName else "$greeting • $dayName",
                color = glass.accentCoral,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(glass.accentCyan),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = hourText,
                color = glass.content,
                fontSize = if (size == WidgetSize.COMPACT) 34.sp else 48.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily,
                maxLines = 1,
            )
            Text(
                text = ":",
                color = glass.accentCyan.copy(alpha = colonAlpha),
                fontSize = if (size == WidgetSize.COMPACT) 32.sp else 44.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = MonoFontFamily,
            )
            Text(
                text = minText,
                color = glass.content.copy(alpha = 0.86f),
                fontSize = if (size == WidgetSize.COMPACT) 34.sp else 48.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = MonoFontFamily,
                maxLines = 1,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = dayDate,
            color = glass.subContent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun WeatherWidget(widgetSize: WidgetSize) {
    val glass = IsolaTheme.glass
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glass.accentAmber.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.14f),
                        radius = size.width * 0.65f,
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.88f, size.height * 0.14f),
                )
            },
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Milano",
                color = glass.content,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = "Sereno",
                tint = glass.accentAmber,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "19°",
                color = glass.content,
                fontSize = if (widgetSize == WidgetSize.COMPACT) 34.sp else 44.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = DisplayFontFamily,
            )
            if (widgetSize != WidgetSize.COMPACT) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ForecastMini("14:00", "20°", true)
                    ForecastMini("17:00", "18°", false)
                    ForecastMini("20:00", "15°", false)
                    ForecastMini("23:00", "13°", false)
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (widgetSize == WidgetSize.COMPACT) "Sereno • Max 21°" else "Sereno • Percepiti 20° • Vento 8 km/h",
            color = glass.subContent,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ForecastMini(hour: String, temp: String, sunny: Boolean) {
    val glass = IsolaTheme.glass
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = hour, color = glass.subContent, fontSize = 10.sp)
        Icon(
            imageVector = if (sunny) Icons.Rounded.WbSunny else Icons.Rounded.WbCloudy,
            contentDescription = null,
            tint = if (sunny) glass.accentAmber else glass.subContent,
            modifier = Modifier.size(16.dp),
        )
        Text(text = temp, color = glass.content, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun BatteryControlsWidget(
    size: WidgetSize,
    battery: BatteryTelemetry,
    networkLabel: String,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
) {
    val glass = IsolaTheme.glass
    val levelColor = when {
        battery.isCharging -> glass.accentMint
        battery.percent <= 20 -> glass.accentCoral
        else -> glass.accentCyan
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(Color.White.copy(alpha = 0.16f), 0f, 360f, false, style = stroke)
                        drawArc(levelColor, -90f, (battery.percent / 100f) * 360f, false, style = stroke)
                    }
                    Icon(
                        imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                        contentDescription = null,
                        tint = levelColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "${battery.percent}%",
                        color = glass.content,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = MonoFontFamily,
                    )
                    Text(
                        text = if (battery.isCharging) "In carica" else "Batteria",
                        color = glass.subContent,
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }
            }
            IconButton(
                onClick = onToggleTorch,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (torchOn) glass.accentAmber.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.1f))
                    .testTag("widget_torch_button"),
            ) {
                Icon(
                    imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    contentDescription = stringResource(R.string.flashlight_label),
                    tint = if (torchOn) glass.accentAmber else glass.content,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Wifi,
                contentDescription = null,
                tint = glass.subContent,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = networkLabel,
                color = glass.subContent,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MusicWidget(
    size: WidgetSize,
    track: MusicTrack,
    state: MusicPlaybackState,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onOpenIsland: () -> Unit,
) {
    val glass = IsolaTheme.glass
    val coverScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "widgetCoverScale",
    )
    val progress = (state.elapsedSec.toFloat() / track.durationSec.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenIsland() },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_album_cover),
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (size == WidgetSize.COMPACT) 46.dp else 64.dp)
                    .graphicsLayer {
                        scaleX = coverScale
                        scaleY = coverScale
                    }
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = track.title,
                        color = glass.content,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    EqualizerBars(isPlaying = state.isPlaying, accent = glass.accentViolet, barHeight = 14.dp)
                }
                Text(
                    text = "${track.artist} • ${formatSeconds(state.elapsedSec)}",
                    color = glass.subContent,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (size != WidgetSize.COMPACT) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = onSkipPrev) {
                            Icon(Icons.Rounded.SkipPrevious, "Precedente", tint = glass.content, modifier = Modifier.size(22.dp))
                        }
                        IconButton(
                            onClick = onPlayPause,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(glass.accentViolet.copy(alpha = 0.28f))
                                .testTag("widget_music_play_pause"),
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pausa" else "Riproduci",
                                tint = glass.content,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        IconButton(onClick = onSkipNext) {
                            Icon(Icons.Rounded.SkipNext, "Successivo", tint = glass.content, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            color = glass.accentViolet,
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp)),
        )
    }
}

@Composable
private fun TimerQuickWidget(
    size: WidgetSize,
    activeTimer: IslandActivity?,
    onStartTimer: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit,
) {
    val glass = IsolaTheme.glass
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = glass.accentAmber,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (activeTimer != null) "Live nella Island" else "Timer Rapido",
                    color = glass.content,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (activeTimer != null) {
                MiniProgressRing(progress = activeTimer.progress, color = activeTimer.accent)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (activeTimer != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatSeconds(activeTimer.remainingSec),
                    color = activeTimer.accent,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = MonoFontFamily,
                )
                Row {
                    IconButton(onClick = onTogglePause) {
                        Icon(
                            imageVector = if (activeTimer.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Pausa o riprendi timer",
                            tint = glass.accentAmber,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(onClick = onStop) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Ferma timer",
                            tint = glass.subContent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        } else {
            val presets = if (size == WidgetSize.COMPACT) listOf(60 to "1m", 300 to "5m") else listOf(60 to "1m", 300 to "5m", 600 to "10m")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                presets.forEach { (sec, label) ->
                    Surface(
                        onClick = { onStartTimer(sec) },
                        shape = RoundedCornerShape(14.dp),
                        color = glass.accentAmber.copy(alpha = 0.2f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("widget_timer_$label"),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = glass.accentAmber,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = MonoFontFamily,
                            )
                        }
                    }
                }
            }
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
                text = "Promemoria (${reminders.count { !it.isDone }})",
                color = glass.content,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (reminders.any { it.isDone }) {
                Text(
                    text = "${reminders.count { it.isDone }} fatti",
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
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (draft.isNotBlank()) {
                                onAdd(draft)
                                draft = ""
                            }
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_input"),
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
                        contentDescription = "Aggiungi promemoria",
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
                        contentDescription = if (item.isDone) "Completato" else "Da fare",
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
                                contentDescription = "Elimina",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IslandLabWidget(
    onTriggerIsland: (IslandType) -> Unit,
) {
    val glass = IsolaTheme.glass
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.island_lab_title),
            color = glass.content,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = "Tocca un evento per animarlo nella Dynamic Island",
            color = glass.subContent,
            fontSize = 11.sp,
        )
        Spacer(modifier = Modifier.height(2.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LabChip("Messaggio", Icons.Rounded.ChatBubble, glass.accentMint, "lab_msg") {
                onTriggerIsland(IslandType.MESSAGE)
            }
            LabChip("Chiamata", Icons.Rounded.Call, glass.accentMint, "lab_call") {
                onTriggerIsland(IslandType.INCOMING_CALL)
            }
            LabChip("Consegna", Icons.Rounded.LocalShipping, glass.accentCyan, "lab_delivery") {
                onTriggerIsland(IslandType.DELIVERY)
            }
            LabChip("Musica", Icons.Rounded.MusicNote, glass.accentViolet, "lab_music") {
                onTriggerIsland(IslandType.MUSIC)
            }
            LabChip("Timer", Icons.Rounded.Timer, glass.accentAmber, "lab_timer") {
                onTriggerIsland(IslandType.TIMER)
            }
        }
    }
}

@Composable
private fun LabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.2f),
        modifier = Modifier.testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(14.dp))
            Text(label, color = IsolaTheme.glass.content, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}
