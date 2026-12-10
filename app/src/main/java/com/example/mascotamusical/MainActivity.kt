package com.example.mascotamusical

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.net.URLEncoder

class MainActivity : AppCompatActivity() {

    private lateinit var btnOverlay: Button
    private lateinit var btnListener: Button
    private lateinit var btnNotif: Button
    private lateinit var btnMascot: Button
    private lateinit var btnRefresh: Button
    private lateinit var tvInfo: TextView
    private lateinit var list: RecyclerView
    private lateinit var adapter: ArtistAdapter

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { updateUi() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnOverlay = findViewById(R.id.btnOverlay)
        btnListener = findViewById(R.id.btnListener)
        btnNotif = findViewById(R.id.btnNotif)
        btnMascot = findViewById(R.id.btnMascot)
        btnRefresh = findViewById(R.id.btnRefresh)
        tvInfo = findViewById(R.id.tvInfo)
        list = findViewById(R.id.list)

        adapter = ArtistAdapter(lifecycleScope) { openArtist(it) }
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        btnOverlay.setOnClickListener {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        }
        btnListener.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        btnNotif.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 33) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        btnMascot.setOnClickListener { toggleMascot() }
        btnRefresh.setOnClickListener { loadRecommendations() }
    }

    override fun onResume() {
        super.onResume()
        updateUi()
        loadRecommendations()
    }

    private fun updateUi() {
        val overlayOk = Settings.canDrawOverlays(this)
        val listenerOk = NotificationManagerCompat.getEnabledListenerPackages(this)
            .contains(packageName)
        val notifOk = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        btnOverlay.text =
            if (overlayOk) "✓ Mostrar sobre otras apps" else "1. Permitir mostrar sobre otras apps"
        btnListener.text =
            if (listenerOk) "✓ Leer qué canción suena" else "2. Permitir leer qué canción suena"
        btnNotif.text = if (notifOk) "✓ Notificaciones" else "3. Permitir notificaciones"
        btnNotif.visibility = if (Build.VERSION.SDK_INT >= 33) View.VISIBLE else View.GONE

        btnMascot.isEnabled = overlayOk && listenerOk
        btnMascot.text = if (MascotService.running) "Desactivar mascota" else "Activar mascota"
    }

    private fun toggleMascot() {
        val intent = Intent(this, MascotService::class.java)
        if (MascotService.running) {
            stopService(intent)
        } else {
            ContextCompat.startForegroundService(this, intent)
        }
        btnMascot.postDelayed({ updateUi() }, 500)
    }

    private fun loadRecommendations() {
        tvInfo.text = "Buscando artistas…"
        lifecycleScope.launch {
            val result = Recommender.build(applicationContext)
            adapter.submit(result)
            tvInfo.text = when {
                HistoryStore.all(this@MainActivity).isEmpty() ->
                    "Todavía no sé qué escuchás. Activá la mascota, poné música en Samsung Music y volvé acá."
                result.isEmpty() ->
                    "No pude cargar recomendaciones. Revisá tu conexión y tocá Actualizar."
                else -> "Basado en lo que escuchaste últimamente. Tocá uno para buscarlo en YouTube Music."
            }
        }
    }

    private fun openArtist(item: Recommendation) {
        val q = URLEncoder.encode(item.name, "UTF-8")
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/search?q=$q")))
    }
}
