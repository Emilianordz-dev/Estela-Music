package com.estela.music.data

import java.io.File
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Un archivo de letra ya leído en disco, listo para emparejar. Guarda además
 * los metadatos (título/artista/álbum/duración) y la fecha del archivo, que se
 * usan como pistas secundarias cuando el nombre no basta.
 */
data class LetraArchivo(
    val archivo: File,
    val base: String,
    val dir: String,
    val carpeta: String,
    val leida: LetraLeida,
    val fechaMs: Long
) {
    val titulo: String? get() = leida.titulo
    val artista: String? get() = leida.artista
    val album: String? get() = leida.album
    val duracionMs: Long? get() = leida.duracionMs
}

/** Datos mínimos de una pista para emparejar, sin depender de la UI. */
data class PistaClave(
    val id: String,
    val titulo: String,
    val artista: String,
    val album: String,
    val carpeta: String,
    val dir: String,
    val archivo: String,
    val durSeg: Int,
    val fechaMs: Long
)

/**
 * Emparejador de letras estilo reproductor maduro (Poweramp/MusicBee/Plex):
 *
 *  1) misma carpeta + mismo nombre base  → señal fortísima y sin riesgo;
 *  2) nombre normalizado difuso (acentos, mayúsculas, "feat.", numeración,
 *     "(Official Video)", separadores...) con Levenshtein + Jaro-Winkler +
 *     contención de tokens;
 *  3) metadatos del archivo [ti:]/[ar:]/[al:] contra la pista;
 *  4) duración ([length:] o última marca) comparada con ±2 s;
 *  5) cercanía de carpeta;
 *  6) proximidad de fecha (última modificación del archivo vs. alta de la pista).
 *
 * La asignación final es 1:1 por confianza: cada letra cae en una sola canción
 * y cada canción recibe una sola letra, de mayor a menor puntuación, de modo
 * que un mismo archivo nunca se reparte entre varias canciones.
 */
object LyricsMatcher {

    private val DIACRITICOS = Regex("\\p{Mn}+")
    private val NO_ALFANUM = Regex("[^\\p{L}\\p{N}]+")
    private val NUMERO_INICIAL = Regex("^\\s*\\d{1,3}\\s*[-._)]\\s*")
    private val CORCHETES = Regex("[\\[(]([^\\])]*)[\\])]")

    /** Palabras decorativas que no aportan al título real. */
    private val RUIDO: Set<String> = setOf(
        "official", "oficial", "lyric", "lyrics", "letra", "letras", "lrc",
        "audio", "video", "vid", "music", "musica", "visualizer", "visualiser",
        "mv", "hd", "4k", "hq", "uhd", "remaster", "remastered", "remasterizado",
        "master", "masterizado", "full", "completo", "complete", "version",
        "sped", "slowed", "reverb", "nightcore", "instrumental", "karaoke",
        "cover", "live", "vivo", "acoustic", "acustico", "unplugged",
        "extended", "edit", "feat", "ft", "featuring", "prod", "produced",
        "remix", "bootleg", "demo", "take", "session", "radio"
    )

    // ---------------------------------------------------------------- API

    // Cachés por barrido: los mismos nombres se comparan miles de veces.
    private val cacheVariantes = HashMap<String, List<String>>()
    private val cacheSimilitud = HashMap<Pair<String, String>, Double>()

    private fun variantesC(entrada: String): List<String> =
        synchronized(cacheVariantes) { cacheVariantes.getOrPut(entrada) { variantes(entrada) } }

    private fun similitudC(x: String, y: String): Double {
        if (x == y) return 1.0
        val clave = if (x <= y) x to y else y to x
        synchronized(cacheSimilitud) {
            cacheSimilitud[clave]?.let { return it }
            val s = similitud(x, y)
            cacheSimilitud[clave] = s
            return s
        }
    }

    /** Empareja todas las pistas con los archivos y devuelve idPista → letra. */
    fun asignar(pistas: List<PistaClave>, archivos: List<LetraArchivo>): Map<String, Letra> {
        if (pistas.isEmpty() || archivos.isEmpty()) return emptyMap()
        synchronized(cacheVariantes) { cacheVariantes.clear() }
        synchronized(cacheSimilitud) { cacheSimilitud.clear() }

        data class Cand(
            val iP: Int,
            val iA: Int,
            val total: Double,
            val nombre: Double
        )

        val candidatos = ArrayList<Cand>()
        for ((iA, a) in archivos.withIndex()) {
            for ((iP, p) in pistas.withIndex()) {
                val n = notas(p, a)
                if (n.total >= UMBRAL_MINIMO && esCandidato(n)) {
                    candidatos.add(Cand(iP, iA, n.total, n.nombre))
                }
            }
        }
        if (candidatos.isEmpty()) return emptyMap()

        candidatos.sortWith(
            compareByDescending<Cand> { it.total }.thenByDescending { it.nombre }
        )

        val pistaOcupada = HashSet<Int>()
        val archivoOcupado = HashSet<Int>()
        val salida = LinkedHashMap<String, Letra>()
        for (c in candidatos) {
            if (c.iP in pistaOcupada || c.iA in archivoOcupado) continue
            pistaOcupada.add(c.iP)
            archivoOcupado.add(c.iA)
            salida[pistas[c.iP].id] = archivos[c.iA].leida.letra
        }
        return salida
    }

    // ------------------------------------------------------- normalización

    /** Nombre visible sin extensión cuando esta parece un formato de audio/letra. */
    fun sinExtension(entrada: String): String {
        val punto = entrada.lastIndexOf('.')
        if (punto > 0 && entrada.length - punto in 2..6) {
            val ext = entrada.substring(punto + 1)
            if (ext.all { it.isLetterOrDigit() }) return entrada.substring(0, punto)
        }
        return entrada
    }

    /**
     * Normaliza un nombre para comparar: sin acentos, minúsculas, sin numeración
     * inicial de pista, sin puntuación y sin palabras decorativas. Si
     * [quitarCorchetes] es true elimina también todo lo que vaya entre () o [].
     */
    fun normalizar(entrada: String, quitarCorchetes: Boolean): String {
        var s = Normalizer.normalize(entrada, Normalizer.Form.NFD)
            .replace(DIACRITICOS, "")
            .lowercase(Locale.ROOT)
        s = s.replace(NUMERO_INICIAL, " ")
        s = s.replace(CORCHETES) { m ->
            val dentro = m.groupValues[1]
            if (quitarCorchetes || contieneRuido(dentro)) " " else dentro
        }
        s = s.replace(NO_ALFANUM, " ").trim()
        if (s.isEmpty()) return ""
        val tokens = s.split(' ').filter { it.isNotBlank() }
        val limpios = tokens.filter { it !in RUIDO }
        return (if (limpios.isEmpty()) tokens else limpios).joinToString(" ")
    }

    private fun contieneRuido(bloque: String): Boolean {
        val limpio = Normalizer.normalize(bloque, Normalizer.Form.NFD)
            .replace(DIACRITICOS, "")
            .lowercase(Locale.ROOT)
            .replace(NO_ALFANUM, " ")
            .trim()
        if (limpio.isEmpty()) return true
        return limpio.split(' ').any { it in RUIDO }
    }

    private fun variantes(entrada: String): List<String> {
        val cruda = sinExtension(entrada)
        val completa = normalizar(cruda, quitarCorchetes = false)
        val nucleo = normalizar(cruda, quitarCorchetes = true)
        val out = LinkedHashSet<String>()
        if (completa.isNotEmpty()) out.add(completa)
        if (nucleo.isNotEmpty()) out.add(nucleo)
        if (out.isEmpty()) out.add("")
        return out.toList()
    }

    // --------------------------------------------------------- similitudes

    /** Similitud 0..1 entre dos nombres (ya sin extensión, con o sin ruta). */
    fun similitudNombre(a: String, b: String): Double {
        val va = variantesC(a)
        val vb = variantesC(b)
        var mejor = 0.0
        for (x in va) {
            for (y in vb) {
                val s = similitudC(x, y)
                if (s > mejor) mejor = s
                if (mejor >= 1.0) return 1.0
            }
        }
        return mejor
    }

    private fun similitud(x: String, y: String): Double {
        if (x.isEmpty() && y.isEmpty()) return 1.0
        if (x.isEmpty() || y.isEmpty()) return 0.0
        if (x == y) return 1.0
        val lev = levenshteinRatio(x, y)
        val jw = jaroWinkler(x, y)
        val cont = contencion(x, y)
        val jac = jaccard(x, y)
        return maxOf(lev, jw, cont * 0.97, jac)
    }

    private fun levenshteinRatio(a: String, b: String): Double {
        if (a == b) return 1.0
        val dist = levenshtein(a, b)
        val mayor = max(a.length, b.length)
        return if (mayor == 0) 1.0 else 1.0 - dist.toDouble() / mayor
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in 1..a.length) {
            cur[0] = i
            val ca = a[i - 1]
            for (j in 1..b.length) {
                val coste = if (ca == b[j - 1]) 0 else 1
                cur[j] = minOf(
                    cur[j - 1] + 1,
                    prev[j] + 1,
                    prev[j - 1] + coste
                )
            }
            val tmp = prev
            prev = cur
            cur = tmp
        }
        return prev[b.length]
    }

    private fun jaroWinkler(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val jaro = jaro(a, b)
        if (jaro < 0.7) return jaro
        var prefijo = 0
        val tope = minOf(4, a.length, b.length)
        while (prefijo < tope && a[prefijo] == b[prefijo]) prefijo++
        return jaro + prefijo * 0.1 * (1.0 - jaro)
    }

    private fun jaro(a: String, b: String): Double {
        val rango = max(a.length, b.length) / 2 - 1
        val ventana = if (rango < 0) 0 else rango
        val aMatch = BooleanArray(a.length)
        val bMatch = BooleanArray(b.length)
        var coincidencias = 0
        for (i in a.indices) {
            val desde = max(0, i - ventana)
            val hasta = min(i + ventana + 1, b.length)
            for (j in desde until hasta) {
                if (bMatch[j] || a[i] != b[j]) continue
                aMatch[i] = true
                bMatch[j] = true
                coincidencias++
                break
            }
        }
        if (coincidencias == 0) return 0.0
        var transposiciones = 0
        var k = 0
        for (i in a.indices) {
            if (!aMatch[i]) continue
            while (!bMatch[k]) k++
            if (a[i] != b[k]) transposiciones++
            k++
        }
        val m = coincidencias.toDouble()
        return (m / a.length + m / b.length + (m - transposiciones / 2.0) / m) / 3.0
    }

    private fun tokens(s: String): Set<String> =
        if (s.isEmpty()) emptySet() else s.split(' ').filter { it.isNotBlank() }.toSet()

    private fun contencion(a: String, b: String): Double {
        val ta = tokens(a)
        val tb = tokens(b)
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        val inter = ta.count { it in tb }
        val menor = min(ta.size, tb.size)
        return if (menor == 0) 0.0 else inter.toDouble() / menor
    }

    private fun jaccard(a: String, b: String): Double {
        val ta = tokens(a)
        val tb = tokens(b)
        if (ta.isEmpty() && tb.isEmpty()) return 1.0
        val union = (ta + tb).size
        if (union == 0) return 1.0
        val inter = ta.count { it in tb }
        return inter.toDouble() / union
    }

    // ------------------------------------------------------------ puntuación

    private class Notas(
        val nombre: Double,
        val tituloMeta: Double,
        val meta: Double,
        val dur: Double,
        val carpeta: Double,
        val fecha: Double
    ) {
        val total: Double
            get() = 0.55 * nombre + 0.12 * meta + 0.12 * dur + 0.09 * carpeta + 0.12 * fecha
    }

    private const val NEUTRO = 0.5
    private const val UMBRAL_MINIMO = 0.55

    private fun notas(p: PistaClave, a: LetraArchivo): Notas {
        val nombre = maxOf(
            similitudNombre(a.base, p.archivo),
            similitudNombre(a.base, p.titulo)
        )

        // Título declarado en el propio archivo ([ti:]), la señal de etiqueta.
        val tituloMeta = a.titulo?.let { similitudNombre(it, p.titulo) } ?: 0.0

        // Metadatos del archivo (si los trae).
        var sumaMeta = 0.0
        var pesoMeta = 0.0
        a.titulo?.let { sumaMeta += similitudNombre(it, p.titulo); pesoMeta += 1.0 }
        a.artista?.let { sumaMeta += similitudNombre(it, p.artista) * 0.6; pesoMeta += 0.6 }
        a.album?.let { sumaMeta += similitudNombre(it, p.album) * 0.4; pesoMeta += 0.4 }
        val meta = if (pesoMeta > 0) sumaMeta / pesoMeta else NEUTRO

        // Duración: ±2 s = acierto pleno, decreciendo hasta 12 s.
        val durMs = a.duracionMs
        val dur = if (durMs != null && durMs > 0 && p.durSeg > 0) {
            val d = abs(durMs / 1000.0 - p.durSeg)
            when {
                d <= 2.0 -> 1.0
                d >= 12.0 -> 0.0
                else -> 1.0 - (d - 2.0) / 10.0
            }
        } else NEUTRO

        // Carpeta: misma ruta exacta, o al menos mismo nombre de carpeta.
        val carpeta = when {
            p.dir.isNotEmpty() && p.dir.equals(a.dir, ignoreCase = true) -> 1.0
            p.carpeta.isNotEmpty() && p.carpeta.equals(a.carpeta, ignoreCase = true) -> 0.8
            else -> 0.3
        }

        // Fecha: cercanía entre alta de la pista y modificación del archivo.
        val fecha = if (p.fechaMs > 0 && a.fechaMs > 0) {
            val dias = abs(a.fechaMs - p.fechaMs) / 86_400_000.0
            when {
                dias <= 0.5 -> 1.0
                dias >= 30.0 -> 0.0
                else -> 1.0 - dias / 30.0
            }
        } else NEUTRO

        return Notas(nombre, tituloMeta, meta, dur, carpeta, fecha)
    }

    /**
     * ¿Hay señales suficientes para asignar sin equivocarse? Combina nombre
     * fuerte, carpeta, duración, metadatos y fecha, siguiendo la lógica de los
     * reproductores: el nombre exacto en la misma carpeta es seguro; un nombre
     * difuso necesita apoyo (duración/carpeta/metadatos/fecha).
     */
    private fun esCandidato(n: Notas): Boolean {
        val nombreFuerte = n.nombre >= 0.82
        val nombreOk = n.nombre >= 0.62
        val carpetaOk = n.carpeta >= 0.79
        val durOk = n.dur >= 0.8
        val metaOk = n.meta >= 0.75
        val tituloOk = n.tituloMeta >= 0.9
        val fechaOk = n.fecha >= 0.85
        return when {
            n.nombre >= 0.97 -> true
            nombreFuerte && (carpetaOk || durOk || metaOk) -> true
            nombreOk && durOk -> true
            nombreOk && metaOk && n.dur >= 0.5 -> true
            carpetaOk && fechaOk && n.nombre >= 0.45 -> true
            tituloOk && durOk -> true
            durOk && metaOk && n.nombre >= 0.35 -> true
            else -> false
        }
    }
}
