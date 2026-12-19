package com.muslimapk.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.location.Geocoder
import android.net.Uri
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.text.Editable
import android.text.TextWatcher
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AyahItem(
    val number: Int,
    val arabic: String,
    val latin: String,
    val translation: String
)

data class SurahEntry(
    val number: Int,
    val nameLatin: String,
    val nameArabic: String,
    val ayahs: List<AyahItem>
)

class MainActivity : AppCompatActivity() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private lateinit var prefs: SharedPreferences
    private lateinit var viewPager: ViewPager2
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var readerContainer: LinearLayout
    private lateinit var rvAyahs: RecyclerView
    private lateinit var tvHeaderTitle: TextView
    private lateinit var btnThemeToggle: ImageButton
    private lateinit var btnToggleLatin: MaterialButton
    private lateinit var btnToggleTranslation: MaterialButton

    private var showLatin = true
    private var showTranslation = true
    private var surahs: List<SurahEntry> = emptyList()
    private var doaList: List<Pair<String, String>> = emptyList()
    private var haditsList: List<Pair<String, String>> = emptyList()
    private var ayahAdapter: AyahAdapter? = null
    private var syncingNavigation = false

    private val clockHandler = Handler(Looper.getMainLooper())
    private var homeClockView: TextView? = null
    private var homeDateView: TextView? = null
    private var homeHijriView: TextView? = null
    private var homeRamadhanView: TextView? = null
    private var sholatCityView: TextView? = null
    private var sholatGridView: TextView? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            detectCityFromLocationAndFetch()
        } else {
            Toast.makeText(this, "Izin lokasi ditolak. Memakai kota tersimpan.", Toast.LENGTH_SHORT).show()
            fetchJadwalSholat(getSavedCity())
        }
    }

    private val clockRunnable = object : Runnable {
        override fun run() {
            updateHomeClockAndCountdown()
            clockHandler.postDelayed(this, 1000L)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("muslimapk_prefs", Context.MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", true)
        AppCompatDelegate.setDefaultNightMode(
            if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        loadOfflineDataJson()

        viewPager = findViewById(R.id.viewPager)
        bottomNav = findViewById(R.id.bottomNav)
        readerContainer = findViewById(R.id.readerContainer)
        rvAyahs = findViewById(R.id.rvAyahs)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        btnThemeToggle = findViewById(R.id.btnThemeToggle)
        btnToggleLatin = findViewById(R.id.btnToggleLatin)
        btnToggleTranslation = findViewById(R.id.btnToggleTranslation)

        showLatin = prefs.getBoolean("show_latin", true)
        showTranslation = prefs.getBoolean("show_translation", true)
        updateReaderToggleButtons()

        setupHeaderActions()
        setupViewPagerAndNav()
        setupReaderControls()

        viewPager.setCurrentItem(0, false)
        bottomNav.selectedItemId = R.id.nav_home

        fetchJadwalSholat(getSavedCity())
    }

    private fun loadOfflineDataJson() {
        // Doa dan hadis dibaca langsung dari assets/data.json (tanpa internet).
        try {
            val raw = assets.open("data.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            doaList = parsePairs(root.optJSONArray("doa"), emptyList())
            haditsList = parsePairs(root.optJSONArray("hadits"), emptyList())
        } catch (_: Exception) {
            doaList = emptyList()
            haditsList = emptyList()
        }

        // Al-Qur'an dibundel sebagai 30 file juz + indeks 114 surah.
        // File-file ini dibuat oleh scripts/fetch_quran_per_juz.py ketika build APK,
        // sehingga pengguna tidak perlu mengunduh database setelah memasang aplikasi.
        try {
            val indexRaw = assets.open("juz/surah_index.json").bufferedReader().use { it.readText() }
            val index = JSONArray(indexRaw)
            val ayahsBySurah = mutableMapOf<Int, MutableList<AyahItem>>()

            for (juz in 1..30) {
                val juzRaw = assets.open("juz/juz_$juz.json").bufferedReader().use { it.readText() }
                val juzArray = JSONArray(juzRaw)
                for (i in 0 until juzArray.length()) {
                    val a = juzArray.optJSONObject(i) ?: continue
                    val surahNo = a.optInt("surah")
                    if (surahNo !in 1..114) continue
                    ayahsBySurah.getOrPut(surahNo) { mutableListOf() }.add(
                        AyahItem(
                            number = a.optInt("no"),
                            arabic = a.optString("arab"),
                            latin = a.optString("latin"),
                            translation = a.optString("arti")
                        )
                    )
                }
            }

            val parsed = mutableListOf<SurahEntry>()
            for (i in 0 until index.length()) {
                val meta = index.optJSONObject(i) ?: continue
                val number = meta.optInt("no")
                val ayahs = ayahsBySurah[number].orEmpty().sortedBy { it.number }
                if (number in 1..114 && ayahs.isNotEmpty()) {
                    parsed.add(
                        SurahEntry(
                            number,
                            meta.optString("nama"),
                            meta.optString("arab"),
                            ayahs
                        )
                    )
                }
            }
            surahs = parsed.sortedBy { it.number }
            if (surahs.size != 114 || surahs.sumOf { it.ayahs.size } < 6200) {
                throw IllegalStateException("Dataset Al-Qur'an tidak lengkap: ${surahs.size} surah")
            }
        } catch (e: Exception) {
            surahs = emptyList()
            Toast.makeText(this, "Database Al-Qur'an belum tersedia di APK. Build ulang melalui GitHub Actions.", Toast.LENGTH_LONG).show()
        }
    }

    private fun parsePairs(arr: JSONArray?, fallback: List<Pair<String, String>>): List<Pair<String, String>> {
        if (arr == null || arr.length() == 0) return fallback
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val title = item.optString("judul", item.optString("title", item.optString("name", "Item ${i + 1}")))
            val arabic = item.optString("arab")
            val latin = item.optString("latin")
            val meaning = item.optString("arti", item.optString("translation", item.optString("text", item.optString("meaning", ""))))
            val source = item.optString("riwayat", item.optString("kategori"))
            val body = listOf(arabic, latin, meaning, source).joinToString("\u001F")
            out.add(title to body)
        }
        return if (out.isNotEmpty()) out else fallback
    }

    override fun onStart() {
        super.onStart()
        clockHandler.post(clockRunnable)
    }

    override fun onStop() {
        super.onStop()
        clockHandler.removeCallbacks(clockRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun setupHeaderActions() {
        updateThemeIcon()
        btnThemeToggle.setOnClickListener {
            val nextDark = !prefs.getBoolean("dark_mode", true)
            prefs.edit().putBoolean("dark_mode", nextDark).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (nextDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            updateThemeIcon()
        }
        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            showSettingsDialog()
        }
        findViewById<ImageButton>(R.id.btnSavedAyahs).setOnClickListener {
            showSavedAyahs()
        }
    }

    private fun updateThemeIcon() {
        val isDark = prefs.getBoolean("dark_mode", true)
        btnThemeToggle.setImageResource(if (isDark) R.drawable.ic_sun else R.drawable.ic_moon)
    }

    private fun setupViewPagerAndNav() {
        // Batasi halaman tetangga yang disimpan agar pembuatan tab lebih ringan.
        viewPager.offscreenPageLimit = 1
        viewPager.adapter = MainTabAdapter()
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position !in 0..4 || isFinishing || isDestroyed) return
                readerContainer.visibility = View.GONE
                viewPager.visibility = View.VISIBLE
                val navId = when (position) {
                    0 -> R.id.nav_home
                    1 -> R.id.nav_quran
                    2 -> R.id.nav_sholat
                    3 -> R.id.nav_doa
                    else -> R.id.nav_hadits
                }
                tvHeaderTitle.text = when (position) {
                    0 -> "Home • MuslimApk"
                    1 -> "Al-Qur'an"
                    2 -> "Jadwal Sholat"
                    3 -> "Doa Harian"
                    else -> "Hadits Pilihan"
                }
                // Jangan memicu listener navigasi lagi ketika hanya menyinkronkan ikon tab.
                if (bottomNav.selectedItemId != navId) {
                    syncingNavigation = true
                    bottomNav.menu.findItem(navId)?.isChecked = true
                    syncingNavigation = false
                }
            }
        })
        bottomNav.setOnItemSelectedListener { item ->
            if (syncingNavigation) return@setOnItemSelectedListener true
            val targetPage = when (item.itemId) {
                R.id.nav_home -> 0
                R.id.nav_quran -> 1
                R.id.nav_sholat -> 2
                R.id.nav_doa -> 3
                R.id.nav_hadits -> 4
                else -> return@setOnItemSelectedListener false
            }
            readerContainer.visibility = View.GONE
            viewPager.visibility = View.VISIBLE
            if (viewPager.currentItem != targetPage) viewPager.setCurrentItem(targetPage, false)
            true
        }
    }

    private fun setupReaderControls() {
        findViewById<ImageButton>(R.id.btnBackSurah).setOnClickListener {
            readerContainer.visibility = View.GONE
            viewPager.visibility = View.VISIBLE
        }

        btnToggleLatin.setOnClickListener {
            showLatin = !showLatin
            prefs.edit().putBoolean("show_latin", showLatin).apply()
            updateReaderToggleButtons()
            preserveScrollAndRefreshAyahs()
        }

        btnToggleTranslation.setOnClickListener {
            showTranslation = !showTranslation
            prefs.edit().putBoolean("show_translation", showTranslation).apply()
            updateReaderToggleButtons()
            preserveScrollAndRefreshAyahs()
        }
    }

    private fun preserveScrollAndRefreshAyahs() {
        val lm = rvAyahs.layoutManager as? LinearLayoutManager ?: return
        val anchorPos = lm.findFirstVisibleItemPosition()
        val anchorOffset = lm.findViewByPosition(anchorPos)?.top ?: 0

        ayahAdapter?.updateVisibility(showLatin, showTranslation)
        rvAyahs.post {
            if (anchorPos != RecyclerView.NO_POSITION) {
                lm.scrollToPositionWithOffset(anchorPos, anchorOffset)
            }
        }
    }

    private fun updateReaderToggleButtons() {
        val offColor = ContextCompat.getColor(this, R.color.toggle_off_gray)
        val activeColor = ContextCompat.getColor(this, R.color.emerald_primary)
        btnToggleLatin.backgroundTintList = ColorStateList.valueOf(if (showLatin) activeColor else offColor)
        btnToggleTranslation.backgroundTintList = ColorStateList.valueOf(if (showTranslation) activeColor else offColor)
    }

    private fun openSurahReader(entry: SurahEntry, targetAyah: Int = 1) {
        findViewById<TextView>(R.id.tvReaderTitle).text = "${entry.number}. ${entry.nameLatin}"
        rvAyahs.layoutManager = LinearLayoutManager(this)
        ayahAdapter = AyahAdapter(entry.ayahs, showLatin, showTranslation, entry.number)
        rvAyahs.adapter = ayahAdapter

        viewPager.visibility = View.GONE
        readerContainer.visibility = View.VISIBLE
        readerContainer.alpha = 0f
        readerContainer.animate().alpha(1f).setDuration(180L).start()
        rvAyahs.post {
            val target = (targetAyah - 1).coerceIn(0, (entry.ayahs.size - 1).coerceAtLeast(0))
            (rvAyahs.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(target, 0)
        }
    }

    private fun showSavedAyahs() {
        val saved = mutableListOf<Pair<SurahEntry, Int>>()
        surahs.forEach { surah ->
            surah.ayahs.forEach { ayah ->
                if (prefs.getBoolean("bookmark_${surah.number}_${ayah.number}", false)) {
                    saved.add(surah to ayah.number)
                }
            }
        }
        if (saved.isEmpty()) {
            AlertDialog.Builder(this)
                .setTitle("Ayat Tersimpan")
                .setMessage("Belum ada ayat yang disimpan. Tekan ikon bookmark pada ayat saat membaca Al-Qur'an.")
                .setPositiveButton("Mengerti", null)
                .show()
            return
        }
        val labels = saved.map { (surah, ayah) -> "${surah.nameLatin} · Ayat $ayah" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Ayat Tersimpan (${saved.size})")
            .setItems(labels) { _, which ->
                val (surah, ayah) = saved[which]
                openSurahReader(surah, ayah)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun updateHomeClockAndCountdown() {
        val now = Date()
        homeClockView?.text = SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).format(now)
        homeDateView?.text = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(now)

        try {
            val today = LocalDate.now(ZoneId.systemDefault())
            val hijri = HijrahChronology.INSTANCE.date(today)
            val hijriFmt = DateTimeFormatter.ofPattern("dd MMMM yyyy 'H'", Locale("id", "ID"))
            homeHijriView?.text = "Hijriah: ${hijriFmt.format(hijri)}"

            var targetYear = hijri.get(ChronoField.YEAR)
            var targetRamadhan = HijrahChronology.INSTANCE.date(targetYear, 9, 1)
            if (!LocalDate.from(targetRamadhan).isAfter(today)) {
                targetYear += 1
                targetRamadhan = HijrahChronology.INSTANCE.date(targetYear, 9, 1)
            }
            val targetDt = LocalDate.from(targetRamadhan).atStartOfDay(ZoneId.systemDefault())
            val nowDt = LocalDateTime.now(ZoneId.systemDefault()).atZone(ZoneId.systemDefault())
            val totalSec = ChronoUnit.SECONDS.between(nowDt, targetDt).coerceAtLeast(0L)
            val days = totalSec / 86400
            val hours = (totalSec % 86400) / 3600
            val mins = (totalSec % 3600) / 60
            val secs = totalSec % 60
            homeRamadhanView?.text = "Hitung Mundur Ramadhan: ${days}h ${hours}j ${mins}m ${secs}d"
        } catch (_: Exception) {
            homeHijriView?.text = "Hijriah: Kalender Islam"
            homeRamadhanView?.text = "Hitung Mundur Ramadhan: Aktif"
        }
    }

    private fun getSavedCity(): String = prefs.getString("city", "Blitar") ?: "Blitar"

    private fun showSettingsDialog() {
        val input = EditText(this).apply {
            setText(getSavedCity())
            hint = "Nama kota (contoh: Blitar)"
        }
        AlertDialog.Builder(this)
            .setTitle("Pengaturan Kota Jadwal Sholat")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                val city = input.text.toString().trim().ifEmpty { "Blitar" }
                prefs.edit().putString("city", city).apply()
                fetchJadwalSholat(city)
            }
            .setNeutralButton("Gunakan Lokasi") { _, _ -> requestLocationAndFetch() }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun requestLocationAndFetch() {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED) {
            detectCityFromLocationAndFetch()
        } else {
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    @SuppressLint("MissingPermission")
    private fun detectCityFromLocationAndFetch() {
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        if (loc == null) {
            Toast.makeText(this, "Lokasi belum tersedia, pakai ${getSavedCity()}", Toast.LENGTH_SHORT).show()
            fetchJadwalSholat(getSavedCity())
            return
        }
        scope.launch {
            val city = withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    val list = Geocoder(this@MainActivity, Locale("id", "ID")).getFromLocation(loc.latitude, loc.longitude, 1)
                    list?.firstOrNull()?.subAdminArea?.replace("Kabupaten ", "")
                        ?: list?.firstOrNull()?.locality
                        ?: getSavedCity()
                } catch (_: Exception) {
                    getSavedCity()
                }
            }
            prefs.edit().putString("city", city).apply()
            fetchJadwalSholat(city)
        }
    }

    private fun fetchJadwalSholat(city: String) {
        sholatCityView?.text = "Kota: $city (Memuat...)"
        val cached = prefs.getString("sholat_cache_$city", null)
        if (cached != null) renderJadwalJson(cached)

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val req = Request.Builder()
                        .url("https://api.nexray.eu.cc/information/jadwalsholat?kota=${Uri.encode(city)}")
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) null else resp.body?.string()
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (result != null) {
                prefs.edit().putString("sholat_cache_$city", result).apply()
                renderJadwalJson(result)
            } else if (cached == null) {
                sholatGridView?.text = "Gagal memuat jadwal sholat untuk $city."
            }
        }
    }

    private fun renderJadwalJson(jsonStr: String) {
        try {
            val res = JSONObject(jsonStr).optJSONObject("result") ?: return
            val kota = res.optString("kota", getSavedCity())
            val periode = res.optString("periode", "")
            val tanggal = res.optString("tanggal", "")
            val j = res.optJSONObject("jadwal") ?: return
            sholatCityView?.text = "Kota: $kota • $tanggal $periode"
            sholatGridView?.text = buildString {
                appendLine("Imsyak  : ${j.optString("imsyak", "-")}")
                appendLine("Subuh   : ${j.optString("subuh", "-")}")
                appendLine("Terbit  : ${j.optString("terbit", "-")}")
                appendLine("Dhuha   : ${j.optString("dhuha", "-")}")
                appendLine("Dzuhur  : ${j.optString("dzuhur", "-")}")
                appendLine("Ashar   : ${j.optString("ashar", "-")}")
                appendLine("Maghrib : ${j.optString("maghrib", "-")}")
                append("Isya    : ${j.optString("isya", "-")}")
            }
        } catch (_: Exception) {
            sholatGridView?.text = "Format jadwal tidak valid."
        }
    }

    private inner class MainTabAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount(): Int = 5
        override fun getItemViewType(position: Int): Int = position

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val ctx = parent.context
            val view = try {
                when (viewType) {
                    0 -> buildHomeTab(ctx)
                    1 -> buildQuranTab(ctx)
                    2 -> buildSholatTab(ctx)
                    3 -> buildListTab(ctx, "Doa Harian", doaList)
                    4 -> buildListTab(ctx, "Hadits Pilihan", haditsList)
                    else -> throw IllegalArgumentException("Tab tidak dikenal: $viewType")
                }
            } catch (e: Exception) {
                TextView(ctx).apply {
                    text = "Halaman gagal dimuat. Silakan kembali lalu coba lagi.\n${e.javaClass.simpleName}"
                    textSize = 14f
                    setPadding(dp(20), dp(24), dp(20), dp(24))
                }
            }
            return object : RecyclerView.ViewHolder(view) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            if (position == 0) updateHomeClockAndCountdown()
        }

        private fun buildHomeTab(ctx: Context): View = ScrollView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            clipToPadding = false
            setPadding(dp(16), dp(16), dp(16), dp(20))
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL

                addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    background = ContextCompat.getDrawable(ctx, R.drawable.bg_hero)
                    setPadding(dp(18), dp(18), dp(18), dp(18))
                    homeHijriView = TextView(ctx).apply {
                        textSize = 13f
                        setTextColor(ContextCompat.getColor(ctx, R.color.gold_accent))
                    }
                    addView(homeHijriView!!)
                    homeDateView = TextView(ctx).apply {
                        textSize = 13f
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                        setPadding(0, dp(4), 0, dp(12))
                    }
                    addView(homeDateView!!)
                    homeClockView = TextView(ctx).apply {
                        textSize = 38f
                        typeface = Typeface.DEFAULT_BOLD
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    }
                    addView(homeClockView!!)
                    homeRamadhanView = TextView(ctx).apply {
                        textSize = 13f
                        setTextColor(ContextCompat.getColor(ctx, R.color.gold_accent))
                        setPadding(0, dp(8), 0, 0)
                    }
                    addView(homeRamadhanView!!)
                }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })

                addView(TextView(ctx).apply {
                    text = "Akses cepat"
                    textSize = 17f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    setPadding(0, 0, 0, dp(10))
                })

                val shortcuts = listOf(
                    "Al-Qur'an" to 1,
                    "Jadwal Sholat" to 2,
                    "Doa Harian" to 3,
                    "Hadits Pilihan" to 4
                )
                shortcuts.chunked(2).forEach { pair ->
                    addView(LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        pair.forEach { (label, idx) ->
                            addView(MaterialButton(ctx).apply {
                                text = label
                                isAllCaps = false
                                textSize = 13f
                                setOnClickListener { viewPager.setCurrentItem(idx, true) }
                            }, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                                if (idx == 1 || idx == 3) marginEnd = dp(6) else marginStart = dp(6)
                                bottomMargin = dp(8)
                            })
                        }
                    })
                }

                addView(TextView(ctx).apply {
                    text = "Baca Al-Qur'an kapan saja"
                    textSize = 14f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                    background = ContextCompat.getDrawable(ctx, R.drawable.bg_card)
                    setPadding(dp(16), dp(16), dp(16), dp(16))
                    setOnClickListener { viewPager.setCurrentItem(1, true) }
                })
            })
        }

        private fun buildQuranTab(ctx: Context): View {
            val container = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 12, 16, 8)
            }
            val search = EditText(ctx).apply {
                hint = "Cari nama surah..."
                setSingleLine(true)
                textSize = 14f
                setPadding(18, 10, 18, 10)
                background = ContextCompat.getDrawable(ctx, R.drawable.bg_search)
            }
            container.addView(search, LinearLayout.LayoutParams(-1, 52))

            val list = RecyclerView(ctx).apply {
                layoutManager = LinearLayoutManager(ctx)
                clipToPadding = false
                setPadding(0, 12, 0, 8)
            }
            container.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))

            val adapter = SurahListAdapter(surahs) { entry -> openSurahReader(entry) }
            list.adapter = adapter
            search.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    adapter.filter(s?.toString().orEmpty())
                }
                override fun afterTextChanged(s: Editable?) {}
            })
            return container
        }

        private fun buildSholatTab(ctx: Context): View {
            val page = ScrollView(ctx).apply {
                setPadding(dp(16), dp(16), dp(16), dp(20))
                addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        background = ContextCompat.getDrawable(ctx, R.drawable.bg_hero)
                        setPadding(dp(18), dp(16), dp(18), dp(16))
                        sholatCityView = TextView(ctx).apply {
                            text = "Lokasi: ${getSavedCity()}"
                            textSize = 14f
                            setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                        }
                        addView(sholatCityView!!)
                        addView(TextView(ctx).apply {
                            text = "Jadwal salat harian"
                            textSize = 12f
                            setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                            setPadding(0, dp(4), 0, 0)
                        })
                    }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

                    addView(LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        addView(MaterialButton(ctx).apply {
                            text = "Atur Kota"
                            isAllCaps = false
                            setOnClickListener { showSettingsDialog() }
                        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(5) })
                        addView(MaterialButton(ctx).apply {
                            text = "Lokasi GPS"
                            isAllCaps = false
                            setOnClickListener { requestLocationAndFetch() }
                        }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(5) })
                    })

                    sholatGridView = TextView(ctx).apply {
                        text = "Mengambil jadwal salat..."
                        textSize = 15f
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_primary))
                        setLineSpacing(dp(7).toFloat(), 1f)
                        setPadding(dp(16), dp(16), dp(16), dp(16))
                        background = ContextCompat.getDrawable(ctx, R.drawable.bg_card)
                    }
                    addView(sholatGridView, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
                    addView(TextView(ctx).apply {
                        text = "Jadwal bersumber dari layanan API dan dapat berbeda beberapa menit dari jadwal masjid setempat."
                        textSize = 11f
                        setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
                        setPadding(dp(4), dp(10), dp(4), 0)
                    })
                })
            }
            return page
        }

        private fun buildListTab(ctx: Context, title: String, items: List<Pair<String, String>>): View {
            val container = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 12, 16, 12)
            }
            val search = EditText(ctx).apply {
                hint = "Cari $title..."
                setSingleLine(true)
                textSize = 14f
                setPadding(18, 10, 18, 10)
                background = ContextCompat.getDrawable(ctx, R.drawable.bg_search)
            }
            container.addView(search, LinearLayout.LayoutParams(-1, 52))
            val scroll = ScrollView(ctx)
            val list = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            scroll.addView(list)
            container.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

            fun render(query: String) {
                list.removeAllViews()
                val filtered = items.filter { it.first.contains(query, ignoreCase = true) || it.second.contains(query, ignoreCase = true) }
                filtered.forEachIndexed { index, item ->
                    val parts = item.second.split('\u001F')
                    val arabic = parts.getOrElse(0) { "" }
                    val latin = parts.getOrElse(1) { "" }
                    val meaning = parts.getOrElse(2) { "" }
                    val source = parts.getOrElse(3) { "" }
                    val card = LayoutInflater.from(ctx).inflate(R.layout.item_text_card, list, false)
                    card.findViewById<TextView>(R.id.tvTitle).text = item.first
                    card.findViewById<TextView>(R.id.tvSubtitle).text = source
                    card.findViewById<TextView>(R.id.tvBadge).text = if (title.contains("Hadits")) "HR" else "DOA"
                    card.findViewById<TextView>(R.id.tvArab).apply {
                        text = arabic
                        visibility = if (arabic.isBlank()) View.GONE else View.VISIBLE
                    }
                    card.findViewById<TextView>(R.id.tvLatin).apply {
                        text = latin
                        visibility = if (latin.isBlank()) View.GONE else View.VISIBLE
                    }
                    card.findViewById<TextView>(R.id.tvArti).text = meaning
                    card.findViewById<ImageButton>(R.id.btnCopyText).setOnClickListener {
                        val copied = listOf(arabic, latin, meaning).filter { it.isNotBlank() }.joinToString("\n")
                        val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(item.first, copied))
                        Toast.makeText(ctx, "Teks disalin", Toast.LENGTH_SHORT).show()
                    }
                    list.addView(card)
                }
                if (filtered.isEmpty()) {
                    list.addView(TextView(ctx).apply {
                        text = if (items.isEmpty()) "Data belum tersedia." else "Tidak ada hasil untuk pencarian ini."
                        textSize = 14f
                        setPadding(12, 24, 12, 24)
                    })
                }
            }
            search.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { render(s?.toString().orEmpty()) }
                override fun afterTextChanged(s: Editable?) {}
            })
            render("")
            return container
        }
    }

    private class SurahListAdapter(
        private val allItems: List<SurahEntry>,
        private val onClick: (SurahEntry) -> Unit
    ) : RecyclerView.Adapter<SurahListAdapter.VH>() {
        private val visibleItems = allItems.toMutableList()

        fun filter(query: String) {
            visibleItems.clear()
            if (query.isBlank()) visibleItems.addAll(allItems)
            else visibleItems.addAll(allItems.filter {
                it.nameLatin.contains(query, ignoreCase = true) ||
                    it.nameArabic.contains(query, ignoreCase = true) ||
                    it.number.toString() == query.trim()
            })
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_surah, parent, false)
            return VH(view)
        }

        override fun getItemCount(): Int = visibleItems.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val entry = visibleItems[position]
            holder.number.text = entry.number.toString()
            holder.name.text = entry.nameLatin
            holder.subtitle.text = "${entry.ayahs.size} ayat"
            holder.arabic.text = entry.nameArabic
            holder.itemView.setOnClickListener { onClick(entry) }
        }

        class VH(view: View) : RecyclerView.ViewHolder(view) {
            val number: TextView = view.findViewById(R.id.tvNo)
            val name: TextView = view.findViewById(R.id.tvNama)
            val subtitle: TextView = view.findViewById(R.id.tvSub)
            val arabic: TextView = view.findViewById(R.id.tvArab)
        }
    }

    private class AyahAdapter(
        private val items: List<AyahItem>,
        private var showLatin: Boolean,
        private var showTranslation: Boolean,
        private val surahNumber: Int
    ) : RecyclerView.Adapter<AyahAdapter.VH>() {

        fun updateVisibility(latin: Boolean, translation: Boolean) {
            showLatin = latin
            showTranslation = translation
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_ayah, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.tvNum.text = "${item.number}."
            holder.tvArabic.text = item.arabic
            holder.tvLatin.text = item.latin
            holder.tvLatin.visibility = if (showLatin) View.VISIBLE else View.GONE
            holder.tvTranslation.text = item.translation
            holder.tvTranslation.visibility = if (showTranslation) View.VISIBLE else View.GONE

            val prefs = holder.itemView.context.getSharedPreferences("muslimapk_prefs", Context.MODE_PRIVATE)
            val bookmarkKey = "bookmark_${surahNumber}_${item.number}"
            val saved = prefs.getBoolean(bookmarkKey, false)
            holder.btnBookmark.setImageResource(if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark)
            holder.btnBookmark.setOnClickListener {
                val next = !prefs.getBoolean(bookmarkKey, false)
                prefs.edit().putBoolean(bookmarkKey, next).apply()
                holder.btnBookmark.setImageResource(if (next) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark)
                Toast.makeText(holder.itemView.context, if (next) "Ayat disimpan" else "Bookmark dihapus", Toast.LENGTH_SHORT).show()
            }
            holder.btnCopy.setOnClickListener {
                val value = buildString {
                    append(item.arabic)
                    if (item.latin.isNotBlank()) append("\n").append(item.latin)
                    if (item.translation.isNotBlank()) append("\n").append(item.translation)
                }
                val clipboard = holder.itemView.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Ayat Al-Qur'an", value))
                Toast.makeText(holder.itemView.context, "Ayat disalin", Toast.LENGTH_SHORT).show()
            }
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvNum: TextView = v.findViewById(R.id.tvAyahNo)
            val tvArabic: TextView = v.findViewById(R.id.tvAyahArab)
            val tvLatin: TextView = v.findViewById(R.id.tvAyahLatin)
            val tvTranslation: TextView = v.findViewById(R.id.tvAyahArti)
            val btnBookmark: ImageButton = v.findViewById(R.id.btnBookmark)
            val btnCopy: ImageButton = v.findViewById(R.id.btnCopy)
        }
    }
}
