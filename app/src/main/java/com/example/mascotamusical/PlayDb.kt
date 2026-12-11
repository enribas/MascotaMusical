package com.example.mascotamusical

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Diario de lo que escuchás (se guarda solo en tu celular).
 * Cada fila es una reproducción: cuándo, qué canción, artista, géneros y humor.
 */
class PlayDb private constructor(ctx: Context) : SQLiteOpenHelper(ctx, "plays.db", null, 1) {

    data class Play(
        val ts: Long,
        val title: String,
        val artist: String,
        val genres: List<String>,
        val mood: String
    )

    data class TopSong(val title: String, val artist: String, val count: Int)

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE plays (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "ts INTEGER NOT NULL, " +
                "title TEXT NOT NULL, " +
                "artist TEXT NOT NULL, " +
                "album TEXT, " +
                "genres TEXT, " +
                "mood TEXT)"
        )
        db.execSQL("CREATE INDEX idx_plays_ts ON plays(ts)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    @Synchronized
    fun add(title: String, artist: String, album: String, genres: List<String>, mood: String) {
        val v = ContentValues().apply {
            put("ts", System.currentTimeMillis())
            put("title", title)
            put("artist", artist)
            put("album", album)
            put("genres", genres.joinToString("|"))
            put("mood", mood)
        }
        writableDatabase.insert("plays", null, v)
    }

    @Synchronized
    fun topSongs(from: Long, to: Long, limit: Int): List<TopSong> {
        val out = mutableListOf<TopSong>()
        readableDatabase.rawQuery(
            "SELECT title, artist, COUNT(*) AS c FROM plays " +
                "WHERE ts >= ? AND ts < ? " +
                "GROUP BY lower(title), lower(artist) " +
                "ORDER BY c DESC, MAX(ts) DESC LIMIT $limit",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            while (c.moveToNext()) out.add(TopSong(c.getString(0), c.getString(1), c.getInt(2)))
        }
        return out
    }

    @Synchronized
    fun topArtist(from: Long, to: Long): Pair<String, Int>? {
        readableDatabase.rawQuery(
            "SELECT artist, COUNT(*) AS c FROM plays WHERE ts >= ? AND ts < ? " +
                "GROUP BY lower(artist) ORDER BY c DESC LIMIT 1",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            if (c.moveToFirst()) return Pair(c.getString(0), c.getInt(1))
        }
        return null
    }

    @Synchronized
    fun count(from: Long, to: Long): Int {
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM plays WHERE ts >= ? AND ts < ?",
            arrayOf(from.toString(), to.toString())
        ).use { c ->
            if (c.moveToFirst()) return c.getInt(0)
        }
        return 0
    }

    @Synchronized
    fun plays(from: Long): List<Play> {
        val out = mutableListOf<Play>()
        readableDatabase.rawQuery(
            "SELECT ts, title, artist, genres, mood FROM plays WHERE ts >= ? ORDER BY ts DESC LIMIT 5000",
            arrayOf(from.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val genres = (c.getString(3) ?: "").split("|").filter { it.isNotBlank() }
                out.add(Play(c.getLong(0), c.getString(1), c.getString(2), genres, c.getString(4) ?: ""))
            }
        }
        return out
    }

    companion object {
        @Volatile
        private var instance: PlayDb? = null

        fun get(ctx: Context): PlayDb =
            instance ?: synchronized(this) {
                instance ?: PlayDb(ctx.applicationContext).also { instance = it }
            }
    }
}
