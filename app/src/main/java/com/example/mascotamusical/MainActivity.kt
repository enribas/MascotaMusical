package com.example.mascotamusical

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    // Navegación
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var sectionHome: View
    private lateinit var sectionForYou: View
    private lateinit var sectionRecap: View
    private lateinit var sectionMascot: View
    private var currentSection = R.id.nav_home

    // Inicio
    private lateinit var btnOverlay: Button
    private lateinit var btnListener: Button
    private lateinit var btnNotif: Button
    private lateinit var btnMascot: Button

    // Para vos
    private lateinit var tvNickname: TextView
    private lateinit var tvBlurb: TextView
    private lateinit var tvBreakdown: TextView
    private lateinit var tvPlays: TextView
    private lateinit var tvInfo: TextView
    private lateinit var btnRefresh: Button
    private lateinit var list: RecyclerView
    private lateinit var adapter: ArtistAdapter

    // Resumen
    private lateinit var chipsRecap: ChipGroup
    private lateinit var tvRecapTitle: TextView
    private lateinit var tvRecapArtist: TextView
    private lateinit var tvRecapEmpty: TextView
    private lateinit var recapList: RecyclerView
    private val topAdapter = TopAdapter()
    private var recapKind = Recaps.Kind.THIS_WEEK

    // Mascota
    private lateinit var preview: MascotView
    private lateinit var tvPreviewMood: TextView
    private lateinit var etName: EditText
    private lateinit var swatches: LinearLayout
    private lateinit var chipsAccessory: ChipGroup
    private lateinit var chipsSize: ChipGroup
    private var previewMoodIndex = -1

    private val notifLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { updateUi() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bottomNav = findViewById(R.id.bottomNav)
        sectionHome = findViewById(R.id.sectionHome)
        sectionForYou = findViewById(R.id.sectionForYou)
        sectionRecap = findViewById(R.id.sectionRecap)
        sectionMascot = findViewById(R.id.sectionMascot)

        setupHome()
        setupForYou()
        setupRecap()
        setupMascotTab()

        bottomNav.setOnItemSelectedListener {
            showSection(it.itemId)
            true
        }

        scheduleRecaps()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        updateUi()
        showSection(currentSection)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getStringExtra("tab") == "recap") {
            val kind = try {
                Recaps.Kind.valueOf(intent?.getStringExtra("kind") ?: "")
            } catch (e: Exception) {
                Recaps.Kind.LAST_WEEK
            }
            recapKind = kind
            chipsRecap.check(
                when (kind) {
                    Recaps.Kind.THIS_WEEK -> R.id.chipThisWeek
                    Recaps.Kind.LAST_WEEK -> R.id.chipLastWeek
                    Recaps.Kind.THIS_MONTH -> R.id.chipThisMonth
                    Recaps.Kind.LAST_MONTH -> R.id.chipLastMonth
                }
            )
            bottomNav.selectedItemId = R.id.nav_recap
        }
    }

    private fun showSection(id: Int) {
        currentSection = id
        sectionHome.visibility = if (id == R.id.nav_home) View.VISIBLE else View.GONE
        sectionForYou.visibility = if (id == R.id.nav_foryou) View.VISIBLE else View.GONE
        sectionRecap.visibility = if (id == R.id.nav_recap) View.VISIBLE else View.GONE
        sectionMascot.visibility = if (id == R.id.nav_mascot) View.VISIBLE else View.GONE
        when (id) {
            R.id.nav_foryou -> {
                refreshProfile()
                loadRecommendations()
            }
            R.id.nav_recap -> loadRecap()
        }
    }

    /** Cada 6 horas revisa si toca avisarte el resumen de la semana o del mes. */
    private fun scheduleRecaps() {
        val request = PeriodicWorkRequestBuilder<RecapWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("recaps", ExistingPeriodicWorkPolicy.KEEP, request)
    }

    // ---------------- INICIO ----------------

    private fun setupHome() {
        btnOverlay = findViewById(R.id.btnOverlay)
        btnListener = findViewById(R.id.btnListener)
        btnNotif = findViewById(R.id.btnNotif)
        btnMascot = findViewById(R.id.btnMascot)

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

    // ---------------- PARA VOS ----------------

    private fun setupForYou() {
        tvNickname = findViewById(R.id.tvNickname)
        tvBlurb = findViewById(R.id.tvBlurb)
        tvBreakdown = findViewById(R.id.tvBreakdown)
        tvPlays = findViewById(R.id.tvPlays)
        tvInfo = findViewById(R.id.tvInfo)
        btnRefresh = findViewById(R.id.btnRefresh)
        list = findViewById(R.id.list)

        adapter = ArtistAdapter(lifecycleScope) { openArtist(it) }
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter
        btnRefresh.setOnClickListener {
            refreshProfile()
            loadRecommendations()
        }
    }

    private fun refreshProfile() {
        lifecycleScope.launch {
            val p = withContext(Dispatchers.IO) { Nicknames.build(applicationContext) }
            tvNickname.text = p.nickname
            tvBlurb.text = p.blurb
            tvBreakdown.text = if (p.breakdown.isBlank()) "" else "Lo que más escuchás: ${p.breakdown}"
            tvPlays.text = "${p.total} reproducciones en los últimos 30 días"
        }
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

    // ---------------- RESUMEN ----------------

    private fun setupRecap() {
        chipsRecap = findViewById(R.id.chipsRecap)
        tvRecapTitle = findViewById(R.id.tvRecapTitle)
        tvRecapArtist = findViewById(R.id.tvRecapArtist)
        tvRecapEmpty = findViewById(R.id.tvRecapEmpty)
        recapList = findViewById(R.id.recapList)

        recapList.layoutManager = LinearLayoutManager(this)
        recapList.adapter = topAdapter

        chipsRecap.setOnCheckedStateChangeListener { _, checkedIds ->
            recapKind = when (checkedIds.firstOrNull()) {
                R.id.chipLastWeek -> Recaps.Kind.LAST_WEEK
                R.id.chipThisMonth -> Recaps.Kind.THIS_MONTH
                R.id.chipLastMonth -> Recaps.Kind.LAST_MONTH
                else -> Recaps.Kind.THIS_WEEK
            }
            loadRecap()
        }
    }

    private fun loadRecap() {
        val range = Recaps.range(recapKind)
        tvRecapTitle.text = range.title
        lifecycleScope.launch {
            val db = PlayDb.get(applicationContext)
            val songs = withContext(Dispatchers.IO) { db.topSongs(range.from, range.to, 10) }
            val artist = withContext(Dispatchers.IO) { db.topArtist(range.from, range.to) }
            topAdapter.submit(songs)
            tvRecapArtist.text = artist?.let {
                "Artista más escuchado: ${it.first} (${it.second} reproducciones)"
            } ?: ""
            tvRecapEmpty.visibility = if (songs.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    // ---------------- MASCOTA ----------------

    private fun setupMascotTab() {
        preview = findViewById(R.id.preview)
        tvPreviewMood = findViewById(R.id.tvPreviewMood)
        etName = findViewById(R.id.etName)
        swatches = findViewById(R.id.swatches)
        chipsAccessory = findViewById(R.id.chipsAccessory)
        chipsSize = findViewById(R.id.chipsSize)

        etName.setText(MascotPrefs.rawName(this))
        etName.doAfterTextChanged { MascotPrefs.setName(this, it?.toString() ?: "") }

        refreshPreview()
        buildSwatches()

        val currentAcc = MascotPrefs.accessory(this)
        MascotPrefs.Accessory.values().forEach { acc ->
            addChoiceChip(chipsAccessory, acc.label, acc == currentAcc) {
                MascotPrefs.setAccessory(this, acc)
                refreshPreview()
            }
        }

        val currentSize = MascotPrefs.size(this)
        MascotPrefs.Size.values().forEach { size ->
            addChoiceChip(chipsSize, size.label, size == currentSize) {
                MascotPrefs.setSize(this, size)
            }
        }

        // tocar la mascota de prueba muestra sus humores
        preview.setOnClickListener {
            val moods = Mood.values()
            previewMoodIndex = (previewMoodIndex + 1) % moods.size
            val m = moods[previewMoodIndex]
            preview.setMood(m)
            preview.setPlaying(true)
            tvPreviewMood.text = "${m.emoji} ${m.label.replaceFirstChar { it.uppercase() }}"
        }
    }

    private fun addChoiceChip(group: ChipGroup, text: String, checked: Boolean, onPick: () -> Unit) {
        val chip = layoutInflater.inflate(R.layout.chip_choice, group, false) as Chip
        chip.id = View.generateViewId()
        chip.text = text
        chip.isChecked = checked
        chip.setOnClickListener { onPick() }
        group.addView(chip)
    }

    private fun refreshPreview() {
        preview.setStyle(MascotPrefs.color(this), MascotPrefs.accessory(this))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun buildSwatches() {
        swatches.removeAllViews()
        val selected = MascotPrefs.color(this)
        MascotPrefs.COLORS.forEach { c ->
            val v = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply {
                    setMargins(0, 0, dp(10), 0)
                }
                gravity = Gravity.CENTER
                text = if (c == selected) "✓" else ""
                setTextColor(Color.WHITE)
                textSize = 20f
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(c)
                }
                setOnClickListener {
                    MascotPrefs.setColor(this@MainActivity, c)
                    refreshPreview()
                    buildSwatches()
                }
            }
            swatches.addView(v)
        }
    }
}
