package com.example.ui.island

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.launcher.live.EyeProp
import com.example.launcher.live.insisting
import com.example.launcher.live.isNewMorning
import com.example.launcher.live.steadyProp
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Reazioni di un attimo a qualcosa che e successo davvero. */
enum class EyeScene { MORNING, DAZZLED, SEARCH, NOT_FOUND, DISGUISE }

/** Quanto dura il travestimento. */
internal const val DISGUISED = 3_800L

/** Chi vede succedere qualcosa lo racconta qui, gli occhi recitano. Se in quel momento non ci sono, pazienza. */
class EyeStage {
    internal class Act(val scene: EyeScene, val at: Long)
    /** Gli ultimi tocchi sulla pillola a riposo. */
    private var taps = emptyList<Long>()
    private var disguisedAt = -DISGUISED

    /** Vero se a questo tocco rispondono loro, travestendosi, invece della scheda. Anche i tocchi durante lo scherzo ne fanno parte. */
    internal fun answers(now: Long = SystemClock.elapsedRealtime()): Boolean {
        if (discreet) return false
        if (now - disguisedAt < DISGUISED) return true
        taps = (taps + now).takeLast(4)
        if (!insisting(taps)) return false
        taps = emptyList()
        disguisedAt = now
        play(EyeScene.DISGUISE, now)
        return true
    }

    internal var act by mutableStateOf<Act?>(null)
        private set

    /** Come disegnare gli accessori: lo sa chi disegna gli occhi, [owner] dice quali. */
    internal class Gear(val owner: Any, val draw: DrawScope.() -> Unit)
    internal var gear by mutableStateOf<Gear?>(null)

    /** Quello che portano finche dura, senza disegnare nulla da fermi. */
    internal var steady by mutableStateOf<EyeProp?>(null)

    /** Vero durante una chiamata o una registrazione: niente accessori, potrebbero sembrare qualcuno che guarda. */
    internal var discreet by mutableStateOf(false)

    fun play(scene: EyeScene, now: Long = SystemClock.elapsedRealtime()) { act = Act(scene, now) }

    /** La ricerca e finita: lente e cappello si mettono via subito. */
    fun stopSearching() { if (act?.scene == EyeScene.SEARCH || act?.scene == EyeScene.NOT_FOUND) act = null }
}

val LocalEyeStage = staticCompositionLocalOf { EyeStage() }

/** Una reazione in ritardo non si capisce piu. */
internal fun EyeStage.Act.fresh() = SystemClock.elapsedRealtime() - at < 1_000L

/** Non serve un permesso: Android dice solo che qualcuno sta registrando, non chi. */
private fun AudioManager?.busyTalking() = this != null && (mode == AudioManager.MODE_IN_CALL || mode == AudioManager.MODE_IN_COMMUNICATION || activeRecordingConfigurations.isNotEmpty())

/** La torcia che si accende, le notizie da leggere e il primo sguardo del mattino. */
@Composable
internal fun WatchScenes(stage: EyeStage, torchOn: Boolean, reading: Boolean) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val before = remember { booleanArrayOf(torchOn) }
    DisposableEffect(stage) {
        val audio = context.getSystemService(AudioManager::class.java)
        val watch = object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) { stage.discreet = audio.busyTalking() }
        }
        stage.discreet = audio.busyTalking()
        audio?.registerAudioRecordingCallback(watch, null)
        onDispose { audio?.unregisterAudioRecordingCallback(watch) }
    }
    LaunchedEffect(torchOn) {
        if (torchOn && !before[0]) stage.play(EyeScene.DAZZLED)
        before[0] = torchOn
    }
    LaunchedEffect(torchOn, reading) {
        val next = steadyProp(torchOn, reading)
        // Prima strizzano gli occhi, poi si mettono gli occhiali. E sfogliando le pagine non li mettono e tolgono di corsa.
        if (next != null) delay(600)
        stage.steady = next
    }
    LaunchedEffect(owner) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true) return@repeatOnLifecycle
            val seen = context.getSharedPreferences("island_eyes", Context.MODE_PRIVATE)
            val today = LocalDate.now().toEpochDay()
            if (!isNewMorning(seen.getLong("morning", 0L), today, LocalTime.now().hour)) return@repeatOnLifecycle
            seen.edit().putLong("morning", today).apply()
            // Prima si vede la Home, poi si svegliano.
            delay(350)
            stage.play(EyeScene.MORNING)
        }
    }
}

/** [shut] sono le due palpebre, 1 chiusa. */
internal suspend fun wakeUp(shut: List<Animatable<Float, AnimationVector1D>>, stretch: Animatable<Float, AnimationVector1D>) = coroutineScope {
    shut.forEach { it.snapTo(1f) }
    delay(380)
    launch { shut[0].animateTo(0f, tween(420)) }
    delay(480)
    launch { shut[1].animateTo(0f, tween(420)) }
    delay(300)
    // Si stiracchiano.
    stretch.animateTo(0.3f, tween(390))
    stretch.animateTo(0f, tween(330))
}

internal suspend fun dazzle(shut: List<Animatable<Float, AnimationVector1D>>) = coroutineScope {
    shut.forEach { launch { it.animateTo(0.85f, tween(100)); delay(450); it.animateTo(0f, tween(720)) } }
}
