package com.example.ui.island

import androidx.compose.foundation.layout.absoluteOffset
import com.example.R
import com.example.localizedContext

import com.example.launcher.live.EyeMood
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.example.launcher.live.EyeCue
import com.example.launcher.live.eyeMood
import com.example.launcher.live.restingMood
import com.example.launcher.LiveNotifications
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.combinedClickable
import com.example.launcher.live.IslandMood
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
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
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import com.example.launcher.IslandActivity
import com.example.launcher.IslandType
import com.example.launcher.LiveAction
import com.example.launcher.ReplyRecipient
import com.example.launcher.live.NowPlaying
import com.example.ui.theme.IrisViolet
import com.example.ui.theme.IslandObsidian
import com.example.ui.theme.IslandRimGlow
import com.example.ui.theme.rememberArtAccent
import android.os.SystemClock
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.animation.ValueAnimator

@Composable
fun DynamicIslandOverlay(
    activities: List<IslandActivity>,
    isExpanded: Boolean,
    alwaysVisible: Boolean,
    hapticsEnabled: Boolean,
    nowPlaying: NowPlaying?,
    mood: IslandMood,
    cue: EyeCue?,
    /** Dove guardano gli occhi: x da -1 a 1, y da 0 (qui) a 1 (in fondo allo schermo). */
    gaze: () -> Offset,
    /** Vero se la Home e libera, senza altro aperto sopra: solo li gli occhi giocano. */
    homeFree: Boolean,
    onTools: () -> Unit,
    onTouched: () -> Unit,
    onToggleExpand: () -> Unit,
    onCollapse: () -> Unit,
    onCycleActivity: (Boolean) -> Unit,
    onPromoteActivity: (String) -> Unit,
    onDismiss: (String) -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onSeekMusic: (Long) -> Unit,
    onReplyMessage: (ReplyRecipient, String) -> Unit,
    onAnswerCall: (String) -> Unit,
    onEndCall: (String) -> Unit,
    onOpenActivity: (IslandActivity) -> Unit,
    onAction: (LiveAction) -> Unit,
    geometry: IslandGeometry,
    modifier: Modifier = Modifier,
    /** Durante la regolazione la pillola resta visibile e aperta quanto con un avviso. */
    tuning: Boolean = false,
) {
    val textContext = localizedContext()
    val haptic = LocalHapticFeedback.current
    // La musica prende i colori della copertina.
    val artAccent = rememberArtAccent(nowPlaying?.art, IrisViolet)
    val primary = activities.firstOrNull()?.let { if (it.type == IslandType.MUSIC) it.copy(accent = artAccent) else it }
    val secondary = activities.getOrNull(1)
    // Due occhi salutano un avviso appena arrivato, una volta sola.
    val arrival = primary?.takeIf { mood.lively && (it.type == IslandType.MESSAGE || it.type == IslandType.REAL_NOTIFICATION) }?.id
    var greeted by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(arrival) {
        if (arrival != null) delay(1_950L)
        greeted = arrival
    }
    val greeting = arrival?.takeIf { it != greeted }
    // Ogni tanto un'occhiata anche a chi usa il telefono: chiamate, focus e silenzio passano davanti.
    var glance by remember { mutableStateOf<EyeCue?>(null) }
    LaunchedEffect(cue) {
        glance = cue
        if (cue != null) delay(2_400L)
        glance = null
    }
    val eyes = if (tuning) TuningCue else null
    // Un file arrivato, una stampa finita: un sorriso, una volta sola.
    val finished by LiveNotifications.finished.collectAsState()
    var smiling by remember { mutableStateOf(false) }
    LaunchedEffect(finished) {
        smiling = SystemClock.elapsedRealtime() - finished < 3_000L
        if (smiling) delay(2_400L)
        smiling = false
    }
    // Copertina, tempi e batteria hanno la pillola tutta per se. Gli occhi restano solo dove sono loro a raccontare:
    // si riempiono con un avanzamento e battono il tempo del metronomo.
    val company = mood.lively && primary != null && !tuning && (primary.type == IslandType.PROGRESS || primary.notification?.pulse != null)
    // Il solletico: a toccarli ridono.
    var tickle by remember { mutableIntStateOf(0) }
    val feeling = when {
        // Un avanzamento passa davanti a tutto: gli occhi sono il bicchiere.
        primary?.type == IslandType.PROGRESS -> EyeMood.CALM
        smiling -> EyeMood.HAPPY
        !mood.quiet && mood.focusEndsAt == null && glance != null -> glance!!.mood
        else -> restingMood(
            mood.quiet || mood.focusEndsAt != null, mood.charge != null,
            java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
            tired = primary?.type == IslandType.BATTERY && !primary.isCharging,
        )
    }
    val carried = LocalCarriedIcon.current
    val stage = LocalEyeStage.current
    val density = LocalDensity.current
    val play = rememberIslandPlay(
        homeFree && !carried.eyesOut && mood.lively && primary == null && alwaysVisible && !tuning && !mood.quiet && mood.focusEndsAt == null && !mood.hasSides && !smiling, gaze,
    )
    // Chi tocca lo schermo passa davanti al gioco.
    val watching = remember(gaze, play) { { gaze().takeIf { it != Offset.Zero } ?: play.gaze } }
    // Si allarga solo se resta centrata sul foro: con la fotocamera di lato gli occhi ci finirebbero sotto.
    val roomy = geometry.compactWidth + EYES_ROOM
    val pillWidth = if ((company || (primary == null && mood.hasSides)) && geometry.offsetFor(roomy) == geometry.offsetFor(geometry.compactWidth)) roomy else geometry.compactWidth
    // Con caratteri grandi la scheda cresce insieme al testo.
    val fontGrowth = LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    val shouldShow = alwaysVisible || primary != null || tuning

    val targetWidth = when {
        isExpanded && primary != null -> minOf(356.dp, LocalConfiguration.current.screenWidthDp.dp - 16.dp)
        primary != null || eyes != null || mood.hasSides -> pillWidth
        else -> geometry.idleWidth
    }
    val targetHeight = when {
        isExpanded && primary != null -> expandedHeightFor(primary) * fontGrowth + geometry.headerHeight
        else -> geometry.height
    }
    val targetCorner = when {
        isExpanded && primary != null -> 36.dp
        else -> maxOf(24.dp, geometry.height / 2)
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

    val screen = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!tuning) IslandTrip(
            carried,
            home = { with(density) { Offset(screen.width / 2f + geometry.offsetFor(animWidth).toPx(), (geometry.compactTop + geometry.height / 2).toPx()) } },
            enabled = mood.lively && primary == null && !isExpanded,
        )
        IslandPlayground(
            play, geometry.offsetFor(animWidth), geometry.compactTop, geometry.compactTop + geometry.height, geometry.holeWidth,
            Modifier.fillMaxWidth().height(geometry.compactTop + geometry.height + 200.dp),
        )
        AnimatedVisibility(
            visible = shouldShow,
            modifier = Modifier.absoluteOffset { IntOffset(geometry.offsetFor(animWidth).roundToPx(), geometry.compactTop.roundToPx()) },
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
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                tickle++
                                onTouched()
                            }
                        }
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
                            contentDescription = primary?.let { textContext.getString(R.string.dynamic_island, it.title) }
                                ?: textContext.getString(R.string.dynamic_island_2)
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
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onLongClickLabel = textContext.getString(R.string.quick_controls),
                            onLongClick = {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTools()
                            },
                        ) {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            // A chi insiste sulla pillola a riposo rispondono di non essere loro.
                            val resting = primary == null || primary.type == IslandType.BATTERY
                            if (resting && mood.lively && alwaysVisible && !tuning && ValueAnimator.areAnimatorsEnabled() && stage.answers()) {
                                if (primary != null) { onCollapse(); onDismiss(primary.id) }
                            } else onToggleExpand()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = Triple(isExpanded && primary != null, primary?.id, eyes ?: primary?.type),
                        transitionSpec = {
                            (fadeIn(tween(190)) + scaleIn(
                                initialScale = 0.9f,
                                animationSpec = spring(dampingRatio = 0.76f),
                            )) togetherWith fadeOut(tween(110))
                        },
                        contentAlignment = Alignment.Center,
                        label = "islandInnerContent",
                    ) { (expanded, _, face) ->
                        if (expanded && primary != null) {
                            DynamicIslandExpandedCard(
                                activity = primary,
                                all = activities,
                                onShow = onPromoteActivity,
                                geometry = geometry,
                                nowPlaying = nowPlaying,
                                onDismiss = { onDismiss(primary.id) },
                                onPlayPause = onPlayPause,
                                onSkipNext = onSkipNext,
                                onSkipPrev = onSkipPrev,
                                onSeekMusic = onSeekMusic,
                                onReply = onReplyMessage,
                                onAnswerCall = { onAnswerCall(primary.id) },
                                onEndCall = { onEndCall(primary.id) },
                                onOpen = { onOpenActivity(primary) },
                                onAction = onAction,
                            )
                        } else if (face is EyeCue) {
                            IslandEyes(geometry.holeWidth, face.mood, face.look)
                        } else if (primary != null) {
                            if (primary.id == greeting) {
                                val greet = remember(primary.id) {
                                    eyeMood(primary.notification?.text.orEmpty(), java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
                                }
                                IslandEyes(geometry.holeWidth, greet)
                            }
                            else CompactIslandPill(primary, nowPlaying, geometry.holeWidth, feeling.takeIf { company }, gaze, tickle)
                        } else if (!carried.eyesOut) {
                            IdleIslandPill(mood, geometry.holeWidth, if (play.toy != null) EyeMood.CALM else feeling, watching, tickle)
                        }
                    }
                }

                if (!isExpanded) IslandGear(Modifier.width(animWidth).height(animHeight))

                // Detached trailing mini-bubble when 2+ activities exist in compact mode
                AnimatedVisibility(
                    visible = !isExpanded && secondary != null && activities.size >= 2,
                    modifier = Modifier.absoluteOffset(x = bubbleOffset(geometry, pillWidth)),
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
                                    contentDescription = textContext.getString(R.string.second_activity, secondary.title)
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
                            IslandMiniVisual(activity = secondary, sizeDp = 18)
                        }
                    }
                }
            }
        }
    }
}

private val TuningCue = EyeCue(EyeMood.HAPPY, 0, 0L)

/** La bollicina del secondo avviso sta a destra; se li non c'e posto, a sinistra. */
private fun bubbleOffset(geometry: IslandGeometry, width: Dp): Dp {
    val reach = width / 2 + 20.dp
    val right = geometry.offsetFor(width) + reach + 20.dp
    return if (right <= geometry.screenWidth / 2) reach else -reach
}

private fun expandedHeightFor(activity: IslandActivity) = when (activity.type) {
    IslandType.MUSIC -> 176.dp
    IslandType.MESSAGE -> if (activity.canReply) 206.dp else 134.dp
    IslandType.INCOMING_CALL, IslandType.ACTIVE_CALL -> 92.dp
    IslandType.TIMER -> if (activity.notification?.actions.isNullOrEmpty()) 96.dp else 142.dp
    IslandType.BATTERY, IslandType.HINT -> 84.dp
    IslandType.PROGRESS, IslandType.NAVIGATION -> 138.dp
    IslandType.REAL_NOTIFICATION -> 134.dp
}

/** Contenuto ai due lati del foro: a sinistra chi, a destra cosa. Al centro resta la fotocamera. */
@Composable
private fun CompactIslandPill(primary: IslandActivity, nowPlaying: NowPlaying?, holeWidth: Dp, eyes: EyeMood?, gaze: () -> Offset, tickle: Int) {
    if (eyes != null) LivingEyes(
        holeWidth, eyes, EYES_SMALL, gaze, tickle, primary.notification?.pulse,
        primary.progress?.takeIf { primary.type == IslandType.PROGRESS }?.coerceIn(0f, 1f), primary.id,
    )
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            IslandMiniVisual(activity = primary, sizeDp = 23)
        }
        Spacer(Modifier.width(holeWidth + if (eyes != null) EYES_ROOM * 2 else 4.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            val clock = rememberChronometer(primary.chronometerBase, primary.countDown)
            when {
                primary.type == IslandType.MUSIC -> {
                    val left = nowPlaying?.let { rememberTimeLeft(it) }
                    // Oltre l'ora i numeri non ci stanno: restano le barrette.
                    if (left != null && left < 3_600_000L) CompactText(formatSeconds(localizedContext(), (left / 1_000L).toInt()), primary.accent)
                    else EqualizerBars(primary.isPlaying, primary.accent)
                }
                primary.type == IslandType.BATTERY || primary.type == IslandType.HINT -> CompactText(primary.badgeText, primary.accent)
                clock != null -> CompactText(clock, primary.accent)
                primary.notification?.critical != null -> CompactText(primary.notification.critical, primary.accent)
                primary.progress != null -> MiniProgressRing(primary.progress, primary.accent)
                else -> CompactText(primary.title.substringBefore(' '), Color.White)
            }
        }
    }
}

@Composable
private fun CompactText(text: String, color: Color) = Text(
    text = text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
)

@Composable
internal fun IslandMiniVisual(activity: IslandActivity, sizeDp: Int) {
    val icon = activity.icon
    if (icon != null) {
        Image(
            bitmap = icon,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(sizeDp.dp).clip(RoundedCornerShape((sizeDp * 0.3f).dp)),
        )
    } else {
        Icon(islandIcon(activity), null, tint = activity.accent, modifier = Modifier.size((sizeDp * 0.85f).dp))
    }
}

internal fun islandIcon(activity: IslandActivity) = when (activity.type) {
    IslandType.MUSIC -> Icons.Rounded.MusicNote
    IslandType.TIMER -> Icons.Rounded.Timer
    IslandType.MESSAGE -> Icons.Rounded.ChatBubble
    IslandType.INCOMING_CALL, IslandType.ACTIVE_CALL -> Icons.Rounded.Call
    IslandType.NAVIGATION -> Icons.Rounded.Navigation
    IslandType.PROGRESS -> Icons.Rounded.Downloading
    IslandType.BATTERY -> if (activity.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd
    IslandType.HINT -> if (activity.isWaterReminder) Icons.Rounded.WaterDrop else Icons.Rounded.SelfImprovement
    IslandType.REAL_NOTIFICATION -> Icons.Rounded.Notifications
}

/** Testo di un cronometro di sistema, aggiornato ogni secondo solo mentre la home e in primo piano. */
@Composable
internal fun rememberChronometer(base: Long?, countDown: Boolean): String? {
    if (base == null) return null
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(base, owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = SystemClock.elapsedRealtime()
                delay(1_000L - Math.floorMod(now - base, 1_000L) + 5L)
            }
        }
    }
    val seconds = (if (countDown) base - now else now - base).coerceAtLeast(0L) / 1_000L
    return formatSeconds(localizedContext(), seconds.toInt())
}

/** Quanto manca alla fine del brano, un aggiornamento al secondo; null se il lettore non dice la durata. */
@Composable
private fun rememberTimeLeft(playing: NowPlaying): Long? {
    if (playing.durationMs <= 0) return null
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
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
    return (playing.durationMs - playing.positionAt(now)).coerceAtLeast(0L)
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

internal fun formatSeconds(context: android.content.Context, totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = safe % 3600 / 60
    val s = safe % 60
    return if (h > 0) context.getString(R.string.duration_hours_minutes_seconds, h, m, s)
    else context.getString(R.string.duration_minutes_seconds, m, s)
}
