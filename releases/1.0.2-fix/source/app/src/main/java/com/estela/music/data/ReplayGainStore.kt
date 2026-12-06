package com.estela.music.data

import android.content.Context
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/**
 * Lectura de ReplayGain desde los metadatos del archivo.
 *
 * Se soportan los casos más habituales en música local:
 *  - MP3 con ID3v2 (TXXX REPLAYGAIN_TRACK_GAIN / REPLAYGAIN_ALBUM_GAIN)
 *  - FLAC con comentarios Vorbis
 *  - OGG Vorbis / Opus con sus cabeceras de comentarios
 *
 * Si el archivo no trae ReplayGain no se inventa nada: devuelve null y el
 * reproductor deja el volumen como está.
 */
object ReplayGainStore {
    private val cache = ConcurrentHashMap<String, Float>() // NaN = ya se comprobó y no tiene
    private const val MAX_TAG = 8 * 1024 * 1024
    private const val MAX_SCAN = 512 * 1024
    private const val MAX_BUSQUEDA = 64L * 1024 * 1024
    private val RE_GAIN = Regex("""([+-]?\d+(?:[.,]\d+)?)\s*dB""", RegexOption.IGNORE_CASE)
    private val CLAVES_GAIN = listOf(
        "REPLAYGAIN_TRACK_GAIN" to true,
        "replaygain_track_gain" to true,
        "REPLAYGAIN_ALBUM_GAIN" to false,
        "replaygain_album_gain" to false
    ).map { (texto, esTrack) -> texto.toByteArray(Charsets.ISO_8859_1) to esTrack }

    fun clear() = cache.clear()

    fun gainFor(context: Context, track: Track): Float? {
        val id = track.id
        cache[id]?.let { return if (it.isNaN()) null else it }
        val lectura = runCatching {
            abrir(context, track)?.use { leer(it) }
        }.getOrNull()
        val gain = lectura?.gain
            ?: if (lectura != null && !lectura.conocido) {
                runCatching { buscarEnFlujo(context, track) }.getOrNull()
            } else {
                null
            }
        cache[id] = gain ?: Float.NaN
        return gain
    }

    private data class Lectura(val gain: Float?, val conocido: Boolean)


    private fun abrir(context: Context, track: Track): InputStream? {
        val ruta = track.path
        if (ruta.isNotBlank()) {
            val f = File(ruta)
            if (f.isFile) {
                val archivo = runCatching { f.inputStream() }.getOrNull()
                if (archivo != null) return BufferedInputStream(archivo)
            }
        }
        val texto = track.uri.toString()
        if (texto.isBlank()) return null
        return context.contentResolver.openInputStream(track.uri)?.let { BufferedInputStream(it) }
    }

    private fun leer(input: InputStream): Lectura? {
        val firma = leerN(input, 4) ?: return null
        if (empieza(firma, "ID3")) {
            val resto = leerN(input, 6) ?: return null
            return Lectura(parsearId3(firma + resto, input), true)
        }
        if (empieza(firma, "fLaC")) {
            return Lectura(parsearFlac(input), true)
        }
        if (empieza(firma, "OggS")) {
            val resto = leerN(input, MAX_SCAN) ?: return Lectura(null, true)
            return Lectura(parsearComentariosVorbis(firma + resto), true)
        }
        return Lectura(null, false)
    }

    // ------------------------------------------------------------- ID3v2

    private fun parsearId3(head: ByteArray, input: InputStream): Float? {
        if (head.size < 10) return null
        val version = head[3].toInt() and 0xff
        val flags = head[5].toInt() and 0xff
        val tamano = synchsafe(head, 6, 4)
        if (tamano <= 0) return null
        val cuerpo = leerN(input, min(tamano, MAX_TAG)) ?: return null
        val bytes = if (flags and 0x80 != 0) quitarUnsync(cuerpo) else cuerpo

        var offset = 0
        if (flags and 0x40 != 0) {
            // Cabecera extendida: v2.4 incluye su propio tamaño; v2.3 no.
            offset = if (version == 4 && bytes.size >= 4) {
                synchsafe(bytes, 0, 4).coerceAtLeast(6)
            } else if (bytes.size >= 4) {
                (beInt(bytes, 0) + 4).coerceAtLeast(4)
            } else 0
        }
        val etiquetas = HashMap<String, String>()
        while (offset < bytes.size) {
            if (version == 2) {
                if (offset + 6 > bytes.size) break
                val id = String(bytes, offset, 3, Charsets.ISO_8859_1)
                val tam = ((bytes[offset + 3].toInt() and 0xff) shl 16) or
                    ((bytes[offset + 4].toInt() and 0xff) shl 8) or
                    (bytes[offset + 5].toInt() and 0xff)
                offset += 6
                if (id[0] == '\u0000') break
                if (tam <= 0 || offset + tam > bytes.size) break
                if (id == "TXX") parsearTxxx(bytes, offset, tam, etiquetas)
                offset += tam
            } else {
                if (offset + 10 > bytes.size) break
                val id = String(bytes, offset, 4, Charsets.ISO_8859_1)
                val tam = if (version == 4) synchsafe(bytes, offset + 4, 4) else beInt(bytes, offset + 4)
                offset += 10
                if (id[0] == '\u0000') break
                if (tam <= 0 || offset + tam > bytes.size) break
                if (id == "TXXX") parsearTxxx(bytes, offset, tam, etiquetas)
                offset += tam
            }
        }
        return elegir(etiquetas)
    }

    private fun parsearTxxx(bytes: ByteArray, offset: Int, tam: Int, salida: MutableMap<String, String>) {
        if (tam < 2) return
        val encoding = bytes[offset].toInt() and 0xff
        val texto = decodificar(bytes, offset + 1, tam - 1, encoding)
        val partes = texto.split('\u0000')
        if (partes.size < 2) return
        val descripcion = partes[0].trim().trim('\uFEFF').uppercase(Locale.ROOT)
        val valor = partes[1].trim().trim('\uFEFF')
        when {
            descripcion.contains("REPLAYGAIN_TRACK_GAIN") -> salida["TRACK"] = valor
            descripcion.contains("REPLAYGAIN_ALBUM_GAIN") -> salida["ALBUM"] = valor
        }
    }

    private fun decodificar(bytes: ByteArray, offset: Int, largo: Int, encoding: Int): String {
        val charset = when (encoding) {
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }
        return runCatching { String(bytes, offset, largo, charset) }.getOrDefault("")
    }

    // ---------------------------------------------------------------- FLAC

    private fun parsearFlac(input: InputStream): Float? {
        val etiquetas = HashMap<String, String>()
        var ultimo = false
        while (!ultimo) {
            val cabecera = leerN(input, 4) ?: break
            if (cabecera.size < 4) break
            ultimo = (cabecera[0].toInt() and 0x80) != 0
            val tipo = cabecera[0].toInt() and 0x7f
            val largo = ((cabecera[1].toInt() and 0xff) shl 16) or
                ((cabecera[2].toInt() and 0xff) shl 8) or
                (cabecera[3].toInt() and 0xff)
            if (tipo == 4) {
                val datos = leerN(input, largo) ?: break
                parsearVorbis(datos, etiquetas)
            } else {
                saltar(input, largo.toLong())
            }
        }
        return elegir(etiquetas)
    }

    private fun parsearVorbis(datos: ByteArray, salida: MutableMap<String, String>) {
        runCatching {
            val buf = ByteBuffer.wrap(datos).order(ByteOrder.LITTLE_ENDIAN)
            val largoVendor = buf.int
            if (largoVendor < 0 || largoVendor > buf.remaining()) return
            buf.position(buf.position() + largoVendor)
            val cantidad = buf.int
            if (cantidad < 0 || cantidad > 10_000) return
            repeat(cantidad) {
                if (buf.remaining() < 4) return
                val largo = buf.int
                if (largo < 0 || largo > buf.remaining()) return
                val bytes = ByteArray(largo)
                buf.get(bytes)
                val texto = String(bytes, Charsets.UTF_8)
                val igual = texto.indexOf('=')
                if (igual > 0) {
                    val clave = texto.substring(0, igual).uppercase(Locale.ROOT)
                    val valor = texto.substring(igual + 1)
                    when {
                        clave == "REPLAYGAIN_TRACK_GAIN" -> salida["TRACK"] = valor
                        clave == "REPLAYGAIN_ALBUM_GAIN" -> salida["ALBUM"] = valor
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------- OGG/Opus

    /**
     * Las cabeceras de comentarios de Vorbis/Opus van al principio del archivo.
     * Se buscan sus firmas y se leen con el mismo formato de Vorbis Comments.
     */
    private fun parsearComentariosVorbis(bytes: ByteArray): Float? {
        val etiquetas = HashMap<String, String>()
        val firmaVorbis = byteArrayOf(0x03, 'v'.code.toByte(), 'o'.code.toByte(), 'r'.code.toByte(),
            'b'.code.toByte(), 'i'.code.toByte(), 's'.code.toByte())
        val firmaOpus = "OpusTags".toByteArray(Charsets.ISO_8859_1)
        var inicio = indiceDe(bytes, firmaVorbis)
        var salto = firmaVorbis.size
        if (inicio < 0) {
            inicio = indiceDe(bytes, firmaOpus)
            salto = firmaOpus.size
        }
        if (inicio < 0) return null
        parsearVorbis(bytes.copyOfRange(inicio + salto, bytes.size), etiquetas)
        return elegir(etiquetas)
    }

    // ------------------------------------------------------------ búsqueda

    /**
     * Respaldo para formatos con etiquetas en otros contenedores (M4A, APE,
     * etc.): recorre el archivo buscando la clave de ReplayGain y lee el valor
     * que la sigue. Solo se usa si los parsers de cabecera no encontraron nada.
     */
    private fun buscarEnFlujo(context: Context, track: Track): Float? {
        val input = abrir(context, track) ?: return null
        return input.use { flujo ->
            val buffer = ByteArray(64 * 1024)
            var acarreo = ByteArray(0)
            var leido = 0L
            var album: Float? = null
            while (leido < MAX_BUSQUEDA) {
                val n = flujo.read(buffer)
                if (n < 0) break
                leido += n
                val datos = if (acarreo.isEmpty()) buffer.copyOf(n) else acarreo + buffer.copyOf(n)
                for ((clave, esTrack) in CLAVES_GAIN) {
                    var desde = 0
                    while (true) {
                        val pos = indiceDe(datos, clave, desde)
                        if (pos < 0) break
                        val fin = min(datos.size, pos + clave.size + 180)
                        val texto = String(datos, pos, fin - pos, Charsets.ISO_8859_1)
                        val db = parsearDb(texto)
                        if (db != null) {
                            if (esTrack) return db
                            if (album == null) album = db
                        }
                        desde = pos + 1
                    }
                }
                acarreo = if (datos.size > 160) {
                    datos.copyOfRange(datos.size - 160, datos.size)
                } else {
                    datos
                }
            }
            album
        }
    }

    // ------------------------------------------------------------ utilidades

    private fun elegir(etiquetas: Map<String, String>): Float? {
        val track = etiquetas["TRACK"]?.let(::parsearDb)
        val album = etiquetas["ALBUM"]?.let(::parsearDb)
        return track ?: album
    }

    private fun parsearDb(valor: String): Float? {
        val m = RE_GAIN.find(valor) ?: return null
        return m.groupValues[1].replace(',', '.').toFloatOrNull()?.coerceIn(-24f, 12f)
    }

    private fun empieza(bytes: ByteArray, texto: String): Boolean {
        if (bytes.size < texto.length) return false
        for (i in texto.indices) if (bytes[i] != texto[i].code.toByte()) return false
        return true
    }

    private fun synchsafe(bytes: ByteArray, offset: Int, n: Int): Int {
        var v = 0
        for (i in 0 until n) {
            if (offset + i >= bytes.size) break
            v = (v shl 7) or (bytes[offset + i].toInt() and 0x7f)
        }
        return v
    }

    private fun beInt(bytes: ByteArray, offset: Int): Int {
        if (offset + 4 > bytes.size) return 0
        return ((bytes[offset].toInt() and 0xff) shl 24) or
            ((bytes[offset + 1].toInt() and 0xff) shl 16) or
            ((bytes[offset + 2].toInt() and 0xff) shl 8) or
            (bytes[offset + 3].toInt() and 0xff)
    }

    private fun quitarUnsync(bytes: ByteArray): ByteArray {
        val salida = ByteArray(bytes.size)
        var j = 0
        var i = 0
        while (i < bytes.size) {
            salida[j++] = bytes[i]
            if (bytes[i] == 0xFF.toByte() && i + 1 < bytes.size && bytes[i + 1] == 0.toByte()) {
                i += 2
            } else {
                i++
            }
        }
        return salida.copyOf(j)
    }

    private fun leerN(input: InputStream, n: Int): ByteArray? {
        if (n <= 0) return null
        val buffer = ByteArray(n)
        var offset = 0
        while (offset < n) {
            val leidos = input.read(buffer, offset, n - offset)
            if (leidos < 0) break
            offset += leidos
        }
        return if (offset == 0) null else buffer.copyOf(offset)
    }

    private fun saltar(input: InputStream, cantidad: Long) {
        var restante = cantidad
        val buffer = ByteArray(8192)
        while (restante > 0) {
            val leidos = input.read(buffer, 0, min(buffer.size.toLong(), restante).toInt())
            if (leidos < 0) return
            restante -= leidos
        }
    }

    private fun indiceDe(haystack: ByteArray, needle: ByteArray, desde: Int = 0): Int {
        if (needle.isEmpty() || haystack.size < needle.size) return -1
        outer@ for (i in desde.coerceAtLeast(0)..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
