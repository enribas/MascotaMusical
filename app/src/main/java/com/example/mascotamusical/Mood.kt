package com.example.mascotamusical

/** Estados de ánimo de la mascota. */
enum class Mood(val label: String, val emoji: String) {
    ALEGRE("alegre", "😄"),
    TRANQUILO("tranquilo", "😌"),
    TRISTE("triste", "😢"),
    ENOJADO("enojado", "😠"),
    ENAMORADO("enamorado", "😍")
}

/** Grandes familias de géneros (para los apodos). */
enum class GenreGroup(val label: String) {
    RAP("Rap / Trap / Reggaetón"),
    ALT("Alternativo / Indie / Punk"),
    METAL("Metal"),
    ROCK("Rock"),
    LATIN("Latino / Cumbia"),
    ELECTRO("Electrónica"),
    CALM("Jazz / Chill / Clásica"),
    POP("Pop / R&B")
}

object Genres {
    /** Devuelve a qué familias pertenecen los géneros que informa Deezer. */
    fun groupsOf(genres: List<String>): Set<GenreGroup> {
        val out = mutableSetOf<GenreGroup>()
        for (raw in genres) {
            val g = raw.lowercase()
            fun has(vararg k: String) = k.any { g.contains(it) }
            when {
                has("metal") -> out.add(GenreGroup.METAL)
                has("rap", "hip hop", "hip-hop", "trap", "reggaeton") -> out.add(GenreGroup.RAP)
                has("alternative", "indie", "emo", "punk") -> out.add(GenreGroup.ALT)
                has("rock") -> out.add(GenreGroup.ROCK)
                has("latin", "cumbia", "salsa", "tango", "bachata", "merengue", "regional", "folklore") ->
                    out.add(GenreGroup.LATIN)
                has("electro", "dance", "house", "techno", "edm", "trance") -> out.add(GenreGroup.ELECTRO)
                has("jazz", "blues", "classical", "chill", "lounge", "lo-fi", "ambient", "folk", "instrumental") ->
                    out.add(GenreGroup.CALM)
                has("pop", "r&b", "soul", "disco") -> out.add(GenreGroup.POP)
            }
        }
        return out
    }
}

/** Adivina el humor de una canción a partir de su género y su BPM (ritmo). */
object MoodClassifier {
    fun classify(genres: List<String>, bpm: Int): Mood {
        val t = genres.joinToString(" ").lowercase()
        fun has(vararg k: String) = k.any { t.contains(it) }
        return when {
            has("metal", "punk", "hardcore") -> Mood.ENOJADO
            has("jazz", "chill", "lounge", "classical", "lo-fi", "ambient", "folk", "instrumental") ->
                Mood.TRANQUILO
            has("r&b", "soul", "romantic", "bolero", "ballad", "balada") -> Mood.ENAMORADO
            has("alternative", "indie", "emo", "blues") ->
                if (bpm in 1..110) Mood.TRISTE else Mood.ALEGRE
            has("rap", "hip hop", "hip-hop", "trap") ->
                if (bpm in 1..94) Mood.TRISTE else Mood.ALEGRE
            has("reggaeton", "dance", "electro", "latin", "cumbia", "salsa", "pop", "disco", "house") ->
                if (bpm in 1..82) Mood.ENAMORADO else Mood.ALEGRE
            has("rock") -> when {
                bpm >= 125 -> Mood.ENOJADO
                bpm in 1..90 -> Mood.TRISTE
                else -> Mood.ALEGRE
            }
            else -> when {
                bpm in 1..80 -> Mood.TRANQUILO
                else -> Mood.ALEGRE
            }
        }
    }
}
