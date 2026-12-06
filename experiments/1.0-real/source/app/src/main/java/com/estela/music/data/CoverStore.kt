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
        val seguro = albumId.replace(Regex("[^A-Za-z0-9_-]"), "_")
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
}