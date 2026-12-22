package com.example.ui.screens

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
    val icon: ImageVector, val title: String, val why: String, val without: String, val action: String,
) {
    WELCOME(Icons.Rounded.AutoAwesome, "Benvenuto in Isola",
        "Sistemiamo tutto in un minuto, una cosa alla volta. Ogni passo si può saltare e rifare più tardi.", "", "Iniziamo"),
    HOME(Icons.Rounded.Home, "Usa Isola come schermata Home",
        "Così il tasto Home apre sempre Isola. Le tue app e i tuoi dati non cambiano.",
        "Se salti, Isola resta un'app da aprire a mano.", "Scegli Isola"),
    NOTIFICATIONS(Icons.Rounded.Notifications, "Mostra le notifiche nella Island",
        "Messaggi, chiamate, timer e musica compaiono nella pillola in alto, con i numeri sulle icone. Isola li legge solo sul telefono e non li invia a nessuno.",
        "Se salti, la pillola mostra solo batteria e strumenti.", "Apri il consenso"),
    USAGE(Icons.Rounded.Apps, "Metti in Home le app che usi di più",
        "Android tiene il conto di quanto usi le app. Isola lo legge per riempire la Home al posto tuo.",
        "Se salti, scegli tu le app una per una.", "Apri il consenso"),
    WEATHER(Icons.Rounded.WbSunny, "Il meteo della tua città",
        "Scrivi il nome della città. Isola non chiede mai la tua posizione.",
        "Se salti, il riquadro del meteo resta vuoto.", "Scegli la città"),
    ISLAND(Icons.Rounded.Tune, "Guarda la pillola in alto",
        "Deve stare attorno alla fotocamera, oppure al centro se il tuo telefono non ha il foro. Se è storta la sistemi con quattro cursori.",
        "", "La sistemo"),
    DONE(Icons.Rounded.TaskAlt, "Tutto pronto", "Quattro gesti da ricordare:", "", "Vai alla Home"),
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
                Modifier.fillMaxWidth().padding(top = 16.dp).semantics { contentDescription = "Passo ${index + 1} di ${SetupStep.entries.size}" },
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
                Text(step.title, color = Color.White, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, fontFamily = DisplayFontFamily)
                Text(step.why, color = Color.White.copy(alpha = 0.86f), fontSize = 17.sp, lineHeight = 25.sp)
                if (step == SetupStep.DONE) {
                    Tip("Scorri in su", "tutte le app e la ricerca")
                    Tip("Scorri in giù", "le notifiche")
                    Tip("Tieni premuto su un punto vuoto", "cambi widget, sfondo e opzioni")
                    Tip("Due tocchi su un punto vuoto", "i comandi rapidi della Island")
                }
                if (done) Text(
                    if (step == SetupStep.WEATHER) "Fatto: ${state.prefs.weatherCity?.name.orEmpty()}" else "Fatto, è attivo.",
                    color = EmeraldMint, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                ) else if (step.without.isNotEmpty()) Text(step.without, color = glass.subContent, fontSize = 14.sp, lineHeight = 20.sp)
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
            ) { Text(if (done) "Avanti" else if (stuck) "Riprova" else step.action, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
            Box(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 6.dp), Alignment.Center) {
                val skip = when {
                    step == SetupStep.ISLAND -> "È già a posto"
                    step == SetupStep.WELCOME -> "Faccio da solo"
                    step == SetupStep.DONE || done -> null
                    else -> "Non ora"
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
    Text("Non è ancora attivo", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    if (step == SetupStep.HOME) {
        if (Build.VERSION.SDK_INT >= 29) {
            Line("1", "Tocca Riprova e scegli Isola nell'elenco.")
            Line("2", "Conferma con «Imposta come predefinita».")
        } else {
            Line("1", "Tocca Riprova e apri la voce «App Home».")
            Line("2", "Scegli Isola e torna qui con il tasto Indietro.")
        }
    } else {
        Line("1", "Tocca Riprova e accendi l'interruttore di Isola.")
        // Il blocco per le app installate a mano esiste da Android 13.
        if (Build.VERSION.SDK_INT >= 33) {
            Line("2", "Se Android parla di «impostazione con limitazioni», apri la scheda di Isola qui sotto.")
            Line("3", "Tocca i tre puntini in alto a destra, poi «Consenti impostazioni con limitazioni».")
            Line("4", "Torna qui e tocca Riprova.")
            TextButton(onAppInfo, Modifier.heightIn(min = 48.dp)) { Text("Apri la scheda di Isola", color = IsolaTheme.glass.accentCyan, fontSize = 15.sp) }
        }
    }
}

@Composable
private fun Line(number: String, text: String) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
    Text(number, Modifier.width(14.dp), color = IsolaTheme.glass.accentCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    Text(text, color = Color.White.copy(alpha = 0.86f), fontSize = 15.sp, lineHeight = 21.sp)
}
