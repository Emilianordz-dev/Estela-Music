package com.estela.music.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore

object MediaScanner {
    /**
     * Repara el mojibake típico de etiquetas ID3 guardadas en ISO-8859-1 y
     * leídas como UTF-8: "Ã©" → "é", "Â·" → "·", "â€¦" → "…".
     *
     * Solo actúa cuando el texto contiene las secuencias sospechosas y todos
     * sus caracteres caben en un byte; así no se estropean títulos correctos.
     */
    private fun repararMojibake(texto: String?): String? {
        if (texto.isNullOrBlank()) return texto
        val sospechoso = texto.contains('Ã') || texto.contains('Â') || texto.contains("â€")
        if (!sospechoso) return texto
        if (texto.any { it.code > 0xFF }) return texto
        val bytes = texto.toByteArray(Charsets.ISO_8859_1)
        val convertido = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull() ?: return texto
        if (convertido.contains('\uFFFD')) return texto
        return convertido
    }

    fun scan(context: Context, ignorarCortos: Boolean = true): List<Track> {
        val tracks = mutableListOf<Track>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.IS_MUSIC,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DISPLAY_NAME
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            projection.add(MediaStore.Audio.Media.RELATIVE_PATH)
        }
        val selection = if (ignorarCortos) {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 30000"
        } else {
            "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        }
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        context.contentResolver.query(uri, projection.toTypedArray(), selection, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val dateCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val yearCol = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)
            val nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
            val relCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val displayName = if (nameCol >= 0) cursor.getString(nameCol) ?: "" else ""
                val relPath = if (relCol >= 0) cursor.getString(relCol) ?: "" else ""
                // DATA puede venir vacío en Android 10+; con RELATIVE_PATH +
                // DISPLAY_NAME reconstruimos la ruta real para poder buscar la
                // letra junto a la canción.
                val path = buildString {
                    val crudo = if (dataCol >= 0) cursor.getString(dataCol) ?: "" else ""
                    if (crudo.isNotBlank()) {
                        append(crudo)
                    } else if (relPath.isNotBlank() || displayName.isNotBlank()) {
                        append(android.os.Environment.getExternalStorageDirectory().absolutePath)
                        append('/')
                        append(relPath.trimStart('/'))
                        append(displayName)
                    }
                }
                val nombreArchivo = path.substringAfterLast('/').substringBeforeLast('.')
                fun limpio(valor: String?): String? {
                    val v = valor?.trim().orEmpty()
                    return v.takeIf { it.isNotBlank() && !it.equals("<unknown>", true) }
                }
                val title = repararMojibake(limpio(cursor.getString(titleCol)))
                    ?: nombreArchivo.ifBlank { "Desconocido" }
                val artist = repararMojibake(limpio(cursor.getString(artistCol))) ?: "Artista desconocido"
                val album = repararMojibake(limpio(cursor.getString(albumCol))) ?: "Álbum desconocido"
                val albumId = cursor.getLong(albumIdCol).toString()
                val dur = cursor.getLong(durCol)
                val size = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                val dateAdded = if (dateCol >= 0) cursor.getLong(dateCol) * 1000L else 0L
                val anioCrudo = if (yearCol >= 0) cursor.getInt(yearCol) else 0
                val year = if (anioCrudo in 1900..2100) anioCrudo else 0
                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val folder = path.substringBeforeLast('/', "").substringAfterLast('/').ifBlank { "Música" }
                tracks.add(
                    Track(
                        id = id.toString(),
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = dur,
                        uri = contentUri,
                        albumId = albumId,
                        folder = folder,
                        size = size,
                        dateAdded = dateAdded,
                        year = year,
                        path = path
                    )
                )
            }
        }
        return tracks
    }
}