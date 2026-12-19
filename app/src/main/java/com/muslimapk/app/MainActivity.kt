package com.muslimapk.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.location.Geocoder
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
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

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("muslimapk_prefs", Context.MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", false)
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
        try {
            val raw = assets.open("data.json").bufferedReader().use { it.readText() }
            val root = JSONObject(raw)

            val parsedSurahs = mutableListOf<SurahEntry>()
            val sArr = root.optJSONArray("surahs") ?: JSONArray()
            for (i in 0 until sArr.length()) {
                val obj = sArr.optJSONObject(i) ?: continue
                val num = obj.optInt("number", i + 1)
                val nameLatin = obj.optString("name_latin", obj.optString("name", "Surah $num"))
                val nameArabic = obj.optString("name_arabic", "")
                val ayahs = mutableListOf<AyahItem>()
                val aArr = obj.optJSONArray("ayahs") ?: JSONArray()
                for (j in 0 until aArr.length()) {
                    val aObj = aArr.optJSONObject(j) ?: continue
                    ayahs.add(
                        AyahItem(
                            number = aObj.optInt("number", j + 1),
                            arabic = aObj.optString("arabic", aObj.optString("ar", "")),
                            latin = aObj.optString("latin", aObj.optString("tr", "")),
                            translation = aObj.optString("translation", aObj.optString("id", ""))
                        )
                    )
                }
                if (ayahs.isEmpty()) {
                    ayahs.add(AyahItem(1, "بِسْمِ اللَّهِ", "Bismillah", "Data ayat tersedia di folder assets/juz."))
                }
                parsedSurahs.add(SurahEntry(num, nameLatin, nameArabic, ayahs))
            }
            surahs = if (parsedSurahs.isNotEmpty()) parsedSurahs else defaultSurahs()

            doaList = parsePairs(root.optJSONArray("doa"), listOf(
                "Doa Sebelum Makan" to "Bismillahirrahmanirrahim",
                "Doa Sesudah Makan" to "Alhamdulillahilladzi ath'amana wa saqana"
            ))
            haditsList = parsePairs(root.optJSONArray("hadits"), listOf(
                "Niat" to "Sesungguhnya amal tergantung pada niatnya. (HR. Bukhari & Muslim)"
            ))
        } catch (_: Exception) {
            surahs = defaultSurahs()
            doaList = listOf("Doa Sebelum Makan" to "Bismillahirrahmanirrahim")
            haditsList = listOf("Niat" to "Sesungguhnya amal tergantung pada niatnya.")
        }
    }

    private fun parsePairs(arr: JSONArray?, fallback: List<Pair<String, String>>): List<Pair<String, String>> {
        if (arr == null || arr.length() == 0) return fallback
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            if (item is JSONObject) {
                val title = item.optString("title", item.optString("name", "Item ${i + 1}"))
                val body = item.optString("translation", item.optString("text", item.optString("meaning", "")))
                out.add(title to body)
            }
        }
        return if (out.isNotEmpty()) out else fallback
    }

    private fun defaultSurahs(): List<SurahEntry> = listOf(
        SurahEntry(1, "Al-Fatihah", "الفاتحة", (1..7).map { AyahItem(it, "بِسْمِ اللَّهِ", "Bismillah", "Ayat ke-$it") }),
        SurahEntry(2, "Al-Baqarah", "البقرة", (1..10).map { AyahItem(it, "الم ذَلِكَ الْكِتَابُ", "Alif Lam Mim", "Ayat ke-$it") })
    )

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
            val nextDark = !prefs.getBoolean("dark_mode", false)
            prefs.edit().putBoolean("dark_mode", nextDark).apply()
            AppCompatDelegate.setDefaultNightMode(
                if (nextDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
            updateThemeIcon()
        }
        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            showSettingsDialog()
        }
    }

    private fun updateThemeIcon() {
        val isDark = prefs.getBoolean("dark_mode", false)
        btnThemeToggle.setImageResource(if (isDark) R.drawable.ic_sun else R.drawable.ic_moon)
    }

    private fun setupViewPagerAndNav() {
        viewPager.adapter = MainTabAdapter()
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                readerContainer.visibility = View.GONE
                viewPager.visibility = View.VISIBLE
                val navId = when (position) {
                    0 -> R.id.nav_home
                    1 -> R.id.nav_quran
                    2 -> R.id.nav_sholat
                    3 -> R.id.nav_doa
                    else -> R.id.nav_hadits
                }
                if (bottomNav.selectedItemId != navId) {
                    bottomNav.selectedItemId = navId
                }
                tvHeaderTitle.text = when (position) {
                    0 -> "Home • MuslimApk"
                    1 -> "Al-Qur'an"
                    2 -> "Jadwal Sholat"
                    3 -> "Doa Harian"
                    else -> "Hadits Pilihan"
                }
            }
        })

        bottomNav.setOnItemSelectedListener { item ->
            readerContainer.visibility = View.GONE
            viewPager.visibility = View.VISIBLE
            val targetPage = when (item.itemId) {
                R.id.nav_home -> 0
                R.id.nav_quran -> 1
                R.id.nav_sholat -> 2
                R.id.nav_doa -> 3
                else -> 4
            }
            if (viewPager.currentItem != targetPage) {
                viewPager.setCurrentItem(targetPage, true)
            }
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

    private fun openSurahReader(entry: SurahEntry) {
        findViewById<TextView>(R.id.tvReaderTitle).text = "${entry.number}. ${entry.nameLatin}"
        rvAyahs.layoutManager = LinearLayoutManager(this)
        ayahAdapter = AyahAdapter(entry.ayahs, showLatin, showTranslation)
        rvAyahs.adapter = ayahAdapter

        viewPager.visibility = View.GONE
        readerContainer.visibility = View.VISIBLE
        readerContainer.alpha = 0f
        readerContainer.animate().alpha(1f).setDuration(180L).start()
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
                        .url("https://api.nexray.eu.cc/information/jadwalsholat?kota=$city")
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
            val view = when (viewType) {
                0 -> buildHomeTab(ctx)
                1 -> buildQuranTab(ctx)
                2 -> buildSholatTab(ctx)
                3 -> buildListTab(ctx, "Doa Harian", doaList)
                else -> buildListTab(ctx, "Hadits Pilihan", haditsList)
            }
            return object : RecyclerView.ViewHolder(view) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            if (position == 0) updateHomeClockAndCountdown()
        }

        private fun buildHomeTab(ctx: Context): View = ScrollView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            setPadding(24, 24, 24, 24)
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                homeClockView = TextView(ctx).apply {
                    textSize = 40f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(ContextCompat.getColor(ctx, R.color.emerald_primary))
                }
                addView(homeClockView)
                homeDateView = TextView(ctx).apply { textSize = 16f }
                addView(homeDateView)
                homeHijriView = TextView(ctx).apply { textSize = 15f; setPadding(0, 6, 0, 8) }
                addView(homeHijriView)
                homeRamadhanView = TextView(ctx).apply {
                    textSize = 15f
                    setTextColor(ContextCompat.getColor(ctx, R.color.gold_accent))
                    setPadding(0, 6, 0, 20)
                }
                addView(homeRamadhanView)

                listOf(
                    "Buka Al-Qur'an" to 1,
                    "Buka Jadwal Sholat" to 2,
                    "Buka Doa Harian" to 3,
                    "Buka Hadits Pilihan" to 4
                ).forEach { (label, idx) ->
                    addView(Button(ctx).apply {
                        text = label
                        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 }
                        setOnClickListener { viewPager.setCurrentItem(idx, true) }
                    })
                }
            })
        }

        private fun buildQuranTab(ctx: Context): View = RecyclerView(ctx).apply {
            layoutManager = LinearLayoutManager(ctx)
            setPadding(16, 12, 16, 12)
            adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                override fun getItemCount(): Int = surahs.size
                override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                    val v = LayoutInflater.from(parent.context).inflate(R.layout.item_surah, parent, false)
                    return object : RecyclerView.ViewHolder(v) {}
                }
                override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                    val s = surahs[position]
                    holder.itemView.findViewById<TextView>(R.id.tvSurahNumber)?.text = s.number.toString()
                    holder.itemView.findViewById<TextView>(R.id.tvSurahName)?.text = s.nameLatin
                    holder.itemView.findViewById<TextView>(R.id.tvSurahArabic)?.text = s.nameArabic
                    holder.itemView.setOnClickListener { openSurahReader(s) }
                }
            }
        }

        private fun buildSholatTab(ctx: Context): View = ScrollView(ctx).apply {
            setPadding(20, 20, 20, 20)
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                sholatCityView = TextView(ctx).apply {
                    text = "Kota: ${getSavedCity()}"
                    textSize = 18f
                    setPadding(0, 0, 0, 12)
                }
                addView(sholatCityView)
                addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    addView(Button(ctx).apply {
                        text = "Atur Kota"
                        setOnClickListener { showSettingsDialog() }
                    })
                    addView(Button(ctx).apply {
                        text = "Deteksi Lokasi"
                        setOnClickListener { requestLocationAndFetch() }
                    })
                })
                sholatGridView = TextView(ctx).apply {
                    text = "Memuat jadwal sholat..."
                    textSize = 16f
                    typeface = Typeface.MONOSPACE
                    setPadding(0, 16, 0, 0)
                }
                addView(sholatGridView)
            })
        }

        private fun buildListTab(ctx: Context, title: String, items: List<Pair<String, String>>): View =
            ScrollView(ctx).apply {
                setPadding(20, 20, 20, 20)
                addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(ctx).apply { text = title; textSize = 20f; setPadding(0, 0, 0, 12) })
                    items.forEach { (k, v) ->
                        addView(TextView(ctx).apply { text = "$k
$v
"; textSize = 15f })
                    }
                })
            }
    }

    private class AyahAdapter(
        private val items: List<AyahItem>,
        private var showLatin: Boolean,
        private var showTranslation: Boolean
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
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvNum: TextView = v.findViewById(R.id.tvAyahNum)
            val tvArabic: TextView = v.findViewById(R.id.tvArabic)
            val tvLatin: TextView = v.findViewById(R.id.tvLatin)
            val tvTranslation: TextView = v.findViewById(R.id.tvTranslation)
        }
    }
}
