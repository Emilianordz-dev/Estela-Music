package com.estela.music.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.util.LruCache
import java.io.File
import java.util.Locale

/**
 * Descubre todos los archivos de letra (.lrc / .str) del almacenamiento, los
 * lee (con caché por ruta+fecha) y los empareja con la biblioteca.
 *
 * Busca en las carpetas de las canciones y en las típicas (Música, Download,
 * Documents), sin entrar en Android/data ni en carpetas ocultas. Los archivos
 * de más de 2 MB se ignoran por seguridad.
 *
 * En Android 11+ leer archivos que no son multimedia (.lrc/.str) exige el
 * permiso "Acceso a todos los archivos"; sin él el sistema devuelve la carpeta
 * vacía al proceso real de la app. [accesoTotal] permite avisar al usuario.
 */
object LyricsScanner {

    private val cache = LruCache<String, Entrada>(200)

    private class Entrada(val mtime: Long, val leida: LetraLeida?)

    private const val MAX_PROFUNDIDAD = 7
    private const val MAX_TAMANO = 2L * 1024 * 1024
    private const val MAX_DIRS = 6000

    /** Cada cuánto se rehace el barrido completo por si hay letras en sitios
     *  nuevos. Entre medias, solo se revisan las carpetas ya conocidas. */
    private const val VENTANA_BARRIDO_MS = 24L * 60 * 60 * 1000

    /** Carpetas que no contienen letras y suelen ser enormes: no se recorren. */
    private val DIRS_IGNORADAS = setOf(
        "dcim", "pictures", "movies", "screenshots", "android",
        ".thumbnails", ".trash", "backups", "whatsapp", "telegram"
    )

    fun accesoTotal(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager() else true

    /**
     * Empareja la biblioteca con las letras: primero las automáticas, y encima
     * las que el usuario eligió a mano (que siempre tienen prioridad y no se
     * recalculan). Llena [EstelaData.letras].
     */
    fun cargarEn(context: Context, tracks: List<Track>, forzar: Boolean = false) {
        val manual = EstelaPrefs.lyrics(context)
        val automaticas = escanear(context, tracks, forzar)
        val resultado = LinkedHashMap<String, Letra>(automaticas.size + manual.size)
        resultado.putAll(automaticas)
        resultado.putAll(manual)
        EstelaData.letras.clear()
        EstelaData.letras.putAll(resultado)
    }

    /**
     * Devuelve idPista → letra (solo automáticas). Pensado para IO.
     * [forzar] = true rehace el barrido completo (botón "Volver a escanear" o
     * tras conceder el permiso); si no, aprovecha el índice guardado.
     */
    fun escanear(context: Context, tracks: List<Track>, forzar: Boolean = false): Map<String, Letra> {
        if (tracks.isEmpty()) return emptyMap()
        val archivos = descubrir(context, tracks, forzar)
        if (archivos.isEmpty()) return emptyMap()

        val leidos = ArrayList<LetraArchivo>(archivos.size)
        for (f in archivos) {
            val leida = leer(f) ?: continue
            val base = f.name.substringBeforeLast('.', f.name)
            leidos.add(
                LetraArchivo(
                    archivo = f,
                    base = base,
                    dir = f.parent ?: "",
                    carpeta = f.parentFile?.name ?: "",
                    leida = leida,
                    fechaMs = f.lastModified()
                )
            )
        }
        if (leidos.isEmpty()) return emptyMap()

        val pistas = tracks.map { t ->
            PistaClave(
                id = t.id,
                titulo = t.title,
                artista = t.artist,
                album = t.album,
                carpeta = t.folder,
                dir = t.path.substringBeforeLast('/', ""),
                archivo = t.path.substringAfterLast('/').ifBlank { t.title },
                durSeg = (t.durationMs / 1000L).toInt(),
                fechaMs = t.dateAdded
            )
        }
        val asignadas = LyricsMatcher.asignar(pistas, leidos)
        android.util.Log.i(
            "EstelaLetras",
            "Letras: archivos=${leidos.size} pistas=${pistas.size} asignadas=${asignadas.size}"
        )
        return asignadas
    }

    // -------------------------------------------------------------- lectura

    private fun leer(f: File): LetraLeida? {
        val key = f.absolutePath
        val mtime = f.lastModified()
        cache.get(key)?.let { if (it.mtime == mtime) return it.leida }
        val leida = LyricsParser.leerArchivo(f)
        cache.put(key, Entrada(mtime, leida))
        return leida
    }

    // ------------------------------------------------------------ búsqueda

    /**
     * Junta los .lrc/.str sin depender de una organización concreta:
     *  1) las carpetas donde MediaStore dice que están las canciones (rápido y
     *     funciona en cualquier móvil, tenga la música donde la tenga);
     *  2) las carpetas que YA dieron letras antes (índice guardado; rápido);
     *  3) solo cada [VENTANA_BARRIDO_MS] (o si [forzar]) un barrido completo de
     *     cada volumen (interna + SD) y de carpetas típicas, por si aparecieron
     *     letras en sitios nuevos.
     * Así, al reabrir la app no se recorre todo el almacenamiento cada vez.
     */
    private fun descubrir(context: Context, tracks: List<Track>, forzar: Boolean): List<File> {
        val (fullPrevio, dirsCacheados) = EstelaPrefs.lyricsIndex(context)
        val ahora = System.currentTimeMillis()
        val barridoCompleto = forzar || fullPrevio == 0L || (ahora - fullPrevio) > VENTANA_BARRIDO_MS

        val vistos = HashSet<String>()
        val salida = ArrayList<File>()
        val presupuesto = intArrayOf(MAX_DIRS)

        // 1) Carpetas reales de las canciones (siempre: así se cogen las letras
        //    nuevas puestas junto a la música).
        for (t in tracks) {
            val dir = t.path.substringBeforeLast('/', "")
            if (dir.isNotEmpty()) recorrer(File(dir), 0, MAX_PROFUNDIDAD, vistos, salida, presupuesto)
        }

        // 2) Carpetas conocidas del índice (barato).
        for (d in dirsCacheados) {
            if (d.isNotEmpty()) recorrer(File(d), 0, MAX_PROFUNDIDAD, vistos, salida, presupuesto)
        }

        // 3) Barrido completo de vez en cuando.
        if (barridoCompleto) {
            for (vol in volumenes(context)) {
                recorrer(vol, 0, MAX_PROFUNDIDAD, vistos, salida, presupuesto)
            }
            val base = Environment.getExternalStorageDirectory()
            for (nombre in listOf(
                "Music", "Download", "Documents", "Música", "Descargas",
                "Documentos", "Lyrics", "Letras", "LRC"
            )) {
                recorrer(File(base, nombre), 0, MAX_PROFUNDIDAD, vistos, salida, presupuesto)
            }
        }

        // Guardar el índice para las próximas aperturas.
        val dirsConLetras = salida.mapNotNull { it.parent }.distinct()
        EstelaPrefs.saveLyricsIndex(context, if (barridoCompleto) ahora else fullPrevio, dirsConLetras)
        android.util.Log.i(
            "EstelaLetras",
            "Descubrir: completo=$barridoCompleto cacheadas=${dirsCacheados.size} archivos=${salida.size}"
        )
        return salida
    }

    /** Raíces de todos los volúmenes montados (interna y SD extraíble). */
    private fun volumenes(context: Context): List<File> {
        val out = LinkedHashSet<File>()
        runCatching { out.add(Environment.getExternalStorageDirectory()) }
        runCatching {
            context.getExternalFilesDirs(null).forEach { f ->
                if (f != null) {
                    var d: File? = f
                    repeat(4) { d = d?.parentFile }
                    if (d != null) out.add(d)
                }
            }
        }
        return out.filter { it.isDirectory }
    }

    private fun recorrer(
        dir: File,
        nivel: Int,
        maxNivel: Int,
        vistos: MutableSet<String>,
        salida: MutableList<File>,
        presupuesto: IntArray
    ) {
        if (nivel > maxNivel) return
        if (!dir.isDirectory) return
        if (presupuesto[0] <= 0) return
        val nombre = dir.name
        if (nombre.startsWith('.')) return
        if (nombre.equals("Android", ignoreCase = true)) return
        if (nombre.lowercase(Locale.ROOT) in DIRS_IGNORADAS) return

        val clave = runCatching { dir.canonicalPath }.getOrElse { dir.absolutePath }
        if (!vistos.add(clave)) return
        presupuesto[0]--

        val hijos = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (h in hijos) {
            if (h.isDirectory) {
                recorrer(h, nivel + 1, maxNivel, vistos, salida, presupuesto)
            } else {
                val ext = h.extension.lowercase(Locale.ROOT)
                if ((ext == "lrc" || ext == "str") &&
                    !h.name.startsWith('.') &&
                    h.length() in 1..MAX_TAMANO
                ) {
                    salida.add(h)
                }
            }
        }
    }
}
