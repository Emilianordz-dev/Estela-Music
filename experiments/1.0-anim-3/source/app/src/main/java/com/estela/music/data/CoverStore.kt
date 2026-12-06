package com.estela.music.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Resuelve la carátula REAL de un álbum.
 *
 * 1. Extrae la imagen embebida del propio archivo de audio con MediaMetadataRetriever
 *    y la guarda en caché (file://), que Coil carga siempre.
 * 2. Si el archivo no trae imagen, usa el proveedor legacy albumart de MediaStore.
 * 3. Si tampoco existe, devuelve null y la UI muestra el arte generativo.
 */
object CoverStore {
    private val memo = ConcurrentHashMap<String, Any>()
    private val sinArte = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    // Compilada una sola vez (antes se recreaba en cada extracción).
    private val RE_NO_VALIDO = Regex("[^A-Za-z0-9_-]")

    fun resolve(context: Context, albumId: String, source: String?): Any? {
        memo[albumId]?.let { return it }
        synchronized(this) {
            memo[albumId]?.let { return it }
            if (albumId in sinArte) {
                return legacy(albumId)?.also { memo[albumId] = it }
            }
            val file = extraer(context, albumId, source)
            val result: Any? = file?.let { Uri.fromFile(it) } ?: legacy(albumId)
            if (result != null) memo[albumId] = result else sinArte.add(albumId)
            return result
        }
    }

    private fun extraer(context: Context, albumId: String, source: String?): File? {
        val uri = source?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: return null
        val dir = File(context.cacheDir, "covers").apply { mkdirs() }
        val seguro = albumId.replace(RE_NO_VALIDO, "_")
        val out = File(dir, "$seguro.img")
        if (out.exists() && out.length() > 0L) return out
        return runCatching {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, uri)
                val bytes = mmr.embeddedPicture
                if (bytes == null || bytes.isEmpty()) {
                    null
                } else {
                    out.writeBytes(bytes)
                    if (out.length() > 0L) out else null
                }
            } finally {
                runCatching { mmr.release() }
            }
        }.getOrNull()
    }

    private fun legacy(albumId: String): Uri? {
        val id = albumId.toLongOrNull() ?: return null
        return ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            id
        )
    }

    fun clear() {
        memo.clear()
        sinArte.clear()
    }

    // ------------------------------------------------------------------
    // Metadatos para el sistema (notificación / pantalla bloqueada)
    // ------------------------------------------------------------------

    /** Esquema propio para que el cargador de arte de Media3 resuelva la
     *  carátula de forma perezosa, sin extraer nada en el hilo principal. */
    const val ARTWORK_SCHEME = "estela-artwork"

    /** Prefijo de las claves de carátula por archivo (evita chocar con los ids
     *  de álbum, que son numéricos). */
    private const val TRACK_PREFIX = "t_"

    /** Clave de carátula de una pista concreta (arte de ESE archivo). */
    fun trackKey(trackId: String): String = TRACK_PREFIX + trackId

    /** Archivo de origen asociado a una clave (pista o álbum). */
    private fun sourceFor(key: String): String? =
        EstelaData.albumSource[key]
            ?: if (key.startsWith(TRACK_PREFIX)) {
                EstelaData.trackSource[key.removePrefix(TRACK_PREFIX)]
            } else {
                null
            }

    /**
     * URI de carátula para un MediaItem. Si la imagen ya está resuelta usa
     * ese URI; si no, devuelve un URI propio que el BitmapLoader de Media3
     * resolverá en segundo plano cuando el sistema lo necesite.
     */
    fun artworkUri(key: String): Uri =
        (memo[key] as? Uri)
            ?: Uri.Builder()
                .scheme(ARTWORK_SCHEME)
                .authority("cover")
                .appendPath(key)
                .build()

    /** Clave (pista o álbum) codificada en un URI de [artworkUri]. */
    fun keyOf(uri: Uri): String? =
        if (uri.scheme == ARTWORK_SCHEME) uri.pathSegments.firstOrNull() else null

    /** Bytes de la carátula real (extrae y cachea si hace falta). Acepta tanto
     *  claves de pista (arte del propio archivo) como de álbum. */
    fun bytesFor(context: Context, key: String): ByteArray? {
        val uri = resolve(context, key, sourceFor(key)) as? Uri ?: return null
        return runCatching {
            when (uri.scheme) {
                "file" -> uri.path?.let { File(it).readBytes() }
                else -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }
}