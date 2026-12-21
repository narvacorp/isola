package com.example.launcher.apps

import com.example.launcher.AppEntry

fun migrateKeys(saved: List<String>, apps: List<AppEntry>): List<String> {
    // Le vecchie preferenze riguardavano solo l'utente corrente.
    val primary = mutableMapOf<String, String>()
    for (app in apps) {
        if ('#' !in app.uniqueKey) primary.putIfAbsent(app.packageName, app.uniqueKey)
    }
    return saved.map { primary[it] ?: it }
}
