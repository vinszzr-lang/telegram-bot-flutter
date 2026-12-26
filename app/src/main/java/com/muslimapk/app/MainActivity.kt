package com.muslimapk.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.app.AlertDialog
import android.text.InputType
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import java.util.concurrent.Executors
import android.icu.util.IslamicCalendar
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import kotlin.math.abs
import kotlin.math.pow
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import android.view.MotionEvent
import android.view.GestureDetector
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.content.res.ColorStateList
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.appcompat.app.AppCompatDelegate
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.materialswitch.MaterialSwitch
import org.json.JSONArray
import org.json.JSONObject

data class SurahMeta(
    val no: Int,
    val nama: String,
    val arab: String,
    val arti: String,
    val turun: String,
    val ayat: Int,
    val juzList: List<Int>
)

data class AyatItem(
    val surah: Int,
    val nama: String,
    val no: Int,
    val arab: String,
    val latin: String,
    val arti: String
)

data class TextCardItem(
    val title: String,
    val subtitle: String,
    val badge: String,
    val arab: String,
    val latin: String,
    val arti: String
)

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var recyclerView: RecyclerView
    private lateinit var homeHeader: LinearLayout
    private lateinit var surahHeader: LinearLayout
    private lateinit var toggleBar: LinearLayout
    private lateinit var heroContainer: LinearLayout
    private lateinit var quranTabs: LinearLayout
    private var quranMode = 0
    private var activeJuz = 0
    private lateinit var juzReaderBar: android.widget.HorizontalScrollView
    private lateinit var searchContainer: LinearLayout
    private lateinit var listContainer: LinearLayout
    private lateinit var textSizeControls: LinearLayout
    private lateinit var tvTextSizeValue: TextView
    private lateinit var settingsContainer: ScrollView
    private lateinit var surahNavBar: LinearLayout
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var etSearch: EditText
    private lateinit var tvHeaderTitle: TextView
    private lateinit var tvHeaderSub: TextView
    private lateinit var tvSurahTitle: TextView
    private lateinit var tvSurahSub: TextView
    private lateinit var tvContinue: TextView
    private lateinit var btnPrevSurah: MaterialButton
    private lateinit var btnNextSurah: MaterialButton
    private lateinit var chipLatin: Chip
    private lateinit var chipTrans: Chip
    private lateinit var tvArabSizeVal: TextView
    private lateinit var btnThemeTop: ImageButton
    private lateinit var btnSettingsTop: ImageButton
    private lateinit var swDark: MaterialSwitch
    private lateinit var contentFrame: View
    private lateinit var homeDashboard: LinearLayout
    private lateinit var prayerDashboard: LinearLayout
    private lateinit var kitabDashboard: LinearLayout
    private lateinit var homePrayerSection: LinearLayout
    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvHijri: TextView
    private lateinit var tvHijriArabic: TextView
    private lateinit var tvRamadan: TextView
    private lateinit var tvRamadanYear: TextView
    private lateinit var tvGreeting: TextView
    private lateinit var tvHomePrayerCountdown: TextView
    private lateinit var tvNextPrayerName: TextView
    private lateinit var tvPrayerDashboardCountdown: TextView
    private lateinit var tvPrayerDashboardNextName: TextView
    private var prayerSchedule: JSONObject? = null
    private var lastPrayerRefreshTriggerKey = ""
    private var lastPrayerScheduleDateKey = ""
    private var prayerAreaLabel = "Kabupaten Blitar"
    private var tvHomeContinue: TextView? = null
    private var tvHomeBookmarkCount: TextView? = null
    private var tvHomePrayerCity: TextView? = null
    private lateinit var tvPrayerCity: TextView
    private lateinit var tvPrayerStatus: TextView
    private lateinit var prayerRows: LinearLayout
    private var prayerCity = "Blitar"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val clockRunnable = object : Runnable {
        override fun run() {
            if (::tvClock.isInitialized) {
                tvClock.text = SimpleDateFormat("HH:mm:ss", Locale("id", "ID")).format(Date())
                updateCalendarLabels()
                updateGreeting()
                updateRamadanCountdown()
                updateHomePrayerCountdown()
                checkPrayerRefreshTriggers()
                val dateKey = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())
                if (dateKey != lastPrayerScheduleDateKey && prefs.getBoolean("prayer_city_configured", false)) {
                    lastPrayerScheduleDateKey = dateKey
                    refreshPrayerSchedule()
                }
            }
            mainHandler.postDelayed(this, 1000L)
        }
    }
    private lateinit var tabSwipeDetector: GestureDetector
    private val tabOrder = listOf(R.id.nav_home, R.id.nav_quran, R.id.nav_hadis, R.id.nav_doa, R.id.nav_sholat)

    private val surahIndex = mutableListOf<SurahMeta>()
    private val doaList = mutableListOf<TextCardItem>()
    private val hadisList = mutableListOf<TextCardItem>()
    private val juzCache = mutableMapOf<Int, JSONArray>()

    private var currentTab = R.id.nav_home
    private var contentTransitionToken = 0
    private var lastCalendarUpdateKey = ""
    private var selectedSurah: SurahMeta? = null
    private var showLatin = true
    private var showTrans = true
    private var arabSizeSp = 28f
    private var hadisSizeSp = 24f
    private var doaSizeSp = 24f
    private var loadingSurahNo = -1
    private var bookmarks = mutableSetOf<String>()

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("selected_surah_no", selectedSurah?.no ?: -1)
        outState.putInt("current_tab", currentTab)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = getSharedPreferences("muslimapk_prefs", Context.MODE_PRIVATE)
        val isDark = prefs.getBoolean("dark_mode", true)
        val mode = if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        // Keep the preference scoped to this Activity. Setting the global mode
        // while this Activity is being recreated can cause competing delegates
        // (and a rapid flash back to the previous palette).
        delegate.localNightMode = mode
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        showLatin = prefs.getBoolean("show_latin", true)
        showTrans = prefs.getBoolean("show_trans", true)
        prayerCity = prefs.getString("prayer_city", "Blitar") ?: "Blitar"
        prayerAreaLabel = prefs.getString("prayer_area_label", "Kabupaten Blitar · Jawa Timur") ?: "Kabupaten Blitar · Jawa Timur"
        if (prayerCity.equals("Blitar", true) && prayerAreaLabel.equals("Kabupaten Blitar", true)) {
            prayerAreaLabel = "Kabupaten Blitar · Jawa Timur"
        }
        arabSizeSp = prefs.getFloat("arab_size", 28f)
        hadisSizeSp = prefs.getFloat("hadis_size", 24f)
        doaSizeSp = prefs.getFloat("doa_size", 24f)
        bookmarks = prefs.getStringSet("bookmarks", emptySet())?.toMutableSet() ?: mutableSetOf()

        bindViews()
        loadOfflineData()
        setupListeners()
        if (surahIndex.isEmpty()) fetchSurahIndex()
        updateContinueLabel()
        val savedSurahNo = savedInstanceState?.getInt("selected_surah_no", -1) ?: -1
        val lastTab = savedInstanceState?.getInt("current_tab", -1)?.takeIf { it != -1 }
            ?: R.id.nav_home
        currentTab = lastTab
        bottomNav.selectedItemId = lastTab
        showTab(lastTab, animated = false)
        if (savedSurahNo > 0) {
            surahIndex.find { it.no == savedSurahNo }?.let { openSurah(it, prefs.getInt("last_surah_ayat", 1)) }
        }
        updateThemeIcon()
        updateChipStyles()
        setupSwipeDetector()
        mainHandler.post(clockRunnable)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            mainHandler.postDelayed({ ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 722) }, 1200L)
        }
        if (prefs.getBoolean("prayer_city_configured", false)) refreshPrayerSchedule()
        if (!prefs.getBoolean("prayer_city_configured", false)) {
            mainHandler.postDelayed({ showCitySetupDialog() }, 500L)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (selectedSurah != null || activeJuz > 0) {
                    closeSurah()
                } else if (currentTab == R.id.nav_settings) {
                    showTab(R.id.nav_home)
                } else {
                    finish()
                }
            }
        })
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(clockRunnable)
        ioExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun bindViews() {
        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            private var userScrolling = false
            override fun onScrollStateChanged(view: RecyclerView, state: Int) {
                if (state == RecyclerView.SCROLL_STATE_DRAGGING) userScrolling = true
                if (state == RecyclerView.SCROLL_STATE_IDLE && userScrolling) {
                    userScrolling = false
                    val surah = selectedSurah ?: return
                    if (view.adapter !is AyatAdapter) return
                    val position = (view.layoutManager as? LinearLayoutManager)?.findFirstVisibleItemPosition() ?: return
                    if (position >= 0) {
                        val ayah = position + 1
                        prefs.edit().putInt("last_surah_no", surah.no).putString("last_surah_nama", surah.nama).putInt("last_surah_ayat", ayah).apply()
                        updateContinueLabel()
                    }
                }
            }
        })
        homeHeader = findViewById(R.id.homeHeader)
        surahHeader = findViewById(R.id.surahHeader)
        toggleBar = findViewById(R.id.toggleBar)
        heroContainer = findViewById(R.id.heroContainer)
        searchContainer = findViewById(R.id.searchContainer)
        quranTabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; visibility = View.GONE }
        juzReaderBar = android.widget.HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; visibility = View.GONE }
        val searchParent = searchContainer.parent as ViewGroup
        searchParent.addView(juzReaderBar, searchParent.indexOfChild(searchContainer) + 1, LinearLayout.LayoutParams(-1, -2))
        searchParent.addView(quranTabs, searchParent.indexOfChild(searchContainer) + 1, LinearLayout.LayoutParams(-1, -2).apply { marginStart = dp(14); marginEnd = dp(14); bottomMargin = dp(6) })
        listContainer = findViewById(R.id.listContainer)
        settingsContainer = findViewById(R.id.settingsContainer)
        surahNavBar = findViewById(R.id.surahNavBar)
        bottomNav = findViewById(R.id.bottomNav)
        etSearch = findViewById(R.id.etSearch)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        tvHeaderSub = findViewById(R.id.tvHeaderSub)
        tvSurahTitle = findViewById(R.id.tvSurahTitle)
        tvSurahSub = findViewById(R.id.tvSurahSub)
        tvContinue = findViewById(R.id.tvContinue)
        btnPrevSurah = findViewById(R.id.btnPrevSurah)
        btnNextSurah = findViewById(R.id.btnNextSurah)
        chipLatin = findViewById(R.id.chipLatin)
        chipTrans = findViewById(R.id.chipTrans)
        tvArabSizeVal = findViewById(R.id.tvArabSizeVal)
        btnThemeTop = findViewById(R.id.btnThemeTop)
        btnSettingsTop = findViewById(R.id.btnSettingsTop)
        contentFrame = findViewById(R.id.contentFrame)
        // Build the prayer data view first, then place its rows directly on Home.
        prayerDashboard = createPrayerDashboard()
        homeDashboard = createHomeDashboard()
        listContainer.addView(homeDashboard, 0, LinearLayout.LayoutParams(-1, -1))
        listContainer.addView(prayerDashboard, 1, LinearLayout.LayoutParams(-1, -1))
        (prayerRows.parent as? ViewGroup)?.removeView(prayerRows)
        homePrayerSection.addView(prayerRows, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        homeDashboard.visibility = View.GONE
        prayerDashboard.visibility = View.GONE
        kitabDashboard = createKitabDashboard()
        listContainer.addView(kitabDashboard, 2, LinearLayout.LayoutParams(-1, -1))
        kitabDashboard.visibility = View.GONE
        textSizeControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(2), dp(14), dp(4))
            visibility = View.GONE
        }
        textSizeControls.addView(makeLabel("Ukuran teks", 12f, R.color.text_secondary, true), LinearLayout.LayoutParams(0, -2, 1f))
        val btnTextMinus = ImageButton(this).apply { setImageResource(R.drawable.ic_minus); background = null; contentDescription = "Perkecil teks"; setOnClickListener { changeContentTextSize(-2f) } }
        val btnTextPlus = ImageButton(this).apply { setImageResource(R.drawable.ic_plus); background = null; contentDescription = "Perbesar teks"; setOnClickListener { changeContentTextSize(2f) } }
        tvTextSizeValue = makeLabel("24sp", 12f, R.color.accent_text, true)
        textSizeControls.addView(btnTextMinus, LinearLayout.LayoutParams(dp(40), dp(40)))
        textSizeControls.addView(tvTextSizeValue, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8); marginEnd = dp(8) })
        textSizeControls.addView(btnTextPlus, LinearLayout.LayoutParams(dp(40), dp(40)))
        listContainer.addView(textSizeControls, 2, LinearLayout.LayoutParams(-1, -2))

        chipLatin.isChecked = showLatin
        chipTrans.isChecked = showTrans
        tvArabSizeVal.text = "${arabSizeSp.toInt()}sp"

        val density = resources.displayMetrics.density
        val pad10 = (10 * density).toInt()
        val pad8 = (8 * density).toInt()
        val rootView = findViewById<View>(android.R.id.content)
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            homeHeader.updatePadding(top = sysBars.top + pad10, bottom = pad10)
            surahHeader.updatePadding(top = sysBars.top + pad8, bottom = pad8)
            bottomNav.updatePadding(bottom = sysBars.bottom)
            insets
        }
    }

    private fun setupListeners() {
        // The top-bar button deliberately drives the exact same MaterialSwitch
        // listener used by Settings, so both controls share one code path.
        swDark = findViewById(R.id.swDark)
        btnThemeTop.setOnClickListener {
            swDark.isChecked = !swDark.isChecked
        }
        btnSettingsTop.setOnClickListener { showTab(if (currentTab == R.id.nav_settings) R.id.nav_home else R.id.nav_settings) }
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            closeSurah()
        }
        findViewById<ImageButton>(R.id.btnFontMinus).setOnClickListener {
            changeArabSize(-2f)
        }
        findViewById<ImageButton>(R.id.btnFontPlus).setOnClickListener {
            changeArabSize(2f)
        }
        findViewById<ImageButton>(R.id.btnSurahBookmark).setOnClickListener {
            selectedSurah?.let { toggleBookmark(it.no, it.nama, 1) }
        }
        findViewById<LinearLayout>(R.id.continueCard).setOnClickListener {
            val no = prefs.getInt("last_surah_no", 1)
            val meta = surahIndex.find { it.no == no } ?: surahIndex.firstOrNull()
            meta?.let { openSurah(it, prefs.getInt("last_surah_ayat", 1)) }
        }

        chipLatin.setOnCheckedChangeListener { _, checked ->
            showLatin = checked
            prefs.edit().putBoolean("show_latin", showLatin).apply()
            updateChipStyles()
            refreshCurrentList()
        }
        chipTrans.setOnCheckedChangeListener { _, checked ->
            showTrans = checked
            prefs.edit().putBoolean("show_trans", showTrans).apply()
            updateChipStyles()
            refreshCurrentList()
        }

        val swLatin = findViewById<MaterialSwitch>(R.id.swLatin)
        val swTrans = findViewById<MaterialSwitch>(R.id.swTrans)
        findViewById<MaterialButton>(R.id.btnPrayerCitySettings).setOnClickListener { showCitySetupDialog() }
        findViewById<MaterialButton>(R.id.btnPrayerLocationSettings).setOnClickListener { requestPrayerLocation() }
        findViewById<TextView>(R.id.tvPrayerLocationSettings).text = prayerAreaLabel
        swDark.isChecked = prefs.getBoolean("dark_mode", true)
        swLatin.isChecked = showLatin
        swTrans.isChecked = showTrans

        swDark.setOnCheckedChangeListener { _, checked ->
            val current = prefs.getBoolean("dark_mode", true)
            if (current != checked) {
                applyThemeMode(checked, currentTab)
            }
        }
        swLatin.setOnCheckedChangeListener { _, checked ->
            showLatin = checked
            chipLatin.isChecked = checked
            prefs.edit().putBoolean("show_latin", checked).apply()
        }
        swTrans.setOnCheckedChangeListener { _, checked ->
            showTrans = checked
            chipTrans.isChecked = checked
            prefs.edit().putBoolean("show_trans", checked).apply()
        }
        findViewById<MaterialButton>(R.id.btnArabDec).setOnClickListener { changeArabSize(-2f) }
        findViewById<MaterialButton>(R.id.btnArabInc).setOnClickListener { changeArabSize(2f) }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                refreshCurrentList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        bottomNav.setOnItemSelectedListener { item ->
            selectedSurah = null
            showTab(item.itemId)
            true
        }
    }

    private fun applyThemeMode(isDark: Boolean, targetTab: Int) {
        val current = prefs.getBoolean("dark_mode", true)
        if (current == isDark) return

        // Persist synchronously before changing the delegate so the new
        // Activity instance always reads the selected mode during onCreate.
        val saved = prefs.edit()
            .putBoolean("dark_mode", isDark)
            .putInt("last_tab", targetTab)
            .commit()
        if (!saved) {
            Toast.makeText(this, "Gagal menyimpan tema", Toast.LENGTH_SHORT).show()
            return
        }

        val desiredMode = if (isDark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO

        // Change only this Activity's delegate. AppCompat applies DayNight and
        // recreates the Activity when needed; do not also change the global
        // default or call recreate(), which can race and restore stale UI.
        delegate.localNightMode = desiredMode
    }

    private fun setupSwipeDetector() {
        tabSwipeDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (selectedSurah != null || e1 == null) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (abs(dx) < 110 || abs(dx) <= abs(dy) * 1.2f) return false
                val idx = tabOrder.indexOf(currentTab).coerceAtLeast(0)
                val direction = if (dx < 0) 1 else -1
                val nextIdx = idx + direction
                if (nextIdx in tabOrder.indices) {
                    bottomNav.selectedItemId = tabOrder[nextIdx]
                    return true
                }
                return false
            }
        })
    }

    private fun animateTabSwipe(direction: Int, nextTabId: Int) {
        val widthPx = contentFrame.width.takeIf { it > 0 }?.toFloat() ?: 720f
        val shift = widthPx * 0.16f
        contentFrame.animate().cancel()
        contentFrame.animate()
            .translationX(-direction * shift)
            .alpha(0.15f)
            .setDuration(140L)
            .setInterpolator(AccelerateInterpolator(1.2f))
            .withLayer()
            .withEndAction {
                bottomNav.selectedItemId = nextTabId
                contentFrame.translationX = direction * shift
                contentFrame.alpha = 0.15f
                contentFrame.animate()
                    .translationX(0f)
                    .alpha(1f)
                    .setDuration(240L)
                    .setInterpolator(DecelerateInterpolator(1.8f))
                    .withLayer()
                    .start()
            }
            .start()
    }

    private fun updateThemeIcon() {
        val isDark = prefs.getBoolean("dark_mode", true)
        btnThemeTop.setImageResource(if (isDark) R.drawable.ic_moon else R.drawable.ic_sun)
    }

    private fun updateChipStyles() {
        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.accent))
        val activeText = ContextCompat.getColor(this, R.color.on_accent)
        val inactiveBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.chip_inactive_bg))
        val inactiveText = ContextCompat.getColor(this, R.color.chip_inactive_text)

        chipLatin.chipBackgroundColor = if (chipLatin.isChecked) activeBg else inactiveBg
        chipLatin.setTextColor(if (chipLatin.isChecked) activeText else inactiveText)

        chipTrans.chipBackgroundColor = if (chipTrans.isChecked) activeBg else inactiveBg
        chipTrans.setTextColor(if (chipTrans.isChecked) activeText else inactiveText)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (selectedSurah == null && ::tabSwipeDetector.isInitialized) {
            tabSwipeDetector.onTouchEvent(ev)
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun changeContentTextSize(delta: Float) {
        if (currentTab == R.id.nav_hadis) {
            hadisSizeSp = (hadisSizeSp + delta).coerceIn(18f, 40f)
            prefs.edit().putFloat("hadis_size", hadisSizeSp).apply()
            tvTextSizeValue.text = "${hadisSizeSp.toInt()}sp"
        } else if (currentTab == R.id.nav_doa) {
            doaSizeSp = (doaSizeSp + delta).coerceIn(18f, 40f)
            prefs.edit().putFloat("doa_size", doaSizeSp).apply()
            tvTextSizeValue.text = "${doaSizeSp.toInt()}sp"
        }
        refreshCurrentList()
    }

    private fun changeArabSize(delta: Float) {
        arabSizeSp = (arabSizeSp + delta).coerceIn(18f, 44f)
        prefs.edit().putFloat("arab_size", arabSizeSp).apply()
        tvArabSizeVal.text = "${arabSizeSp.toInt()}sp"
        if (selectedSurah != null || activeJuz > 0) {
            // Update visible ayah text in place: replacing the adapter here used to
            // flash the list and disturb the reader's exact scroll position.
            val lm = recyclerView.layoutManager as? LinearLayoutManager
            val first = lm?.findFirstVisibleItemPosition() ?: RecyclerView.NO_POSITION
            val top = if (first != RecyclerView.NO_POSITION) lm?.findViewByPosition(first)?.top ?: 0 else 0
            for (i in 0 until recyclerView.childCount) {
                val child = recyclerView.getChildAt(i)
                child.findViewById<TextView>(R.id.tvAyahArab)?.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabSizeSp)
                val scale = arabSizeSp / 28f
                child.findViewById<TextView>(R.id.tvAyahNo)?.setTextSize(TypedValue.COMPLEX_UNIT_SP, (12f * scale).coerceIn(11f, 19f))
                child.findViewById<TextView>(R.id.tvAyahLatin)?.setTextSize(TypedValue.COMPLEX_UNIT_SP, (13f * scale).coerceIn(11f, 20f))
                child.findViewById<TextView>(R.id.tvAyahArti)?.setTextSize(TypedValue.COMPLEX_UNIT_SP, (14f * scale).coerceIn(12f, 22f))
            }
            recyclerView.itemAnimator = null
            recyclerView.requestLayout()
            if (first != RecyclerView.NO_POSITION) recyclerView.post { lm?.scrollToPositionWithOffset(first, top) }
        } else refreshCurrentList()
    }

    private fun loadOfflineData() {
        try {
            val idxText = try { assets.open("juz/surah_index.json").bufferedReader().use { it.readText() } } catch (_: Exception) { openFileInput("surah_index.json").bufferedReader().use { it.readText() } }
            val arr = JSONArray(idxText)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val juzArr = obj.getJSONArray("juz")
                val juzList = mutableListOf<Int>()
                for (j in 0 until juzArr.length()) juzList.add(juzArr.getInt(j))
                surahIndex.add(
                    SurahMeta(
                        no = obj.getInt("no"),
                        nama = obj.getString("nama"),
                        arab = obj.optString("arab", ""),
                        arti = obj.getString("arti"),
                        turun = obj.getString("turun"),
                        ayat = obj.getInt("ayat"),
                        juzList = juzList
                    )
                )
            }
        } catch (_: Exception) {
        }

        try {
            val dataText = assets.open("data.json").bufferedReader().use { it.readText() }
            val root = JSONObject(dataText)
            val doas = root.getJSONArray("doa")
            for (i in 0 until doas.length()) {
                val d = doas.getJSONObject(i)
                doaList.add(
                    TextCardItem(
                        title = d.getString("judul"),
                        subtitle = "Doa Harian",
                        badge = d.getString("kategori"),
                        arab = d.getString("arab"),
                        latin = d.getString("latin"),
                        arti = d.getString("arti")
                    )
                )
            }
            val hadits = root.getJSONArray("hadits")
            for (i in 0 until hadits.length()) {
                val h = hadits.getJSONObject(i)
                hadisList.add(
                    TextCardItem(
                        title = "#${h.getInt("no")} ${h.getString("judul")}",
                        subtitle = h.getString("riwayat"),
                        badge = "Hadis",
                        arab = h.getString("arab"),
                        latin = h.getString("latin"),
                        arti = h.getString("arti")
                    )
                )
            }
        } catch (_: Exception) {
        }
    }


    // Some distributions omit the bundled Quran assets. Restore the index from
    // the same EQuran source used by the per-surah fallback and cache it.
    private fun fetchSurahIndex() {
        ioExecutor.execute {
            try {
                val conn = (URL("https://equran.id/api/v2/surat").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000; readTimeout = 20000
                }
                val root = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                conn.disconnect()
                val data = root.getJSONArray("data")
                val index = JSONArray()
                for (i in 0 until data.length()) {
                    val item = data.getJSONObject(i)
                    index.put(JSONObject().apply {
                        put("no", item.getInt("nomor"))
                        put("nama", item.getString("namaLatin"))
                        put("arab", item.optString("nama"))
                        put("arti", item.getString("arti"))
                        put("turun", item.getString("tempatTurun"))
                        put("ayat", item.getInt("jumlahAyat"))
                        put("juz", JSONArray())
                    })
                }
                openFileOutput("surah_index.json", MODE_PRIVATE).use { it.write(index.toString().toByteArray(Charsets.UTF_8)) }
                runOnUiThread {
                    if (surahIndex.isEmpty()) {
                        for (i in 0 until index.length()) {
                            val o = index.getJSONObject(i)
                            surahIndex.add(SurahMeta(o.getInt("no"), o.getString("nama"), o.optString("arab"),
                                o.getString("arti"), o.getString("turun"), o.getInt("ayat"), emptyList()))
                        }
                        if (currentTab == R.id.nav_quran && selectedSurah == null) refreshCurrentList()
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (currentTab == R.id.nav_quran && surahIndex.isEmpty())
                        Toast.makeText(this, "Gagal memuat daftar surah. Periksa koneksi internet.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun loadJuzJson(juzNo: Int): JSONArray? {
        juzCache[juzNo]?.let { return it }
        return try {
            val text = assets.open("juz/juz_$juzNo.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(text)
            juzCache[juzNo] = arr
            arr
        } catch (_: Exception) {
            null
        }
    }

    private fun updateContinueLabel() {
        val nama = prefs.getString("last_surah_nama", "Al-Fatihah") ?: "Al-Fatihah"
        val ayat = prefs.getInt("last_surah_ayat", 1)
        val label = "$nama · ayat $ayat"
        if (::tvContinue.isInitialized) tvContinue.text = label
        tvHomeContinue?.text = label
        tvHomeBookmarkCount?.text = "${bookmarks.size} ayat  ›"
    }

    private fun normalizeArabicSearch(value: String): String =
        value.replace(Regex("[\\u064B-\\u065F\\u0670]"), "").replace("ـ", "")

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun makeLabel(text: String, size: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(ContextCompat.getColor(this@MainActivity, color))
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    }

    private fun makeRawLabel(text: String, size: Float, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
    }

    private fun cardBackground(): GradientDrawable = GradientDrawable().apply {
        setColor(ContextCompat.getColor(this@MainActivity, R.color.bg_card))
        cornerRadius = dp(18).toFloat()
        setStroke(dp(1), ContextCompat.getColor(this@MainActivity, R.color.border_color))
    }

    private fun createHomeDashboard(): LinearLayout {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(10), dp(16), dp(18))
        }
        val scroll = ScrollView(this).apply { clipToPadding = false; isFillViewport = true }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(22))
        }

        // Greeting + clock: compact, editorial header rather than a plain digital clock.
        val greeting = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(4), dp(2), dp(12))
        }
        greeting.addView(makeRawLabel("السَّلَامُ عَلَيْكُمْ وَرَحْمَةُ اللّٰهِ وَبَرَكَاتُهُ", 18f, 0xFFE5C77F.toInt(), true).apply {
            gravity = android.view.Gravity.END
            textAlignment = View.TEXT_ALIGNMENT_VIEW_END
        })
        tvGreeting = makeLabel("Selamat Pagi 🌅", 25f, R.color.text_primary, true)
        greeting.addView(tvGreeting, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        greeting.addView(makeLabel("Semoga Allah memberkahi setiap langkah dan ibadahmu hari ini.", 13f, R.color.text_secondary),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
        content.addView(greeting)

        // Balanced two-column calendar: Masehi and Hijriah share equal visual weight.
        val calendarCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@MainActivity, R.color.bg_card))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), ContextCompat.getColor(this@MainActivity, R.color.border_color))
            }
            setPadding(dp(15), dp(13), dp(15), dp(13))
        }
        calendarCard.addView(makeLabel("KALENDER MASEHI & HIJRIAH", 10f, R.color.accent_text, true))
        val calendarRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val gregorianBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(2), dp(9), dp(8), dp(8)) }
        val gregorianLabel = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        gregorianLabel.addView(ImageView(this).apply { setImageResource(R.drawable.ic_sun); imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this@MainActivity, R.color.accent_text)) }, LinearLayout.LayoutParams(dp(20), dp(20)))
        gregorianLabel.addView(makeLabel("MASEHI", 13f, R.color.text_secondary, true), LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(4) })
        gregorianBlock.addView(gregorianLabel)
        tvDate = makeLabel("", 15f, R.color.text_primary, true).apply { maxLines = 2 }
        gregorianBlock.addView(tvDate, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        calendarRow.addView(gregorianBlock, LinearLayout.LayoutParams(0, -2, 1f))
        calendarRow.addView(View(this).apply { setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.border_color)) }, LinearLayout.LayoutParams(dp(1), dp(70)))
        val hijriBlock = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.END; setPadding(dp(8), dp(9), dp(2), dp(8)) }
        val hijriLabel = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL or android.view.Gravity.END }
        hijriLabel.addView(ImageView(this).apply { setImageResource(R.drawable.ic_moon); imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this@MainActivity, R.color.accent_text)) }, LinearLayout.LayoutParams(dp(20), dp(20)))
        hijriLabel.addView(makeLabel("HIJRIAH", 13f, R.color.text_secondary, true), LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(4) })
        hijriBlock.addView(hijriLabel)
        tvHijri = makeLabel("", 14f, R.color.text_primary, true).apply { gravity = android.view.Gravity.END; maxLines = 2; textAlignment = View.TEXT_ALIGNMENT_VIEW_END }
        hijriBlock.addView(tvHijri, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
        tvHijriArabic = makeRawLabel("", 17f, 0xFFD7B66B.toInt(), true).apply { gravity = android.view.Gravity.END; textAlignment = View.TEXT_ALIGNMENT_VIEW_END }
        hijriBlock.addView(tvHijriArabic, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
        calendarRow.addView(hijriBlock, LinearLayout.LayoutParams(0, -2, 1f))
        calendarCard.addView(calendarRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        content.addView(calendarCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(15) })

        // Premium emerald hero with gold accents and a clear primary action.
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0C4938.toInt(), 0xFF082B25.toInt(), 0xFF101D19.toInt())
            ).apply { cornerRadius = dp(26).toFloat(); setStroke(dp(1), 0x665BB99A) }
            setPadding(dp(20), dp(19), dp(20), dp(18))
            isClickable = true
            isFocusable = true
            setOnClickListener { bottomNav.selectedItemId = R.id.nav_quran }
        }
        val heroTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val heroCopy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        heroCopy.addView(makeRawLabel("RUANG IBADAH HARIAN", 10f, 0xFFD8C18A.toInt(), true))
        heroCopy.addView(makeRawLabel("Dekat dengan\nAl-Qur’an, setiap hari.", 23f, 0xFFF7F7F0.toInt(), true),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9) })
        heroCopy.addView(makeRawLabel("Luangkan waktu sejenak untuk membaca dan merenungi ayat-Nya.", 12f, 0xFFD0E2D9.toInt()),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        heroTop.addView(heroCopy, LinearLayout.LayoutParams(0, -2, 1f))
        val emblem = FrameLayout(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x223FC99A); setStroke(dp(1), 0x6687D8B4) }
        }
        emblem.addView(TextView(this).apply {
            text = "۞"
            textSize = 54f
            gravity = android.view.Gravity.CENTER
            setTextColor(0xFFE0C58A.toInt())
            typeface = Typeface.DEFAULT
        }, FrameLayout.LayoutParams(dp(82), dp(82), android.view.Gravity.CENTER))
        heroTop.addView(emblem, LinearLayout.LayoutParams(dp(88), dp(88)).apply { marginStart = dp(6) })
        hero.addView(heroTop)
        val heroBottom = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply { setColor(0x22FFFFFF); cornerRadius = dp(14).toFloat(); setStroke(dp(1), 0x335FD0A1) }
            setPadding(dp(13), dp(10), dp(13), dp(10))
        }
        heroBottom.addView(makeRawLabel("Buka Al-Qur’an", 13f, 0xFFF7F7F0.toInt(), true), LinearLayout.LayoutParams(0, -2, 1f))
        heroBottom.addView(makeRawLabel("MULAI  ›", 11f, 0xFFE0C58A.toInt(), true))
        hero.addView(heroBottom, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        // Wide Ramadan banner with the supplied artwork and a live day/hour/minute counter.
        val ramadanBanner = FrameLayout(this).apply {
            background = GradientDrawable().apply { setColor(0xFF0B3027.toInt()); cornerRadius = dp(20).toFloat() }
            clipToOutline = true
        }
        val ramadanArt = ImageView(this).apply {
            setImageResource(R.drawable.banner_ramadan)
            scaleType = ImageView.ScaleType.CENTER_CROP
            alpha = 0.96f
        }
        ramadanBanner.addView(ramadanArt, FrameLayout.LayoutParams(-1, dp(196)))
        val ramadanShade = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xEE062B22.toInt(), 0xB3062B22.toInt(), 0x16062B22.toInt()))
        }
        ramadanBanner.addView(ramadanShade, FrameLayout.LayoutParams(-1, dp(196)))
        val ramadanCopy = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(14), dp(12), dp(14))
        }
        ramadanCopy.addView(makeRawLabel("هِلَالُ رَمَضَان  ·  MENUJU RAMADAN", 15f, 0xFFFFE5A7.toInt(), true))
        tvRamadanYear = makeRawLabel("1448 H", 22f, 0xFFFFFFFF.toInt(), true)
        ramadanCopy.addView(tvRamadanYear, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        ramadanCopy.addView(makeRawLabel("Sambut Ramadan dengan ilmu, doa, dan amal terbaik.", 12f, 0xFFF0E9D7.toInt()),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        tvRamadan = makeRawLabel("Menghitung…", 14f, 0xFFFFE5A7.toInt(), true)
        ramadanCopy.addView(tvRamadan, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        val prepButton = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Lihat Persiapan  ›"
            textSize = 12f
            isAllCaps = false
            setTextColor(0xFF17382D.toInt())
            backgroundTintList = ColorStateList.valueOf(0xFFE5C477.toInt())
            cornerRadius = dp(22)
            minHeight = dp(38)
            setPadding(dp(14), 0, dp(14), 0)
            setOnClickListener { bottomNav.selectedItemId = R.id.nav_doa }
        }
        ramadanCopy.addView(prepButton, LinearLayout.LayoutParams(-2, dp(38)).apply { topMargin = dp(10) })
        ramadanBanner.addView(ramadanCopy, FrameLayout.LayoutParams(dp(260), dp(196), android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL))
        content.addView(ramadanBanner, LinearLayout.LayoutParams(-1, dp(196)).apply { topMargin = dp(16); bottomMargin = dp(10) })
        // Keep the existing Qur'an feature card unchanged, immediately below the Ramadan banner.
        content.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })

        // Live time card + Ramadan estimate.
        val timeCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = cardBackground()
            setPadding(dp(16), dp(13), dp(16), dp(13))
        }
        val timeCopy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        timeCopy.addView(makeLabel("WAKTU SEKARANG", 10f, R.color.text_secondary, true))
        tvClock = makeLabel("00:00", 27f, R.color.accent_text, true)
        timeCopy.addView(tvClock, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(2) })
        timeCard.addView(timeCopy, LinearLayout.LayoutParams(0, -2, 1f))
        timeCard.addView(makeLabel("Waktu lokal perangkat", 10f, R.color.text_secondary),
            LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(10) })
        content.addView(timeCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(20) })

        content.addView(makeLabel("Jelajahi fitur", 18f, R.color.text_primary, true),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val shortcuts = listOf(
            Triple("Al-Qur’an", "Baca & tadabbur", R.drawable.ic_quran) to R.id.nav_quran,
            Triple("Hadis Pilihan", "Nasihat Rasul", R.drawable.ic_hadis) to R.id.nav_hadis,
            Triple("Doa & Niat", "Doa harian dan niat ibadah", R.drawable.ic_doa) to R.id.nav_doa,
            Triple("Lainnya", "Fitur tambahan", R.drawable.ic_more) to R.id.nav_sholat
        )
        shortcuts.chunked(2).forEach { rowItems ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowItems.forEachIndexed { index, pair ->
                val item = pair.first
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    background = cardBackground()
                    setPadding(dp(11), dp(13), dp(9), dp(13))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { bottomNav.selectedItemId = pair.second }
                }
                val iconWrap = FrameLayout(this).apply {
                    background = GradientDrawable().apply { setColor(ContextCompat.getColor(this@MainActivity, R.color.accent_soft)); cornerRadius = dp(13).toFloat() }
                }
                iconWrap.addView(ImageView(this).apply {
                    setImageResource(item.third)
                    imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this@MainActivity, R.color.accent_text))
                }, FrameLayout.LayoutParams(dp(25), dp(25), android.view.Gravity.CENTER))
                tile.addView(iconWrap, LinearLayout.LayoutParams(dp(44), dp(44)))
                val copy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                copy.addView(makeLabel(item.first, 12f, R.color.text_primary, true))
                copy.addView(makeLabel(item.second, 10f, R.color.text_secondary), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
                tile.addView(copy, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(9) })
                tile.addView(makeLabel("›", 20f, R.color.accent_text, true))
                row.addView(tile, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    if (index == 0) marginEnd = dp(6) else marginStart = dp(6)
                })
            }
            if (rowItems.size == 1) row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            grid.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
        }
        content.addView(grid)

        // Resume reading card with persisted position.
        val continueCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@MainActivity, R.color.bg_card_alt))
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), ContextCompat.getColor(this@MainActivity, R.color.border_color))
            }
            setPadding(dp(15), dp(14), dp(15), dp(14))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val no = prefs.getInt("last_surah_no", 1)
                val meta = surahIndex.find { it.no == no } ?: surahIndex.firstOrNull()
                bottomNav.selectedItemId = R.id.nav_quran
                meta?.let { openSurah(it, prefs.getInt("last_surah_ayat", 1)) }
            }
        }
        val continueIcon = FrameLayout(this).apply {
            background = GradientDrawable().apply { setColor(ContextCompat.getColor(this@MainActivity, R.color.accent)); cornerRadius = dp(15).toFloat() }
            addView(ImageView(this@MainActivity).apply {
                setImageResource(R.drawable.ic_bookmark)
                imageTintList = ColorStateList.valueOf(0xFFFFFFFF.toInt())
            }, FrameLayout.LayoutParams(dp(25), dp(25), android.view.Gravity.CENTER))
        }
        continueCard.addView(continueIcon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val continueCopy = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        continueCopy.addView(makeLabel("LANJUTKAN BACAAN", 10f, R.color.accent_text, true))
        val continueName = makeLabel("Al-Fatihah · ayat 1", 14f, R.color.text_primary, true)
        val savedName = prefs.getString("last_surah_nama", "Al-Fatihah") ?: "Al-Fatihah"
        val savedAyah = prefs.getInt("last_surah_ayat", 1)
        continueName.text = "$savedName · ayat $savedAyah"
        tvHomeContinue = continueName
        continueCopy.addView(continueName, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        continueCard.addView(continueCopy, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(12) })
        continueCard.addView(makeLabel("LANJUT  ›", 10f, R.color.accent_text, true))
        content.addView(continueCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })

        val bookmarkCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = cardBackground()
            setPadding(dp(15), dp(13), dp(15), dp(13))
            isClickable = true
            isFocusable = true
            setOnClickListener { showBookmarksDialog() }
        }
        bookmarkCard.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_bookmark_filled)
            imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this@MainActivity, R.color.accent_text))
        }, LinearLayout.LayoutParams(dp(23), dp(23)))
        bookmarkCard.addView(makeLabel("Ayat tersimpan", 13f, R.color.text_primary, true),
            LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(11) })
        val bookmarkCount = makeLabel("${bookmarks.size} ayat  ›", 11f, R.color.accent_text, true)
        tvHomeBookmarkCount = bookmarkCount
        bookmarkCard.addView(bookmarkCount)
        content.addView(bookmarkCard, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        val prayerPreview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        homePrayerSection = prayerPreview
        val prayerTop = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        prayerTop.addView(makeLabel("JADWAL SHOLAT", 10f, R.color.accent_text, true), LinearLayout.LayoutParams(0, -2, 1f))
        prayerTop.addView(makeLabel("JADWAL HARI INI", 10f, R.color.text_secondary, true))
        prayerPreview.addView(prayerTop)
        val homePrayerCity = makeLabel("$prayerCity · Waktu ibadah hari ini", 14f, R.color.text_primary, true)
        tvHomePrayerCity = homePrayerCity
        prayerPreview.addView(homePrayerCity, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
        prayerPreview.addView(makeLabel("Lokasi jadwal sholat", 11f, R.color.text_secondary),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })
        val countdownPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0C4938.toInt(), 0xFF092B25.toInt())).apply {
                cornerRadius = dp(17).toFloat(); setStroke(dp(1), 0x665BB99A)
            }
            setPadding(dp(15), dp(13), dp(15), dp(13))
        }
        countdownPanel.addView(makeRawLabel("WAKTU SHOLAT BERIKUTNYA", 11f, 0xFFD8C18A.toInt(), true))
        val countdownRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        tvHomePrayerCountdown = makeRawLabel("--:--:--", 23f, 0xFFFFE5A7.toInt(), true).apply { gravity = android.view.Gravity.END }
        tvNextPrayerName = makeRawLabel("Memuat jadwal…", 18f, 0xFFFFFFFF.toInt(), true)
        countdownRow.addView(tvNextPrayerName, LinearLayout.LayoutParams(0, -2, 1f))
        countdownRow.addView(tvHomePrayerCountdown, LinearLayout.LayoutParams(-2, -2))
        countdownPanel.addView(countdownRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        prayerPreview.addView(countdownPanel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(11) })
        content.addView(prayerPreview, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })

        scroll.addView(content)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        return outer
    }

    private fun showBookmarksDialog() {
        val saved = bookmarks.toList().sortedWith(compareBy<String> { it.substringBefore(":").toIntOrNull() ?: 0 }.thenBy { it.substringAfter(":").toIntOrNull() ?: 0 })
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(8), dp(18), dp(8)) }
        lateinit var dialog: AlertDialog
        if (saved.isEmpty()) {
            body.addView(makeLabel("Belum ada ayat yang disimpan. Ketuk ikon bookmark saat membaca Al-Qur’an untuk menyimpan ayat.", 14f, R.color.text_secondary))
        } else {
            saved.forEach { key ->
                val surahNo = key.substringBefore(":").toIntOrNull() ?: return@forEach
                val ayahNo = key.substringAfter(":").toIntOrNull() ?: return@forEach
                val meta = surahIndex.find { it.no == surahNo } ?: return@forEach
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground()
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        dialog.dismiss()
                        prefs.edit().putInt("last_surah_ayat", ayahNo).apply()
                        openSurah(meta, ayahNo)
                    }
                }
                row.addView(makeLabel("${meta.nama} · Ayat $ayahNo", 14f, R.color.text_primary, true))
                row.addView(makeLabel("${meta.arti} · ${meta.turun}", 11f, R.color.text_secondary), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
                body.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
            }
        }
        val scroll = ScrollView(this).apply { addView(body) }
        dialog = AlertDialog.Builder(this).setTitle("Ayat Tersimpan (${saved.size})").setView(scroll)
            .setPositiveButton("Tutup", null).create()
        dialog.show()
    }

    private fun createPrayerDashboard(): LinearLayout {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        tvPrayerCity = makeLabel("Lokasi: $prayerAreaLabel", 17f, R.color.text_primary, true)
        header.addView(tvPrayerCity)
        tvPrayerStatus = makeLabel("Memuat jadwal...", 12f, R.color.text_secondary)
        header.addView(tvPrayerStatus, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        content.addView(header)
        // Countdown is shown directly in the prayer schedule screen, above today's rows.
        val nextPrayerPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF0C4938.toInt(), 0xFF092B25.toInt())).apply {
                cornerRadius = dp(17).toFloat(); setStroke(dp(1), 0x665BB99A)
            }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        nextPrayerPanel.addView(makeRawLabel("WAKTU SHOLAT BERIKUTNYA", 11f, 0xFFD8C18A.toInt(), true))
        val nextPrayerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        tvPrayerDashboardNextName = makeRawLabel("Memuat jadwal…", 17f, 0xFFFFFFFF.toInt(), true)
        tvPrayerDashboardCountdown = makeRawLabel("00.00.00", 24f, 0xFFFFE5A7.toInt(), true).apply {
            gravity = android.view.Gravity.END
        }
        nextPrayerRow.addView(tvPrayerDashboardNextName, LinearLayout.LayoutParams(0, -2, 1f))
        nextPrayerRow.addView(tvPrayerDashboardCountdown, LinearLayout.LayoutParams(-2, -2))
        nextPrayerPanel.addView(nextPrayerRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        content.addView(nextPrayerPanel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        prayerRows = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        content.addView(prayerRows, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        content.addView(makeLabel("Jadwal dihitung offline dengan koordinat wilayah dan metode sudut Kemenag RI.", 11f, R.color.text_secondary).apply { setPadding(dp(4), dp(12), dp(4), dp(8)) })
        scroll.addView(content)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        renderPrayerRows(null)
        return outer
    }

    private fun createKitabDashboard(): LinearLayout {
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(18), dp(16), dp(24)) }
        outer.addView(makeLabel("Fitur lainnya", 20f, R.color.text_primary, true), LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
        val tiles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER }
        fun addTile(symbol: String, name: String, click: () -> Unit) {
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER
                isClickable = true; isFocusable = true; setOnClickListener { click() }
                background = GradientDrawable().apply { setColor(ContextCompat.getColor(this@MainActivity, R.color.bg_card)); cornerRadius = dp(15).toFloat(); setStroke(dp(1), ContextCompat.getColor(this@MainActivity, R.color.border_color)) }
                setPadding(dp(10), dp(12), dp(10), dp(10))
            }
            val icon = FrameLayout(this).apply {
                background = GradientDrawable().apply { setColor(ContextCompat.getColor(this@MainActivity, R.color.accent_soft)); cornerRadius = dp(9).toFloat() }
                addView(TextView(this@MainActivity).apply { text = symbol; textSize = 20f; gravity = android.view.Gravity.CENTER; setTextColor(ContextCompat.getColor(this@MainActivity, R.color.accent_text)) }, FrameLayout.LayoutParams(dp(38), dp(38), android.view.Gravity.CENTER))
            }
            tile.addView(icon, LinearLayout.LayoutParams(dp(40), dp(40)))
            tile.addView(makeLabel(name, 12f, R.color.text_primary, true).apply { gravity = android.view.Gravity.CENTER }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
            tiles.addView(tile, LinearLayout.LayoutParams(0, dp(82), 1f).apply { marginEnd = dp(8) })
        }
        addTile("▦", "Kalender") { showCalendarPage() }
        addTile("＋", "Kalkulator") { showCalculatorPage() }
        outer.addView(tiles, LinearLayout.LayoutParams(-1, -2))
        return outer
    }

    private var calendarMonth = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
    private val holidayNames = mapOf(
        "2026-12-25" to "Hari Raya Natal", "2027-01-01" to "Tahun Baru Masehi",
        "2027-05-01" to "Hari Buruh Internasional", "2027-06-01" to "Hari Lahir Pancasila",
        "2027-08-17" to "Hari Kemerdekaan RI", "2027-12-25" to "Hari Raya Natal"
    )
    private val hijriMonthNames = arrayOf("Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir", "Rajab", "Syaban", "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah")

    private fun showCalendarPage() {
        try {
            renderCalendarPage()
        } catch (e: Exception) {
            Toast.makeText(this, "Kalender gagal dibuka. Silakan coba lagi.", Toast.LENGTH_LONG).show()
            kitabDashboard.removeAllViews()
            kitabDashboard.addView(createKitabDashboard())
        }
    }

    private fun renderCalendarPage() {
        kitabDashboard.removeAllViews(); kitabDashboard.setPadding(dp(14), dp(10), dp(14), dp(20))
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        val back = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "‹"; isAllCaps = false; textSize = 23f; minWidth = dp(48); setPadding(0,0,0,0)
            setOnClickListener { kitabDashboard.removeAllViews(); kitabDashboard.addView(createKitabDashboard()) }
        }
        top.addView(back, LinearLayout.LayoutParams(dp(48), dp(46)))
        top.addView(makeLabel("Kalender Masehi & Hijriah", 19f, R.color.text_primary, true), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(10) })
        kitabDashboard.addView(top, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = cardBackground(); setPadding(dp(10), dp(14), dp(10), dp(12)) }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        fun monthButton(symbol: String, action: () -> Unit) = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = symbol; isAllCaps = false; textSize = 23f; minWidth = dp(46); setPadding(0,0,0,0); setOnClickListener { action() }
        }
        val prev = monthButton("‹") { calendarMonth.add(Calendar.MONTH, -1); showCalendarPage() }
        val next = monthButton("›") { calendarMonth.add(Calendar.MONTH, 1); showCalendarPage() }
        val hcal = runCatching { IslamicCalendar().apply { timeInMillis = calendarMonth.timeInMillis } }.getOrNull()
        val monthTitle = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER }
        monthTitle.addView(makeLabel(SimpleDateFormat("MMMM yyyy", Locale("id", "ID")).format(calendarMonth.time), 20f, R.color.text_primary, true).apply { gravity = android.view.Gravity.CENTER })
        monthTitle.addView(makeLabel(hcal?.let { "${hijriMonthNames[it.get(Calendar.MONTH).coerceIn(0,11)]} ${it.get(Calendar.YEAR)} H" } ?: "Kalender Hijriah", 13f, R.color.accent_text, true).apply { gravity = android.view.Gravity.CENTER }, LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(3) })
        head.addView(prev, LinearLayout.LayoutParams(dp(48), dp(48)))
        head.addView(monthTitle, LinearLayout.LayoutParams(0,-2,1f))
        head.addView(next, LinearLayout.LayoutParams(dp(48), dp(48)))
        card.addView(head, LinearLayout.LayoutParams(-1,-2).apply { bottomMargin = dp(14) })

        val week = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Senin","Selasa","Rabu","Kamis","Jumat","Sabtu","Minggu").forEachIndexed { i, name ->
            week.addView(makeLabel(name, 10f, if(i==4) 0xFF49A878.toInt() else R.color.text_secondary, true).apply { gravity = android.view.Gravity.CENTER; maxLines=1 }, LinearLayout.LayoutParams(0, dp(32), 1f))
        }
        card.addView(week)
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val first = calendarMonth.clone() as Calendar
        val offset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val maxDay = first.getActualMaximum(Calendar.DAY_OF_MONTH)
        val rows = ((offset + maxDay + 6) / 7)
        val today = Calendar.getInstance()
        val pasaran = arrayOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")
        val anchor = Calendar.getInstance().apply { clear(); set(2000, Calendar.JANUARY, 1, 12, 0) }
        for (r in 0 until rows) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0..6) {
                val day = r * 7 + c - offset + 1
                val cell = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = android.view.Gravity.CENTER; setPadding(dp(1), dp(5), dp(1), dp(5)) }
                if (day in 1..maxDay) {
                    val date = (calendarMonth.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, day); set(Calendar.HOUR_OF_DAY,12) }
                    val hijri = runCatching { IslamicCalendar().apply { timeInMillis = date.timeInMillis } }.getOrNull()
                    val key = String.format(Locale.ROOT, "%04d-%02d-%02d", date.get(Calendar.YEAR), date.get(Calendar.MONTH)+1, day)
                    val isToday = date.get(Calendar.YEAR)==today.get(Calendar.YEAR) && date.get(Calendar.DAY_OF_YEAR)==today.get(Calendar.DAY_OF_YEAR)
                    val isHoliday = holidayNames.containsKey(key)
                    val delta = ((date.timeInMillis - anchor.timeInMillis) / 86400000L).toInt()
                    val market = pasaran[((delta % 5) + 5) % 5]
                    val bg = when { isToday -> 0x44E7C65F; isHoliday -> 0x33E35D63; c==4 -> 0x223BAA72; else -> 0x00000000 }
                    cell.background = GradientDrawable().apply { setColor(bg); cornerRadius = dp(9).toFloat(); if(isToday) setStroke(dp(1), 0x88D6AC43.toInt()) }
                    val color = when { isToday -> 0xFFE0B84F.toInt(); isHoliday -> 0xFFE36B70.toInt(); c==4 -> 0xFF45A979.toInt(); else -> ContextCompat.getColor(this@MainActivity,R.color.text_primary) }
                    cell.addView(makeRawLabel(day.toString(), 19f, color, true).apply { gravity=android.view.Gravity.CENTER })
                    cell.addView(makeRawLabel(market, 9f, if(c==4) 0xFF45A979.toInt() else ContextCompat.getColor(this@MainActivity,R.color.text_secondary), true).apply { gravity=android.view.Gravity.CENTER }, LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(2) })
                    cell.addView(makeRawLabel(hijri?.let { "${it.get(Calendar.DAY_OF_MONTH)} ${hijriMonthNames[it.get(Calendar.MONTH).coerceIn(0,11)].take(3)}" } ?: "", 8f, ContextCompat.getColor(this@MainActivity,R.color.text_secondary)).apply { gravity=android.view.Gravity.CENTER; maxLines=1 }, LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(2) })
                }
                row.addView(cell, LinearLayout.LayoutParams(0, dp(88), 1f).apply { setMargins(dp(1),dp(2),dp(1),dp(2)) })
            }
            grid.addView(row, LinearLayout.LayoutParams(-1,-2))
        }
        card.addView(grid)
        val legend = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=android.view.Gravity.CENTER_VERTICAL; setPadding(0,dp(12),0,dp(5)) }
        fun legendItem(color:Int,label:String) { val dot=View(this).apply { background=GradientDrawable().apply { shape=GradientDrawable.OVAL; setColor(color) } }; legend.addView(dot,LinearLayout.LayoutParams(dp(9),dp(9)).apply{marginEnd=dp(4)}); legend.addView(makeLabel(label,10f,R.color.text_secondary),LinearLayout.LayoutParams(-2,-2).apply{marginEnd=dp(12)}) }
        legendItem(0xFF45A979.toInt(),"Jumat"); legendItem(0xFFE36B70.toInt(),"Libur"); legendItem(0xFFE0B84F.toInt(),"Hari ini")
        card.addView(legend)
        card.addView(makeLabel("Pasaran Jawa · Tanggal Hijriah", 10f, R.color.text_secondary))
        kitabDashboard.addView(card, LinearLayout.LayoutParams(-1,-2))
        val holidayTitle = makeLabel("Keterangan hari libur", 16f, R.color.text_primary, true)
        kitabDashboard.addView(holidayTitle, LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(16); bottomMargin=dp(8) })
        val monthHolidays = holidayNames.filterKeys { it.startsWith(String.format(Locale.ROOT,"%04d-%02d",calendarMonth.get(Calendar.YEAR),calendarMonth.get(Calendar.MONTH)+1)) }.toList().sortedBy { it.first }
        if(monthHolidays.isEmpty()) kitabDashboard.addView(makeLabel("Tidak ada tanggal merah nasional yang tercatat untuk bulan ini.",12f,R.color.text_secondary))
        monthHolidays.forEach { (key,name) ->
            val parts=key.split("-"); val line=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=android.view.Gravity.CENTER_VERTICAL; background=cardBackground(); setPadding(dp(12),dp(10),dp(12),dp(10)) }
            line.addView(makeLabel("${parts[2].toInt()} ${SimpleDateFormat("MMMM", Locale("id", "ID")).format(calendarMonth.time)}",13f,0xFFE36B70.toInt(),true),LinearLayout.LayoutParams(dp(112),-2))
            line.addView(makeLabel(name,12f,R.color.text_primary),LinearLayout.LayoutParams(0,-2,1f))
            kitabDashboard.addView(line,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(6)})
        }
    }

    private var calculatorMode = 0
    private var calculatorExpression = ""
    private var calculatorDegrees = true

    private fun showCalculatorPage() {
        kitabDashboard.removeAllViews()
        kitabDashboard.setPadding(dp(12), dp(8), dp(12), dp(18))
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        top.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "‹"; textSize = 23f; isAllCaps = false; minWidth = dp(44)
            setOnClickListener { kitabDashboard.removeAllViews(); kitabDashboard.addView(createKitabDashboard()) }
        }, LinearLayout.LayoutParams(dp(46), dp(44)))
        top.addView(makeLabel("Kalkulator", 20f, R.color.text_primary, true), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(8) })
        root.addView(top)

        val tabs = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; background = roundedPanel(0xFF292526.toInt(), 28f); setPadding(dp(3), dp(3), dp(3), dp(3)) }
        val tabNames = listOf("123  Angka", "ƒx  Ilmiah", "↔  Konversi")
        fun renderMode(mode: Int) {
            calculatorMode = mode
            tabs.removeAllViews()
            tabNames.forEachIndexed { index, label ->
                val b = TextView(this).apply {
                    text = label; textSize = 12f; gravity = android.view.Gravity.CENTER; setPadding(dp(5), dp(12), dp(5), dp(12))
                    setTextColor(if (index == mode) 0xFF211B16.toInt() else 0xFFE8E1DA.toInt())
                    background = if (index == mode) roundedPanel(0xFFE8D2BC.toInt(), 24f) else null
                    isClickable = true; isFocusable = true; setOnClickListener { renderMode(index) }
                }
                tabs.addView(b, LinearLayout.LayoutParams(0, dp(44), 1f))
            }
            root.removeViews(2, root.childCount - 2)
            if (mode == 2) buildUnitConverter(root) else buildKeypad(root, mode == 1)
        }
        root.addView(tabs, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14); bottomMargin = dp(12) })
        kitabDashboard.addView(root, LinearLayout.LayoutParams(-1, -1))
        renderMode(calculatorMode)
    }

    private fun roundedPanel(color: Int, radius: Float): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius.toInt()).toFloat()
    }

    private fun buildKeypad(root: LinearLayout, scientific: Boolean) {
        val displayCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = roundedPanel(0xFF1D1A19.toInt(), 22f)
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        val history = makeLabel("", 12f, R.color.text_secondary)
        val display = makeLabel(if (calculatorExpression.isBlank()) "0" else calculatorExpression, 34f, R.color.text_primary, true).apply {
            gravity = android.view.Gravity.END or android.view.Gravity.CENTER_VERTICAL; maxLines = 2
        }
        displayCard.addView(history, LinearLayout.LayoutParams(-1, dp(22)))
        displayCard.addView(display, LinearLayout.LayoutParams(-1, dp(76)))
        root.addView(displayCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        if (scientific) {
            val scientificRows = listOf(listOf("√", "π", "^", "!"), listOf("Rad/Deg", "sin", "cos", "tan"), listOf("Inv", "e", "ln", "log"))
            scientificRows.forEach { row ->
                val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row.forEach { key -> line.addView(calcKey(key, true) {
                    when (key) {
                        "Rad/Deg" -> { calculatorDegrees = !calculatorDegrees; Toast.makeText(this, if (calculatorDegrees) "Mode derajat" else "Mode radian", Toast.LENGTH_SHORT).show() }
                        "Inv" -> calculatorExpression += "inv("
                        "π" -> calculatorExpression += "pi"
                        "√" -> calculatorExpression += "sqrt("
                        "e" -> calculatorExpression += "e"
                        "!" -> calculatorExpression += "!"
                        "^" -> calculatorExpression += "^"
                        else -> calculatorExpression += "$key("
                    }
                    display.text = calculatorExpression.ifBlank { "0" }
                }, LinearLayout.LayoutParams(0, dp(48), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) }) }
                root.addView(line)
            }
        }
        val rows = listOf(listOf("AC", "(", ")", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "−"), listOf("1", "2", "3", "+"), listOf("0", ",", "⌫", "="))
        rows.forEach { row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEach { key ->
                line.addView(calcKey(key, key in listOf("AC", "÷", "×", "−", "+", "=")) {
                    when (key) {
                        "AC" -> calculatorExpression = ""
                        "⌫" -> if (calculatorExpression.isNotEmpty()) calculatorExpression = calculatorExpression.dropLast(1)
                        "=" -> try {
                            val result = evaluateScientific(calculatorExpression, calculatorDegrees)
                            history.text = calculatorExpression
                            calculatorExpression = formatCalc(result)
                        } catch (_: Exception) { Toast.makeText(this, "Periksa ekspresi perhitungan", Toast.LENGTH_SHORT).show() }
                        else -> calculatorExpression += when (key) { "×" -> "*"; "÷" -> "/"; "−" -> "-"; "," -> "."; else -> key }
                    }
                    display.text = calculatorExpression.ifBlank { "0" }
                }, LinearLayout.LayoutParams(0, dp(if (scientific) 54 else 62), 1f).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) })
            }
            root.addView(line)
        }
    }

    private fun calcKey(label: String, accent: Boolean, action: () -> Unit): TextView = TextView(this).apply {
        text = label; textSize = if (label.length > 5) 12f else 21f; gravity = android.view.Gravity.CENTER
        setTextColor(if (label == "=") 0xFF241A12.toInt() else 0xFFF3EDE7.toInt())
        background = roundedPanel(when { label == "=" -> 0xFFE7C6A5.toInt(); accent -> 0xFF51443B.toInt(); else -> 0xFF302D2E.toInt() }, 22f)
        isClickable = true; isFocusable = true; setOnClickListener { action() }
    }

    private fun buildUnitConverter(root: LinearLayout) {
        val categories = linkedMapOf(
            "Panjang" to listOf("m", "km", "cm", "mm", "ft", "in", "yd", "mi"),
            "Berat" to listOf("kg", "g", "mg", "lb", "oz", "ton"),
            "Suhu" to listOf("°C", "°F", "K"),
            "Volume" to listOf("L", "mL", "m³", "gal", "cup"),
            "Kecepatan" to listOf("m/s", "km/j", "mph", "knot"),
            "Waktu" to listOf("detik", "menit", "jam", "hari", "minggu"),
            "Luas" to listOf("m²", "km²", "cm²", "ha", "ft²"),
            "Data" to listOf("B", "KB", "MB", "GB", "TB", "KiB", "MiB", "GiB"),
            "Energi" to listOf("J", "kJ", "kal", "kkal", "kWh"),
            "Tekanan" to listOf("Pa", "kPa", "bar", "atm", "psi"),
            "Sudut" to listOf("deg", "rad", "grad"),
            "Gaya" to listOf("N", "kN", "lbf", "kgf")
        )
        val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = roundedPanel(0xFF211E1D.toInt(), 20f); setPadding(dp(14), dp(14), dp(14), dp(14)) }
        card.addView(makeLabel("Pilih kategori konversi", 15f, R.color.text_primary, true))
        val cat = android.widget.Spinner(this)
        cat.adapter = android.widget.ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories.keys.toList())
        card.addView(cat, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(6) })
        val amount = EditText(this).apply { hint = "Masukkan nilai"; textSize = 23f; setText("1"); inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED; setTextColor(0xFFFFFFFF.toInt()) }
        card.addView(amount, LinearLayout.LayoutParams(-1, dp(62)).apply { topMargin = dp(12) })
        val from = android.widget.Spinner(this); val to = android.widget.Spinner(this)
        fun setUnits(index: Int) {
            val units = categories.values.elementAt(index)
            val adapter = android.widget.ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, units)
            from.adapter = adapter; to.adapter = adapter
            if (units.size > 1) to.setSelection(1)
        }
        cat.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) = setUnits(position)
        }
        val unitRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
        unitRow.addView(from, LinearLayout.LayoutParams(0, dp(52), 1f)); unitRow.addView(makeLabel("→", 20f, R.color.accent_text, true).apply { gravity = android.view.Gravity.CENTER }, LinearLayout.LayoutParams(dp(34), dp(52))); unitRow.addView(to, LinearLayout.LayoutParams(0, dp(52), 1f))
        card.addView(unitRow)
        val result = makeLabel("Hasil konversi akan tampil di sini", 18f, R.color.text_primary, true)
        card.addView(MaterialButton(this).apply { text = "Konversi"; isAllCaps = false; setOnClickListener {
            val value = amount.text.toString().toDoubleOrNull()
            if (value == null) { result.text = "Masukkan angka yang valid"; return@setOnClickListener }
            val category = cat.selectedItem.toString(); val a = from.selectedItem.toString(); val b = to.selectedItem.toString()
            try { result.text = "${formatCalc(convertUnit(value, category, a, b))} $b" } catch (_: Exception) { result.text = "Konversi tidak tersedia" }
        } }, LinearLayout.LayoutParams(-1, dp(50)).apply { topMargin = dp(12) })
        card.addView(result, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        root.addView(card, LinearLayout.LayoutParams(-1, -2))
    }

    private fun convertUnit(v: Double, category: String, from: String, to: String): Double {
        if (from == to) return v
        if (category == "Suhu") {
            val c = when (from) { "°F" -> (v - 32) * 5 / 9; "K" -> v - 273.15; else -> v }
            return when (to) { "°F" -> c * 9 / 5 + 32; "K" -> c + 273.15; else -> c }
        }
        val factors = mapOf(
            "Panjang" to mapOf("m" to 1.0, "km" to 1000.0, "cm" to .01, "mm" to .001, "ft" to .3048, "in" to .0254, "yd" to .9144, "mi" to 1609.344),
            "Berat" to mapOf("kg" to 1.0, "g" to .001, "mg" to .000001, "lb" to .45359237, "oz" to .0283495, "ton" to 1000.0),
            "Volume" to mapOf("L" to 1.0, "mL" to .001, "m³" to 1000.0, "gal" to 3.78541, "cup" to .236588),
            "Kecepatan" to mapOf("m/s" to 1.0, "km/j" to .2777778, "mph" to .44704, "knot" to .514444),
            "Waktu" to mapOf("detik" to 1.0, "menit" to 60.0, "jam" to 3600.0, "hari" to 86400.0, "minggu" to 604800.0),
            "Luas" to mapOf("m²" to 1.0, "km²" to 1e6, "cm²" to .0001, "ha" to 10000.0, "ft²" to .092903),
            "Data" to mapOf("B" to 1.0, "KB" to 1000.0, "MB" to 1e6, "GB" to 1e9, "TB" to 1e12, "KiB" to 1024.0, "MiB" to 1048576.0, "GiB" to 1073741824.0),
            "Energi" to mapOf("J" to 1.0, "kJ" to 1000.0, "kal" to 4.184, "kkal" to 4184.0, "kWh" to 3600000.0),
            "Tekanan" to mapOf("Pa" to 1.0, "kPa" to 1000.0, "bar" to 100000.0, "atm" to 101325.0, "psi" to 6894.757),
            "Sudut" to mapOf("deg" to 1.0, "rad" to 57.2957795, "grad" to .9),
            "Gaya" to mapOf("N" to 1.0, "kN" to 1000.0, "lbf" to 4.44822, "kgf" to 9.80665)
        )
        val f = factors[category] ?: error("unsupported")
        return v * (f[from] ?: error("unsupported")) / (f[to] ?: error("unsupported"))
    }

    private fun formatCalc(value: Double): String = if (!value.isFinite()) "Error" else if (value == value.toLong().toDouble()) value.toLong().toString() else String.format(Locale.US, "%.10f", value).trimEnd('0').trimEnd('.')

    private fun evaluateScientific(source: String, degrees: Boolean): Double {
        class Parser(private val s: String) {
            private val tokens = Regex("(?:\\d+(?:\\.\\d*)?|\\.\\d+)|[A-Za-z]+|[()+*/^!%,-]").findAll(s.replace(" ", "")).map { it.value }.toList()
            private var p = 0
            fun parse(): Double { require(tokens.isNotEmpty()); val x = expr(); require(p == tokens.size && x.isFinite()); return x }
            private fun expr(): Double { var x = term(); while (p < tokens.size && tokens[p] in listOf("+", "-")) { val op=tokens[p++]; val y=term(); x=if(op=="+") x+y else x-y }; return x }
            private fun term(): Double { var x = power(); while (p < tokens.size && tokens[p] in listOf("*", "/")) { val op=tokens[p++]; val y=power(); require(op!="/" || y!=0.0); x=if(op=="*") x*y else x/y }; return x }
            private fun power(): Double { var x=unary(); if(p<tokens.size && tokens[p]=="^") { p++; x=x.pow(power()) }; return x }
            private fun unary(): Double { if(p<tokens.size && tokens[p]=="-") { p++; return -unary() }; if(p<tokens.size && tokens[p]=="+") { p++; return unary() }; return postfix() }
            private fun postfix(): Double { var x=primary(); while(p<tokens.size && tokens[p] in listOf("!", "%")) { val op=tokens[p++]; x=if(op=="%") x/100.0 else factorial(x) }; return x }
            private fun primary(): Double {
                require(p<tokens.size); val t=tokens[p++]
                if(t=="(") { val x=expr(); require(p<tokens.size && tokens[p++]==")"); return x }
                val n=t.toDoubleOrNull(); if(n!=null) return n
                if(t=="pi") return Math.PI; if(t=="e") return Math.E
                if(t=="inv") { require(p<tokens.size && tokens[p++]=="("); val x=expr(); require(p<tokens.size && tokens[p++]==")"); return 1.0/x }
                require(p<tokens.size && tokens[p++]=="("); val x=expr(); require(p<tokens.size && tokens[p++]==")")
                val angle=if(degrees) Math.toRadians(x) else x
                return when(t) { "sqrt" -> kotlin.math.sqrt(x); "sin" -> kotlin.math.sin(angle); "cos" -> kotlin.math.cos(angle); "tan" -> kotlin.math.tan(angle); "ln" -> kotlin.math.ln(x); "log" -> kotlin.math.log10(x); else -> error("function") }
            }
            private fun factorial(x: Double): Double { require(x>=0 && x<=170 && x%1.0==0.0); var r=1.0; for(i in 2..x.toInt()) r*=i; return r }
        }
        return Parser(source.lowercase(Locale.ROOT)).parse()
    }

    private fun evaluateBasic(expression: String): Double {
        class Parser(private val source: String) {
            private val tokens = Regex("\\d+(?:\\.\\d+)?|[()+*/-]").findAll(source.replace(" ", "")).map { it.value }.toList()
            private var pos = 0
            fun parse(): Double { require(tokens.isNotEmpty()); val value = expression(); require(pos == tokens.size && value.isFinite()); return value }
            private fun expression(): Double { var value = term(); while (pos < tokens.size && tokens[pos] in listOf("+", "-")) { val op=tokens[pos++]; val n=term(); value=if(op=="+") value+n else value-n }; return value }
            private fun term(): Double { var value = factor(); while (pos < tokens.size && tokens[pos] in listOf("*", "/")) { val op=tokens[pos++]; val n=factor(); require(op!="/" || n!=0.0); value=if(op=="*") value*n else value/n }; return value }
            private fun factor(): Double { if(pos<tokens.size && tokens[pos]=="-") { pos++; return -factor() }; if(pos<tokens.size && tokens[pos]=="(") { pos++; val v=expression(); require(pos<tokens.size && tokens[pos++]==")"); return v }; require(pos<tokens.size); return tokens[pos++].toDouble() }
        }
        return Parser(expression).parse()
    }

    private fun updateGreeting() {
        if (!::tvGreeting.isInitialized) return
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when (hour) {
            in 0..9 -> "Selamat Pagi 🌅"
            in 10..14 -> "Selamat Siang ☀️"
            in 15..17 -> "Selamat Sore 🌇"
            else -> "Selamat Malam 🌙"
        }
        if (tvGreeting.text.toString() != greeting) tvGreeting.text = greeting
    }

    private fun updateCalendarLabels() {
        if (!::tvDate.isInitialized) return

        val now = Date()
        val dayKey = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(now)
        val lat = prefs.getString("prayer_lat", null)?.toDoubleOrNull()
        val lon = prefs.getString("prayer_lon", null)?.toDoubleOrNull()
        val afterMaghrib = if (lat != null && lon != null) {
            val t = PrayerTimesCalculator.calculate(lat, lon)["maghrib"]!!.split(":")
            val boundary = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, t[0].toInt()); set(Calendar.MINUTE, t[1].toInt()); set(Calendar.SECOND, 0) }
            System.currentTimeMillis() >= boundary.timeInMillis
        } else false
        val calendarKey = "$dayKey:$afterMaghrib"
        if (calendarKey == lastCalendarUpdateKey) return
        lastCalendarUpdateKey = calendarKey
        tvDate.text = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(now)

        // Use one ICU Islamic calendar implementation for both the displayed Hijri
        // date and the Ramadan estimate. Normalize all fields to local midnight so
        // seconds/milliseconds from the live clock can never change the day count.
        val hijriToday = IslamicCalendar().apply {
            timeInMillis = now.time
            if (afterMaghrib) add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val hijriMonths = arrayOf("Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir", "Jumadil Awal", "Jumadil Akhir", "Rajab", "Syaban", "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah")
        val hijriMonthsArabic = arrayOf("مُحَرَّم", "صَفَر", "رَبِيع الأَوَّل", "رَبِيع الآخِر", "جُمَادَى الأُولَى", "جُمَادَى الآخِرَة", "رَجَب", "شَعْبَان", "رَمَضَان", "شَوَّال", "ذُو القَعْدَة", "ذُو الحِجَّة")
        val hijriMonth = hijriToday.get(Calendar.MONTH).coerceIn(0, hijriMonths.lastIndex)
        val hijriDay = hijriToday.get(Calendar.DAY_OF_MONTH)
        fun arabicDigits(value: String): String = value.map { ch ->
            if (ch in '0'..'9') "٠١٢٣٤٥٦٧٨٩"[ch - '0'] else ch
        }.joinToString("")
        tvHijri.text = "$hijriDay ${hijriMonths[hijriMonth]} ${hijriToday.get(Calendar.YEAR)} H"
        tvHijriArabic.text = "${arabicDigits(hijriDay.toString())} ${hijriMonthsArabic[hijriMonth]} · ${arabicDigits(hijriToday.get(Calendar.YEAR).toString())} هـ"

    }

    private fun updateRamadanCountdown() {
        if (!::tvRamadan.isInitialized) return
        val nowMillis = System.currentTimeMillis()
        val today = IslamicCalendar().apply {
            timeInMillis = nowMillis
            val lat = prefs.getString("prayer_lat", null)?.toDoubleOrNull()
            val lon = prefs.getString("prayer_lon", null)?.toDoubleOrNull()
            if (lat != null && lon != null) {
                val parts = PrayerTimesCalculator.calculate(lat, lon)["maghrib"]!!.split(":")
                val maghrib = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, parts[0].toInt()); set(Calendar.MINUTE, parts[1].toInt()); set(Calendar.SECOND, 0)
                }
                if (nowMillis >= maghrib.timeInMillis) add(Calendar.DAY_OF_MONTH, 1)
            }
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val inRamadan = today.get(Calendar.MONTH) == 8
        val nextRamadan = (today.clone() as IslamicCalendar).apply {
            set(Calendar.MONTH, 8)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (!inRamadan && timeInMillis <= nowMillis) add(Calendar.YEAR, 1)
        }
        val days = if (inRamadan) 0 else
            (nextRamadan.get(android.icu.util.Calendar.JULIAN_DAY) - today.get(android.icu.util.Calendar.JULIAN_DAY)).coerceAtLeast(0)
        val remaining = if (inRamadan) 0L else (nextRamadan.timeInMillis - nowMillis).coerceAtLeast(0L)
        val totalMinutes = remaining / 60_000L
        val hours = (totalMinutes / 60L) % 24L
        val minutes = totalMinutes % 60L
        tvRamadanYear.text = "${nextRamadan.get(Calendar.YEAR)} H"
        tvRamadan.text = if (remaining == 0L) "رَمَضَانُ مُبَارَكٌ · Ramadan Mubarak" else
            "$days hari  ·  ${hours} jam  ·  ${minutes} menit lagi"
    }

    private fun showCitySetupDialog() {
        val field = EditText(this).apply {
            setText(prayerCity)
            hint = "Contoh: Blitar"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        }
        AlertDialog.Builder(this)
            .setTitle("Atur lokasi jadwal sholat")
            .setMessage("Masukkan kecamatan, kabupaten, atau kota. Lokasi akan dicari koordinatnya untuk menghitung jadwal secara offline.")
            .setView(field)
            .setPositiveButton("Simpan kota") { _, _ ->
                val city = field.text.toString().trim()
                if (city.isNotEmpty()) savePrayerCity(city)
            }
            .setNeutralButton("Gunakan lokasi") { _, _ -> requestPrayerLocation() }
            .setNegativeButton("Nanti", null)
            .show()
    }

    private fun savePrayerCity(city: String, resolvedAreaLabel: String? = null, latitude: Double? = null, longitude: Double? = null) {
        val entered = city.trim().replace(Regex("^(Kecamatan|Kota|Kabupaten)\\s+", RegexOption.IGNORE_CASE), "").trim()
        prayerCity = entered
        prayerAreaLabel = resolvedAreaLabel ?: if (prayerCity.equals("Blitar", true)) "Kabupaten Blitar · Jawa Timur" else prayerCity
        prefs.edit().putString("prayer_city", prayerCity).putString("prayer_area_label", prayerAreaLabel)
            .putBoolean("prayer_city_configured", true)
            .apply {
                if (latitude != null && longitude != null) {
                    putString("prayer_lat", latitude.toString())
                    putString("prayer_lon", longitude.toString())
                } else {
                    remove("prayer_lat")
                    remove("prayer_lon")
                }
            }.apply()
        if (::tvPrayerCity.isInitialized) tvPrayerCity.text = "Lokasi: $prayerAreaLabel"
        tvHomePrayerCity?.text = "$prayerAreaLabel · Waktu ibadah hari ini"
        findViewById<TextView>(R.id.tvPrayerLocationSettings).text = prayerAreaLabel
        if (latitude == null || longitude == null) PrayerAlarmScheduler.cancel(this)
        refreshPrayerSchedule()
        if (resolvedAreaLabel == null) {
            ioExecutor.execute {
                try {
                    @Suppress("DEPRECATION")
                    val match = Geocoder(this, Locale("id", "ID")).getFromLocationName("$prayerCity, Indonesia", 1)?.firstOrNull()
                    val province = match?.adminArea?.takeIf { it.isNotBlank() }
                    val area = match?.subAdminArea?.takeIf { it.contains("Kabupaten", true) || it.contains("Kota", true) }
                        ?: match?.locality?.takeIf { it.isNotBlank() }?.let { if (it.contains("Kota", true) || it.contains("Kabupaten", true)) it else "Kota $it" }
                    if (province != null && area != null) {
                        val label = "$area · $province"
                        runOnUiThread {
                            prayerAreaLabel = label
                            prefs.edit().putString("prayer_area_label", label).apply()
                            tvHomePrayerCity?.text = "$label · Waktu ibadah hari ini"
                            tvPrayerCity.text = "Lokasi: $label"
                            findViewById<TextView>(R.id.tvPrayerLocationSettings).text = label
                        }
                    }
                } catch (_: Exception) { }
            }
        }
    }

    private fun requestPrayerLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 721)
            return
        }
        resolveCityFromLocation()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 721) {
            if (grantResults.any { it == PackageManager.PERMISSION_GRANTED }) resolveCityFromLocation()
            else Toast.makeText(this, "Izin lokasi tidak diberikan. Masukkan kota secara manual.", Toast.LENGTH_LONG).show()
        }
    }

    @Suppress("MissingPermission", "DEPRECATION")
    private fun resolveCityFromLocation() {
        ioExecutor.execute {
            try {
                val manager = getSystemService(LOCATION_SERVICE) as LocationManager
                val hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val providers = if (hasFine) listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                    else listOf(LocationManager.NETWORK_PROVIDER)
                val location = providers.firstNotNullOfOrNull { provider ->
                    if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
                }
                if (location == null) {
                    runOnUiThread { Toast.makeText(this, "Lokasi belum tersedia. Aktifkan lokasi lalu coba lagi.", Toast.LENGTH_LONG).show() }
                    return@execute
                }
                val addresses = Geocoder(this, Locale("id", "ID")).getFromLocation(location.latitude, location.longitude, 1)
                val address = addresses?.firstOrNull()
                val districtOrRegency = address?.subAdminArea?.takeIf { it.contains("Kabupaten", true) || it.contains("Kota", true) }
                val rawCity = districtOrRegency ?: address?.locality?.takeIf { it.isNotBlank() } ?: address?.subAdminArea ?: address?.adminArea
                val area = rawCity?.trim()
                var city = area?.replace(Regex("^(Kecamatan|Kota|Kabupaten)\\s+", RegexOption.IGNORE_CASE), "")?.trim()
                // Some device geocoders return the subdistrict as locality and omit
                // subAdminArea. Resolve known Blitar regency districts to its API city.
                val blitarDistricts = setOf("udanawu", "srengat", "wonodadi", "ponggok", "sanankulon", "nglegok", "garum", "kanigoro", "talun", "selopuro", "kesamben", "wlingi", "doko", "gandusari", "binangun", "wates", "panggungrejo", "sutojayan", "kademangan", "bakung", "wonotirto", "selorejo")
                if (city?.lowercase(Locale.ROOT) in blitarDistricts && districtOrRegency == null) {
                    city = "Blitar"
                }
                val resolvedCity = city
                runOnUiThread {
                    val city = resolvedCity
                    if (!city.isNullOrBlank()) {
                        val province = address?.adminArea?.takeIf { it.isNotBlank() } ?: if (city.equals("Blitar", true)) "Jawa Timur" else null
                        val regencyLabel = if (city.equals("Blitar", true)) "Kabupaten Blitar" else
                            (area?.takeIf { it.contains("Kabupaten", true) || it.contains("Kota", true) } ?: "Kabupaten $city")
                        prayerAreaLabel = if (province != null) "$regencyLabel · $province" else regencyLabel
                        prefs.edit().putString("prayer_area_label", prayerAreaLabel).apply()
                        savePrayerCity(city, prayerAreaLabel, location.latitude, location.longitude)
                        if (::tvPrayerCity.isInitialized) tvPrayerCity.text = "Lokasi: $prayerAreaLabel"
                        tvHomePrayerCity?.text = "$prayerAreaLabel · Waktu ibadah hari ini"
                        findViewById<TextView>(R.id.tvPrayerLocationSettings).text = prayerAreaLabel
                    } else Toast.makeText(this, "Nama kabupaten/kota tidak ditemukan. Silakan isi manual.", Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                runOnUiThread { Toast.makeText(this, "Gagal membaca lokasi. Silakan isi kota manual.", Toast.LENGTH_LONG).show() }
            }
        }
    }

    private fun requestExactAlarmAccessIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val manager = getSystemService(ALARM_SERVICE) as AlarmManager
        if (manager.canScheduleExactAlarms() || !prefs.getBoolean("prayer_city_configured", false)) return
        if (prefs.getBoolean("exact_alarm_prompted", false)) return
        prefs.edit().putBoolean("exact_alarm_prompted", true).apply()
        AlertDialog.Builder(this)
            .setTitle("Aktifkan pengingat tepat waktu")
            .setMessage("Agar notifikasi 10 menit sebelum dan saat masuk waktu salat tidak tertunda oleh mode hemat baterai, izinkan MuslimApk menjadwalkan alarm presisi di pengaturan Android.")
            .setPositiveButton("Buka pengaturan") { _, _ ->
                try {
                    startActivity(Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        .setData(android.net.Uri.parse("package:$packageName")))
                } catch (_: Exception) { }
            }
            .setNegativeButton("Nanti", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (::prefs.isInitialized && prefs.getBoolean("prayer_city_configured", false)) {
            requestExactAlarmAccessIfNeeded()
            PrayerAlarmScheduler.schedule(this)
        }
    }

    private fun refreshPrayerSchedule() {
        if (!::tvPrayerStatus.isInitialized) return
        lastPrayerScheduleDateKey = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(Date())
        tvPrayerCity.text = "Lokasi: $prayerAreaLabel"
        tvPrayerStatus.text = "Menghitung jadwal salat secara lokal…"
        ioExecutor.execute {
            try {
                var lat = prefs.getString("prayer_lat", null)?.toDoubleOrNull()
                var lon = prefs.getString("prayer_lon", null)?.toDoubleOrNull()
                if (lat == null || lon == null) {
                    @Suppress("DEPRECATION")
                    val address = Geocoder(this, Locale("id", "ID"))
                        .getFromLocationName("$prayerCity, Indonesia", 1)?.firstOrNull()
                    lat = address?.latitude
                    lon = address?.longitude
                    if (lat != null && lon != null) {
                        prefs.edit().putString("prayer_lat", lat.toString()).putString("prayer_lon", lon.toString()).apply()
                    }
                }
                if (lat == null || lon == null) throw IllegalStateException("Koordinat wilayah belum ditemukan. Pilih lokasi perangkat atau masukkan kecamatan/kota yang lebih spesifik.")
                val times = PrayerTimesCalculator.calculate(lat, lon)
                val schedule = JSONObject().apply { times.forEach { (k,v) -> put(k,v) } }
                prayerSchedule = schedule
                schedulePrayerNotifications(schedule)
                runOnUiThread {
                    renderPrayerRows(schedule)
                    tvPrayerStatus.text = "$prayerAreaLabel · Metode hisab Indonesia · dihitung offline"
                    updateHomePrayerCountdown()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    tvPrayerStatus.text = "Jadwal belum tersedia: ${e.message ?: "periksa lokasi"}"
                    if (prayerSchedule == null) renderPrayerRows(null)
                }
            }
        }
    }

    private val prayerNames = listOf("Subuh" to "subuh", "Dzuhur" to "dzuhur", "Ashar" to "ashar", "Maghrib" to "maghrib", "Isya" to "isya")

    private fun parsePrayerTime(value: String?): Calendar? {
        if (value.isNullOrBlank()) return null
        val match = Regex("(\\d{1,2}):(\\d{2})").find(value) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
    }

    private fun updateHomePrayerCountdown() {
        val homeReady = ::tvHomePrayerCountdown.isInitialized
        val dashboardReady = ::tvPrayerDashboardCountdown.isInitialized
        if (!homeReady && !dashboardReady) return
        val schedule = prayerSchedule ?: run {
            if (homeReady) tvHomePrayerCountdown.text = "Jadwal sholat sedang dimuat…"
            if (dashboardReady) {
                tvPrayerDashboardNextName.text = "Memuat jadwal…"
                tvPrayerDashboardCountdown.text = "00.00.00"
            }
            return
        }
        val now = Calendar.getInstance()
        val upcoming = mutableListOf<Pair<String, Calendar>>()
        prayerNames.forEach { (name, key) -> parsePrayerTime(schedule.optString(key, null))?.let { upcoming.add(name to it) } }
        if (upcoming.isEmpty()) {
            if (homeReady) tvHomePrayerCountdown.text = "Waktu sholat belum tersedia"
            if (dashboardReady) tvPrayerDashboardNextName.text = "Jadwal belum tersedia"
            return
        }
        val justEntered = upcoming.firstOrNull { (_, time) -> now.timeInMillis >= time.timeInMillis && now.timeInMillis < time.timeInMillis + 60_000L }
        val next = if (justEntered != null) justEntered else upcoming.firstOrNull { it.second.timeInMillis > now.timeInMillis }
            ?: upcoming.first().let { pair -> pair.first to (pair.second.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) } }
        val remaining = if (justEntered != null) 0L else (next.second.timeInMillis - now.timeInMillis).coerceAtLeast(0L) / 1000L
        val hours = remaining / 3600L
        val minutes = (remaining % 3600L) / 60L
        val seconds = remaining % 60L
        val countdown = String.format(Locale.ROOT, "%02d.%02d.%02d", hours, minutes, seconds)
        if (homeReady) {
            tvNextPrayerName.text = next.first
            tvHomePrayerCountdown.text = countdown
        }
        if (dashboardReady) {
            tvPrayerDashboardNextName.text = next.first
            tvPrayerDashboardCountdown.text = countdown
        }
    }

    // Refresh only two minutes after an actual prayer-time entry, not whenever
    // the user opens the prayer tab. The trigger is persisted to avoid duplicates.
    private fun checkPrayerRefreshTriggers() {
        val schedule = prayerSchedule ?: return
        val now = Calendar.getInstance()
        prayerNames.forEach { (name, key) ->
            val prayerTime = parsePrayerTime(schedule.optString(key, null)) ?: return@forEach
            val trigger = (prayerTime.clone() as Calendar).apply { add(Calendar.MINUTE, 2) }
            val triggerKey = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(now.time) + ":" + key
            if (now.timeInMillis >= trigger.timeInMillis && now.timeInMillis < trigger.timeInMillis + 3 * 60_000L && lastPrayerRefreshTriggerKey != triggerKey) {
                lastPrayerRefreshTriggerKey = triggerKey
                refreshPrayerSchedule()
            }
        }
    }

    private fun schedulePrayerNotifications(schedule: JSONObject) {
        // Recalculate rolling alarms from persisted coordinates; no server/API dependency.
        PrayerAlarmScheduler.schedule(this)
    }

    private fun renderPrayerRows(schedule: JSONObject?) {
        if (!::prayerRows.isInitialized) return
        prayerRows.removeAllViews()
        val labels = listOf("Imsyak" to "imsyak", "Subuh" to "subuh", "Terbit" to "terbit", "Dhuha" to "dhuha", "Dzuhur" to "dzuhur", "Ashar" to "ashar", "Maghrib" to "maghrib", "Isya" to "isya")
        labels.forEachIndexed { index, pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(13), dp(4), dp(13))
            }
            row.addView(makeLabel(pair.first, 14f, R.color.text_primary, index == 1 || index == 4 || index == 6), LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(makeLabel(schedule?.optString(pair.second, "--:--") ?: "--:--", 16f, R.color.accent, true))
            prayerRows.addView(row)
            if (index != labels.lastIndex) prayerRows.addView(View(this).apply {
                setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.border_color))
            }, LinearLayout.LayoutParams(-1, dp(1)))
        }
    }

    /** Direction-aware transition: next tab enters from the side being navigated toward. */
    private fun animateContentTransition(direction: Int = 1, change: () -> Unit) {
        val token = ++contentTransitionToken
        if (!::contentFrame.isInitialized || !contentFrame.isLaidOut || contentFrame.width == 0) { change(); return }
        val sign = if (direction >= 0) -1f else 1f
        val shift = dp(18).toFloat() * sign
        contentFrame.animate().cancel()
        contentFrame.animate().alpha(0.18f).translationX(shift)
            .setDuration(115L).setInterpolator(AccelerateInterpolator(1.1f))
            .withEndAction {
                if (token != contentTransitionToken) return@withEndAction
                change()
                contentFrame.alpha = 0.18f
                contentFrame.translationX = -shift
                contentFrame.animate().alpha(1f).translationX(0f)
                    .setDuration(230L).setInterpolator(DecelerateInterpolator(1.5f)).start()
            }.start()
    }

    private fun showTab(tabId: Int, animated: Boolean = true) {
        if (animated && currentTab != tabId && ::contentFrame.isInitialized) {
            val oldIndex = tabOrder.indexOf(currentTab)
            val newIndex = tabOrder.indexOf(tabId)
            val direction = if (oldIndex < 0 || newIndex < 0 || newIndex >= oldIndex) 1 else -1
            animateContentTransition(direction) { renderTab(tabId) }
        } else renderTab(tabId)
    }

    private fun renderTab(tabId: Int) {
        activeJuz = 0
        currentTab = tabId
        prefs.edit().putInt("last_tab", tabId).apply()
        etSearch.setText("")
        homeHeader.visibility = View.VISIBLE
        surahHeader.visibility = View.GONE
        toggleBar.visibility = View.GONE
        surahNavBar.visibility = View.GONE
        homeDashboard.visibility = View.GONE
        prayerDashboard.visibility = View.GONE
        kitabDashboard.visibility = View.GONE
        if (::textSizeControls.isInitialized) textSizeControls.visibility = View.GONE
        heroContainer.visibility = View.GONE
        searchContainer.visibility = View.GONE
        quranTabs.visibility = View.GONE
        juzReaderBar.visibility = View.GONE
        recyclerView.visibility = View.GONE
        settingsContainer.visibility = View.GONE
        listContainer.visibility = View.VISIBLE
        when (tabId) {
            R.id.nav_home -> {
                tvHeaderTitle.text = "MuslimApk"
                tvHeaderSub.text = "السَّلَامُ عَلَيْكُمْ · Semoga hari ini penuh keberkahan"
                homeDashboard.visibility = View.VISIBLE
            }
            R.id.nav_settings -> {
                tvHeaderTitle.text = "Pengaturan"
                tvHeaderSub.text = "Tampilan & Preferensi"
                listContainer.visibility = View.GONE
                settingsContainer.visibility = View.VISIBLE
            }
            R.id.nav_sholat -> {
                tvHeaderTitle.text = "Lainnya"
                tvHeaderSub.text = "Fitur tambahan"
                kitabDashboard.visibility = View.VISIBLE
            }
            R.id.nav_quran -> {
                tvHeaderTitle.text = "Al-Qur'an"
                tvHeaderSub.text = "114 Surah · Baca & tadabburi"
                heroContainer.visibility = View.VISIBLE
                searchContainer.visibility = View.VISIBLE
                recyclerView.visibility = View.VISIBLE
                quranTabs.visibility = View.VISIBLE
                updateQuranTabs()
                etSearch.hint = "Cari surah..."
                refreshCurrentList()
            }
            R.id.nav_hadis -> {
                textSizeControls.visibility = View.VISIBLE
                tvTextSizeValue.text = "${hadisSizeSp.toInt()}sp"
                tvHeaderTitle.text = "Hadis Pilihan"
                tvHeaderSub.text = "Hadis pilihan offline"
                searchContainer.visibility = View.VISIBLE
                recyclerView.visibility = View.VISIBLE
                etSearch.hint = "Cari hadis..."
                refreshCurrentList()
            }
            R.id.nav_doa -> {
                textSizeControls.visibility = View.VISIBLE
                tvTextSizeValue.text = "${doaSizeSp.toInt()}sp"
                tvHeaderTitle.text = "Doa & Niat"
                tvHeaderSub.text = "Doa harian, niat ibadah, dan persiapan Ramadan"
                searchContainer.visibility = View.VISIBLE
                recyclerView.visibility = View.VISIBLE
                etSearch.hint = "Cari doa atau niat..."
                refreshCurrentList()
            }
        }
    }

    private val juzStarts = listOf(1 to 1, 2 to 142, 2 to 253, 3 to 93, 4 to 24, 4 to 148, 5 to 82, 6 to 111, 7 to 88, 8 to 41, 9 to 93, 11 to 6, 12 to 53, 15 to 1, 17 to 1, 18 to 75, 21 to 1, 23 to 1, 25 to 21, 27 to 56, 29 to 46, 33 to 31, 36 to 28, 39 to 32, 41 to 47, 46 to 1, 51 to 31, 58 to 1, 67 to 1, 78 to 1)
    private fun updateQuranTabs() {
        quranTabs.removeAllViews()
        listOf("Surah", "Juz", "Riwayat").forEachIndexed { index, name ->
            val tab = makeLabel(name, 14f, R.color.text_primary, true).apply {
                gravity = android.view.Gravity.CENTER
                background = GradientDrawable().apply { setColor(ContextCompat.getColor(this@MainActivity, if (quranMode == index) R.color.accent_soft else R.color.bg_card)); cornerRadius = dp(9).toFloat() }
                setOnClickListener { quranMode = index; etSearch.setText(""); updateQuranTabs(); refreshCurrentList() }
            }
            quranTabs.addView(tab, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(3) })
        }
    }
    private fun juzEnd(j: Int): Pair<Int, Int> {
        if (j == 30) return 114 to 6
        val next = juzStarts[j]
        return if (next.second > 1) next.first to next.second - 1 else {
            val prev = surahIndex.find { it.no == next.first - 1 }
            (next.first - 1) to (prev?.ayat ?: 1)
        }
    }
    private fun showJuzList(q: String) {
        val rows = (1..30).filter { q.isEmpty() || "juz $it".contains(q) || it.toString() == q }.map { j ->
            val a = juzStarts[j-1]; val b = juzEnd(j)
            val an = surahIndex.find { it.no == a.first }?.nama ?: "${a.first}"
            val bn = surahIndex.find { it.no == b.first }?.nama ?: "${b.first}"
            SurahMeta(j, "Juz $j", "", "$an – $bn", "", 0, emptyList())
        }
        recyclerView.adapter = SurahAdapter(rows) { openJuz(it.no) }
    }
    private fun recordReadingHistory(type: String, id: Int, name: String, ayah: Int = 1) {
        val now = System.currentTimeMillis()
        val cutoff = now - 7L * 24L * 60L * 60L * 1000L
        val old = try { JSONArray(prefs.getString("reading_history", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val items = mutableListOf<JSONObject>()
        for (i in 0 until old.length()) {
            val item = old.optJSONObject(i) ?: continue
            if (item.optLong("time") >= cutoff && !(item.optString("type") == type && item.optInt("id") == id)) items.add(item)
        }
        items.add(0, JSONObject().put("type", type).put("id", id).put("name", name).put("ayah", ayah).put("time", now))
        prefs.edit().putString("reading_history", JSONArray().apply { items.take(100).forEach { put(it) } }.toString()).apply()
    }

    private fun historyDateLabel(time: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = time }
        val key = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(target.time)
        val today = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(now.time)
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = SimpleDateFormat("yyyyMMdd", Locale.ROOT).format(yesterday.time)
        val date = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID")).format(target.time)
        val clock = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(target.time)
        return when (key) {
            today -> "Hari ini · $date · $clock"
            yesterdayKey -> "Kemarin · $date · $clock"
            else -> "${SimpleDateFormat("EEEE", Locale("id", "ID")).format(target.time)} · $date · $clock"
        }
    }

    private fun showHistoryList(q: String) {
        val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
        val saved = try { JSONArray(prefs.getString("reading_history", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        if (saved.length() == 0) {
            // Migrate the single last-opened surah saved by older app versions.
            val oldSurah = prefs.getInt("last_surah_no", 0)
            if (oldSurah in 1..114) {
                saved.put(JSONObject().put("type", "surah").put("id", oldSurah)
                    .put("name", prefs.getString("last_surah_nama", "Surah $oldSurah"))
                    .put("ayah", prefs.getInt("last_surah_ayat", 1))
                    .put("time", System.currentTimeMillis()).put("legacy", true))
            }
        }
        val valid = (0 until saved.length()).mapNotNull { saved.optJSONObject(it) }
            .filter { it.optLong("time") >= cutoff }.sortedByDescending { it.optLong("time") }
        prefs.edit().putString("reading_history", JSONArray().apply { valid.forEach { put(it) } }.toString()).apply()
        val rows = valid.mapNotNull { item ->
            val type = item.optString("type")
            val id = item.optInt("id")
            val timeLabel = if (item.optBoolean("legacy")) "Riwayat sebelumnya · waktu tidak tersimpan"
                else historyDateLabel(item.optLong("time"))
            val name = item.optString("name")
            if (q.isNotBlank() && !normalizeSearch(name).contains(normalizeSearch(q)) && !timeLabel.lowercase().contains(q)) return@mapNotNull null
            if (type == "juz") SurahMeta(id, "Juz $id", "الجزء $id", "Riwayat membaca", timeLabel, 0, emptyList())
            else {
                val meta = surahIndex.find { it.no == id } ?: return@mapNotNull null
                SurahMeta(meta.no, meta.nama, meta.arab, "Terakhir dibuka · ayat ${item.optInt("ayah", 1)}", timeLabel, meta.ayat, meta.juzList)
            }
        }
        recyclerView.adapter = SurahAdapter(rows) {
            if (it.nama.startsWith("Juz ")) openJuz(it.no) else openSurah(it, safeTargetFromPrefs(it))
        }
    }
    private fun openJuz(j: Int) {
        selectedSurah = null
        activeJuz = j
        recordReadingHistory("juz", j, "Juz $j")
        currentTab = R.id.nav_quran
        homeHeader.visibility = View.GONE; surahHeader.visibility = View.VISIBLE
        heroContainer.visibility = View.GONE; searchContainer.visibility = View.GONE; quranTabs.visibility = View.GONE
        toggleBar.visibility = View.GONE; surahNavBar.visibility = View.VISIBLE
        listContainer.visibility = View.VISIBLE; recyclerView.visibility = View.VISIBLE
        val strip = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        juzReaderBar.removeAllViews(); juzReaderBar.addView(strip)
        var selected: View? = null
        for (n in 1..30) {
            val tab = makeLabel("Juz $n", 14f, R.color.text_primary, true).apply {
                gravity = android.view.Gravity.CENTER
                setPadding(dp(14), dp(10), dp(14), dp(10))
                if (n == j) background = GradientDrawable().apply { setColor(ContextCompat.getColor(this@MainActivity, R.color.accent_soft)); cornerRadius = dp(8).toFloat() }
                setOnClickListener { if (n != j) openJuz(n) }
            }
            strip.addView(tab); if (n == j) selected = tab
        }
        juzReaderBar.visibility = View.VISIBLE
        val selectedTab = selected
        juzReaderBar.post { selectedTab?.let { juzReaderBar.scrollTo((it.left - (juzReaderBar.width - it.width) / 2).coerceAtLeast(0), 0) } }
        tvSurahTitle.text = "Juz $j"; tvSurahSub.text = "Memuat ayat…"
        tvSurahSub.setOnClickListener(null)
        btnPrevSurah.text = if (j > 1) "Juz ${j-1}" else "Daftar"
        btnPrevSurah.setOnClickListener { if (j > 1) openJuz(j-1) else closeSurah() }
        btnNextSurah.text = if (j < 30) "Juz ${j+1}" else "Daftar"
        btnNextSurah.setOnClickListener { if (j < 30) openJuz(j+1) else closeSurah() }
        recyclerView.adapter = null
        val start = juzStarts[j-1]; val end = juzEnd(j)
        val metas = surahIndex.filter { it.no in start.first..end.first }
        ioExecutor.execute {
            try {
                val rows = mutableListOf<AyatItem>()
                for (meta in metas) {
                    val beginsAtFirstAyah = !(meta.no == start.first && start.second > 1)
                    val basmala = if (meta.no == 1 || meta.no == 9 || !beginsAtFirstAyah) "" else "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
                    rows.add(AyatItem(meta.no, meta.nama, 0, basmala, "", ""))
                    val arr = loadJuzJson(j)
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            if (o.getInt("surah") == meta.no) rows.add(AyatItem(meta.no, meta.nama, o.getInt("no"), o.getString("arab"), o.getString("latin"), o.getString("arti")))
                        }
                    } else {
                        val cached = try { JSONArray(openFileInput("quran_surah_${meta.no}.json").bufferedReader().use { it.readText() }) } catch (_: Exception) { null }
                        val data = cached ?: run {
                            val c = (URL("https://equran.id/api/v2/surat/${meta.no}").openConnection() as HttpURLConnection).apply { connectTimeout = 15000; readTimeout = 20000 }
                            val verses = try { JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONObject("data").getJSONArray("ayat") } finally { c.disconnect() }
                            JSONArray().apply { for (i in 0 until verses.length()) { val v = verses.getJSONObject(i); put(JSONObject().apply { put("no", v.getInt("nomorAyat")); put("arab", v.getString("teksArab")); put("latin", v.getString("teksLatin")); put("arti", v.getString("teksIndonesia")) }) } }
                        }
                        for (i in 0 until data.length()) { val o = data.getJSONObject(i); val n = o.getInt("no"); if ((meta.no > start.first || n >= start.second) && (meta.no < end.first || n <= end.second)) rows.add(AyatItem(meta.no, meta.nama, n, o.getString("arab"), o.getString("latin"), o.getString("arti"))) }
                    }
                }
                runOnUiThread { if (activeJuz == j && currentTab == R.id.nav_quran) { recyclerView.adapter = AyatAdapter(rows); (recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(0, 0); tvSurahSub.text = "${rows.size} ayat" } }
            } catch (_: Exception) { runOnUiThread { if (activeJuz == j) { tvSurahSub.text = "Gagal memuat · ketuk untuk mencoba lagi"; tvSurahSub.setOnClickListener { openJuz(j) } } } }
        }
    }

    private fun openSurah(meta: SurahMeta, targetAyah: Int = 1, direction: Int = 1) {
        val safeTargetAyah = targetAyah.coerceIn(1, meta.ayat)
        animateContentTransition(direction) { renderSurah(meta, safeTargetAyah) }
    }

    private fun renderSurah(meta: SurahMeta, targetAyah: Int) {
        val safeTargetAyah = targetAyah.coerceIn(1, meta.ayat)
        activeJuz = 0
        juzReaderBar.visibility = View.GONE
        quranTabs.visibility = View.GONE
        selectedSurah = meta
        currentTab = R.id.nav_quran
        bottomNav.menu.findItem(R.id.nav_quran)?.isChecked = true
        homeDashboard.visibility = View.GONE
        prayerDashboard.visibility = View.GONE
        kitabDashboard.visibility = View.GONE
        if (etSearch.text.isNotEmpty()) etSearch.setText("")
        recordReadingHistory("surah", meta.no, meta.nama, safeTargetAyah)
        prefs.edit()
            .putInt("last_surah_no", meta.no)
            .putString("last_surah_nama", meta.nama)
            .putInt("last_surah_ayat", safeTargetAyah)
            .apply()
        updateContinueLabel()

        homeHeader.visibility = View.GONE
        surahHeader.visibility = View.VISIBLE
        heroContainer.visibility = View.GONE
        searchContainer.visibility = View.GONE
        listContainer.visibility = View.VISIBLE
        recyclerView.visibility = View.VISIBLE
        settingsContainer.visibility = View.GONE
        toggleBar.visibility = View.VISIBLE
        surahNavBar.visibility = View.VISIBLE

        tvSurahSub.setOnClickListener(null)
        tvSurahTitle.text = meta.nama
        tvSurahSub.text = listOf(meta.arti, "${meta.ayat} ayat", meta.turun).filter { it.isNotBlank() }.joinToString(" · ")

        val prev = surahIndex.find { it.no == meta.no - 1 }
        val next = surahIndex.find { it.no == meta.no + 1 }

        if (prev != null) {
            btnPrevSurah.isEnabled = true
            btnPrevSurah.text = prev.nama
            btnPrevSurah.setOnClickListener { openSurah(prev, direction = -1) }
        } else {
            btnPrevSurah.isEnabled = false
            btnPrevSurah.text = "Awal"
            btnPrevSurah.setOnClickListener(null)
        }

        if (next != null) {
            btnNextSurah.isEnabled = true
            btnNextSurah.text = next.nama
            btnNextSurah.setOnClickListener { openSurah(next, direction = 1) }
        } else {
            btnNextSurah.isEnabled = true
            btnNextSurah.text = "Daftar"
            btnNextSurah.setOnClickListener { closeSurah() }
        }

        refreshCurrentList()
        recyclerView.post {
            (recyclerView.layoutManager as? LinearLayoutManager)
                ?.scrollToPositionWithOffset((safeTargetAyah - 1).coerceAtLeast(0), 0)
        }
    }

    private fun closeSurah() {
        selectedSurah = null
        activeJuz = 0
        juzReaderBar.visibility = View.GONE
        val targetTab = if (currentTab == R.id.nav_settings) R.id.nav_quran else currentTab
        if (bottomNav.selectedItemId != targetTab) {
            bottomNav.selectedItemId = targetTab // selection listener animates the layer
        } else {
            animateContentTransition(-1) { renderTab(targetTab) }
        }
        updateThemeIcon()
        updateChipStyles()
    }

    private fun toggleBookmark(surahNo: Int, nama: String, ayatNo: Int) {
        val key = "$surahNo:$ayatNo"
        if (bookmarks.contains(key)) {
            bookmarks.remove(key)
            Toast.makeText(this, "Tanda dihapus", Toast.LENGTH_SHORT).show()
        } else {
            bookmarks.add(key)
            prefs.edit()
                .putInt("last_surah_no", surahNo)
                .putString("last_surah_nama", nama)
                .putInt("last_surah_ayat", ayatNo)
                .apply()
            updateContinueLabel()
            Toast.makeText(this, "Ditandai: $nama ayat $ayatNo", Toast.LENGTH_SHORT).show()
        }
        prefs.edit().putStringSet("bookmarks", bookmarks.toSet()).apply()
        updateContinueLabel()
        refreshCurrentList()
    }

    private fun copyAyat(item: AyatItem) {
        val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = "${item.arab}\n\n\"${item.arti}\"\n(QS. ${item.nama}: ${item.no})"
        cb.setPrimaryClip(ClipData.newPlainText("Ayat", text))
        Toast.makeText(this, "Disalin: QS. ${item.nama}: ${item.no}", Toast.LENGTH_SHORT).show()
    }

    private fun normalizeSearch(value: String): String =
        value.lowercase(Locale.ROOT).replace(Regex("^(surah|qs)\\s+"), "").replace(Regex("[^a-z0-9]"), "")

    private fun editDistance(a: String, b: String): Int {
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var previous = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val current = IntArray(b.length + 1)
            current[0] = i + 1
            for (j in b.indices) current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, previous[j] + if (a[i] == b[j]) 0 else 1)
            previous = current
        }
        return previous[b.length]
    }

    private fun refreshCurrentList() {
        val q = etSearch.text.toString().trim().lowercase()
        val s = selectedSurah
        if (s != null) {
            val ayatList = mutableListOf<AyatItem>()
            val candidateJuz = (s.juzList.ifEmpty { (1..30).toList() }).distinct()
            for (j in candidateJuz) {
                val arr = loadJuzJson(j) ?: continue
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.getInt("surah") == s.no) {
                        val arab = obj.getString("arab")
                        val latin = obj.getString("latin")
                        val arti = obj.getString("arti")
                        val noAyah = obj.getInt("no")
                        if (q.isNotEmpty() && !noAyah.toString().contains(q) &&
                            !normalizeArabicSearch(arab).contains(normalizeArabicSearch(q)) && !latin.lowercase().contains(q) && !arti.lowercase().contains(q)) continue
                        ayatList.add(
                            AyatItem(
                                surah = obj.getInt("surah"),
                                nama = obj.getString("nama"),
                                no = obj.getInt("no"),
                                arab = arab,
                                latin = latin,
                                arti = arti
                            )
                        )
                    }
                }
            }
            if (ayatList.isEmpty()) {
                val cached = juzCache[-s.no] ?: try { JSONArray(openFileInput("quran_surah_${s.no}.json").bufferedReader().use { it.readText() }).also { juzCache[-s.no] = it } } catch (_: Exception) { null }
                if (cached != null) for (i in 0 until cached.length()) {
                    val obj = cached.getJSONObject(i)
                    ayatList.add(AyatItem(s.no, s.nama, obj.getInt("no"), obj.getString("arab"), obj.getString("latin"), obj.getString("arti")))
                }
            }
            ayatList.sortBy { it.no }
            val lm = recyclerView.layoutManager as? LinearLayoutManager
            val firstVisible = lm?.findFirstVisibleItemPosition() ?: 0
            val firstTop = lm?.findViewByPosition(firstVisible)?.top ?: 0
            recyclerView.adapter = AyatAdapter(ayatList)
            if (ayatList.isEmpty()) {
                if (loadingSurahNo != s.no) fetchSurahFallback(s, safeTargetFromPrefs(s))
            } else if (firstVisible >= 0) recyclerView.post { lm?.scrollToPositionWithOffset(firstVisible, firstTop) }
            return
        }

        when (currentTab) {
            R.id.nav_quran -> {
                if (activeJuz > 0) return
                if (quranMode == 1) { showJuzList(q); return }
                if (quranMode == 2) { showHistoryList(q); return }
                val normalized = normalizeSearch(q)
                var filtered = surahIndex.filter {
                    q.isEmpty() || normalizeSearch(it.nama).contains(normalized) ||
                        normalizeSearch(it.arti).contains(normalized) || it.no.toString() == q ||
                        (normalized == "alkahfi" && normalizeSearch(it.nama) == "alkahf")
                }
                if (q.isNotEmpty() && filtered.isEmpty()) {
                    filtered = surahIndex.map { it to editDistance(normalizeSearch(it.nama), normalized) }
                        .filter { it.second <= maxOf(2, normalized.length / 3) }
                        .sortedBy { it.second }.take(5).map { it.first }
                }
                if (q.length >= 2 && filtered.isEmpty()) {
                    val matches = mutableListOf<AyatItem>()
                    for (juz in 1..30) {
                        val arr = loadJuzJson(juz) ?: continue
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val arab = obj.optString("arab")
                            val latin = obj.optString("latin")
                            val arti = obj.optString("arti")
                            if (normalizeArabicSearch(arab).contains(normalizeArabicSearch(q), ignoreCase = true) || latin.contains(q, ignoreCase = true) || arti.contains(q, ignoreCase = true)) {
                                matches.add(AyatItem(obj.optInt("surah"), obj.optString("nama"), obj.optInt("no"), arab, latin, arti))
                                if (matches.size >= 60) break
                            }
                        }
                        if (matches.size >= 60) break
                    }
                    recyclerView.adapter = AyahSearchAdapter(matches) { ayah ->
                        val meta = surahIndex.find { it.no == ayah.surah }
                        if (meta != null) {
                            etSearch.setText("")
                            prefs.edit().putInt("last_surah_ayat", ayah.no).apply()
                            openSurah(meta, ayah.no)
                        }
                    }
                } else {
                    recyclerView.adapter = SurahAdapter(filtered) { openSurah(it) }
                }
            }
            R.id.nav_hadis -> {
                val filtered = hadisList.filter {
                    q.isEmpty() || it.title.lowercase().contains(q) || it.arti.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
                }
                recyclerView.adapter = TextCardAdapter(filtered)
            }
            R.id.nav_doa -> {
                val filtered = doaList.filter {
                    q.isEmpty() || it.title.lowercase().contains(q) || it.arti.lowercase().contains(q) || it.badge.lowercase().contains(q)
                }
                recyclerView.adapter = TextCardAdapter(filtered)
            }
        }
    }

    private fun safeTargetFromPrefs(meta: SurahMeta): Int = prefs.getInt("last_surah_ayat", 1).coerceIn(1, meta.ayat)

    /** Fallback for builds where per-juz assets were not bundled: fetch this surah and cache it locally. */
    private fun fetchSurahFallback(meta: SurahMeta, targetAyah: Int) {
        loadingSurahNo = meta.no
        tvSurahSub.text = "${meta.arti} · ${meta.ayat} ayat · Memuat teks…"
        ioExecutor.execute {
            try {
                val connection = (URL("https://equran.id/api/v2/surat/${meta.no}").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000; readTimeout = 20000; requestMethod = "GET"
                    setRequestProperty("User-Agent", "MuslimApk/17.0")
                }
                val payload = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val data = JSONObject(payload).getJSONObject("data")
                val verses = data.getJSONArray("ayat")
                val rows = JSONArray()
                for (i in 0 until verses.length()) {
                    val ay = verses.getJSONObject(i)
                    rows.put(JSONObject().apply {
                        put("surah", meta.no); put("nama", meta.nama); put("no", ay.getInt("nomorAyat"))
                        put("arab", ay.getString("teksArab")); put("latin", ay.getString("teksLatin")); put("arti", ay.getString("teksIndonesia"))
                    })
                }
                openFileOutput("quran_surah_${meta.no}.json", MODE_PRIVATE).use { it.write(rows.toString().toByteArray(Charsets.UTF_8)) }
                runOnUiThread {
                    if (loadingSurahNo == meta.no) loadingSurahNo = -1
                    if (activeJuz == 0 && selectedSurah?.no == meta.no) {
                        juzCache[-meta.no] = rows
                        refreshCurrentList()
                        recyclerView.post { (recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(safeTargetFromPrefs(meta) - 1, 0) }
                        tvSurahSub.text = listOf(meta.arti, "${meta.ayat} ayat", meta.turun).filter { it.isNotBlank() }.joinToString(" · ")
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    if (loadingSurahNo == meta.no) loadingSurahNo = -1
                    if (activeJuz == 0 && selectedSurah?.no == meta.no) {
                        tvSurahSub.text = "Gagal memuat ayat · ketuk untuk mencoba lagi"
                        tvSurahSub.setOnClickListener { fetchSurahFallback(meta, safeTargetFromPrefs(meta)) }
                        Toast.makeText(this, "Gagal memuat ayat. Periksa internet lalu ketuk judul untuk mencoba lagi.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    inner class SurahAdapter(
        private val items: List<SurahMeta>,
        private val onClick: (SurahMeta) -> Unit
    ) : RecyclerView.Adapter<SurahAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvNo: TextView = v.findViewById(R.id.tvNo)
            val tvNama: TextView = v.findViewById(R.id.tvNama)
            val tvSub: TextView = v.findViewById(R.id.tvSub)
            val tvArab: TextView = v.findViewById(R.id.tvArab)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_surah, parent, false))
        override fun onBindViewHolder(h: VH, pos: Int) {
            val m = items[pos]
            h.tvNo.text = m.no.toString()
            h.tvNama.text = m.nama
            h.tvSub.text = when {
                m.nama.startsWith("Juz ") && m.arti != "Riwayat membaca" -> m.arti
                m.arti == "Riwayat membaca" -> m.turun
                m.arti.startsWith("Terakhir dibuka") -> "${m.arti} · ${m.turun}"
                else -> "${m.arti} · ${m.ayat} ayat · ${m.turun}"
            }
            h.tvArab.text = m.arab
            h.itemView.setOnClickListener { onClick(m) }
        }
        override fun getItemCount() = items.size
    }

    inner class AyahSearchAdapter(
        private val items: List<AyatItem>,
        private val onClick: (AyatItem) -> Unit
    ) : RecyclerView.Adapter<AyahSearchAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvNo: TextView = v.findViewById(R.id.tvNo)
            val tvNama: TextView = v.findViewById(R.id.tvNama)
            val tvSub: TextView = v.findViewById(R.id.tvSub)
            val tvArab: TextView = v.findViewById(R.id.tvArab)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_surah, parent, false))
        override fun onBindViewHolder(h: VH, position: Int) {
            val ayah = items[position]
            h.tvNo.text = ayah.surah.toString()
            h.tvNama.text = "${ayah.nama} · Ayat ${ayah.no}"
            h.tvSub.text = ayah.arti
            h.tvArab.text = ayah.arab
            h.tvArab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            h.itemView.setOnClickListener { onClick(ayah) }
        }
        override fun getItemCount() = items.size
    }

    inner class AyatAdapter(private val items: List<AyatItem>) : RecyclerView.Adapter<AyatAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvNo: TextView = v.findViewById(R.id.tvAyahNo)
            val tvArab: TextView = v.findViewById(R.id.tvAyahArab)
            val tvLatin: TextView = v.findViewById(R.id.tvAyahLatin)
            val tvArti: TextView = v.findViewById(R.id.tvAyahArti)
            val btnBookmark: ImageButton = v.findViewById(R.id.btnBookmark)
            val btnCopy: ImageButton = v.findViewById(R.id.btnCopy)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_ayah, parent, false))
        override fun onBindViewHolder(h: VH, pos: Int) {
            val a = items[pos]
            if (a.no == 0) {
                h.tvNo.text = "Surah ${a.nama}"
                h.tvArab.text = a.arab
                h.tvArab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                h.tvLatin.visibility = View.GONE
                h.tvArti.visibility = View.GONE
                h.btnBookmark.visibility = View.INVISIBLE
                h.btnCopy.visibility = View.INVISIBLE
                return
            }
            h.btnBookmark.visibility = View.VISIBLE
            h.btnCopy.visibility = View.VISIBLE
            h.tvNo.text = a.no.toString()
            h.tvArab.text = a.arab
            h.tvArab.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabSizeSp)
            val scale = arabSizeSp / 28f
            h.tvNo.setTextSize(TypedValue.COMPLEX_UNIT_SP, (12f * scale).coerceIn(11f, 19f))
            h.tvLatin.setTextSize(TypedValue.COMPLEX_UNIT_SP, (13f * scale).coerceIn(11f, 20f))
            h.tvArti.setTextSize(TypedValue.COMPLEX_UNIT_SP, (14f * scale).coerceIn(12f, 22f))
            h.tvLatin.text = a.latin
            h.tvLatin.visibility = if (showLatin) View.VISIBLE else View.GONE
            h.tvArti.text = a.arti
            h.tvArti.visibility = if (showTrans) View.VISIBLE else View.GONE
            val saved = bookmarks.contains("${a.surah}:${a.no}")
            h.btnBookmark.setImageResource(if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark)
            h.btnBookmark.setOnClickListener { toggleBookmark(a.surah, a.nama, a.no) }
            h.btnCopy.setOnClickListener { copyAyat(a) }
        }
        override fun getItemCount() = items.size
    }

    inner class TextCardAdapter(private val items: List<TextCardItem>) : RecyclerView.Adapter<TextCardAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvTitle: TextView = v.findViewById(R.id.tvTitle)
            val tvSubtitle: TextView = v.findViewById(R.id.tvSubtitle)
            val tvBadge: TextView = v.findViewById(R.id.tvBadge)
            val tvArab: TextView = v.findViewById(R.id.tvArab)
            val tvLatin: TextView = v.findViewById(R.id.tvLatin)
            val tvArti: TextView = v.findViewById(R.id.tvArti)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_text_card, parent, false))
        override fun onBindViewHolder(h: VH, pos: Int) {
            val item = items[pos]
            h.tvTitle.text = item.title
            h.tvSubtitle.text = item.subtitle
            h.tvBadge.text = item.badge
            h.tvArab.text = item.arab
            val size = if (currentTab == R.id.nav_hadis) hadisSizeSp else doaSizeSp
            h.tvArab.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
            h.tvLatin.setTextSize(TypedValue.COMPLEX_UNIT_SP, (size * 0.54f).coerceIn(12f, 18f))
            h.tvArti.setTextSize(TypedValue.COMPLEX_UNIT_SP, (size * 0.58f).coerceIn(13f, 19f))
            h.tvLatin.text = item.latin
            h.tvLatin.visibility = View.VISIBLE
            h.tvArti.text = item.arti
            h.tvArti.visibility = View.VISIBLE
        }
        override fun getItemCount() = items.size
    }
}
