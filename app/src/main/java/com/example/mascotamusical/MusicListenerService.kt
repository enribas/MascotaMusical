package com.example.mascotamusical

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Este servicio es el "oído" de la app: Android le permite ver qué reproductor
 * está sonando (Samsung Music, etc.) y qué canción es. Para que funcione hay que
 * darle el permiso "Acceso a notificaciones" desde la app.
 */
class MusicListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var sessionManager: MediaSessionManager? = null
    private var controllers: List<MediaController> = emptyList()
    private var enrichJob: Job? = null
    private var logJob: Job? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onSessionDestroyed() = refresh()
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { list ->
            setControllers(list ?: emptyList())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        sessionManager = manager
        val me = ComponentName(this, MusicListenerService::class.java)
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, me)
            setControllers(manager.getActiveSessions(me))
        } catch (e: SecurityException) {
            // Falta el permiso de acceso a notificaciones
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        cleanup()
    }

    override fun onDestroy() {
        cleanup()
        scope.cancel()
        super.onDestroy()
    }

    private fun cleanup() {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = emptyList()
        PlayerControl.controller = null
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        sessionManager = null
    }

    private fun setControllers(list: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = list
        controllers.forEach { it.registerCallback(callback) }
        refresh()
    }

    private fun refresh() {
        val controller = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.metadata != null }
        PlayerControl.controller = controller

        val md = controller?.metadata
        if (controller == null || md == null) {
            NowPlayingStore.set(null)
            return
        }

        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: ""
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: ""
        val album = md.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val phoneYear = md.getLong(MediaMetadata.METADATA_KEY_YEAR).takeIf { it > 0 }?.toString()
        val cover = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING

        if (title.isBlank() && artist.isBlank()) {
            NowPlayingStore.set(null)
            return
        }

        val previous = NowPlayingStore.current()
        val sameTrack = previous != null && previous.title == title && previous.artist == artist

        if (sameTrack && previous != null) {
            // Misma canción: solo actualizamos si está sonando o en pausa
            NowPlayingStore.set(
                previous.copy(
                    album = album.ifBlank { previous.album },
                    year = phoneYear ?: previous.year,
                    cover = cover ?: previous.cover,
                    playing = playing
                )
            )
            return
        }

        // Canción nueva: mostramos lo que da el celular y completamos con Deezer
        NowPlayingStore.set(Song(title, artist, album, phoneYear, cover, playing))
        enrich(title, artist)
        scheduleLog(title, artist)
    }

    private fun enrich(title: String, artist: String) {
        enrichJob?.cancel()
        enrichJob = scope.launch {
            val info = withContext(Dispatchers.IO) { DeezerApi.lookupTrack(artist, title) }
                ?: return@launch

            if (info.artistId > 0) {
                HistoryStore.add(applicationContext, info.artistName ?: artist, info.artistId)
            }

            var cover = NowPlayingStore.current()?.cover
            if (cover == null && info.coverUrl != null) {
                cover = withContext(Dispatchers.IO) { ImageLoader.download(info.coverUrl) }
            }

            val current = NowPlayingStore.current() ?: return@launch
            if (current.title != title || current.artist != artist) return@launch

            NowPlayingStore.set(
                current.copy(
                    album = current.album.ifBlank { info.album ?: "" },
                    year = current.year ?: info.year,
                    cover = cover ?: current.cover,
                    genres = info.genres,
                    bpm = info.bpm
                )
            )
        }
    }

    /** Si la canción sigue sonando a los 30 segundos, la anotamos en el diario de reproducciones. */
    private fun scheduleLog(title: String, artist: String) {
        logJob?.cancel()
        logJob = scope.launch {
            delay(30_000)
            val cur = NowPlayingStore.current() ?: return@launch
            if (cur.title == title && cur.artist == artist && cur.playing) {
                withContext(Dispatchers.IO) {
                    PlayDb.get(applicationContext)
                        .add(cur.title, cur.artist, cur.album, cur.genres, cur.mood.name)
                }
            }
        }
    }
}
