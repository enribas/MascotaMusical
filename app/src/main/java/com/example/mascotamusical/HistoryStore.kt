package com.example.mascotamusical

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Recuerda los últimos artistas que escuchaste (el más reciente primero). */
object HistoryStore {

    data class Entry(val name: String, val id: Long)

    private const val PREFS = "history"
    private const val KEY = "artists"
    private const val MAX = 40

    @Synchronized
    fun all(ctx: Context): List<Entry> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Entry(o.getString("name"), o.getLong("id"))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun add(ctx: Context, name: String, id: Long) {
        if (id <= 0 || name.isBlank()) return
        val list = all(ctx).filterNot { it.name.equals(name, ignoreCase = true) }.toMutableList()
        list.add(0, Entry(name, id))
        val arr = JSONArray()
        list.take(MAX).forEach {
            arr.put(JSONObject().put("name", it.name).put("id", it.id))
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }
}
