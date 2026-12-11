package com.example.mascotamusical

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Habla con la API pública de Deezer (gratis, no necesita cuenta ni clave).
 * Se usa para completar año / disco / portada / género / ritmo y para buscar artistas parecidos.
 */
object DeezerApi {

    data class TrackInfo(
        val artistId: Long,
        val artistName: String?,
        val album: String?,
        val year: String?,
        val coverUrl: String?,
        val genres: List<String>,
        val bpm: Int
    )

    data class Artist(val id: Long, val name: String, val pictureUrl: String?)

    private fun getJson(url: String): JSONObject? {
        return try {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("User-Agent", "MascotaMusical/2.0")
            try {
                if (conn.responseCode != 200) null
                else JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun search(query: String): JSONObject? {
        val enc = URLEncoder.encode(query, "UTF-8")
        return getJson("https://api.deezer.com/search?q=$enc&limit=1")
            ?.optJSONArray("data")
            ?.optJSONObject(0)
    }

    /** Busca la canción y devuelve álbum, año, portada, géneros, ritmo e id del artista. */
    fun lookupTrack(artist: String, title: String): TrackInfo? {
        val a = artist.replace("\"", " ").trim()
        val t = title.replace("\"", " ").trim()
        if (t.isEmpty()) return null

        val item = search("artist:\"$a\" track:\"$t\"")
            ?: search("$a $t")?.takeIf { sameArtist(it, a) }
            ?: return null

        val artistObj = item.optJSONObject("artist")
        val albumObj = item.optJSONObject("album")
        val albumId = albumObj?.optLong("id") ?: 0L
        val trackId = item.optLong("id")

        val albumJson = if (albumId > 0) getJson("https://api.deezer.com/album/$albumId") else null

        val year = albumJson?.optString("release_date")
            ?.take(4)
            ?.takeIf { it.length == 4 && it != "0000" && it.all(Char::isDigit) }

        val genres = mutableListOf<String>()
        val genreArr = albumJson?.optJSONObject("genres")?.optJSONArray("data")
        if (genreArr != null) {
            for (i in 0 until genreArr.length()) {
                genreArr.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() }
                    ?.let { genres.add(it) }
            }
        }

        val bpm = if (trackId > 0) {
            getJson("https://api.deezer.com/track/$trackId")?.optDouble("bpm", 0.0)?.toInt() ?: 0
        } else 0

        return TrackInfo(
            artistId = artistObj?.optLong("id") ?: 0L,
            artistName = artistObj?.optString("name")?.takeIf { it.isNotBlank() },
            album = albumObj?.optString("title")?.takeIf { it.isNotBlank() },
            year = year,
            coverUrl = albumObj?.optString("cover_big")?.takeIf { it.isNotBlank() },
            genres = genres,
            bpm = bpm
        )
    }

    private fun sameArtist(item: JSONObject, phoneArtist: String): Boolean {
        val found = item.optJSONObject("artist")?.optString("name")?.lowercase() ?: return false
        val mine = phoneArtist.lowercase()
        return found.isNotBlank() && (mine.contains(found) || found.contains(mine))
    }

    /** Artistas parecidos al artista con ese id. */
    fun relatedArtists(artistId: Long): List<Artist> {
        val arr = getJson("https://api.deezer.com/artist/$artistId/related?limit=20")
            ?.optJSONArray("data") ?: return emptyList()
        val out = mutableListOf<Artist>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optLong("id")
            val name = o.optString("name")
            if (id > 0 && name.isNotBlank()) {
                out.add(Artist(id, name, o.optString("picture_medium").takeIf { it.isNotBlank() }))
            }
        }
        return out
    }
}
