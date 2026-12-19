package com.muslimapk.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import kotlin.math.abs
import androidx.core.content.ContextCompat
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
    private lateinit var searchContainer: LinearLayout
    private lateinit var listContainer: LinearLayout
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
    private lateinit var swDark: MaterialSwitch
    private lateinit var contentFrame: View
    private lateinit var tabSwipeDetector: GestureDetector
    private val tabOrder = listOf(R.id.nav_quran, R.id.nav_hadis, R.id.nav_doa, R.id.nav_settings)

    private val surahIndex = mutableListOf<SurahMeta>()
    private val doaList = mutableListOf<TextCardItem>()
    private val hadisList = mutableListOf<TextCardItem>()
    private val juzCache = mutableMapOf<Int, JSONArray>()

    private var currentTab = R.id.nav_quran
    private var selectedSurah: SurahMeta? = null
    private var showLatin = true
    private var showTrans = true
    private var arabSizeSp = 28f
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
        arabSizeSp = prefs.getFloat("arab_size", 28f)
        bookmarks = prefs.getStringSet("bookmarks", emptySet())?.toMutableSet() ?: mutableSetOf()

        bindViews()
        loadOfflineData()
        setupListeners()
        updateContinueLabel()
        val savedSurahNo = savedInstanceState?.getInt("selected_surah_no", -1) ?: -1
        val lastTab = savedInstanceState?.getInt("current_tab", -1)?.takeIf { it != -1 }
            ?: prefs.getInt("last_tab", R.id.nav_quran)
        currentTab = lastTab
        bottomNav.selectedItemId = lastTab
        showTab(lastTab)
        if (savedSurahNo > 0) {
            surahIndex.find { it.no == savedSurahNo }?.let { openSurah(it) }
        }
        updateThemeIcon()
        updateChipStyles()
        setupSwipeDetector()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (selectedSurah != null) {
                    closeSurah()
                } else {
                    finish()
                }
            }
        })
    }

    private fun bindViews() {
        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        homeHeader = findViewById(R.id.homeHeader)
        surahHeader = findViewById(R.id.surahHeader)
        toggleBar = findViewById(R.id.toggleBar)
        heroContainer = findViewById(R.id.heroContainer)
        searchContainer = findViewById(R.id.searchContainer)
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
        contentFrame = findViewById(R.id.contentFrame)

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
            meta?.let { openSurah(it) }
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
                    animateTabSwipe(direction, tabOrder[nextIdx])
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

    private fun changeArabSize(delta: Float) {
        arabSizeSp = (arabSizeSp + delta).coerceIn(18f, 44f)
        prefs.edit().putFloat("arab_size", arabSizeSp).apply()
        tvArabSizeVal.text = "${arabSizeSp.toInt()}sp"
        refreshCurrentList()
    }

    private fun loadOfflineData() {
        try {
            val idxText = assets.open("juz/surah_index.json").bufferedReader().use { it.readText() }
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
        tvContinue.text = "$nama · ayat $ayat"
    }

    private fun showTab(tabId: Int) {
        currentTab = tabId
        prefs.edit().putInt("last_tab", tabId).apply()
        homeHeader.visibility = View.VISIBLE
        surahHeader.visibility = View.GONE
        toggleBar.visibility = View.GONE
        surahNavBar.visibility = View.GONE

        if (tabId == R.id.nav_settings) {
            tvHeaderTitle.text = "Pengaturan"
            tvHeaderSub.text = "Tampilan & Preferensi"
            listContainer.visibility = View.GONE
            settingsContainer.visibility = View.VISIBLE
            return
        }

        listContainer.visibility = View.VISIBLE
        settingsContainer.visibility = View.GONE
        etSearch.setText("")

        when (tabId) {
            R.id.nav_quran -> {
                tvHeaderTitle.text = "MuslimApk"
                tvHeaderSub.text = "Al-Qur'an · Hadis · Doa"
                heroContainer.visibility = View.VISIBLE
                searchContainer.visibility = View.VISIBLE
                etSearch.hint = "Cari surat..."
            }
            R.id.nav_hadis -> {
                tvHeaderTitle.text = "Hadis Pilihan"
                tvHeaderSub.text = "50 Hadist Shahih Offline"
                heroContainer.visibility = View.GONE
                searchContainer.visibility = View.VISIBLE
                etSearch.hint = "Cari hadis..."
            }
            R.id.nav_doa -> {
                tvHeaderTitle.text = "Doa Harian"
                tvHeaderSub.text = "20 Doa Lengkap Offline"
                heroContainer.visibility = View.GONE
                searchContainer.visibility = View.VISIBLE
                etSearch.hint = "Cari doa..."
            }
        }
        refreshCurrentList()
    }

    private fun openSurah(meta: SurahMeta) {
        selectedSurah = meta
        prefs.edit()
            .putInt("last_surah_no", meta.no)
            .putString("last_surah_nama", meta.nama)
            .putInt("last_surah_ayat", 1)
            .apply()
        updateContinueLabel()

        homeHeader.visibility = View.GONE
        surahHeader.visibility = View.VISIBLE
        heroContainer.visibility = View.GONE
        searchContainer.visibility = View.GONE
        listContainer.visibility = View.VISIBLE
        settingsContainer.visibility = View.GONE
        toggleBar.visibility = View.VISIBLE
        surahNavBar.visibility = View.VISIBLE

        tvSurahTitle.text = meta.nama
        tvSurahSub.text = "${meta.arti} · ${meta.ayat} ayat · ${meta.turun}"

        val prev = surahIndex.find { it.no == meta.no - 1 }
        val next = surahIndex.find { it.no == meta.no + 1 }

        if (prev != null) {
            btnPrevSurah.isEnabled = true
            btnPrevSurah.text = prev.nama
            btnPrevSurah.setOnClickListener { openSurah(prev) }
        } else {
            btnPrevSurah.isEnabled = false
            btnPrevSurah.text = "Awal"
            btnPrevSurah.setOnClickListener(null)
        }

        if (next != null) {
            btnNextSurah.isEnabled = true
            btnNextSurah.text = next.nama
            btnNextSurah.setOnClickListener { openSurah(next) }
        } else {
            btnNextSurah.isEnabled = true
            btnNextSurah.text = "Daftar"
            btnNextSurah.setOnClickListener { closeSurah() }
        }

        refreshCurrentList()
        recyclerView.scrollToPosition(0)
    }

    private fun closeSurah() {
        selectedSurah = null
        val targetTab = if (currentTab == R.id.nav_settings) R.id.nav_quran else currentTab
        currentTab = targetTab
        bottomNav.selectedItemId = targetTab
        showTab(targetTab)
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
        refreshCurrentList()
    }

    private fun copyAyat(item: AyatItem) {
        val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = "${item.arab}\n\n\"${item.arti}\"\n(QS. ${item.nama}: ${item.no})"
        cb.setPrimaryClip(ClipData.newPlainText("Ayat", text))
        Toast.makeText(this, "Disalin: QS. ${item.nama}: ${item.no}", Toast.LENGTH_SHORT).show()
    }

    private fun refreshCurrentList() {
        val q = etSearch.text.toString().trim().lowercase()
        val s = selectedSurah
        if (s != null) {
            val ayatList = mutableListOf<AyatItem>()
            for (j in s.juzList) {
                val arr = loadJuzJson(j) ?: continue
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    if (obj.getInt("surah") == s.no) {
                        ayatList.add(
                            AyatItem(
                                surah = obj.getInt("surah"),
                                nama = obj.getString("nama"),
                                no = obj.getInt("no"),
                                arab = obj.getString("arab"),
                                latin = obj.getString("latin"),
                                arti = obj.getString("arti")
                            )
                        )
                    }
                }
            }
            ayatList.sortBy { it.no }
            recyclerView.adapter = AyatAdapter(ayatList)
            return
        }

        when (currentTab) {
            R.id.nav_quran -> {
                val filtered = surahIndex.filter {
                    q.isEmpty() || it.nama.lowercase().contains(q) || it.arti.lowercase().contains(q) || it.no.toString() == q
                }
                recyclerView.adapter = SurahAdapter(filtered) { openSurah(it) }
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
            h.tvSub.text = "${m.arti} · ${m.ayat} ayat · ${m.turun}"
            h.tvArab.text = m.arab
            h.itemView.setOnClickListener { onClick(m) }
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
            h.tvNo.text = a.no.toString()
            h.tvArab.text = a.arab
            h.tvArab.setTextSize(TypedValue.COMPLEX_UNIT_SP, arabSizeSp)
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
            h.tvArab.setTextSize(TypedValue.COMPLEX_UNIT_SP, (arabSizeSp - 2f).coerceAtLeast(18f))
            h.tvLatin.text = item.latin
            h.tvLatin.visibility = View.VISIBLE
            h.tvArti.text = item.arti
            h.tvArti.visibility = View.VISIBLE
        }
        override fun getItemCount() = items.size
    }
}
