package com.example.launcher.live

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.launcher.IsolaNotificationListener
import com.example.launcher.LiveNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NowPlaying(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val art: ImageBitmap?,
    val isPlaying: Boolean,
    val positionMs: Long,
    val positionUpdatedAtElapsed: Long,
    val speed: Float,
    val durationMs: Long,
    val canSkipNext: Boolean,
    val canSkipPrev: Boolean,
    val canSeek: Boolean,
) {
    fun positionAt(nowElapsed: Long): Long {
        if (positionMs < 0) return 0
        val delta = if (isPlaying && positionUpdatedAtElapsed > 0 &&
            nowElapsed > positionUpdatedAtElapsed && speed.isFinite()
        ) (nowElapsed - positionUpdatedAtElapsed) * speed.toDouble() else 0.0
        return (positionMs + delta).toLong().coerceIn(0L, durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE)
    }
}

class MediaSessionController(context: Context) {
    private val app = context.applicationContext
    private val manager = app.getSystemService(MediaSessionManager::class.java)
    private val component = ComponentName(app, IsolaNotificationListener::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val current = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = current.asStateFlow()

    private val sessions = mutableMapOf<MediaSession.Token, Session>()
    private var listener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var selected: Session? = null
    private var artSource: Bitmap? = null
    private var artJob: Job? = null

    private inner class Session(val controller: MediaController) : MediaController.Callback() {
        var state: PlaybackState? = null
        var metadata: MediaMetadata? = null
        val label by lazy {
            val pm = app.packageManager
            runCatching { pm.getApplicationLabel(pm.getApplicationInfo(controller.packageName, 0)).toString() }
                .getOrDefault(controller.packageName)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) = update { this.state = state }
        override fun onMetadataChanged(metadata: MediaMetadata?) = update { this.metadata = metadata }
        override fun onSessionDestroyed() = update { remove(controller.sessionToken) }

        private fun update(change: () -> Unit) = synchronized(this@MediaSessionController) {
            if (sessions[controller.sessionToken] === this) {
                change()
                publish()
            }
        }
    }

    @Synchronized
    fun start() {
        val service = manager ?: return
        try {
            if (listener == null) {
                val callback = object : MediaSessionManager.OnActiveSessionsChangedListener {
                    override fun onActiveSessionsChanged(controllers: MutableList<MediaController>?) {
                        synchronized(this@MediaSessionController) {
                            if (listener !== this) return
                            try {
                                reconcile(controllers.orEmpty())
                            } catch (_: SecurityException) {
                                stop()
                            }
                        }
                    }
                }
                listener = callback
                service.addOnActiveSessionsChangedListener(callback, component, handler)
            }
            reconcile(service.getActiveSessions(component))
        } catch (_: SecurityException) {
            stop()
        }
    }

    @Synchronized
    fun stop() {
        listener?.let { runCatching { manager?.removeOnActiveSessionsChangedListener(it) } }
        listener = null
        sessions.keys.toList().forEach(::remove)
        publish()
    }

    private fun remove(token: MediaSession.Token) {
        val session = sessions.remove(token) ?: return
        runCatching { session.controller.unregisterCallback(session) }
    }

    // Osserva anche le sessioni in pausa: possono ripartire senza cambiare la lista.
    private fun reconcile(controllers: List<MediaController>) {
        val active = controllers.associateBy { it.sessionToken }
        (sessions.keys - active.keys).forEach(::remove)
        for ((token, controller) in active) {
            if (token in sessions) continue
            val session = Session(controller)
            sessions[token] = session
            controller.registerCallback(session, handler)
            session.state = controller.playbackState
            session.metadata = controller.metadata
        }
        publish()
    }

    private fun publish() {
        val best = sessions.values.filter {
            it.state?.state == PlaybackState.STATE_PLAYING || it.state?.state == PlaybackState.STATE_PAUSED
        }.maxWithOrNull(compareBy({ it.state?.state == PlaybackState.STATE_PLAYING },
            { it.state?.lastPositionUpdateTime }))
        selected = best
        val source = best?.metadata?.let {
            it.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: it.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: it.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        }
        val changed = source !== artSource
        if (changed) {
            artJob?.cancel()
            artSource = source
        }
        val state = best?.state
        if (best == null || state == null) {
            current.value = null
            return
        }
        val data = best.metadata
        fun field(key: String) = data?.getText(key)?.toString()?.takeIf { it.isNotBlank() }
        fun supports(action: Long) = state.actions and action != 0L
        current.value = NowPlaying(
            packageName = best.controller.packageName,
            appLabel = best.label,
            title = field(MediaMetadata.METADATA_KEY_TITLE)
                ?: field(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty(),
            artist = field(MediaMetadata.METADATA_KEY_ARTIST)
                ?: field(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?: field(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty(),
            art = if (changed) null else current.value?.art,
            isPlaying = state.state == PlaybackState.STATE_PLAYING,
            positionMs = state.position,
            positionUpdatedAtElapsed = state.lastPositionUpdateTime,
            speed = state.playbackSpeed,
            durationMs = data?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            canSkipNext = supports(PlaybackState.ACTION_SKIP_TO_NEXT),
            canSkipPrev = supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS),
            canSeek = supports(PlaybackState.ACTION_SEEK_TO),
        )
        if (changed && source != null) {
            artJob = CoroutineScope(Dispatchers.Default).launch {
                val art = runCatching {
                    val scale = 384.0 / maxOf(source.width, source.height)
                    val bitmap = if (scale >= 1) source else Bitmap.createScaledBitmap(
                        source, (source.width * scale).toInt().coerceAtLeast(1),
                        (source.height * scale).toInt().coerceAtLeast(1), true,
                    )
                    bitmap.asImageBitmap()
                }.getOrNull()
                synchronized(this@MediaSessionController) {
                    if (artSource === source) current.value = current.value?.copy(art = art)
                }
            }
        }
    }

    // true indica che il comando è stato inoltrato. Lo stato cambia solo dai callback.
    @Synchronized
    private fun command(action: Long, send: MediaController.TransportControls.() -> Unit): Boolean {
        val session = selected ?: return false
        val state = session.state ?: return false
        if (state.actions and action == 0L) return false
        return runCatching { session.controller.transportControls.send() }.isSuccess
    }

    @Synchronized
    fun playPause(): Boolean = if (current.value?.isPlaying == true) {
        command(PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE) { pause() }
    } else {
        command(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PLAY_PAUSE) { play() }
    }

    fun next() = command(PlaybackState.ACTION_SKIP_TO_NEXT) { skipToNext() }
    fun previous() = command(PlaybackState.ACTION_SKIP_TO_PREVIOUS) { skipToPrevious() }

    fun seekTo(ms: Long) = command(PlaybackState.ACTION_SEEK_TO) {
        val end = current.value?.durationMs?.takeIf { it > 0 } ?: Long.MAX_VALUE
        seekTo(ms.coerceIn(0L, end))
    }

    @Synchronized
    fun openApp(): Boolean {
        val intent = runCatching { selected?.controller?.sessionActivity }.getOrNull() ?: return false
        return LiveNotifications.send(app, intent)
    }
}
