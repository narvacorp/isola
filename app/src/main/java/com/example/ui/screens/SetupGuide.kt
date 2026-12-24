package com.example.ui.screens

import com.example.R
import com.example.localizedContext

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.launcher.LauncherUiState
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IsolaTheme
import kotlinx.coroutines.delay

internal enum class SetupStep(
    val icon: ImageVector, @androidx.annotation.StringRes val titleRes: Int, @androidx.annotation.StringRes val whyRes: Int,
    @androidx.annotation.StringRes val withoutRes: Int?, @androidx.annotation.StringRes val actionRes: Int,
) {
    WELCOME(Icons.Rounded.AutoAwesome, R.string.welcome_to_isola,
        R.string.setup_takes_about_a_minute_you_can, null, R.string.get_started),
    HOME(Icons.Rounded.Home, R.string.use_isola_as_your_home_screen,
        R.string.the_home_button_will_always_open_isola,
        R.string.if_you_skip_this_you_can_still, R.string.choose_isola),
    NOTIFICATIONS(Icons.Rounded.Notifications, R.string.show_notifications_in_the_island,
        R.string.messages_calls_timers_and_music_appear_in,
        R.string.if_you_skip_this_the_pill_only, R.string.open_permissions),
    USAGE(Icons.Rounded.Apps, R.string.put_your_most_used_apps_on_home,
        R.string.android_tracks_how_often_you_use_apps,
        R.string.if_you_skip_this_you_choose_apps, R.string.open_permissions),
    WEATHER(Icons.Rounded.WbSunny, R.string.weather_for_your_city,
        R.string.enter_a_city_name_isola_never_asks,
        R.string.if_you_skip_this_the_weather_tile, R.string.choose_city),
    ISLAND(Icons.Rounded.Tune, R.string.check_the_pill_at_the_top,
        R.string.it_should_sit_around_the_camera_or,
        null, R.string.adjust_it),
    DONE(Icons.Rounded.TaskAlt, R.string.all_set, R.string.four_gestures_to_remember, null, R.string.go_to_home),
}

private fun SetupStep.isDone(state: LauncherUiState) = when (this) {
    SetupStep.HOME -> state.isDefaultLauncher
    SetupStep.NOTIFICATIONS -> state.notifAccessGranted
    SetupStep.USAGE -> state.usageAccessGranted
    SetupStep.WEATHER -> state.prefs.weatherCity != null
    else -> false
}

/** Prima configurazione: un passo per schermata, stato letto dal telefono e mai dato per scontato. */
@Composable
fun SetupGuide(
    state: LauncherUiState,
    topSpace: Dp,
    firstStep: Int,
    /** Mostra solo questo passo e poi chiude. */
    single: Boolean,
    onStep: (Int) -> Unit,
    onRequestHome: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenUsage: () -> Unit,
    onChooseCity: () -> Unit,
    onTuneIsland: () -> Unit,
    onAppInfo: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textContext = localizedContext()
    val glass = IsolaTheme.glass
    var index by rememberSaveable { mutableIntStateOf(firstStep.coerceIn(SetupStep.entries.indices)) }
    LaunchedEffect(index) { onStep(index) }
    val step = SetupStep.entries[index]
    val done = step.isDone(state)
    var asked by rememberSaveable(index) { mutableStateOf(false) }
    // Tornati qui senza il consenso: e il momento di spiegare gli intoppi, non prima.
    var stuck by rememberSaveable(index) { mutableStateOf(false) }
    val doneOnEntry = remember(index) { done }
    fun next() { if (single) onFinish() else if (index < SetupStep.entries.lastIndex) index++ else onFinish() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (asked) stuck = true }
    LaunchedEffect(index, done) {
        if (done && !doneOnEntry) { delay(1_100); next() }
    }
    BackHandler { if (single) onFinish() else if (index > 0) index-- }

    Box(
        modifier.fillMaxSize().background(Color(0xFF080C18)).clickable(remember { MutableInteractionSource() }, null) {},
        Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(top = topSpace).navigationBarsPadding().padding(horizontal = 28.dp)) {
            if (!single) Row(
                Modifier.fillMaxWidth().padding(top = 16.dp).semantics { contentDescription = textContext.getString(R.string.setup_step_progress, index + 1, SetupStep.entries.size) },
                Arrangement.spacedBy(6.dp),
            ) {
                for (i in SetupStep.entries.indices) Box(
                    Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i <= index) glass.accentCyan else Color.White.copy(alpha = 0.16f)),
                )
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 24.dp), Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                Box(Modifier.size(84.dp).clip(RoundedCornerShape(28.dp)).background(glass.accentCyan.copy(alpha = 0.16f)), Alignment.Center) {
                    Icon(if (done) Icons.Rounded.CheckCircle else step.icon, null, Modifier.size(42.dp), if (done) EmeraldMint else glass.accentCyan)
                }
                Text(textContext.getString(step.titleRes), color = Color.White, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFontFamily)
                Text(textContext.getString(step.whyRes), color = Color.White.copy(alpha = 0.86f), fontSize = 17.sp, lineHeight = 25.sp)
                if (step == SetupStep.DONE) {
                    Tip(textContext.getString(R.string.swipe_up), textContext.getString(R.string.all_apps_and_search))
                    Tip(textContext.getString(R.string.swipe_down), textContext.getString(R.string.notifications_2))
                    Tip(textContext.getString(R.string.touch_and_hold_an_empty_spot), textContext.getString(R.string.change_widgets_wallpaper_and_settings))
                    Tip(textContext.getString(R.string.double_tap_an_empty_spot), textContext.getString(R.string.island_quick_controls))
                }
                if (done) Text(
                    if (step == SetupStep.WEATHER) textContext.getString(R.string.set, state.prefs.weatherCity?.name.orEmpty()) else textContext.getString(R.string.done_it_enabled),
                    color = EmeraldMint, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                ) else if (step.withoutRes != null) Text(textContext.getString(step.withoutRes), color = glass.subContent, fontSize = 14.sp, lineHeight = 20.sp)
                if (stuck && !done) Help(step, onAppInfo)
            }
            Button(
                onClick = {
                    when (step) {
                        SetupStep.WELCOME, SetupStep.DONE -> next()
                        SetupStep.ISLAND -> onTuneIsland()
                        else -> if (done) next() else {
                            asked = step != SetupStep.WEATHER
                            when (step) {
                                SetupStep.HOME -> onRequestHome()
                                SetupStep.NOTIFICATIONS -> onOpenNotifications()
                                SetupStep.USAGE -> onOpenUsage()
                                else -> onChooseCity()
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp), shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = glass.accentCyan, contentColor = Color(0xFF041C2B)),
            ) { Text(if (done) textContext.getString(R.string.next_2) else if (stuck) textContext.getString(R.string.retry) else textContext.getString(step.actionRes), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
            Box(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 6.dp), Alignment.Center) {
                val skip = when {
                    step == SetupStep.ISLAND -> textContext.getString(R.string.looks_right)
                    step == SetupStep.WELCOME -> textContext.getString(R.string.set_up_manually)
                    step == SetupStep.DONE || done -> null
                    else -> textContext.getString(R.string.not_now)
                }
                if (skip != null) TextButton({ if (step == SetupStep.WELCOME) onFinish() else next() }, Modifier.heightIn(min = 48.dp)) {
                    Text(skip, color = Color.White.copy(alpha = 0.8f), fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun Tip(gesture: String, result: String) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.07f)).padding(horizontal = 16.dp, vertical = 10.dp),
) {
    Text(gesture, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    Text(result, color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp)
}

/** Gli intoppi conosciuti, detti con le parole che si leggono sullo schermo di Android. */
@Composable
private fun Help(step: SetupStep, onAppInfo: () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f)).padding(16.dp), Arrangement.spacedBy(8.dp),
) {
    val textContext = localizedContext()
    Text(textContext.getString(R.string.still_off), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    if (step == SetupStep.HOME) {
        if (Build.VERSION.SDK_INT >= 29) {
            Line(1, textContext.getString(R.string.tap_retry_and_choose_isola_from_the))
            Line(2, textContext.getString(R.string.confirm_with_set_as_default))
        } else {
            Line(1, textContext.getString(R.string.tap_retry_and_open_home_app))
            Line(2, textContext.getString(R.string.choose_isola_and_return_here_with_the))
        }
    } else {
        Line(1, textContext.getString(R.string.tap_retry_and_turn_on_the_isola))
        // Il blocco per le app installate a mano esiste da Android 13.
        if (Build.VERSION.SDK_INT >= 33) {
            Line(2, textContext.getString(R.string.if_android_says_restricted_setting_open_isola))
            Line(3, textContext.getString(R.string.tap_the_three_dots_at_the_top))
            Line(4, textContext.getString(R.string.come_back_here_and_tap_retry))
            TextButton(onAppInfo, Modifier.heightIn(min = 48.dp)) { Text(textContext.getString(R.string.open_isola_app_info), color = IsolaTheme.glass.accentCyan, fontSize = 15.sp) }
        }
    }
}

@Composable
private fun Line(number: Int, text: String) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    Text(localizedContext().getString(R.string.integer, number), Modifier.width(14.dp), color = IsolaTheme.glass.accentCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Text(text, color = Color.White.copy(alpha = 0.86f), fontSize = 15.sp, lineHeight = 21.sp)
}
