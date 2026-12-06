package com.estela.music.data

import com.estela.music.model.*
import com.estela.music.data.Track

/** Cambios de título/artista/álbum guardados por la app para una pista. */
data class MetaOverride(
    val titulo: String? = null,
    val artista: String? = null,
    val album: String? = null
)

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

    /** Pista de respaldo para la UI cuando la biblioteca está vacía. Nunca se
     *  entrega al reproductor: no tiene archivo real. */
    val pistaVacia = Pista("ph0", "Sin canciones en el teléfono", 0, "", "", "AUDIO", 0, "", 0f, "", "", "")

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

    private fun idArtista(nombre: String): String =
        "ar_" + nombre.hashCode().toString().replace("-", "n")

    private fun idAlbumEditado(nombre: String, artistaId: String): String =
        "ov_" + (nombre + "|" + artistaId).hashCode().toString().replace("-", "n")

    /**
     * Aplica los cambios de título/artista/álbum guardados por el usuario.
     * Los cambios de artista/álbum crean entradas propias para no renombrar
     * accidentalmente todas las canciones del mismo artista o disco.
     */
    fun aplicarOverrides(overrides: Map<String, MetaOverride>) {
        if (overrides.isEmpty()) return
        for (p in pistas) {
            val cambio = overrides[p.id] ?: continue
            cambio.titulo?.trim()?.takeIf { it.isNotBlank() }?.let { p.titulo = it }
            val nuevoArtista = cambio.artista?.trim()?.takeIf { it.isNotBlank() }
            if (nuevoArtista != null) {
                val actual = artistas.firstOrNull { it.id == p.artista }
                if (actual?.nombre != nuevoArtista) {
                    val id = idArtista(nuevoArtista)
                    if (artistas.none { it.id == id }) {
                        artistas.add(Artista(id, nuevoArtista, paletaPara(nuevoArtista)))
                    }
                    p.artista = id
                }
            }
            val nuevoAlbum = cambio.album?.trim()?.takeIf { it.isNotBlank() }
            if (nuevoAlbum != null) {
                val actual = albumes.firstOrNull { it.id == p.album }
                if (actual == null || actual.titulo != nuevoAlbum || actual.artista != p.artista) {
                    val existente = albumes.firstOrNull {
                        it.titulo == nuevoAlbum && it.artista == p.artista
                    }
                    val id = existente?.id ?: idAlbumEditado(nuevoAlbum, p.artista)
                    if (existente == null) {
                        val anio = anioAlbum[p.album] ?: actual?.anio ?: 0
                        albumes.add(
                            Album(
                                id, nuevoAlbum, p.artista, anio, "abstracto",
                                actual?.tinte ?: paletaPara(nuevoAlbum)[1]
                            )
                        )
                        albumSource[id] = p.uri
                        anioAlbum[id] = anio
                    }
                    p.album = id
                }
            }
            // Si cambió el artista pero no el álbum, la pista no puede seguir
            // colgando de un álbum que pertenece al artista anterior. Solo se
            // hace cuando hubo un cambio real de artista: en un disco de varios
            // artistas el álbum original puede tener otro artista principal.
            if (nuevoArtista != null) {
                val albumActual = albumes.firstOrNull { it.id == p.album }
                if (albumActual != null && albumActual.artista != p.artista) {
                    val existente = albumes.firstOrNull {
                        it.titulo == albumActual.titulo && it.artista == p.artista
                    }
                    val id = existente?.id ?: idAlbumEditado(albumActual.titulo, p.artista)
                    if (existente == null) {
                        albumes.add(
                            Album(
                                id, albumActual.titulo, p.artista, albumActual.anio,
                                albumActual.tipo, albumActual.tinte
                            )
                        )
                        albumSource[id] = p.uri
                        anioAlbum[id] = albumActual.anio
                    }
                    p.album = id
                }
            }
        }
        // Quita artistas/álbumes que se quedaron sin canciones tras el cambio.
        val artistasUsados = pistas.map { it.artista }.toSet()
        artistas.removeAll { it.id !in artistasUsados }
        val albumesUsados = pistas.map { it.album }.toSet()
        albumes.removeAll { it.id !in albumesUsados }
    }

    fun poblar(lista: List<Track>) {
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

        // Biblioteca vacía: no se inventa una canción falsa. La UI usa
        // [pistaVacia] solo como respaldo visual y no la entrega al reproductor.
        if (lista.isEmpty()) {
            listas.add(Lista("fav", "Tus favoritas", "Todo lo que marcaste con corazón", "#8f5fe8", mutableListOf()))
            return
        }

        val artistMap = linkedMapOf<String, Artista>()
        val albumMap = linkedMapOf<String, Album>()

        for (t in lista) {
            val artistId = idArtista(t.artist)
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

        // Listas base (favoritas). Las carpetas tienen su propia pestaña y no
        // se guardan como listas: antes se colaban en "Listas", se podían
        // renombrar/borrar como si fueran playlists y aparecían en "Agregar a
        // una lista", aunque esos cambios no se persistían.
        listas.add(Lista("fav", "Tus favoritas", "Todo lo que marcaste con corazón", "#8f5fe8", mutableListOf()))
    }
}