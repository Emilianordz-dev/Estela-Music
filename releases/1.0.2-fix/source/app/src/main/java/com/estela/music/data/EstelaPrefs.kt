package com.estela.music.data

import android.content.Context
import com.estela.music.model.Lista
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistencia local real de la app (SharedPreferences).
 * Guarda favoritos, historial de búsqueda, reproducciones, minutos escuchados,
 * listas creadas por el usuario, carpetas desactivadas y ajustes.
 */
object EstelaPrefs {
    private const val NAME = "estela_prefs"

    private fun p(ctx: Context) = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // ---------- Favoritos ----------
    fun liked(ctx: Context): Set<String> =
        p(ctx).getStringSet("liked", emptySet())?.toSet() ?: emptySet()

    fun saveLiked(ctx: Context, ids: Set<String>) {
        p(ctx).edit().putStringSet("liked", ids).apply()
    }

    // ---------- Historial de búsqueda ----------
    fun recientes(ctx: Context): List<String> =
        p(ctx).getString("recientes", "")
            ?.split("\n")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

    fun saveRecientes(ctx: Context, list: List<String>) {
        p(ctx).edit().putString("recientes", list.joinToString("\n")).apply()
    }

    // ---------- Reproducciones por pista ----------
    fun plays(ctx: Context): MutableMap<String, Int> {
        val out = mutableMapOf<String, Int>()
        runCatching {
            val arr = JSONArray(p(ctx).getString("plays", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out[o.getString("id")] = o.getInt("n")
            }
        }
        return out
    }

    fun savePlays(ctx: Context, map: Map<String, Int>) {
        val arr = JSONArray()
        map.forEach { (id, n) ->
            if (n > 0) arr.put(JSONObject().put("id", id).put("n", n))
        }
        p(ctx).edit().putString("plays", arr.toString()).apply()
    }

    // ---------- Minutos escuchados por día (yyyy-MM-dd -> segundos) ----------
    fun daily(ctx: Context): MutableMap<String, Long> {
        val out = mutableMapOf<String, Long>()
        runCatching {
            val arr = JSONArray(p(ctx).getString("daily", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out[o.getString("d")] = o.getLong("s")
            }
        }
        return out
    }

    fun saveDaily(ctx: Context, map: Map<String, Long>) {
        val arr = JSONArray()
        map.forEach { (dia, seg) ->
            if (seg > 0L) arr.put(JSONObject().put("d", dia).put("s", seg))
        }
        p(ctx).edit().putString("daily", arr.toString()).apply()
    }

    // ---------- Listas creadas por el usuario ----------
    fun userLists(ctx: Context): List<Lista> {
        val out = mutableListOf<Lista>()
        runCatching {
            val arr = JSONArray(p(ctx).getString("lists", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tracks = mutableListOf<String>()
                val ta = o.optJSONArray("tracks") ?: JSONArray()
                for (j in 0 until ta.length()) tracks.add(ta.getString(j))
                out.add(
                    Lista(
                        o.getString("id"),
                        o.getString("title"),
                        o.optString("desc", ""),
                        o.optString("tint", "#7a4d9c"),
                        tracks
                    )
                )
            }
        }
        return out
    }

    fun saveUserLists(ctx: Context, listas: List<Lista>) {
        val arr = JSONArray()
        listas.forEach { l ->
            val o = JSONObject()
                .put("id", l.id)
                .put("title", l.titulo)
                .put("desc", l.desc)
                .put("tint", l.tinte)
            val ta = JSONArray()
            l.pistas.forEach { ta.put(it) }
            o.put("tracks", ta)
            arr.put(o)
        }
        p(ctx).edit().putString("lists", arr.toString()).apply()
    }

    // ---------- Carpetas desactivadas ----------
    fun disabledFolders(ctx: Context): Set<String> =
        p(ctx).getStringSet("folders_off", emptySet())?.toSet() ?: emptySet()

    fun saveDisabledFolders(ctx: Context, ids: Set<String>) {
        p(ctx).edit().putStringSet("folders_off", ids).apply()
    }

    // ---------- Títulos editados por el usuario ----------
    fun titleOverrides(ctx: Context): Map<String, String> {
        val out = mutableMapOf<String, String>()
        runCatching {
            val o = JSONObject(p(ctx).getString("titles", "{}") ?: "{}")
            o.keys().forEach { k -> out[k] = o.getString(k) }
        }
        return out
    }

    fun saveTitleOverride(ctx: Context, id: String, titulo: String) {
        runCatching {
            val o = JSONObject(p(ctx).getString("titles", "{}") ?: "{}")
            o.put(id, titulo)
            p(ctx).edit().putString("titles", o.toString()).apply()
        }
    }

    // ---------- Cambios de título, artista y álbum ----------
    //
    // Formato nuevo: { id: { "t": "título", "a": "artista", "l": "álbum" } }.
    // Se mantiene la lectura de "titles" para no perder cambios de versiones
    // anteriores.
    fun metaOverrides(ctx: Context): Map<String, MetaOverride> {
        val out = mutableMapOf<String, MetaOverride>()
        titleOverrides(ctx).forEach { (id, titulo) ->
            out[id] = MetaOverride(titulo = titulo)
        }
        runCatching {
            val o = JSONObject(p(ctx).getString("meta", "{}") ?: "{}")
            o.keys().forEach { id ->
                val v = o.optJSONObject(id) ?: return@forEach
                val actual = out[id] ?: MetaOverride()
                out[id] = actual.copy(
                    titulo = if (v.has("t")) v.optString("t").takeIf { it.isNotBlank() } else actual.titulo,
                    artista = if (v.has("a")) v.optString("a").takeIf { it.isNotBlank() } else actual.artista,
                    album = if (v.has("l")) v.optString("l").takeIf { it.isNotBlank() } else actual.album
                )
            }
        }
        return out
    }

    fun saveMetaOverride(ctx: Context, id: String, cambio: MetaOverride) {
        runCatching {
            val o = JSONObject(p(ctx).getString("meta", "{}") ?: "{}")
            val v = JSONObject()
            cambio.titulo?.trim()?.takeIf { it.isNotBlank() }?.let { v.put("t", it) }
            cambio.artista?.trim()?.takeIf { it.isNotBlank() }?.let { v.put("a", it) }
            cambio.album?.trim()?.takeIf { it.isNotBlank() }?.let { v.put("l", it) }
            if (v.length() == 0) o.remove(id) else o.put(id, v)
            p(ctx).edit().putString("meta", o.toString()).apply()
            // Elimina el título del formato antiguo para no duplicar.
            val viejos = JSONObject(p(ctx).getString("titles", "{}") ?: "{}")
            if (viejos.has(id)) {
                viejos.remove(id)
                p(ctx).edit().putString("titles", viejos.toString()).apply()
            }
        }
    }

    fun removeMetaOverride(ctx: Context, id: String) {
        runCatching {
            val o = JSONObject(p(ctx).getString("meta", "{}") ?: "{}")
            o.remove(id)
            p(ctx).edit().putString("meta", o.toString()).apply()
            val viejos = JSONObject(p(ctx).getString("titles", "{}") ?: "{}")
            viejos.remove(id)
            p(ctx).edit().putString("titles", viejos.toString()).apply()
        }
    }

    fun pruneMetaOverrides(ctx: Context, ids: Set<String>) {
        runCatching {
            val o = JSONObject(p(ctx).getString("meta", "{}") ?: "{}")
            o.keys().asSequence().toList().forEach { id -> if (id !in ids) o.remove(id) }
            p(ctx).edit().putString("meta", o.toString()).apply()
            val viejos = JSONObject(p(ctx).getString("titles", "{}") ?: "{}")
            viejos.keys().asSequence().toList().forEach { id -> if (id !in ids) viejos.remove(id) }
            p(ctx).edit().putString("titles", viejos.toString()).apply()
        }
    }

    // ---------- Letras elegidas por el usuario (.lrc / .str / .txt) ----------
    //
    // Formato antiguo: { id: ["verso", ...] }
    // Formato nuevo : { id: { "l": ["verso", ...], "t": [seg, ...] } }
    // Se leen ambos para no perder letras guardadas con una versión anterior.
    fun lyrics(ctx: Context): Map<String, Letra> {
        val out = mutableMapOf<String, Letra>()
        runCatching {
            val o = JSONObject(p(ctx).getString("lyrics", "{}") ?: "{}")
            o.keys().forEach { k ->
                when (val v = o.opt(k)) {
                    is JSONArray -> {
                        val lineas = mutableListOf<String>()
                        for (i in 0 until v.length()) lineas.add(v.getString(i))
                        if (lineas.isNotEmpty()) out[k] = Letra(lineas)
                    }
                    is JSONObject -> {
                        val arr = v.optJSONArray("l") ?: JSONArray()
                        val lineas = mutableListOf<String>()
                        for (i in 0 until arr.length()) lineas.add(arr.getString(i))
                        if (lineas.isEmpty()) return@forEach
                        val tArr = v.optJSONArray("t")
                        val tiempos = if (tArr != null && tArr.length() == lineas.size) {
                            (0 until tArr.length()).map { tArr.getDouble(it) }
                        } else null
                        out[k] = Letra(lineas, tiempos)
                    }
                    else -> Unit
                }
            }
        }
        return out
    }

    fun saveLyrics(ctx: Context, id: String, letra: Letra) {
        runCatching {
            val o = JSONObject(p(ctx).getString("lyrics", "{}") ?: "{}")
            if (letra.vacia) {
                o.remove(id)
            } else {
                val obj = JSONObject()
                val l = JSONArray()
                letra.lineas.forEach { l.put(it) }
                obj.put("l", l)
                letra.tiempos?.let { t ->
                    val ta = JSONArray()
                    t.forEach { ta.put(it) }
                    obj.put("t", ta)
                }
                o.put(id, obj)
            }
            p(ctx).edit().putString("lyrics", o.toString()).apply()
        }
    }

    // ---------- Índice de carpetas de letras (para no re-escanear todo) ----------
    //
    // Guarda cuándo se hizo el último barrido completo y qué carpetas dieron
    // archivos .lrc/.str. Al reabrir la app se revisan solo esas carpetas (y las
    // de las canciones), y cada X horas se vuelve a barrer todo por si aparecen
    // letras en sitios nuevos.
    fun lyricsIndex(ctx: Context): Pair<Long, List<String>> {
        runCatching {
            val o = JSONObject(p(ctx).getString("lyrics_index", "{}") ?: "{}")
            val full = o.optLong("full", 0L)
            val arr = o.optJSONArray("dirs") ?: JSONArray()
            val dirs = (0 until arr.length()).mapNotNull { arr.optString(it, null) }
            return full to dirs
        }
        return 0L to emptyList()
    }

    fun saveLyricsIndex(ctx: Context, full: Long, dirs: List<String>) {
        runCatching {
            val o = JSONObject()
            o.put("full", full)
            val arr = JSONArray()
            dirs.forEach { arr.put(it) }
            o.put("dirs", arr)
            p(ctx).edit().putString("lyrics_index", o.toString()).apply()
        }
    }

    // ---------- Ajustes simples ----------
    fun bool(ctx: Context, key: String, def: Boolean): Boolean = p(ctx).getBoolean(key, def)
    fun setBool(ctx: Context, key: String, v: Boolean) = p(ctx).edit().putBoolean(key, v).apply()

    fun float(ctx: Context, key: String, def: Float): Float = p(ctx).getFloat(key, def)
    fun setFloat(ctx: Context, key: String, v: Float) = p(ctx).edit().putFloat(key, v).apply()

    fun str(ctx: Context, key: String, def: String): String = p(ctx).getString(key, def) ?: def
    fun setStr(ctx: Context, key: String, v: String) = p(ctx).edit().putString(key, v).apply()
}