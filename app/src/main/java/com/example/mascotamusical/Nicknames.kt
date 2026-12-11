package com.example.mascotamusical

import android.content.Context

/** Te pone un apodo gracioso según lo que escuchaste en los últimos 30 días. */
object Nicknames {

    data class Profile(
        val ready: Boolean,
        val nickname: String,
        val blurb: String,
        val breakdown: String,
        val total: Int
    )

    fun build(ctx: Context): Profile {
        val since = System.currentTimeMillis() - 30L * 24 * 3600 * 1000
        val plays = PlayDb.get(ctx).plays(since)
        val total = plays.size

        if (total < 5) {
            return Profile(
                false,
                "Todavía no te conozco",
                "Escuchá unas cuantas canciones con la mascota activada y te pongo un apodo.",
                "",
                total
            )
        }

        val groups = mutableMapOf<GenreGroup, Int>()
        var sadOrLove = 0
        for (p in plays) {
            Genres.groupsOf(p.genres).forEach { groups[it] = (groups[it] ?: 0) + 1 }
            if (p.mood == Mood.TRISTE.name || p.mood == Mood.ENAMORADO.name) sadOrLove++
        }

        fun share(g: GenreGroup) = (groups[g] ?: 0).toDouble() / total
        val sadShare = sadOrLove.toDouble() / total

        val (nick, blurb) = when {
            sadShare >= 0.45 ->
                "Migajero" to "Vivís de indirectas y canciones tristes. Mandale ese mensaje, dale."
            share(GenreGroup.RAP) >= 0.4 ->
                "Delincuente" to "Tu historial tiene antecedentes musicales. De cariño, eh."
            share(GenreGroup.ALT) >= 0.4 ->
                "Emo" to "Hay un flequillo imaginario tapándote un ojo."
            share(GenreGroup.METAL) >= 0.3 ->
                "Metalero" to "Cuernitos arriba, vecinos abajo. 🤘"
            share(GenreGroup.ROCK) >= 0.4 ->
                "Rockero" to "Remera negra hasta en pleno enero."
            share(GenreGroup.LATIN) >= 0.4 ->
                "Fiestero" to "Con vos hasta la cocina se vuelve pista de baile."
            share(GenreGroup.ELECTRO) >= 0.4 ->
                "Raver" to "Tu after empieza en los auriculares."
            share(GenreGroup.CALM) >= 0.4 ->
                "Alma vieja" to "Gusto exquisito y cero apuro. Un señor/a de otra época."
            share(GenreGroup.POP) >= 0.4 ->
                "Popero" to "Te sabés todos los estribillos, no lo niegues."
            else ->
                "Todoterreno" to "Escuchás de todo y no te casás con nadie."
        }

        val breakdown = groups.entries
            .sortedByDescending { it.value }
            .take(3)
            .joinToString(" · ") { "${it.key.label} ${it.value * 100 / total}%" }

        return Profile(true, nick, blurb, breakdown, total)
    }
}
