package com.example.launcher.apps

import com.example.R

import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings
import java.text.Normalizer
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Comandi trovabili dalla ricerca. [screen] apre una schermata di Android; senza, ci pensa Isola. */
enum class QuickAction(@androidx.annotation.StringRes val titleRes: Int, val screen: String?, vararg val words: String) {
    WIFI(R.string.wi_fi, "android.settings.panel.action.WIFI", "wifi", "wi-fi", "wireless", "internet"),
    BLUETOOTH(R.string.bluetooth, Settings.ACTION_BLUETOOTH_SETTINGS, "bluetooth", "cuffie", "headphones"),
    INTERNET(R.string.mobile_data_internet, "android.settings.panel.action.INTERNET_CONNECTIVITY", "dati mobili", "internet", "rete", "5g", "mobile data", "network"),
    AIRPLANE(R.string.airplane_mode, Settings.ACTION_AIRPLANE_MODE_SETTINGS, "aereo", "modalita aereo", "offline", "airplane mode", "flight mode"),
    TORCH(R.string.flashlight_label, null, "torcia", "luce", "flash", "flashlight", "torch"),
    VOLUME(R.string.volume_label, "android.settings.panel.action.VOLUME", "volume", "audio"),
    BATTERY(R.string.battery_on_battery, Intent.ACTION_POWER_USAGE_SUMMARY, "batteria", "consumo", "energia", "battery", "power usage"),
    STORAGE(R.string.storage, Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "spazio", "memoria", "archiviazione", "storage", "memory"),
    DISPLAY(R.string.display, Settings.ACTION_DISPLAY_SETTINGS, "schermo", "luminosita", "display", "screen", "brightness"),
    SOUND(R.string.sound_vibration, Settings.ACTION_SOUND_SETTINGS, "suoni", "suoneria", "vibrazione", "sound", "ringtone", "vibration"),
    LOCATION(R.string.location, Settings.ACTION_LOCATION_SOURCE_SETTINGS, "posizione", "gps", "location"),
    NFC(R.string.nfc_payments, Settings.ACTION_NFC_SETTINGS, "nfc", "contactless", "payments"),
    ALARMS(R.string.alarms, AlarmClock.ACTION_SHOW_ALARMS, "sveglia", "sveglie", "alarm", "alarms"),
    TIMERS(R.string.timer, "android.intent.action.SHOW_TIMERS", "timer", "conto alla rovescia", "timers", "countdown"),
    UPDATE(R.string.system_updates, "android.settings.SYSTEM_UPDATE_SETTINGS", "aggiornamenti", "aggiornamento", "updates", "system update"),
    ISOLA(R.string.isola_settings, null, "isola", "impostazioni", "sfondo", "icone", "launcher", "isola settings", "wallpaper", "icons"),
    SETTINGS(R.string.phone_settings, Settings.ACTION_SETTINGS, "impostazioni", "sistema", "telefono", "settings", "system", "phone settings"),
}

sealed interface SearchHint {
    data class Command(val action: QuickAction) : SearchHint
    data class StartTimer(val minutes: Int) : SearchHint
    data class Result(val value: java.math.BigDecimal) : SearchHint
}

/** Minuscole e senza accenti: "Città" si trova scrivendo "citta". */
internal fun normalizedLabel(label: String): String = Normalizer.normalize(label.lowercase(), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "")

private val TIMER = Regex("""timer\s+(\d{1,3})(\s*(m|min|minuti|minuto|minutes|minute))?""")

fun searchHints(query: String): List<SearchHint> {
    calculateValue(query)?.let { return listOf(SearchHint.Result(it)) }
    val text = normalizedLabel(query).trim()
    if (text.length < 2) return emptyList()
    val minutes = TIMER.matchEntire(text)?.groupValues?.get(1)?.toInt()
    if (minutes != null && minutes in 1..600) return listOf(SearchHint.StartTimer(minutes))
    return QuickAction.entries.filter { action -> action.words.any { it.startsWith(text) } }
        .sortedBy { action -> if (action.words.first().startsWith(text)) 0 else 1 }
        .take(3).map(SearchHint::Command)
}

/** Le quattro operazioni con parentesi e virgola italiana; null se non e un calcolo completo. */
internal fun calculate(input: String, locale: Locale = Locale.ITALIAN): String? =
    calculateValue(input)?.let { formatCalculation(it, locale) }

internal fun formatCalculation(value: java.math.BigDecimal, locale: Locale): String =
    DecimalFormat("0", DecimalFormatSymbols.getInstance(locale)).apply {
        maximumFractionDigits = value.scale().coerceAtLeast(0)
    }.format(value)

private fun calculateValue(input: String): java.math.BigDecimal? {
    val text = input.replace(" ", "").replace(',', '.').replace('×', '*').replace('x', '*').replace('÷', '/').replace(':', '/')
    if (text.length > 60 || text.none { it.isDigit() } || text.drop(1).none { it in "+-*/" }) return null
    if (text.any { !it.isDigit() && it !in "+-*/.()" }) return null
    val value = runCatching { Calculator(text).evaluate() }.getOrNull()?.takeIf { it.isFinite() } ?: return null
    return java.math.BigDecimal(value).round(java.math.MathContext(12)).stripTrailingZeros()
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
