package com.example.mascotamusical

import android.media.session.MediaController
import android.media.session.PlaybackState

/** Manda órdenes al reproductor (Samsung Music): pausa, siguiente y anterior. */
object PlayerControl {
    @Volatile
    var controller: MediaController? = null

    fun playPause() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }
}
