package com.example.mascotamusical

import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** La canción que está sonando ahora. */
data class Song(
    val title: String,
    val artist: String,
    val album: String,
    val year: String?,
    val cover: Bitmap?,
    val playing: Boolean,
    val genres: List<String> = emptyList(),
    val bpm: Int = 0
) {
    val mood: Mood get() = MoodClassifier.classify(genres, bpm)
}

/** Guarda la canción actual para que la mascota la pueda mostrar. */
object NowPlayingStore {
    private val _song = MutableStateFlow<Song?>(null)
    val song: StateFlow<Song?> = _song

    fun set(song: Song?) {
        _song.value = song
    }

    fun current(): Song? = _song.value
}
