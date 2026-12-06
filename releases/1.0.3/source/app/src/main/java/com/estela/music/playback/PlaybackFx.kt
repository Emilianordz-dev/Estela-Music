package com.estela.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

/**
 * Efectos de audio REALES sobre la sesión de ExoPlayer.
 * El ecualizador y el refuerzo de graves dejan de ser un preset visual.
 */
object PlaybackFx {
    private var eq: Equalizer? = null
    private var bassFx: BassBoost? = null
    private var session = -1

    fun apply(sessionId: Int, bands: List<Int>, bassOn: Boolean) {
        if (sessionId <= 0) return
        if (session != sessionId || eq == null) {
            release()
            session = sessionId
            runCatching { eq = Equalizer(0, sessionId).also { it.enabled = true } }
            runCatching { bassFx = BassBoost(0, sessionId).also { it.enabled = false } }
        }
        runCatching {
            val e = eq ?: return@runCatching
            e.enabled = true
            val n = e.numberOfBands.toInt()
            val range = e.bandLevelRange
            val min = range[0].toInt()
            val max = range[1].toInt()
            for (i in 0 until n) {
                val v = bands.getOrElse(i) { 50 }.coerceIn(0, 100)
                val level = (min + (max - min) * (v / 100f)).toInt().toShort()
                e.setBandLevel(i.toShort(), level)
            }
        }
        runCatching {
            val b = bassFx ?: return@runCatching
            b.enabled = bassOn
            if (bassOn) b.setStrength(600.toShort())
        }
    }

    fun release() {
        runCatching { eq?.release() }
        runCatching { bassFx?.release() }
        eq = null
        bassFx = null
        session = -1
    }
}