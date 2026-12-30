package com.example.launcher

import com.example.launcher.live.Pulse
import com.example.launcher.live.pulseOf
import com.example.launcher.live.FocusSession
import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.UserHandle
import android.os.UserManager
import android.text.format.DateUtils
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.Ranking
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.launcher.LiveNotification.Kind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiveNotification(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val kind: Kind,
    val progress: Float? = null,
    val icon: ImageBitmap? = null,
    val contentIntent: PendingIntent? = null,
    val replyAction: Notification.Action? = null,
    val answerAction: PendingIntent? = null,
    val declineAction: PendingIntent? = null,
    val hangUpAction: PendingIntent? = null,
    /** Base in millisecondi di SystemClock.elapsedRealtime(). */
    val chronometerBase: Long? = null,
    val countDown: Boolean = false,
    /** Un ritmo da seguire con gli occhi. */
    val pulse: Pulse? = null,
    /** L'avanzamento e qualcosa che arriva, non che parte. */
    /** Il dato che conta, gia pronto da mostrare ("Al ritiro", timer in pausa). */
    val critical: String? = null,
    /** I pulsanti veri della notifica, esclusi quelli che chiedono un testo. */
    val actions: List<LiveAction> = emptyList(),
    val isNew: Boolean = false,
    /** Android la mostra anche nel banner in alto. */
    val banner: Boolean = false,
    val user: UserHandle? = null,
    val userSerial: Long = -1L,
    val conversationId: String? = null,
    val conversationTitle: String = "",
) {
    enum class Kind { CALL_INCOMING, CALL_ONGOING, MESSAGE, PROGRESS, NAVIGATION, TIMER, ALERT }

    val replyRecipient: ReplyRecipient?
        get() {
            // Senza identita certa della conversazione si apre l'app: mai rispondere alla persona sbagliata.
            if (conversationId.isNullOrBlank()) return null
            val action = replyAction ?: return null
            val input = action.freeInput() ?: return null
            val target = action.actionIntent ?: return null
            return ReplyRecipient(key, conversationId, conversationTitle, title, target,
                action.title.toString(), input.resultKey)
        }
}

data class LiveAction(val title: String, val target: PendingIntent)

data class ReplyRecipient(
    val key: String,
    val conversationId: String?,
    val conversationTitle: String,
    val title: String,
    val target: PendingIntent,
    val actionTitle: String,
    val inputKey: String,
)

internal data class NotificationFacts(
    val category: String?,
    val template: String = "",
    val own: Boolean = false,
    val summary: Boolean = false,
    val media: Boolean = false,
    val ongoing: Boolean = false,
    val callType: Int = 0,
    val canAnswer: Boolean = false,
    val canHangUp: Boolean = false,
    val fullScreen: Boolean = false,
    val progress: Boolean = false,
    val chronometer: Boolean = false,
    /** Aggiornamento in tempo reale riconosciuto da Android 16 e successivi. */
    val promoted: Boolean = false,
    /** Timer o cronometro nel formato MetricStyle di Android 17. */
    val timeMetric: Boolean = false,
)

internal fun classify(facts: NotificationFacts): Kind? = with(facts) {
    when {
        own || summary || media || template.endsWith("MediaStyle") ||
            template.endsWith("DecoratedMediaCustomViewStyle") -> null
        ongoing && category == Notification.CATEGORY_SERVICE && !promoted -> null
        category == Notification.CATEGORY_CALL || template.endsWith("CallStyle") -> when {
            callType == Notification.CallStyle.CALL_TYPE_ONGOING -> Kind.CALL_ONGOING
            callType == Notification.CallStyle.CALL_TYPE_INCOMING ||
                callType == Notification.CallStyle.CALL_TYPE_SCREENING || canAnswer -> Kind.CALL_INCOMING
            canHangUp || chronometer || (ongoing && !fullScreen) -> Kind.CALL_ONGOING
            else -> Kind.CALL_INCOMING
        }
        category == Notification.CATEGORY_NAVIGATION -> Kind.NAVIGATION
        category == Notification.CATEGORY_ALARM -> Kind.TIMER
        category == Notification.CATEGORY_PROGRESS || progress || template.endsWith("ProgressStyle") -> Kind.PROGRESS
        chronometer || timeMetric -> Kind.TIMER
        promoted -> Kind.PROGRESS
        category == Notification.CATEGORY_MESSAGE || template.endsWith("MessagingStyle") -> Kind.MESSAGE
        else -> Kind.ALERT
    }
}

internal fun isVisible(kind: Kind, secret: Boolean, quiet: Boolean): Boolean =
    !secret && (!quiet || (kind != Kind.MESSAGE && kind != Kind.ALERT))

internal fun mergeNotification(
    previous: LiveNotification?,
    incoming: LiveNotification,
    seed: Boolean,
): LiveNotification = incoming.copy(
    isNew = !seed && (previous == null || previous.key != incoming.key ||
        previous.title != incoming.title || previous.text != incoming.text),
)

internal fun recentNotifications(items: Collection<LiveNotification>): List<LiveNotification> {
    val sorted = items.sortedWith(compareByDescending<LiveNotification> { it.postTime }.thenBy { it.key })
    val (ordinary, persistent) = sorted.partition { it.kind == Kind.MESSAGE || it.kind == Kind.ALERT }
    return persistent + ordinary.take(12)
}

private fun Notification.Action.freeInput(): RemoteInput? {
    val target = actionIntent ?: return null
    if (Build.VERSION.SDK_INT >= 31 && target.isImmutable) return null
    return remoteInputs?.firstOrNull { it.allowFreeFormInput }
}

object LiveNotifications {
    private val latest = MutableStateFlow<List<LiveNotification>>(emptyList())
    private val badges = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val online = MutableStateFlow(false)
    private val arrivals = MutableStateFlow(0L)
    /** Quando e finito bene l'ultimo avanzamento. */
    val finished: StateFlow<Long> = arrivals.asStateFlow()
    internal fun onFinished() { arrivals.value = SystemClock.elapsedRealtime() }
    val items: StateFlow<List<LiveNotification>> = latest.asStateFlow()
    val counts: StateFlow<Map<String, Int>> = badges.asStateFlow()
    val connected: StateFlow<Boolean> = online.asStateFlow()

    private var service: IsolaNotificationListener? = null

    private val silence = MutableStateFlow(false)
    val quiet: StateFlow<Boolean> = silence.asStateFlow()

    internal fun onFilter(filter: Int) {
        silence.value = filter != NotificationListenerService.INTERRUPTION_FILTER_ALL &&
            filter != NotificationListenerService.INTERRUPTION_FILTER_UNKNOWN
    }

    /** Non disturbare con le eccezioni scelte dall'utente (preferiti, sveglie). Falso se il servizio non e collegato. */
    @Synchronized
    fun setQuiet(on: Boolean): Boolean {
        val listener = service ?: return false
        return runCatching {
            listener.requestInterruptionFilter(
                if (on) NotificationListenerService.INTERRUPTION_FILTER_PRIORITY else NotificationListenerService.INTERRUPTION_FILTER_ALL,
            )
        }.isSuccess
    }

    @Synchronized
    internal fun publish(owner: IsolaNotificationListener, all: Collection<LiveNotification>, connect: Boolean = false) {
        if (connect) service = owner
        if (service !== owner) return
        // I contatori parlano di cose da leggere: timer e avanzamenti stanno gia nella Island.
        badges.value = all.filter { it.kind == Kind.MESSAGE || it.kind == Kind.ALERT }.groupingBy { badgeKey(it.packageName, it.userSerial) }.eachCount()
        latest.value = recentNotifications(all)
        online.value = true
    }

    @Synchronized
    internal fun disconnect(owner: IsolaNotificationListener) {
        if (service !== owner) return
        service = null
        online.value = false
        latest.value = emptyList()
        badges.value = emptyMap()
    }

    @Synchronized
    fun reply(context: Context, recipient: ReplyRecipient, text: String): Boolean {
        if (text.isBlank()) return false
        if (latest.value.none { it.key == recipient.key && it.replyRecipient == recipient }) return false
        val item = service?.currentReply(recipient.key) ?: return false
        if (item.replyRecipient != recipient) return false
        val action = item.replyAction ?: return false
        val input = action.freeInput() ?: return false
        val target = action.actionIntent ?: return false
        return runCatching {
            val result = Intent()
            val values = Bundle().apply { putCharSequence(input.resultKey, text) }
            RemoteInput.addResultsToIntent(arrayOf(input), result, values)
            if (Build.VERSION.SDK_INT >= 28) {
                RemoteInput.setResultsSource(result, RemoteInput.SOURCE_FREE_FORM_INPUT)
            }
            target.send(context, 0, result)
        }.isSuccess
    }

    @Suppress("DEPRECATION")
    fun send(context: Context, pendingIntent: PendingIntent?): Boolean {
        val target = pendingIntent ?: return false
        return runCatching {
            val options = if (Build.VERSION.SDK_INT >= 34) {
                val mode = if (Build.VERSION.SDK_INT >= 36) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
                } else ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(mode).toBundle()
            } else null
            target.send(context, 0, null, null, null, null, options)
        }.isSuccess
    }
}

class IsolaNotificationListener : NotificationListenerService() {
    // Da Android 7 tutti i callback del servizio e le consegne differite sono sul main thread.
    private val handler = Handler(Looper.getMainLooper())
    private val active = mutableMapOf<String, LiveNotification>()
    private val hidden = mutableMapOf<String, Kind>()
    private val lastProgress = mutableMapOf<String, Long>()
    private inner class PendingProgress(var latest: StatusBarNotification) : Runnable {
        override fun run() {
            pending.remove(latest.key)
            if (listening && accept(latest, currentRanking)) publish()
        }
    }

    private val pending = mutableMapOf<String, PendingProgress>()
    private var listening = false

    override fun onListenerConnected() {
        clear()
        listening = true
        val ranking = currentRanking
        runCatching { activeNotifications }.getOrNull()?.forEach { accept(it, ranking, seed = true) }
        publish(connect = true)
        LiveNotifications.onFilter(runCatching { currentInterruptionFilter }.getOrDefault(INTERRUPTION_FILTER_UNKNOWN))
        FocusSession.restore(this)
    }

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        LiveNotifications.onFilter(interruptionFilter)
        if (interruptionFilter == INTERRUPTION_FILTER_ALL) FocusSession.onQuietEnded(this)
    }

    override fun onListenerDisconnected() {
        listening = false
        clear()
        LiveNotifications.disconnect(this)
    }

    override fun onDestroy() {
        onListenerDisconnected()
        super.onDestroy()
    }

    private fun clear() {
        handler.removeCallbacksAndMessages(null)
        active.clear()
        hidden.clear()
        lastProgress.clear()
        pending.clear()
    }

    private fun publish(connect: Boolean = false) {
        LiveNotifications.publish(this, active.values, connect)
        // Il flag vale solo per lo snapshot che annuncia la modifica.
        active.replaceAll { _, item -> if (item.isNew) item.copy(isNew = false) else item }
    }

    internal fun currentReply(key: String): LiveNotification? = runCatching {
        // Il sistema puo aver gia sostituito la notifica prima del callback.
        val sbn = getActiveNotifications(arrayOf(key))?.firstOrNull { it.key == key } ?: return@runCatching null
        val ranking = currentRanking
        if (sbn.notification.visibility == Notification.VISIBILITY_SECRET || !ranking.allows(key, Kind.MESSAGE)) return@runCatching null
        readItem(sbn, Kind.MESSAGE, ranking)
    }.getOrNull()

    override fun onNotificationPosted(sbn: StatusBarNotification, rankingMap: RankingMap) {
        if (listening && accept(sbn, rankingMap)) publish()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification, rankingMap: RankingMap, reason: Int) {
        // Solo l'app che toglie il suo avviso puo aver finito: chi lo scorre via o lo nasconde non e arrivato in fondo.
        if (remove(sbn.key, ended = reason == REASON_APP_CANCEL || reason == REASON_APP_CANCEL_ALL)) publish()
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap) {
        if (!listening) return
        var changed = false
        for (item in active.values.toList()) {
            if (!rankingMap.allows(item.key, item.kind)) {
                remove(item.key)
                hidden[item.key] = item.kind
                changed = true
            }
        }
        val restored = hidden.filter { (key, kind) -> rankingMap.allows(key, kind) }.keys
        if (restored.isNotEmpty()) {
            runCatching { getActiveNotifications(restored.toTypedArray()) }.getOrNull()?.forEach {
                if (accept(it, rankingMap, seed = true)) changed = true
            }
        }
        if (changed) publish()
    }

    private fun RankingMap.allows(key: String, kind: Kind): Boolean {
        val rank = Ranking()
        if (!getRanking(key, rank)) return false
        return isVisible(
            kind,
            secret = Build.VERSION.SDK_INT >= 31 && rank.lockscreenVisibilityOverride == Notification.VISIBILITY_SECRET,
            quiet = rank.importance < NotificationManager.IMPORTANCE_DEFAULT || rank.isAmbient ||
                (Build.VERSION.SDK_INT >= 28 && rank.isSuspended),
        )
    }

    private fun remove(key: String, done: Boolean = false, ended: Boolean = done): Boolean {
        hidden.remove(key)
        val last = pending.remove(key)
        last?.let { handler.removeCallbacks(it) }
        lastProgress.remove(key)
        val old = active.remove(key) ?: return false
        if (old.kind == Kind.PROGRESS && (done || ended && maxOf(old.progress ?: 0f, runCatching { last?.latest?.notification?.extras?.fraction() }.getOrNull() ?: 0f) >= 0.95f)) {
            LiveNotifications.onFinished()
        }
        return true
    }

    private fun accept(sbn: StatusBarNotification, ranking: RankingMap, seed: Boolean = false): Boolean {
        val key = sbn.key
        val n = sbn.notification
        val extras = n.extras
        val kind = runCatching {
            classify(NotificationFacts(
                category = n.category,
                template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty(),
                own = sbn.packageName == packageName,
                summary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
                media = extras.containsKey(Notification.EXTRA_MEDIA_SESSION),
                ongoing = sbn.isOngoing,
                callType = extras.getInt(Notification.EXTRA_CALL_TYPE),
                canAnswer = extras.containsKey(Notification.EXTRA_ANSWER_INTENT) ||
                    extras.containsKey(Notification.EXTRA_DECLINE_INTENT),
                canHangUp = extras.containsKey(Notification.EXTRA_HANG_UP_INTENT),
                fullScreen = n.fullScreenIntent != null,
                progress = extras.getInt(Notification.EXTRA_PROGRESS_MAX) > 0 ||
                    extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE),
                chronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER),
                promoted = Build.VERSION.SDK_INT >= 36 && n.flags and Notification.FLAG_PROMOTED_ONGOING != 0,
                timeMetric = timeMetric(n) != null,
            ))
        }.getOrNull() ?: return remove(key, done = runCatching { extras.getBoolean(LIVE_DONE) }.getOrDefault(false), ended = true)
        if (n.visibility == Notification.VISIBILITY_SECRET) return remove(key)
        if (!ranking.allows(key, kind)) {
            val removed = remove(key)
            hidden[key] = kind
            return removed
        }
        hidden.remove(key)
        if (kind == Kind.PROGRESS) {
            val due = lastProgress[key]?.plus(1_000L)
            if (due != null && SystemClock.uptimeMillis() < due) {
                pending.getOrPut(key) {
                    PendingProgress(sbn).also { handler.postAtTime(it, due) }
                }.latest = sbn
                return false
            }
        } else lastProgress.remove(key)

        pending.remove(key)?.let { handler.removeCallbacks(it) }
        val item = runCatching { readItem(sbn, kind, ranking) }.getOrNull() ?: return remove(key)
        if (kind == Kind.PROGRESS) lastProgress[key] = SystemClock.uptimeMillis()
        active[key] = mergeNotification(active[key], item, seed)
        return true
    }

    @Suppress("DEPRECATION")
    private fun readItem(sbn: StatusBarNotification, kind: Kind, ranking: RankingMap): LiveNotification {
        val n = sbn.notification
        val extras = n.extras
        val pkg = sbn.packageName
        val label = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
        val drawable = runCatching { n.getLargeIcon()?.loadDrawable(this) }.getOrNull()
            ?: runCatching { packageManager.getApplicationIcon(pkg) }.getOrNull()
        val icon = runCatching { drawable?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
        val base = if (extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) && n.`when` > 0L) {
            SystemClock.elapsedRealtime() + (n.`when` - System.currentTimeMillis())
        } else null
        val metric = timeMetric(n)
        fun text(key: String) = extras.getCharSequence(key)?.toString()?.trim().orEmpty()
        fun action(key: String): PendingIntent? =
            if (kind == Kind.CALL_INCOMING || kind == Kind.CALL_ONGOING) extras.getParcelable(key) else null
        val shortcutId = if (Build.VERSION.SDK_INT >= 26) n.shortcutId else null
        val conversationId = shortcutId ?: if (Build.VERSION.SDK_INT >= 31) {
            val rank = Ranking()
            if (ranking.getRanking(sbn.key, rank)) rank.conversationShortcutInfo?.id else null
        } else null
        val rank = Ranking()
        val banner = ranking.getRanking(sbn.key, rank) && rank.importance >= NotificationManager.IMPORTANCE_HIGH &&
            (Build.VERSION.SDK_INT < 28 || rank.suppressedVisualEffects and NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK == 0)
        return LiveNotification(
            banner = banner, key = sbn.key, packageName = pkg, appLabel = label,
            title = text(Notification.EXTRA_TITLE).ifBlank { metric?.label.orEmpty() },
            text = text(Notification.EXTRA_BIG_TEXT).ifBlank { text(Notification.EXTRA_TEXT) },
            postTime = sbn.postTime, kind = kind,
            progress = extras.fraction(),
            pulse = extras.getInt(LIVE_BPM).let {
                pulseOf(it, extras.getInt(LIVE_BEATS, 4), extras.getLong(LIVE_START), SystemClock.elapsedRealtime())
            },
            icon = icon, contentIntent = n.contentIntent,
            replyAction = n.actions?.firstOrNull { it.freeInput() != null },
            answerAction = action(Notification.EXTRA_ANSWER_INTENT),
            declineAction = action(Notification.EXTRA_DECLINE_INTENT),
            hangUpAction = action(Notification.EXTRA_HANG_UP_INTENT),
            chronometerBase = if (metric != null) metric.base else base,
            countDown = metric?.countDown ?: extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN),
            critical = metric?.paused ?: if (Build.VERSION.SDK_INT >= 36) n.shortCriticalText?.takeIf(String::isNotBlank) else null,
            actions = n.actions.orEmpty().filter { it.remoteInputs.isNullOrEmpty() }.mapNotNull { action ->
                val target = action.actionIntent ?: return@mapNotNull null
                action.title?.toString()?.trim()?.takeIf(String::isNotEmpty)?.let { LiveAction(it, target) }
            },
            user = sbn.user,
            userSerial = runCatching { getSystemService(UserManager::class.java)?.getSerialNumberForUser(sbn.user) }.getOrNull() ?: -1L,
            conversationId = conversationId,
            conversationTitle = text(Notification.EXTRA_CONVERSATION_TITLE),
        )
    }

    private fun Bundle.fraction(): Float? {
        val max = getInt(Notification.EXTRA_PROGRESS_MAX)
        if (max <= 0 || getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE)) return null
        return (getInt(Notification.EXTRA_PROGRESS).toFloat() / max).coerceIn(0f, 1f)
    }

    private class TimeMetric(val label: String, val base: Long?, val countDown: Boolean, val paused: String?)

    /** Il timer dell'Orologio di Android 17 non usa piu il cronometro classico ma una "metrica" di tempo. */
    private fun timeMetric(n: Notification): TimeMetric? {
        if (Build.VERSION.SDK_INT < 37 || n.extras.getString(Notification.EXTRA_TEMPLATE)?.endsWith("MetricStyle") != true) return null
        return runCatching {
            val style = Notification.Builder.recoverBuilder(this, n).style as? Notification.MetricStyle
            val metric = style?.criticalMetric?.takeIf { it.value is Notification.Metric.TimeDifference }
                ?: style?.metrics?.firstOrNull { it.value is Notification.Metric.TimeDifference } ?: return null
            val time = metric.value as Notification.Metric.TimeDifference
            val base = time.zeroElapsedRealtime
                ?: time.zeroTime?.let { SystemClock.elapsedRealtime() + it.toEpochMilli() - System.currentTimeMillis() }
            TimeMetric(
                metric.label?.toString()?.trim().orEmpty(), base, time.isTimer,
                paused = if (base == null) time.pausedDuration?.let { DateUtils.formatElapsedTime(it.seconds) } else null,
            )
        }.getOrNull()
    }

    companion object {
        /** Quello che qualunque app puo raccontare agli occhi della Island, negli extra della sua notifica. */
        const val LIVE_BPM = "org.narvacorp.live.bpm"
        const val LIVE_BEATS = "org.narvacorp.live.beats"
        const val LIVE_START = "org.narvacorp.live.start"
        const val LIVE_DONE = "org.narvacorp.live.done"

        fun isAccessEnabled(context: Context): Boolean = runCatching {
            val target = ComponentName(context, IsolaNotificationListener::class.java)
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?.split(':')?.any { ComponentName.unflattenFromString(it) == target } == true
        }.getOrDefault(false)

        fun openAccessSettings(context: Context): Boolean = runCatching {
            check(Build.VERSION.SDK_INT >= 30)
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, ComponentName(context, IsolaNotificationListener::class.java).flattenToString())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.isSuccess || runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }
}
