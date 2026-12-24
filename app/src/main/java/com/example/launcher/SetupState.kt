package com.example.launcher

import com.example.R

import android.content.Context
import java.io.File

/** Un consenso che c'era e non c'e piu. */
enum class HealthIssue(@androidx.annotation.StringRes val textRes: Int) {
    NOTIFICATIONS(R.string.isola_no_longer_receives_notifications),
    USAGE(R.string.isola_can_no_longer_see_your_most),
}

/**
 * Appunti sulla prima configurazione. Stanno fuori da ogni copia di sicurezza: su un telefono nuovo i consensi
 * vanno chiesti di nuovo, qualunque cosa dica la configurazione trasferita.
 */
class SetupState(private val context: Context) {
    private fun file(name: String) = File(context.noBackupFilesDir, "setup-$name")

    operator fun get(name: String): Boolean = file(name).exists()

    operator fun set(name: String, on: Boolean) {
        runCatching { if (on) file(name).createNewFile() else file(name).delete() }
    }

    /** Passo a cui si era arrivati: diventando la Home, Android riavvia Isola a meta percorso. */
    var step: Int
        get() = runCatching { file("step").readText().toInt() }.getOrDefault(0)
        set(value) { runCatching { file("step").writeText(value.toString()) } }

    /** Appena installata, non aggiornata sopra una versione gia in uso. */
    fun isFreshInstall(): Boolean = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).let { it.firstInstallTime == it.lastUpdateTime }
    }.getOrDefault(false)

    /** Ricorda i consensi visti attivi e segnala il primo che e stato tolto. */
    fun check(notifications: Boolean, usage: Boolean): HealthIssue? {
        if (notifications) this[HealthIssue.NOTIFICATIONS.name] = true
        if (usage) this[HealthIssue.USAGE.name] = true
        return when {
            !notifications && this[HealthIssue.NOTIFICATIONS.name] -> HealthIssue.NOTIFICATIONS
            !usage && this[HealthIssue.USAGE.name] -> HealthIssue.USAGE
            else -> null
        }
    }

    companion object {
        const val DONE = "done"
        const val STARTED = "started"
    }
}
