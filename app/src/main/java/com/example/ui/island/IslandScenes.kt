package com.example.ui.island

import android.app.KeyguardManager
import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.launcher.live.isNewMorning
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Reazioni di un attimo a qualcosa che e successo davvero. */
enum class EyeScene { MORNING, DAZZLED, NOT_FOUND }

/** Chi vede succedere qualcosa lo racconta qui, gli occhi recitano. Se in quel momento non ci sono, pazienza. */
class EyeStage {
    internal class Act(val scene: EyeScene) { val at = SystemClock.elapsedRealtime() }
    internal var act by mutableStateOf<Act?>(null)
        private set

    fun play(scene: EyeScene) { act = Act(scene) }
}

val LocalEyeStage = staticCompositionLocalOf { EyeStage() }

/** Una reazione in ritardo non si capisce piu. */
internal fun EyeStage.Act.fresh() = SystemClock.elapsedRealtime() - at < 1_000L

/** La torcia che si accende e il primo sguardo del mattino. */
@Composable
internal fun WatchScenes(stage: EyeStage, torchOn: Boolean) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val before = remember { booleanArrayOf(torchOn) }
    LaunchedEffect(torchOn) {
        if (torchOn && !before[0]) stage.play(EyeScene.DAZZLED)
        before[0] = torchOn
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
    delay(250)
    launch { shut[0].animateTo(0f, tween(280)) }
    delay(320)
    launch { shut[1].animateTo(0f, tween(280)) }
    delay(200)
    // Si stiracchiano.
    stretch.animateTo(0.3f, tween(260))
    stretch.animateTo(0f, tween(220))
}

internal suspend fun dazzle(shut: List<Animatable<Float, AnimationVector1D>>) = coroutineScope {
    shut.forEach { launch { it.animateTo(0.85f, tween(70)); delay(300); it.animateTo(0f, tween(480)) } }
}
