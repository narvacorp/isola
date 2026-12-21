package com.example.launcher.apps

import com.example.launcher.AppEntry
import java.text.Normalizer

private val marks = Regex("\\p{M}+")
private val separators = Regex("[^\\p{L}\\p{N}]+")

private fun normalize(text: String): String {
    val lower = text.lowercase()
    val plain = if (lower.all { it.code < 128 }) lower
        else Normalizer.normalize(lower, Normalizer.Form.NFD).replace(marks, "")
    return plain.replace(separators, " ").trim()
}

fun search(apps: List<AppEntry>, query: String, ranking: List<String> = emptyList()): List<AppEntry> {
    val q = normalize(query)
    if (q.isEmpty()) return apps
    val ranks = ranking.withIndex().associate { it.value to it.index }
    return apps.mapNotNull { app ->
        val label = normalize(app.label)
        val quality = when {
            label == q -> 0
            label.startsWith(q) -> 1
            ' ' in label && initialsMatch(label, q) -> 2
            q in label -> 3
            q.length >= 4 && label.indices.any { i ->
                (i == 0 || label[i - 1] == ' ') && nearPrefix(label, i, q)
            } -> 4
            else -> return@mapNotNull null
        }
        Triple(quality, ranks[app.uniqueKey] ?: Int.MAX_VALUE, app)
    }.sortedWith(compareBy({ it.first }, { it.second })).map { it.third }
}

private fun initialsMatch(label: String, q: String): Boolean {
    var matched = 0
    for (i in label.indices) {
        if (i > 0 && label[i - 1] != ' ') continue
        if (label[i] != q[matched]) return false
        if (++matched == q.length) return true
    }
    return false
}

// Dopo il primo scarto basta confrontare le code, senza matrice di Levenshtein.
private fun nearPrefix(label: String, start: Int, q: String): Boolean {
    if (label.length - start < q.length - 1) return false
    var i = 0
    while (i < q.length && start + i < label.length && label[start + i] == q[i]) i++
    if (i >= q.lastIndex) return true
    fun tail(a: Int, b: Int) = label.regionMatches(start + a, q, b, q.length - b)
    return tail(i + 1, i + 1) || tail(i, i + 1) || tail(i + 1, i) ||
        (label[start + i] == q[i + 1] && label.getOrNull(start + i + 1) == q[i] &&
            tail(i + 2, i + 2))
}
