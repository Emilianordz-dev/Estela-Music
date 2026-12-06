package com.estela.music.data

import com.estela.music.model.*
import com.estela.music.data.Track

object EstelaData {
    val artistas = mutableListOf<Artista>()
    val albumes = mutableListOf<Album>()
    val pistas = mutableListOf<Pista>()
    val listas = mutableListOf<Lista>()
    /** id de pista -> letra. Puede venir de un archivo .lrc/.str detectado
     *  automáticamente o de uno elegido a mano por el usuario. */
    val letras = androidx.compose.runtime.mutableStateMapOf<String, Letra>()
    val albumArt: MutableMap<String, String> = mutableMapOf()
    val albumSource: MutableMap<String, String> = mutableMapOf()
    /** URI real de cada archivo de audio (id de pista -> uri). Sirve para
     *  extraer la carátula embebida de ESE archivo y no la de otro del álbum. */
    val trackSource: MutableMap<String, String> = java.util.concurrent.ConcurrentHashMap()
    val fechaAgregada: MutableMap<String, Long> = mutableMapOf()
    val anioAlbum: MutableMap<String, Int> = mutableMapOf()
    val rutaReal: MutableMap<String, String> = mutableMapOf()

    // Estadísticas reales (se cargan y guardan en EstelaPrefs)
    val reproducciones = androidx.compose.runtime.mutableStateMapOf<String, Int>()
    val escuchaDiaria = androidx.compose.runtime.mutableStateMapOf<String, Long>()

    /** Paleta determinista a partir del nombre: cada artista/álbum tiene la suya. */
    private fun paletaPara(seed: String): Array<String> {
        val h = (seed.hashCode().toLong() and 0xFFFFFFFFL).toFloat()
        val hue = h % 360f
        fun tono(desfase: Float, s: Float = 0.52f, v: Float = 0.72f): String {
            val c = android.graphics.Color.HSVToColor(
                floatArrayOf(((hue + desfase) % 360f + 360f) % 360f, s, v)
            )
            return "#%06X".format(0xFFFFFF and c)
        }
        return arrayOf(tono(0f), tono(38f, 0.62f, 0.78f), tono(300f, 0.45f, 0.64f), "#2b1c38")
    }

    fun poblar(lista: List<Track>) {
        val lista = if (lista.isEmpty()) listOf(
            Track("ph0", "Sin canciones en el teléfono", "—", "—", 60000, android.net.Uri.EMPTY, "ph0", "Música", 0)
        ) else lista
        pistas.clear()
        albumes.clear()
        artistas.clear()
        listas.clear()
        letras.clear()
        albumArt.clear()
        albumSource.clear()
        trackSource.clear()
        fechaAgregada.clear()
        anioAlbum.clear()
        rutaReal.clear()

        val artistMap = linkedMapOf<String, Artista>()
        val albumMap = linkedMapOf<String, Album>()

        for (t in lista) {
            val artistId = "ar_" + t.artist.hashCode().toString().replace("-", "n")
            if (artistId !in artistMap) {
                artistMap[artistId] = Artista(artistId, t.artist, paletaPara(t.artist))
            }
            val albumKey = t.albumId
            if (albumKey !in albumMap) {
                val anio = if (t.year > 0) t.year else 0
                albumMap[albumKey] = Album(albumKey, t.album, artistId, anio, "abstracto", paletaPara(t.album)[1])
                val artUri = android.content.ContentUris.withAppendedId(
                    android.net.Uri.parse("content://media/external/audio/albumart"),
                    t.albumId.toLongOrNull() ?: 0L
                )
                albumArt[albumKey] = artUri.toString()
                albumSource[albumKey] = t.uri.toString()
                anioAlbum[albumKey] = anio
            }
            fechaAgregada[t.id] = t.dateAdded
            rutaReal[t.id] = t.path
            trackSource[t.id] = t.uri.toString()

            val extension = t.path.substringAfterLast('.', "").uppercase().take(5)
            val formato = extension.ifBlank { "AUDIO" }
            val kbps = if (t.durationMs > 0) ((t.size * 8) / t.durationMs).toInt() else 0
            val nombre = t.path.substringAfterLast('/').ifBlank { t.title }

            pistas.add(
                Pista(
                    t.id,
                    t.title,
                    (t.durationMs / 1000).toInt().coerceAtLeast(1),
                    albumKey,
                    artistId,
                    formato,
                    kbps,
                    t.folder,
                    (t.size / (1024f * 1024f)).coerceAtLeast(0.1f),
                    nombre,
                    t.uri.toString(),
                    t.path
                )
            )
        }

        artistas.addAll(artistMap.values)
        albumes.addAll(albumMap.values)

        // Listas base (favoritas + carpetas). Las del usuario se cargan aparte.
        listas.add(Lista("fav", "Tus favoritas", "Todo lo que marcaste con corazón", "#8f5fe8", mutableListOf()))
        // Una sola agrupación en vez de filtrar la lista completa por cada
        // carpeta (era O(carpetas × canciones)).
        lista.groupBy { it.folder }.forEach { (carpeta, canciones) ->
            listas.add(
                Lista(
                    "folder:$carpeta",
                    carpeta,
                    "Canciones de $carpeta",
                    "#35507a",
                    canciones.map { it.id }.toMutableList()
                )
            )
        }
    }
}