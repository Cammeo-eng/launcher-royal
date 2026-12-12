package com.tostes.royal

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class NowPlaying(
    val title: String,
    val artist: String,
    val art: ImageBitmap?,
    val playing: Boolean,
    val appLabel: String,
    val pkg: String,
    val position: Long,
    val positionTime: Long,
    val speed: Float,
    val duration: Long,
) {
    fun currentPosition(): Long {
        if (!playing) return position
        val elapsed = SystemClock.elapsedRealtime() - positionTime
        return (position + elapsed * speed).toLong().coerceAtMost(if (duration > 0) duration else Long.MAX_VALUE)
    }
}

/** Acompanha o player ativo (Spotify, YouTube Music etc.) para o widget de música. */
class MediaWatcher(private val context: Context) {
    val state = mutableStateOf<NowPlaying?>(null)

    private val msm = context.getSystemService(MediaSessionManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var controller: MediaController? = null
    private var started = false

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() {
            attach(null)
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        pick(list ?: emptyList())
    }

    fun start() {
        stop()
        try {
            val comp = NotificationService.component(context)
            msm.addOnActiveSessionsChangedListener(sessionsListener, comp, handler)
            started = true
            pick(msm.getActiveSessions(comp))
        } catch (e: SecurityException) {
            state.value = null
        } catch (e: Exception) {
            state.value = null
        }
    }

    fun stop() {
        if (started) {
            try {
                msm.removeOnActiveSessionsChangedListener(sessionsListener)
            } catch (e: Exception) {
            }
            started = false
        }
        attach(null)
    }

    private fun pick(list: List<MediaController>) {
        val best = list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
        attach(best)
    }

    private fun attach(c: MediaController?) {
        if (controller?.sessionToken == c?.sessionToken && c != null) {
            publish()
            return
        }
        try {
            controller?.unregisterCallback(callback)
        } catch (e: Exception) {
        }
        controller = c
        c?.registerCallback(callback, handler)
        publish()
    }

    private fun publish() {
        val c = controller
        if (c == null) {
            state.value = null
            return
        }
        val md = c.metadata
        val pb = c.playbackState
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        if (title.isNullOrBlank()) {
            state.value = null
            return
        }
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val bmp = md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        state.value = NowPlaying(
            title = title,
            artist = artist,
            art = bmp?.asImageBitmap(),
            playing = pb?.state == PlaybackState.STATE_PLAYING,
            appLabel = AppRepository.labelFor(context, c.packageName),
            pkg = c.packageName,
            position = pb?.position ?: 0L,
            positionTime = pb?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
            speed = pb?.playbackSpeed ?: 1f,
            duration = md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
        )
    }

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }
}
