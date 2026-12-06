package com.estela.music.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.audiofx.LoudnessEnhancer
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.estela.music.data.CoverStore
import com.estela.music.data.EstelaData
import com.estela.music.data.EstelaPrefs
import com.estela.music.data.ReplayGainStore
import com.estela.music.data.SystemState
import com.estela.music.data.Track
import java.util.concurrent.Executors
import kotlin.math.min
import kotlin.math.pow

object PlayerHolder {
    private var exo: ExoPlayer? = null
    private var normalizeEnabled = false
    private var fadeSeconds = 0f
    private var appContext: Context? = null
    private val tracksById = mutableMapOf<String, Track>()
    var currentTrack: Track? = null
        private set
    private val listeners = mutableListOf<() -> Unit>()
    private var lastTransitionReason = 0
    private var transitionCount = 0

    // --- Fundido de entrada/salida y nivelado de volumen ---
    private val handler = Handler(Looper.getMainLooper())
    private val gainExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "estela-replaygain").apply { isDaemon = true }
    }
    private var fadeFactor = 1f
    private var gainFactor = 1f
    private var currentGainDb = 0f
    private var loudness: LoudnessEnhancer? = null
    private var loudnessSession = -1

    private val fadeTick = object : Runnable {
        override fun run() {
            val e = exo ?: return
            if (!e.isPlaying || fadeSeconds <= 0f) {
                fadeFactor = 1f
                applyVolumeNow()
                return
            }
            val pos = e.currentPosition / 1000f
            val dur = e.duration / 1000f
            if (dur > 0f) {
                val entrada = (pos / fadeSeconds).coerceIn(0f, 1f)
                val salida = ((dur - pos) / fadeSeconds).coerceIn(0f, 1f)
                val bruto = min(entrada, salida)
                // Curva suave para que el cambio no se note como un salto.
                fadeFactor = bruto * bruto * (3f - 2f * bruto)
                applyVolumeNow()
            }
            handler.postDelayed(this, 80)
        }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        if (exo == null) {
            normalizeEnabled = EstelaPrefs.bool(context, "aj_nivelar", false)
            fadeSeconds = EstelaPrefs.float(context, "aj_fundido", 0f).coerceIn(0f, 12f)
            exo = ExoPlayer.Builder(context.applicationContext)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    // Gestiona el foco de audio: pausa al recibir llamadas y
                    // baja el volumen durante avisos, como cualquier reproductor.
                    true
                )
                .build()
                .apply {
                    volume = 1f
                    addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            if (isPlaying) {
                                applyEnhancer()
                                startFadeLoop()
                            } else {
                                stopFadeLoop()
                                fadeFactor = 1f
                                applyVolumeNow()
                            }
                            notifyListeners()
                        }

                        override fun onPlaybackStateChanged(state: Int) {
                            if (state == Player.STATE_READY) applyEnhancer()
                            notifyListeners()
                        }

                        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) { notifyListeners() }

                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            lastTransitionReason = reason
                            transitionCount++
                            currentTrack = mediaItem?.mediaId?.let { tracksById[it] } ?: currentTrack
                            onTrackChanged(currentTrack)
                            notifyListeners()
                        }
                    })
                }
            applyPreferredDeviceFromPrefs()
            applyVolumeNow()
        }
    }

    fun exoPlayer(): ExoPlayer? = exo

    /** Construye el MediaItem con los metadatos que usa el sistema
     *  (notificación, pantalla bloqueada, Android Auto, bluetooth...). */
    private fun mediaItem(track: Track): MediaItem {
        // Registra el archivo real de la pista para que el cargador de arte
        // del sistema pueda extraer SU carátula embebida.
        EstelaData.trackSource[track.id] = track.uri.toString()
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(CoverStore.artworkUri(CoverStore.trackKey(track.id)))
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(track.uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun onTrackChanged(track: Track?) {
        // Al empezar una pista nueva el volumen arranca bajo y sube; al final
        // baja antes de que ExoPlayer salte a la siguiente.
        fadeFactor = if (fadeSeconds > 0f) 0f else 1f
        currentGainDb = 0f
        gainFactor = 1f
        applyEnhancer()
        applyVolumeNow()
        applyGainFor(track)
        if (isPlaying()) startFadeLoop()
    }

    fun play(track: Track) {
        tracksById[track.id] = track
        currentTrack = track
        exo?.apply {
            setMediaItem(mediaItem(track))
            prepare()
            play()
        }
        onTrackChanged(track)
        notifyListeners()
    }

    fun playList(tracks: List<Track>, index: Int) {
        if (tracks.isEmpty()) return
        val i = index.coerceIn(0, tracks.lastIndex)
        tracks.forEach { tracksById[it.id] = it }
        exo?.apply {
            clearMediaItems()
            tracks.forEach { addMediaItem(mediaItem(it)) }
            seekTo(i, 0)
            prepare()
            play()
        }
        currentTrack = tracks[i]
        onTrackChanged(tracks[i])
        notifyListeners()
    }

    /** ¿Hay una cola cargada en ExoPlayer? (distinto de "hay canciones en la
     *  biblioteca": la app puede tener una fila elegida y aún no haberla
     *  entregado al reproductor). */
    fun hasMedia(): Boolean = (exo?.mediaItemCount ?: 0) > 0

    fun mediaItemCount(): Int = exo?.mediaItemCount ?: 0

    /** Ids de los elementos que el reproductor tiene ahora mismo, en orden. */
    fun queueIds(): List<String> {
        val e = exo ?: return emptyList()
        return (0 until e.mediaItemCount).mapNotNull { i -> e.getMediaItemAt(i).mediaId }
    }

    fun currentMediaId(): String? = exo?.currentMediaItem?.mediaId

    fun isEnded(): Boolean = exo?.playbackState == Player.STATE_ENDED

    /** Motivo del último cambio de pista (AUTO, SEEK, REPEAT...). */
    fun lastTransitionReason(): Int = lastTransitionReason

    /** Número total de cambios de pista (sirve para detectar repeticiones). */
    fun transitionCount(): Int = transitionCount

    /** 0 = sin repetir, 1 = repetir cola, 2 = repetir una. */
    fun repeatMode(): Int = when (exo?.repeatMode) {
        Player.REPEAT_MODE_ALL -> 1
        Player.REPEAT_MODE_ONE -> 2
        else -> 0
    }

    fun setRepeatMode(mode: Int) {
        exo?.repeatMode = when (mode) {
            1 -> Player.REPEAT_MODE_ALL
            2 -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    /** Añade pistas al final de la cola real del reproductor. */
    fun appendQueue(tracks: List<Track>) {
        val e = exo ?: return
        if (tracks.isEmpty()) return
        val vacia = e.mediaItemCount == 0
        tracks.forEach {
            tracksById[it.id] = it
            e.addMediaItem(mediaItem(it))
        }
        // Si la cola estaba vacía, deja el primer elemento listo (sin sonar)
        // para que el botón de reproducir arranque de inmediato.
        if (vacia) e.prepare()
    }

    /**
     * Coloca [track] justo después de la pista actual. Si ya estaba en la cola
     * la mueve (no la duplica), y si no estaba la inserta.
     */
    fun playNext(track: Track) {
        val e = exo ?: return
        if (e.mediaItemCount == 0) return
        tracksById[track.id] = track
        val actual = e.currentMediaItemIndex
        var desde = -1
        for (i in 0 until e.mediaItemCount) {
            if (e.getMediaItemAt(i).mediaId == track.id) {
                desde = i
                break
            }
        }
        if (desde == actual) return
        if (desde >= 0) {
            val actualTrasQuitar = if (desde < actual) actual - 1 else actual
            val destino = (actualTrasQuitar + 1).coerceAtMost(e.mediaItemCount - 1)
            e.moveMediaItem(desde, destino)
        } else {
            val destino = (actual + 1).coerceAtMost(e.mediaItemCount)
            e.addMediaItem(destino, mediaItem(track))
        }
    }

    /** Quita una pista de la cola. Nunca debe ser la que está sonando. */
    fun removeAt(index: Int) {
        val e = exo ?: return
        if (index !in 0 until e.mediaItemCount) return
        if (index == e.currentMediaItemIndex) return
        e.removeMediaItem(index)
    }

    fun move(from: Int, to: Int) {
        val e = exo ?: return
        if (from !in 0 until e.mediaItemCount || to !in 0 until e.mediaItemCount) return
        if (from == to) return
        e.moveMediaItem(from, to)
    }

    /** Inserta una pista en una posición concreta (para deshacer un quitado). */
    fun insertAt(index: Int, track: Track) {
        val e = exo ?: return
        if (e.mediaItemCount == 0) return
        tracksById[track.id] = track
        e.addMediaItem(index.coerceIn(0, e.mediaItemCount), mediaItem(track))
    }

    /** Vacía de verdad la cola del reproductor (y detiene el sonido). */
    fun clearQueue() {
        stopFadeLoop()
        exo?.apply {
            stop()
            clearMediaItems()
        }
        currentTrack = null
        fadeFactor = 1f
        gainFactor = 1f
        currentGainDb = 0f
        applyEnhancer()
        applyVolumeNow()
        notifyListeners()
    }

    /**
     * Reemplaza la cola conservando la pista y la posición actuales. Se usa al
     * activar/desactivar el modo aleatorio para que la UI y ExoPlayer no se
     * desincronicen.
     */
    fun replaceQueue(tracks: List<Track>, index: Int, keepPosition: Boolean = true) {
        val e = exo ?: return
        if (tracks.isEmpty()) {
            clearQueue()
            return
        }
        val pos = if (keepPosition) e.currentPosition else 0L
        val sonando = e.isPlaying
        val i = index.coerceIn(0, tracks.lastIndex)
        tracks.forEach { tracksById[it.id] = it }
        e.clearMediaItems()
        tracks.forEach { e.addMediaItem(mediaItem(it)) }
        e.seekTo(i, pos.coerceAtLeast(0L))
        e.prepare()
        if (sonando) e.play()
        currentTrack = tracks[i]
        onTrackChanged(tracks[i])
        notifyListeners()
    }

    fun pause() {
        exo?.pause()
        stopFadeLoop()
        fadeFactor = 1f
        applyVolumeNow()
        notifyListeners()
    }

    fun resume() {
        exo?.play()
        startFadeLoop()
        applyEnhancer()
        notifyListeners()
    }

    fun toggle() { if (exo?.isPlaying == true) pause() else resume() }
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

    /** Sin pausas entre pistas del mismo álbum. */
    fun setGapless(gapless: Boolean) {
        exo?.setPauseAtEndOfMediaItems(!gapless)
    }

    /**
     * Nivelar volumen con ReplayGain. Los archivos que traen
     * REPLAYGAIN_TRACK_GAIN / REPLAYGAIN_ALBUM_GAIN se atenúan o refuerzan;
     * los que no lo traen se quedan como están.
     */
    fun setNormalize(enabled: Boolean) {
        normalizeEnabled = enabled
        if (!enabled) {
            currentGainDb = 0f
            gainFactor = 1f
            applyEnhancer()
        }
        applyGainFor(currentTrack)
        applyVolumeNow()
    }

    /** Segundos de fundido de entrada/salida (0 = desactivado). */
    fun setFadeSeconds(seconds: Float) {
        fadeSeconds = seconds.coerceIn(0f, 12f)
        if (fadeSeconds <= 0f) {
            stopFadeLoop()
            fadeFactor = 1f
            applyVolumeNow()
        } else if (isPlaying()) {
            startFadeLoop()
        }
    }

    /** Salida de audio preferida. null = ruta automática del teléfono. */
    fun setPreferredAudioDevice(device: AudioDeviceInfo?) {
        runCatching { exo?.setPreferredAudioDevice(device) }
    }

    private fun applyPreferredDeviceFromPrefs() {
        val ctx = appContext ?: return
        val key = EstelaPrefs.str(ctx, "aj_output_key", "")
        if (key.isBlank()) {
            setPreferredAudioDevice(null)
            return
        }
        val salida = SystemState.buscarSalida(ctx, key)
        setPreferredAudioDevice(salida?.device)
    }

    private fun applyGainFor(track: Track?) {
        if (!normalizeEnabled || track == null) {
            currentGainDb = 0f
            gainFactor = 1f
            applyEnhancer()
            applyVolumeNow()
            return
        }
        val ctx = appContext ?: return
        gainExecutor.execute {
            val db = ReplayGainStore.gainFor(ctx, track)
            handler.post {
                if (currentTrack?.id == track.id || exo?.currentMediaItem?.mediaId == track.id) {
                    applyGain(db ?: 0f)
                }
            }
        }
    }

    private fun applyGain(db: Float) {
        if (!normalizeEnabled) {
            currentGainDb = 0f
            gainFactor = 1f
            applyEnhancer()
            applyVolumeNow()
            return
        }
        currentGainDb = db.coerceIn(-24f, 12f)
        gainFactor = if (currentGainDb < 0f) {
            10.0.pow(currentGainDb / 20.0).toFloat().coerceIn(0.03f, 1f)
        } else {
            1f
        }
        applyEnhancer()
        applyVolumeNow()
    }

    private fun applyEnhancer() {
        val e = exo ?: return
        val session = e.audioSessionId
        if (session <= 0) return
        if (session != loudnessSession) {
            runCatching { loudness?.release() }
            loudness = runCatching { LoudnessEnhancer(session) }.getOrNull()
            loudnessSession = if (loudness != null) session else -1
        }
        val l = loudness ?: return
        val boostMb = if (normalizeEnabled && currentGainDb > 0.05f) {
            (currentGainDb * 100f).toInt().coerceIn(0, 1500)
        } else {
            0
        }
        runCatching {
            if (boostMb > 0) {
                l.setTargetGain(boostMb)
                l.enabled = true
            } else {
                l.enabled = false
            }
        }
    }

    private fun applyVolumeNow() {
        val base = if (normalizeEnabled) 0.85f else 1f
        exo?.volume = (base * gainFactor * fadeFactor).coerceIn(0f, 1f)
    }

    private fun startFadeLoop() {
        handler.removeCallbacks(fadeTick)
        if (fadeSeconds <= 0f) return
        handler.post(fadeTick)
    }

    private fun stopFadeLoop() {
        handler.removeCallbacks(fadeTick)
    }

    /** Sesión de audio de ExoPlayer para conectar el ecualizador real. */
    fun audioSessionId(): Int = exo?.audioSessionId ?: 0

    fun release() {
        stopFadeLoop()
        runCatching { loudness?.release() }
        loudness = null
        loudnessSession = -1
        exo?.release()
        exo = null
        currentTrack = null
        tracksById.clear()
    }

    fun addListener(l: () -> Unit) { listeners.add(l) }
    private fun notifyListeners() { listeners.forEach { it() } }
}
