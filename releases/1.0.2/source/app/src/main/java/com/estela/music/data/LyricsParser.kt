package com.estela.music.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/** Resultado de leer un archivo de letra, con los metadatos que ayuden a emparejarlo. */
data class LetraLeida(
    val letra: Letra,
    val titulo: String? = null,
    val artista: String? = null,
    val album: String? = null,
    val duracionMs: Long? = null
)

/**
 * Parser tolerante de letras. Acepta LRC (con o sin marcas), .str/SRT y texto
 * plano. Las marcas de tiempo son opcionales: si están se usan, si no, la
 * letra se muestra igual.
 *
 * LRC:  [mm:ss.xx]verso  ·  [mm:ss]verso  ·  [mm:ss:xx]verso
 *       varias marcas por línea, [ti:]/[ar:]/[al:]/[length:]/[offset:],
 *       LRC A2 con marcas de palabra <mm:ss.xx>.
 * STR:  hh:mm:ss,mmm --> hh:mm:ss,mmm  (formato subtítulo, también sin horas)
 *       [hh:mm:ss,mmm]verso
 */
object LyricsParser {
    private val TAG_TIEMPO = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val TAG_META = Regex("""^\[([A-Za-z][A-Za-z0-9_#]*)\s*:\s*([^\]]*)]""")
    private val TAG_PALABRA = Regex("""<\s*\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?\s*>""")
    private val LINEA_SRT = Regex(
        """^\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{1,2})[,.](\d{1,3})\s*-->\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{1,2})[,.](\d{1,3}).*$"""
    )
    private val LINEA_STR_CORCHETE = Regex(
        """^\s*\[(?:(\d{1,2}):)?(\d{1,2}):(\d{1,2})[,.](\d{1,3})]\s*(.*)$"""
    )
    private val SOLO_NUMERO = Regex("""\d{1,4}""")

    fun leerArchivo(file: File): LetraLeida? = runCatching {
        if (!file.isFile || file.length() <= 0L) return null
        leerTexto(decodificar(file.readBytes()))
    }.getOrNull()

    fun leerUri(context: Context, uri: Uri): LetraLeida? = runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null
        leerTexto(decodificar(bytes))
    }.getOrNull()

    fun leerTexto(textoOriginal: String): LetraLeida? {
        val texto = textoOriginal.removePrefix("\uFEFF")
        if (texto.isBlank()) return null
        val lineas = texto.replace("\r\n", "\n").replace('\r', '\n').split('\n')

        var titulo: String? = null
        var artista: String? = null
        var album: String? = null
        var duracionMs: Long? = null
        var offsetMs = 0L

        for (raw in lineas) {
            val limpia = raw.trimStart()
            val m = TAG_META.find(limpia) ?: continue
            if (m.range.first != 0) continue
            when (m.groupValues[1].lowercase()) {
                "ti" -> titulo = m.groupValues[2].trim().ifBlank { null }
                "ar" -> artista = m.groupValues[2].trim().ifBlank { null }
                "al" -> album = m.groupValues[2].trim().ifBlank { null }
                "length" -> duracionMs = duracionDesde(m.groupValues[2])
                "offset" -> offsetMs = m.groupValues[2].trim().toLongOrNull() ?: 0L
            }
        }

        parsearLrc(lineas, offsetMs)?.let {
            return LetraLeida(it, titulo, artista, album, duracionMs)
        }
        parsearStr(lineas)?.let {
            return LetraLeida(it, titulo, artista, album, duracionMs)
        }

        val plano = lineas.map { it.trim() }
            .filter {
                it.isNotEmpty() &&
                    TAG_META.find(it)?.range?.first != 0 &&
                    !it.startsWith("#") &&
                    !it.startsWith("//")
            }
        if (plano.isEmpty()) return null
        return LetraLeida(Letra(plano), titulo, artista, album, duracionMs)
    }

    // ---------- LRC ----------

    private fun parsearLrc(lineas: List<String>, offsetMs: Long): Letra? {
        val pares = mutableListOf<Pair<Double, String>>()
        for (raw in lineas) {
            var resto = raw.trim()
            if (resto.isEmpty()) continue
            if (resto.startsWith("#") || resto.startsWith("//")) continue
            if (TAG_META.find(resto)?.range?.first == 0) continue

            val tiempos = mutableListOf<Double>()
            while (true) {
                val m = TAG_TIEMPO.find(resto) ?: break
                if (m.range.first != 0) break
                tiempos.add(aSegundos(m.groupValues[1], m.groupValues[2], m.groupValues[3]))
                resto = resto.substring(m.range.last + 1).trimStart()
            }
            if (tiempos.isEmpty()) continue

            val limpio = TAG_PALABRA.replace(resto, "").trim()
            if (limpio.isEmpty()) continue
            for (t in tiempos) {
                val ajustado = (t - offsetMs / 1000.0).coerceAtLeast(0.0)
                pares.add(ajustado to limpio)
            }
        }
        if (pares.isEmpty()) return null
        pares.sortBy { it.first }
        return Letra(pares.map { it.second }, pares.map { it.first })
    }

    // ---------- STR / SRT ----------

    private fun parsearStr(lineas: List<String>): Letra? {
        val pares = mutableListOf<Pair<Double, String>>()
        var i = 0
        while (i < lineas.size) {
            val linea = lineas[i]

            val conRango = LINEA_SRT.find(linea)
            if (conRango != null) {
                val inicio = aSegundosSrt(
                    conRango.groupValues[1], conRango.groupValues[2],
                    conRango.groupValues[3], conRango.groupValues[4]
                )
                i++
                val texto = mutableListOf<String>()
                while (i < lineas.size && lineas[i].isNotBlank() && LINEA_SRT.find(lineas[i]) == null) {
                    val t = lineas[i].trim()
                    if (!SOLO_NUMERO.matches(t)) texto.add(t)
                    i++
                }
                val unido = texto.joinToString(" ").trim()
                if (unido.isNotEmpty()) pares.add(inicio to unido)
                continue
            }

            val conCorchete = LINEA_STR_CORCHETE.find(linea)
            if (conCorchete != null) {
                val inicio = aSegundosSrt(
                    conCorchete.groupValues[1], conCorchete.groupValues[2],
                    conCorchete.groupValues[3], conCorchete.groupValues[4]
                )
                val texto = conCorchete.groupValues[5].trim()
                if (texto.isNotEmpty()) pares.add(inicio to texto)
            }
            i++
        }
        if (pares.isEmpty()) return null
        pares.sortBy { it.first }
        return Letra(pares.map { it.second }, pares.map { it.first })
    }

    // ---------- utilidades ----------

    private fun aSegundos(min: String, seg: String, frac: String): Double {
        val m = min.toIntOrNull() ?: 0
        val s = seg.toIntOrNull() ?: 0
        val f = if (frac.isBlank()) 0.0 else ("0." + frac).toDoubleOrNull() ?: 0.0
        return m * 60.0 + s + f
    }

    private fun aSegundosSrt(h: String, min: String, seg: String, ms: String): Double {
        val horas = h.toIntOrNull() ?: 0
        val m = min.toIntOrNull() ?: 0
        val s = seg.toIntOrNull() ?: 0
        val mil = ms.padEnd(3, '0').take(3).toIntOrNull() ?: 0
        return horas * 3600.0 + m * 60.0 + s + mil / 1000.0
    }

    private fun duracionDesde(valor: String): Long? {
        val m = Regex("""(?:(\d{1,2}):)?(\d{1,2}):(\d{1,2})(?:[.,](\d{1,3}))?""")
            .find(valor.trim()) ?: return null
        val a = m.groupValues[1].toIntOrNull()
        val b = m.groupValues[2].toIntOrNull() ?: 0
        val c = m.groupValues[3].toIntOrNull() ?: 0
        val frac = m.groupValues[4]
        val mil = if (frac.isBlank()) 0 else frac.padEnd(3, '0').take(3).toIntOrNull() ?: 0
        val segundos = if (a != null) a * 3600 + b * 60 + c else b * 60 + c
        return segundos * 1000L + mil
    }

    /**
     * Muchos .lrc/.str vienen en UTF-8, pero otros usan GBK/GB18030 (chino),
     * Shift_JIS/Big5 (japonés) o Windows-1252. Probamos en ese orden y solo
     * aceptamos una decodificación estricta para no mostrar basura.
     */
    private fun decodificar(bytes: ByteArray): String {
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }

        decodificarEstricto(bytes, Charsets.UTF_8)?.let { return it }
        for (nombre in listOf("GB18030", "GBK", "Big5", "Shift_JIS", "windows-1252")) {
            val cs = runCatching { Charset.forName(nombre) }.getOrNull() ?: continue
            decodificarEstricto(bytes, cs)?.let { return it }
        }
        return String(bytes, Charsets.ISO_8859_1)
    }

    private fun decodificarEstricto(bytes: ByteArray, cs: Charset): String? = runCatching {
        cs.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    }.getOrNull()
}