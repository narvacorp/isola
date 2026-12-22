package com.example.launcher.live

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import com.example.launcher.LiveNotifications
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Concentrazione: Non disturbare per un tempo scelto, poi tutto torna com'era.
 * La fine e affidata ad Android e ricontrollata a ogni avvio, cosi il telefono non resta muto per errore.
 */
object FocusSession {
    private val end = MutableStateFlow<Long?>(null)
    val endsAt: StateFlow<Long?> = end.asStateFlow()

    private fun store(context: Context) = context.applicationContext.getSharedPreferences("isola_focus", Context.MODE_PRIVATE)

    /** Falso se manca l'accesso alle notifiche, che serve per cambiare Non disturbare. */
    fun start(context: Context, minutes: Int): Boolean {
        if (!LiveNotifications.connected.value) return false
        val wasQuiet = LiveNotifications.quiet.value
        val alreadyOurs = store(context).getBoolean("ours", false)
        val until = System.currentTimeMillis() + minutes * 60_000L
        // Prima si scrive come tornare indietro, poi si zittisce: un'interruzione a meta non lascia il telefono muto.
        store(context).edit().putLong("until", until).putBoolean("ours", alreadyOurs || !wasQuiet).commit()
        schedule(context, until)
        end.value = until
        if (!wasQuiet && !LiveNotifications.setQuiet(true)) {
            stop(context)
            return false
        }
        return true
    }

    fun stop(context: Context) {
        end.value = null
        store(context).edit().remove("until").commit()
        if (!store(context).getBoolean("ours", false) || LiveNotifications.setQuiet(false)) {
            store(context).edit().remove("ours").commit()
            cancel(context)
        } else schedule(context, System.currentTimeMillis() + RETRY_MS) // Servizio scollegato: si riprova finche riesce.
    }

    /** Da chiamare quando Isola o il servizio notifiche ripartono. */
    fun restore(context: Context) {
        val until = store(context).getLong("until", 0L)
        when {
            until > System.currentTimeMillis() -> { end.value = until; schedule(context, until) }
            until > 0L || store(context).getBoolean("ours", false) -> finish(context)
        }
    }

    /** Spento a mano durante la sessione: alla fine non c'e piu nulla da ripristinare. */
    fun onQuietEnded(context: Context) = store(context).edit().remove("ours").apply()

    private fun alarms(context: Context) = context.getSystemService(AlarmManager::class.java)

    private fun alarm(context: Context) = PendingIntent.getBroadcast(
        context, 0, Intent(context, FocusEndReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private val main by lazy { Handler(Looper.getMainLooper()) }
    private var precise: AlarmManager.OnAlarmListener? = null

    /** Puntuale finche Isola e in memoria; se nel frattempo viene chiusa ci pensa l'altro avviso, meno preciso ma indipendente. */
    @Synchronized
    private fun schedule(context: Context, at: Long) {
        cancel(context)
        val app = context.applicationContext
        alarms(app).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, alarm(app))
        precise = AlarmManager.OnAlarmListener { finish(app) }.also {
            runCatching { alarms(app).setExact(AlarmManager.RTC_WAKEUP, at, "isola:focus", it, main) }
        }
    }

    @Synchronized
    private fun cancel(context: Context) {
        alarms(context).cancel(alarm(context))
        precise?.let(alarms(context)::cancel)
        precise = null
    }

    internal fun finish(context: Context) {
        val running = store(context).getLong("until", 0L) > 0L
        stop(context)
        if (running) buzz(context)
    }

    private fun buzz(context: Context) {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        val pattern = longArrayOf(0, 180, 140, 180)
        if (Build.VERSION.SDK_INT >= 33) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1), VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
    }

    private const val RETRY_MS = 300_000L
}

class FocusEndReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = FocusSession.finish(context)
}
