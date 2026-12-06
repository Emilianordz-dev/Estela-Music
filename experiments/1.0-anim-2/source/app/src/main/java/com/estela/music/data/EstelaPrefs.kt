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
            val o = JSONObject(p(ctx).getString("titles", "{}"))
            o.keys().forEach { k -> out[k] = o.getString(k) }
        }
        return out
    }

    fun saveTitleOverride(ctx: Context, id: String, titulo: String) {
        runCatching {
            val o = JSONObject(p(ctx).getString("titles", "{}"))
            o.put(id, titulo)
            p(ctx).edit().putString("titles", o.toString()).apply()
        }
    }

    // ---------- Letras elegidas por el usuario (.lrc / .txt) ----------
    fun lyrics(ctx: Context): Map<String, List<String>> {
        val out = mutableMapOf<String, List<String>>()
        runCatching {
            val o = JSONObject(p(ctx).getString("lyrics", "{}"))
            o.keys().forEach { k ->
                val arr = o.optJSONArray(k) ?: JSONArray()
                val lineas = mutableListOf<String>()
                for (i in 0 until arr.length()) lineas.add(arr.getString(i))
                if (lineas.isNotEmpty()) out[k] = lineas
            }
        }
        return out
    }

    fun saveLyrics(ctx: Context, id: String, lineas: List<String>) {
        runCatching {
            val o = JSONObject(p(ctx).getString("lyrics", "{}"))
            if (lineas.isEmpty()) {
                o.remove(id)
            } else {
                val arr = JSONArray()
                lineas.forEach { arr.put(it) }
                o.put(id, arr)
            }
            p(ctx).edit().putString("lyrics", o.toString()).apply()
        }
    }

    // ---------- Ajustes simples ----------
    fun bool(ctx: Context, key: String, def: Boolean): Boolean = p(ctx).getBoolean(key, def)
    fun setBool(ctx: Context, key: String, v: Boolean) = p(ctx).edit().putBoolean(key, v).apply()

    fun int(ctx: Context, key: String, def: Int): Int = p(ctx).getInt(key, def)
    fun setInt(ctx: Context, key: String, v: Int) = p(ctx).edit().putInt(key, v).apply()

    fun float(ctx: Context, key: String, def: Float): Float = p(ctx).getFloat(key, def)
    fun setFloat(ctx: Context, key: String, v: Float) = p(ctx).edit().putFloat(key, v).apply()

    fun str(ctx: Context, key: String, def: String): String = p(ctx).getString(key, def) ?: def
    fun setStr(ctx: Context, key: String, v: String) = p(ctx).edit().putString(key, v).apply()
}