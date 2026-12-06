package com.estela.music.playback

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.estela.music.data.Track

object PlayerHolder {
    private var exo: ExoPlayer? = null
    var currentTrack: Track? = null
        private set
    private val listeners = mutableListOf<() -> Unit>()

    fun init(context: Context) {
        if (exo == null) {
            exo = ExoPlayer.Builder(context.applicationContext).build().apply {
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) { notifyListeners() }
                    override fun onPlaybackStateChanged(state: Int) { notifyListeners() }
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { notifyListeners() }
                })
            }
        }
    }

    fun exoPlayer(): ExoPlayer? = exo

    fun play(track: Track) {
        currentTrack = track
        exo?.apply {
            setMediaItem(MediaItem.fromUri(track.uri))
            prepare()
            play()
        }
        notifyListeners()
    }

    fun playList(tracks: List<Track>, index: Int) {
        if (tracks.isEmpty()) return
        val i = index.coerceIn(0, tracks.lastIndex)
        exo?.apply {
            clearMediaItems()
            tracks.forEach { addMediaItem(MediaItem.fromUri(it.uri)) }
            seekTo(i, 0)
            prepare()
            play()
        }
        currentTrack = tracks[i]
        notifyListeners()
    }

    fun pause() { exo?.pause(); notifyListeners() }
    fun resume() { exo?.play(); notifyListeners() }
    fun toggle() { if (exo?.isPlaying == true) pause() else resume() }
    fun next() { exo?.seekToNextMediaItem(); notifyListeners() }
    fun prev() { exo?.seekToPreviousMediaItem(); notifyListeners() }
    fun seekTo(posMs: Long) { exo?.seekTo(posMs); notifyListeners() }
    fun seekToIndex(i: Int) { exo?.seekTo(i, 0); notifyListeners() }

    fun isPlaying(): Boolean = exo?.isPlaying == true
    fun positionMs(): Long = exo?.currentPosition ?: 0L
    fun durationMs(): Long = (exo?.duration ?: 0L).coerceAtLeast(0L)
    fun currentIndex(): Int = exo?.currentMediaItemIndex ?: 0

    /** Velocidad real de reproducción (0.75× a 2×). */
    fun setSpeed(speed: Float) {
        exo?.apply {
            val p = playbackParameters
            setPlaybackParameters(p.withSpeed(speed.coerceIn(0.25f, 3f)))
        }
    }

    /** Volumen interno del reproductor (0..1, sobre el volumen del sistema). */
    fun setVolume(volume: Float) {
        exo?.volume = volume.coerceIn(0f, 1f)
    }

    /** Sin pausas entre pistas del mismo álbum. */
    fun setGapless(gapless: Boolean) {
        exo?.setPauseAtEndOfMediaItems(!gapless)
    }

    /** Sesión de audio de ExoPlayer para conectar el ecualizador real. */
    fun audioSessionId(): Int = exo?.audioSessionId ?: 0

    fun release() {
        exo?.release()
        exo = null
        currentTrack = null
    }

    fun addListener(l: () -> Unit) { listeners.add(l) }
    fun removeListener(l: () -> Unit) { listeners.remove(l) }
    private fun notifyListeners() { listeners.forEach { it() } }
}