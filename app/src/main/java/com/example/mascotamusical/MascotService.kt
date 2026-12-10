package com.example.mascotamusical

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Dibuja la mascota flotante sobre todas las apps.
 * Al tocarla se abre/cierra la tarjeta con el disco girando y los datos de la canción.
 * Se puede arrastrar con el dedo.
 */
class MascotService : Service() {

    companion object {
        @Volatile
        var running = false
        const val ACTION_STOP = "com.example.mascotamusical.STOP"
        private const val CHANNEL_ID = "mascot"
        private const val NOTIF_ID = 1
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var wm: WindowManager
    private lateinit var params: WindowManager.LayoutParams
    private var root: View? = null

    private lateinit var mascot: MascotView
    private lateinit var card: View
    private lateinit var disc: DiscView
    private lateinit var tvArtist: TextView
    private lateinit var tvTitle: TextView
    private lateinit var tvAlbum: TextView
    private lateinit var tvYear: TextView

    private var restoreX: Int? = null
    private var restoreY: Int? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createChannel()
        ServiceCompat.startForeground(
            this, NOTIF_ID, buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        )

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        buildOverlay()
        running = true
        scope.launch { NowPlayingStore.song.collect { render(it) } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        scope.cancel()
        root?.let {
            try {
                wm.removeView(it)
            } catch (e: Exception) {
            }
        }
        root = null
        super.onDestroy()
    }

    // ---------- Ventana flotante ----------

    private fun buildOverlay() {
        val inflater = LayoutInflater.from(ContextThemeWrapper(this, R.style.Theme_MascotaMusical))
        val view = inflater.inflate(R.layout.overlay_mascot, null)
        root = view

        mascot = view.findViewById(R.id.mascot)
        card = view.findViewById(R.id.card)
        disc = view.findViewById(R.id.disc)
        tvArtist = view.findViewById(R.id.tvArtist)
        tvTitle = view.findViewById(R.id.tvTitle)
        tvAlbum = view.findViewById(R.id.tvAlbum)
        tvYear = view.findViewById(R.id.tvYear)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(180)
        }

        wm.addView(view, params)
        setupTouch()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTouch() {
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false

        mascot.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && (abs(dx) > slop || abs(dy) > slop)) dragging = true
                    if (dragging) {
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        restoreX = null
                        restoreY = null
                        root?.let {
                            clamp(it.width, it.height)
                            wm.updateViewLayout(it, params)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging) {
                        v.performClick()
                        toggleCard()
                    }
                    true
                }
                else -> true
            }
        }
    }

    private fun toggleCard() {
        val view = root ?: return
        if (card.visibility != View.VISIBLE) {
            restoreX = params.x
            restoreY = params.y
            card.visibility = View.VISIBLE
            val unspecified = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            view.measure(unspecified, unspecified)
            clamp(view.measuredWidth, view.measuredHeight)
        } else {
            card.visibility = View.GONE
            restoreX?.let { params.x = it }
            restoreY?.let { params.y = it }
            restoreX = null
            restoreY = null
        }
        wm.updateViewLayout(view, params)
    }

    /** Evita que la ventana se salga de la pantalla. */
    private fun clamp(w: Int, h: Int) {
        val dm = resources.displayMetrics
        val maxX = (dm.widthPixels - w).coerceAtLeast(0)
        val maxY = (dm.heightPixels - h).coerceAtLeast(0)
        params.x = params.x.coerceIn(0, maxX)
        params.y = params.y.coerceIn(0, maxY)
    }

    private fun render(song: Song?) {
        mascot.setPlaying(song?.playing == true)
        if (song == null) {
            tvArtist.text = "No hay música sonando"
            tvTitle.text = ""
            tvAlbum.text = ""
            tvYear.text = ""
            disc.cover = null
            disc.setSpinning(false)
            return
        }
        tvArtist.text = song.artist.ifBlank { "Artista desconocido" }
        tvTitle.text = song.title
        tvAlbum.text = "Disco: " + song.album.ifBlank { "—" }
        tvYear.text = "Año: " + (song.year ?: "—")
        disc.cover = song.cover
        disc.setSpinning(song.playing)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    // ---------- Notificación obligatoria de servicio en primer plano ----------

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Mascota musical", NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1,
            Intent(this, MascotService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Mascota musical activa")
            .setContentText("Tocala en la pantalla para ver qué suena")
            .setContentIntent(open)
            .addAction(0, "Cerrar mascota", stop)
            .setOngoing(true)
            .build()
    }
}
