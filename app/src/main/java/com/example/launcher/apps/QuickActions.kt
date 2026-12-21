package com.example.launcher.apps

import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings
import java.text.Normalizer

/** Comandi trovabili dalla ricerca. [screen] apre una schermata di Android; senza, ci pensa Isola. */
enum class QuickAction(val title: String, val screen: String?, vararg val words: String) {
    WIFI("Wi-Fi", "android.settings.panel.action.WIFI", "wifi", "wi-fi", "wireless", "internet"),
    BLUETOOTH("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth", "cuffie"),
    INTERNET("Dati mobili e internet", "android.settings.panel.action.INTERNET_CONNECTIVITY", "dati mobili", "internet", "rete", "5g"),
    AIRPLANE("Modalità aereo", Settings.ACTION_AIRPLANE_MODE_SETTINGS, "aereo", "modalita aereo", "offline"),
    TORCH("Torcia", null, "torcia", "luce", "flash"),
    VOLUME("Volume", "android.settings.panel.action.VOLUME", "volume", "audio"),
    BATTERY("Batteria", Intent.ACTION_POWER_USAGE_SUMMARY, "batteria", "consumo", "energia"),
    STORAGE("Spazio di archiviazione", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "spazio", "memoria", "archiviazione"),
    DISPLAY("Schermo", Settings.ACTION_DISPLAY_SETTINGS, "schermo", "luminosita", "display"),
    SOUND("Suoni e vibrazione", Settings.ACTION_SOUND_SETTINGS, "suoni", "suoneria", "vibrazione"),
    LOCATION("Posizione", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "posizione", "gps"),
    NFC("NFC e pagamenti", Settings.ACTION_NFC_SETTINGS, "nfc", "contactless"),
    ALARMS("Sveglie", AlarmClock.ACTION_SHOW_ALARMS, "sveglia", "sveglie"),
    TIMERS("Timer", "android.intent.action.SHOW_TIMERS", "timer", "conto alla rovescia"),
    UPDATE("Aggiornamenti di sistema", "android.settings.SYSTEM_UPDATE_SETTINGS", "aggiornamenti", "aggiornamento"),
    ISOLA("Impostazioni di Isola", null, "isola", "impostazioni", "sfondo", "icone", "launcher"),
    SETTINGS("Impostazioni del telefono", Settings.ACTION_SETTINGS, "impostazioni", "sistema", "telefono"),
}

sealed interface SearchHint {
    data class Command(val action: QuickAction) : SearchHint
    data class StartTimer(val minutes: Int) : SearchHint
    data class Result(val value: String) : SearchHint
}

/** Minuscole e senza accenti: "Città" si trova scrivendo "citta". */
internal fun normalizedLabel(label: String): String = Normalizer.normalize(label.lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "")

private val TIMER = Regex("""timer\s+(\d{1,3})(\s*(m|min|minuti|minuto))?""")

fun searchHints(query: String): List<SearchHint> {
    calculate(query)?.let { return listOf(SearchHint.Result(it)) }
    val text = normalizedLabel(query).trim()
    if (text.length < 2) return emptyList()
    val minutes = TIMER.matchEntire(text)?.groupValues?.get(1)?.toInt()
    if (minutes != null && minutes in 1..600) return listOf(SearchHint.StartTimer(minutes))
    return QuickAction.entries.filter { action -> action.words.any { it.startsWith(text) } }
        .sortedBy { action -> if (action.words.first().startsWith(text)) 0 else 1 }
        .take(3).map(SearchHint::Command)
}

/** Le quattro operazioni con parentesi e virgola italiana; null se non e un calcolo completo. */
internal fun calculate(input: String): String? {
    val text = input.replace(" ", "").replace(',', '.').replace('×', '*').replace('x', '*').replace('÷', '/').replace(':', '/')
    if (text.length > 60 || text.none { it.isDigit() } || text.drop(1).none { it in "+-*/" }) return null
    if (text.any { !it.isDigit() && it !in "+-*/.()" }) return null
    val value = runCatching { Calculator(text).evaluate() }.getOrNull()?.takeIf { it.isFinite() } ?: return null
    return java.math.BigDecimal(value).round(java.math.MathContext(12)).stripTrailingZeros().toPlainString().replace('.', ',')
}

private class Calculator(private val text: String) {
    private var at = 0
    fun evaluate(): Double = sum().also { require(at == text.length) }
    private fun next(vararg symbols: Char): Char? = text.getOrNull(at)?.takeIf { it in symbols }?.also { at++ }
    private fun sum(): Double {
        var value = product()
        while (true) when (next('+', '-')) { '+' -> value += product(); '-' -> value -= product(); else -> return value }
    }
    private fun product(): Double {
        var value = factor()
        while (true) when (next('*', '/')) { '*' -> value *= factor(); '/' -> value /= factor(); else -> return value }
    }
    private fun factor(): Double {
        if (next('-') != null) return -factor()
        if (next('(') != null) return sum().also { require(next(')') != null) }
        val start = at
        while (text.getOrNull(at)?.let { it.isDigit() || it == '.' } == true) at++
        return text.substring(start, at).toDouble()
    }
}
