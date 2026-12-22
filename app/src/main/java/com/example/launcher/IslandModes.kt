package com.example.launcher

import com.example.launcher.LiveNotification.Kind

/** Quanto spazio dare nella Island ai messaggi e agli avvisi di un'app. Chiamate, timer e consegne passano sempre. */
enum class IslandMode(val label: String) { NORMAL("Normale"), COMPACT("Solo pillola"), OFF("Mai") }

internal fun encodeModes(modes: Map<String, IslandMode>): String =
    modes.filterValues { it != IslandMode.NORMAL }.entries.joinToString("|") { "${it.key}:${it.value.name}" }

internal fun decodeModes(raw: String?): Map<String, IslandMode> = raw.orEmpty().split("|").mapNotNull { entry ->
    val mode = IslandMode.entries.firstOrNull { it.name == entry.substringAfter(':', "") } ?: return@mapNotNull null
    entry.substringBefore(':').ifBlank { null }?.let { it to mode }
}.toMap()

internal fun modeFor(item: LiveNotification, modes: Map<String, IslandMode>): IslandMode =
    if (item.kind == Kind.MESSAGE || item.kind == Kind.ALERT) modes[item.packageName] ?: IslandMode.NORMAL else IslandMode.NORMAL
