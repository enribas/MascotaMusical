package com.example.mascotamusical

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class Recommendation(
    val id: Long,
    val name: String,
    val pictureUrl: String?,
    val reason: String
)

/** Arma la lista de artistas que te podrían gustar según lo que escuchaste. */
object Recommender {

    private class Scored(
        val artist: DeezerApi.Artist,
        var score: Double,
        var best: Double,
        var reason: String
    )

    suspend fun build(ctx: Context): List<Recommendation> = withContext(Dispatchers.IO) {
        val history = HistoryStore.all(ctx)
        if (history.isEmpty()) return@withContext emptyList()

        val known = history.map { it.name.lowercase() }.toSet()
        val sources = history.take(8)

        val results = coroutineScope {
            sources.map { src -> async { DeezerApi.relatedArtists(src.id) } }.awaitAll()
        }

        val scored = LinkedHashMap<Long, Scored>()
        sources.forEachIndexed { i, src ->
            val weight = 1.0 - i * 0.09 // lo más reciente pesa más
            results[i].forEachIndexed { rank, artist ->
                if (artist.name.lowercase() in known) return@forEachIndexed
                val points = weight * (1.0 - rank * 0.03).coerceAtLeast(0.3)
                val s = scored.getOrPut(artist.id) { Scored(artist, 0.0, 0.0, src.name) }
                s.score += points
                if (points > s.best) {
                    s.best = points
                    s.reason = src.name
                }
            }
        }

        scored.values
            .sortedByDescending { it.score }
            .take(30)
            .map { Recommendation(it.artist.id, it.artist.name, it.artist.pictureUrl, it.reason) }
    }
}
