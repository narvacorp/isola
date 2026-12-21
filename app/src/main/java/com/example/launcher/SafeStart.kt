package com.example.launcher

import android.annotation.SuppressLint
import android.content.Context

/**
 * Freno ai blocchi ripetuti: ogni avvio che non arriva a stabilizzarsi conta come fallito, qualunque ne sia la causa.
 * Usa un file proprio, scritto subito: deve funzionare anche se le preferenze di Isola sono illeggibili.
 */
@SuppressLint("ApplySharedPref")
class SafeStart(context: Context, private val now: () -> Long = System::currentTimeMillis) {
    private val store = context.applicationContext.getSharedPreferences("isola_safe_start", Context.MODE_PRIVATE)

    /** true se gli ultimi avvii sono falliti uno dopo l'altro: va mostrata la home di emergenza. */
    fun begin(): Boolean {
        val time = now()
        val failed = store.getString(FAILED, "").orEmpty().split(',').mapNotNull(String::toLongOrNull)
            .filter { time - it in 0..WINDOW_MS }
        if (failed.size >= LIMIT) return true
        store.edit().putString(FAILED, (failed + time).joinToString(",")).commit()
        return false
    }

    /** L'avvio ha retto, o la schermata e stata lasciata normalmente. */
    fun stable() { store.edit().remove(FAILED).commit() }

    var widgetsSuspended: Boolean
        get() = store.getBoolean(NO_WIDGETS, false)
        set(value) { store.edit().putBoolean(NO_WIDGETS, value).commit() }

    companion object {
        const val STABLE_AFTER_MS = 8_000L
        private const val LIMIT = 3
        private const val WINDOW_MS = 3 * 60_000L
        private const val FAILED = "failed"
        private const val NO_WIDGETS = "no_widgets"
    }
}
