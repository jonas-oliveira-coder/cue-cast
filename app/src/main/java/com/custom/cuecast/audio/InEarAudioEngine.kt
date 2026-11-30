package com.custom.cuecast.audio

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.custom.cuecast.lyrics.LrcParser
import com.custom.cuecast.model.CueState
import com.custom.cuecast.model.LyricLine

/**
 * Motor central de áudio do In-Ear com sincronização de letra e aviso de entrada (Cue).
 */
class InEarAudioEngine(private val context: Context) {

    private var player: ExoPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isPolling = false

    private var lyrics: List<LyricLine> = emptyList()

    // Callbacks para UI e Broadcast
    var onPositionUpdate: ((currentMs: Long, durationMs: Long, cueState: CueState) -> Unit)? = null
    var onPlayStateChanged: ((isPlaying: Boolean) -> Unit)? = null

    private val pollRunnable = object : Runnable {
        override fun run() {
            player?.let { p ->
                val current = p.currentPosition
                val duration = p.duration.coerceAtLeast(0L)
                val cueState = LrcParser.evaluateCueState(lyrics, current)
                onPositionUpdate?.invoke(current, duration, cueState)

                if (p.isPlaying) {
                    handler.postDelayed(this, 50L) // 20 FPS para transições visuais fluidas de cue
                }
            }
        }
    }

    fun initialize() {
        if (player == null) {
            player = ExoPlayer.Builder(context).build().apply {
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        onPlayStateChanged?.invoke(isPlaying)
                        if (isPlaying) {
                            startPolling()
                        } else {
                            stopPolling()
                            // Atualiza um tick final com o estado pausado
                            val current = currentPosition
                            val duration = duration.coerceAtLeast(0L)
                            onPositionUpdate?.invoke(current, duration, LrcParser.evaluateCueState(lyrics, current))
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_ENDED) {
                            stopPolling()
                            onPlayStateChanged?.invoke(false)
                        }
                    }
                })
            }
        }
    }

    fun loadMedia(uri: Uri, lrcContent: String? = null) {
        initialize()
        lyrics = if (!lrcContent.isNullOrBlank()) {
            LrcParser.parse(lrcContent)
        } else {
            emptyList()
        }

        player?.let { p ->
            val mediaItem = MediaItem.fromUri(uri)
            p.setMediaItem(mediaItem)
            p.prepare()
        }
    }

    fun setLyrics(lrcContent: String) {
        lyrics = LrcParser.parse(lrcContent)
    }

    fun getLyrics(): List<LyricLine> = lyrics

    fun play() {
        player?.play()
    }

    fun pause() {
        player?.pause()
    }

    fun togglePlayPause() {
        player?.let {
            if (it.isPlaying) it.pause() else it.play()
        }
    }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
        player?.let { p ->
            val duration = p.duration.coerceAtLeast(0L)
            onPositionUpdate?.invoke(positionMs, duration, LrcParser.evaluateCueState(lyrics, positionMs))
        }
    }

    fun isPlaying(): Boolean = player?.isPlaying == true

    fun getCurrentPosition(): Long = player?.currentPosition ?: 0L

    fun getDuration(): Long = (player?.duration ?: 0L).coerceAtLeast(0L)

    private fun startPolling() {
        if (!isPolling) {
            isPolling = true
            handler.post(pollRunnable)
        }
    }

    private fun stopPolling() {
        isPolling = false
        handler.removeCallbacks(pollRunnable)
    }

    fun release() {
        stopPolling()
        player?.release()
        player = null
    }
}
