package com.estela.music.data

/**
 * Letra de una pista. [tiempos] es opcional y está en segundos: si viene, la
 * letra está sincronizada (LRC/.str con marcas) y cada verso conoce su momento;
 * si es null, es texto plano y el avance se estima con la duración de la pista.
 */
data class Letra(
    val lineas: List<String>,
    val tiempos: List<Double>? = null
) {
    val vacia: Boolean get() = lineas.isEmpty()

    val sincronizada: Boolean
        get() = !tiempos.isNullOrEmpty() && tiempos.size == lineas.size

    /**
     * Índice del verso que suena en [segundos]. Devuelve -1 cuando no hay
     * marcas de tiempo válidas (para que el llamador estime por duración).
     */
    fun indiceEn(segundos: Double): Int {
        if (lineas.isEmpty() || !sincronizada) return -1
        val t = tiempos ?: return -1
        var indice = 0
        for (i in lineas.indices) {
            if (t[i] <= segundos) indice = i else break
        }
        return indice
    }

    /** Momento (segundos) del verso [indice], o null si no hay marcas. */
    fun segundosDe(indice: Int): Double? =
        tiempos?.getOrNull(indice)?.takeIf { it >= 0.0 }
}