package com.muslimhub.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(5, 19, 14);
    private static final int PANEL = Color.rgb(13, 34, 26);
    private static final int PANEL_2 = Color.rgb(17, 43, 33);
    private static final int GREEN = Color.rgb(25, 185, 133);
    private static final int MUTED = Color.rgb(137, 158, 149);
    private static final int WHITE = Color.rgb(231, 239, 235);

    private LinearLayout root, header, content, bottom;
    private int selectedTab = 0;
    private boolean showLatin = true, showTranslation = true, darkMode = true;
    private int tasbihCount = 0;
    private String lastRead = "Al-Fatihah · ayat 1";

    private final String[] surahs = {
        "Al-Fatihah","Al-Baqarah","Ali 'Imran","An-Nisa'","Al-Ma'idah","Al-An'am","Al-A'raf","Al-Anfal","At-Taubah","Yunus",
        "Hud","Yusuf","Ar-Ra'd","Ibrahim","Al-Hijr","An-Nahl","Al-Isra'","Al-Kahf","Maryam","Ta-Ha",
        "Al-Anbiya'","Al-Hajj","Al-Mu'minun","An-Nur","Al-Furqan","Asy-Syu'ara'","An-Naml","Al-Qasas","Al-'Ankabut","Ar-Rum",
        "Luqman","As-Sajdah","Al-Ahzab","Saba'","Fatir","Ya-Sin","As-Saffat","Sad","Az-Zumar","Ghafir",
        "Fussilat","Asy-Syura","Az-Zukhruf","Ad-Dukhan","Al-Jasiyah","Al-Ahqaf","Muhammad","Al-Fath","Al-Hujurat","Qaf",
        "Az-Zariyat","At-Tur","An-Najm","Al-Qamar","Ar-Rahman","Al-Waqi'ah","Al-Hadid","Al-Mujadilah","Al-Hasyr","Al-Mumtahanah",
        "As-Saff","Al-Jumu'ah","Al-Munafiqun","At-Taghabun","At-Talaq","At-Tahrim","Al-Mulk","Al-Qalam","Al-Haqqah","Al-Ma'arij",
        "Nuh","Al-Jinn","Al-Muzzammil","Al-Muddassir","Al-Qiyamah","Al-Insan","Al-Mursalat","An-Naba'","An-Nazi'at","'Abasa",
        "At-Takwir","Al-Infitar","Al-Mutaffifin","Al-Insyiqaq","Al-Buruj","At-Tariq","Al-A'la","Al-Ghasyiyah","Al-Fajr","Al-Balad",
        "Asy-Syams","Al-Lail","Ad-Duha","Asy-Syarh","At-Tin","Al-'Alaq","Al-Qadr","Al-Bayyinah","Az-Zalzalah","Al-'Adiyat",
        "Al-Qari'ah","At-Takasur","Al-'Asr","Al-Humazah","Al-Fil","Quraisy","Al-Ma'un","Al-Kausar","Al-Kafirun","An-Nasr",
        "Al-Lahab","Al-Ikhlas","Al-Falaq","An-Nas"
    };
    private final String[] doaNames = {
        "Doa Sebelum Tidur","Doa Bangun Tidur","Doa Masuk Kamar Mandi","Doa Keluar Kamar Mandi",
        "Doa Sebelum Wudhu","Doa Setelah Wudhu","Doa Sebelum Makan","Doa Sesudah Makan",
        "Doa Keluar Rumah","Doa Masuk Rumah","Doa Bepergian","Doa Memohon Ilmu"
    };
    private final String[] hadithNames = {
        "Keutamaan niat dalam amal","Menjaga kebersihan","Berbuat baik kepada tetangga",
        "Keutamaan menuntut ilmu","Larangan marah","Senyum adalah sedekah"
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildShell();
        render();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    private GradientDrawable shape(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h));
    }

    private void buildShell() {
        root = column();
        root.setBackgroundColor(BG);
        setContentView(root);

        header = row();
        header.setPadding(dp(16), dp(12), dp(16), dp(12));
        header.setBackgroundColor(BG);
        TextView logo = text("☾", 24, GREEN, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(PANEL_2, 0, 12));
        header.addView(logo, lp(42, 42));

        LinearLayout titleBox = column();
        titleBox.setPadding(dp(10), 0, 0, 0);
        titleBox.addView(text("MuslimHub", 18, WHITE, true));
        titleBox.addView(text("Al-Qur'an · Salat · Hadis", 11, MUTED, false));
        header.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));
        TextView bookmark = text("♧", 23, MUTED, false);
        bookmark.setGravity(Gravity.CENTER);
        header.addView(bookmark, lp(38, 42));
        TextView settings = text("⚙", 22, MUTED, false);
        settings.setGravity(Gravity.CENTER);
        settings.setOnClickListener(v -> showSettings());
        header.addView(settings, lp(38, 42));
        root.addView(header, lp(-1, 66));

        View line = new View(this);
        line.setBackgroundColor(Color.rgb(24, 48, 39));
        root.addView(line, lp(-1, 1));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        content = column();
        content.setPadding(dp(16), dp(14), dp(16), dp(18));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        bottom = row();
        bottom.setPadding(dp(4), dp(7), dp(4), dp(7));
        bottom.setBackgroundColor(Color.rgb(7, 25, 18));
        root.addView(bottom, lp(-1, 64));
    }

    private void render() {
        content.removeAllViews();
        if (selectedTab == 0) renderQuran();
        else if (selectedTab == 1) renderPrayer();
        else if (selectedTab == 2) renderHadith();
        else if (selectedTab == 3) renderDoa();
        else renderMore();
        renderBottom();
    }

    private void heading(String title, String subtitle) {
        content.addView(text(title, 21, WHITE, true), lp(-1, 30));
        if (subtitle != null) {
            TextView sub = text(subtitle, 12, MUTED, false);
            content.addView(sub, lp(-1, 23));
        }
        space(12);
    }

    private void space(int h) {
        View v = new View(this);
        content.addView(v, lp(1, h));
    }

    private LinearLayout card() {
        LinearLayout c = column();
        c.setPadding(dp(14), dp(12), dp(14), dp(12));
        c.setBackground(shape(PANEL, Color.rgb(29, 57, 45), 18));
        LinearLayout.LayoutParams params = lp(-1, -2);
        params.bottomMargin = dp(9);
        content.addView(c, params);
        return c;
    }

    private void addSearch(String hint, java.util.function.Consumer<String> onChange) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setTextColor(WHITE);
        input.setHintTextColor(MUTED);
        input.setHint("⌕   " + hint);
        input.setPadding(dp(14), 0, dp(14), 0);
        input.setBackground(shape(PANEL, Color.rgb(29, 57, 45), 15));
        content.addView(input, lp(-1, 48));
        space(12);
        input.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int count, int after) {}
            public void onTextChanged(CharSequence s, int st, int before, int count) { onChange.accept(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });
    }

    private void renderQuran() {
        LinearLayout hero = card();
        hero.setBackground(shape(Color.rgb(20, 48, 35), Color.rgb(29, 67, 48), 20));
        hero.addView(text("10 Rajab 1448 H", 13, Color.rgb(218, 190, 105), true));
        hero.addView(text("Sabtu, 19 Desember 2026", 12, MUTED, false));
        spaceInside(hero, 12);
        hero.addView(text("Salat berikutnya · Subuh", 12, MUTED, false));
        hero.addView(text("03:47", 31, WHITE, true));
        hero.addView(text("Jadwal demo offline · atur lokasi dan metode", 11, GREEN, true));

        LinearLayout resume = card();
        resume.setOrientation(LinearLayout.HORIZONTAL);
        resume.addView(text("▣", 23, GREEN, true), lp(38, 40));
        LinearLayout rtext = column();
        rtext.setPadding(dp(10), 0, 0, 0);
        rtext.addView(text("Lanjut membaca", 12, MUTED, false));
        rtext.addView(text(lastRead, 15, WHITE, true));
        resume.addView(rtext, new LinearLayout.LayoutParams(0, -2, 1));
        resume.setOnClickListener(v -> openReader("Al-Fatihah"));

        TextView section = text("Al-Qur'an                                      114 surah", 15, WHITE, true);
        content.addView(section, lp(-1, 36));
        final LinearLayout list = column();
        addSearch("Cari surat...", q -> {
            list.removeAllViews();
            for (int i=0; i<surahs.length; i++) {
                final int n = i;
                if (surahs[i].toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)) || String.valueOf(i+1).contains(q)) {
                    addSurahCard(list, n);
                }
            }
        });
        content.addView(list);
        for (int i=0; i<surahs.length; i++) addSurahCard(list, i);
    }

    private void spaceInside(LinearLayout box, int h) {
        View v = new View(this);
        box.addView(v, lp(1,h));
    }

    private void addSurahCard(LinearLayout parent, int index) {
        LinearLayout c = row();
        c.setPadding(dp(12), dp(10), dp(12), dp(10));
        c.setBackground(shape(PANEL, Color.rgb(24, 52, 41), 15));
        LinearLayout.LayoutParams cp = lp(-1, 62);
        cp.bottomMargin = dp(8);
        parent.addView(c, cp);
        TextView number = text(String.valueOf(index+1), 14, GREEN, true);
        number.setGravity(Gravity.CENTER);
        number.setBackground(shape(PANEL_2, Color.rgb(29, 78, 57), 12));
        c.addView(number, lp(38, 38));
        LinearLayout info = column();
        info.setPadding(dp(12), 0, 0, 0);
        info.addView(text(surahs[index], 14, WHITE, true));
        info.addView(text(index == 0 ? "Pembukaan · 7 ayat · Makkiyah" : "Surah · " + (index == 1 ? "286" : "ayat") + " · " + (index < 5 ? "Madaniyah" : "Makkiyah"), 11, MUTED, false));
        c.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(text("سورة", 18, Color.rgb(218, 190, 105), false));
        c.setOnClickListener(v -> openReader(surahs[index]));
    }

    private void openReader(String surah) {
        lastRead = surah + " · ayat 1";
        new AlertDialog.Builder(this)
            .setTitle(surah)
            .setMessage("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\\n\\nAl-Qur'an adalah petunjuk bagi orang-orang yang bertakwa.\\n\\nTampilan ini merupakan contoh pembaca. Dataset teks ayat lengkap dan terjemahan terverifikasi belum disertakan.")
            .setPositiveButton("Tutup", (d,w) -> render())
            .setNeutralButton("Pengaturan ayat", (d,w) -> {
                showReaderOptions();
            }).show();
    }

    private void showReaderOptions() {
        String[] opts = {"Tampilkan/sembunyikan latin", "Tampilkan/sembunyikan terjemahan"};
        new AlertDialog.Builder(this).setTitle("Tampilan bacaan")
            .setItems(opts, (d, which) -> {
                if (which == 0) showLatin = !showLatin; else showTranslation = !showTranslation;
                Toast.makeText(this, "Preferensi bacaan diperbarui", Toast.LENGTH_SHORT).show();
            }).show();
    }

    private void renderPrayer() {
        heading("Jadwal Salat", "Perkiraan offline · pilih lokasi untuk jadwal yang sesuai");
        LinearLayout hero = card();
        hero.setBackground(shape(Color.rgb(20, 48, 35), Color.rgb(29, 67, 48), 20));
        hero.addView(text("10 Rajab 1448 H", 13, Color.rgb(218, 190, 105), true));
        hero.addView(text("Subuh berikutnya", 13, MUTED, false));
        hero.addView(text("03:47", 32, WHITE, true));
        hero.addView(text("Jadwal contoh · bukan acuan waktu ibadah", 11, GREEN, true));
        String[][] times = {{"Imsak","03:35"},{"Subuh","03:47"},{"Terbit","05:11"},{"Dhuha","05:40"},{"Dzuhur","11:31"},{"Ashar","14:58"},{"Maghrib","17:48"},{"Isya","19:05"}};
        for (String[] item : times) {
            LinearLayout c = card();
            c.setOrientation(LinearLayout.HORIZONTAL);
            c.addView(text("◷   " + item[0], 15, WHITE, true), new LinearLayout.LayoutParams(0, dp(28), 1));
            c.addView(text(item[1], 16, WHITE, true));
        }
        LinearLayout actions = row();
        addActionButton(actions, "Lokasi GPS", () -> Toast.makeText(this, "Izin lokasi dan integrasi GPS akan ditambahkan pada tahap berikutnya.", Toast.LENGTH_LONG).show());
        addActionButton(actions, "Metode", () -> new AlertDialog.Builder(this).setTitle("Metode perhitungan").setItems(new String[]{"Kemenag RI","MWL","ISNA"}, (d,w)->Toast.makeText(this,"Metode dipilih",Toast.LENGTH_SHORT).show()).show());
        content.addView(actions, lp(-1, 48));
    }

    private void addActionButton(LinearLayout parent, String label, Runnable action) {
        TextView b = text(label, 12, WHITE, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(shape(PANEL_2, 0, 14));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(42), 1);
        p.setMargins(dp(3), 0, dp(3), 0);
        parent.addView(b, p);
        b.setOnClickListener(v -> action.run());
    }

    private void renderHadith() {
        heading("Ensiklopedia Hadis", "Koleksi contoh · data hadis terverifikasi perlu ditambahkan");
        final LinearLayout list = column();
        addSearch("Cari hadis (min. 3 huruf)...", q -> {
            list.removeAllViews();
            for (int i=0; i<hadithNames.length; i++) if (hadithNames[i].toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))) addHadithCard(list, i);
        });
        content.addView(list);
        for (int i=0; i<hadithNames.length; i++) addHadithCard(list, i);
    }

    private void addHadithCard(LinearLayout parent, int i) {
        LinearLayout c = column();
        c.setPadding(0, dp(12), 0, dp(14));
        parent.addView(c, lp(-1, -2));
        c.addView(text("HADIS CONTOH #" + (i+1), 11, GREEN, true));
        TextView arab = text("إِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ", 23, WHITE, false);
        arab.setGravity(Gravity.RIGHT);
        arab.setPadding(0, dp(8), 0, dp(8));
        c.addView(arab, lp(-1, -2));
        c.addView(text(hadithNames[i], 14, WHITE, true));
        c.addView(text("Teks dan takhrij hadis lengkap belum dimasukkan. Cantumkan kitab, nomor, derajat, dan sumber terverifikasi sebelum publikasi.", 12, MUTED, false));
        View line = new View(this); line.setBackgroundColor(Color.rgb(27, 52, 42));
        LinearLayout.LayoutParams p = lp(-1,1); p.topMargin=dp(12); c.addView(line,p);
    }

    private void renderDoa() {
        heading("Doa & Dzikir", "Kumpulan contoh doa · dapat digunakan offline");
        final LinearLayout list = column();
        addSearch("Cari doa...", q -> {
            list.removeAllViews();
            for (int i=0; i<doaNames.length; i++) if (doaNames[i].toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))) addDoaCard(list, i);
        });
        content.addView(list);
        for (int i=0; i<doaNames.length; i++) addDoaCard(list, i);
    }

    private void addDoaCard(LinearLayout parent, int i) {
        LinearLayout c = row();
        c.setPadding(dp(12), dp(10), dp(12), dp(10));
        c.setBackground(shape(PANEL, Color.rgb(24,52,41), 15));
        LinearLayout.LayoutParams p = lp(-1, 66); p.bottomMargin=dp(8); parent.addView(c,p);
        TextView star = text("☆", 22, GREEN, true); star.setGravity(Gravity.CENTER);
        c.addView(star, lp(36,40));
        LinearLayout info = column(); info.setPadding(dp(10),0,0,0);
        info.addView(text(doaNames[i], 14, WHITE, true));
        info.addView(text("Arab · latin · terjemahan · sumber", 11, MUTED, false));
        c.addView(info, new LinearLayout.LayoutParams(0,-2,1));
        c.addView(text("›", 25, WHITE, false));
        star.setOnClickListener(v -> { star.setText("★"); Toast.makeText(this,"Ditambahkan ke favorit (demo)",Toast.LENGTH_SHORT).show(); });
        c.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle(doaNames[i]).setMessage("بِسْمِ اللَّهِ\\n\\nTeks doa lengkap, transliterasi, terjemahan, dan rujukan perlu dilengkapi dari sumber tepercaya.").setPositiveButton("Tutup",null).show());
    }

    private void renderMore() {
        heading("Lainnya", "Fitur pendukung ibadah");
        String[][] items = {
            {"◎","Dzikir & Tasbih","Target 33x · " + tasbihCount + " putaran"},
            {"☆","Asmaul Husna","99 nama Allah"},
            {"◉","Arah Kiblat","Kompas dan arah Ka'bah"},
            {"▦","Kalender Hijriah","Konversi tanggal"},
            {"♧","Ayat Tersimpan","Bookmark bacaan"},
            {"⚙","Pengaturan","Tema, font, metode"},
            {"ⓘ","Tentang & Sumber Data","Informasi aplikasi"}
        };
        for (int i=0;i<items.length;i++) {
            final int index=i;
            LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL);
            TextView icon=text(items[i][0],21,GREEN,true); icon.setGravity(Gravity.CENTER); icon.setBackground(shape(PANEL_2,0,12));
            c.addView(icon,lp(42,42));
            LinearLayout info=column(); info.setPadding(dp(12),0,0,0);
            info.addView(text(items[i][1],14,WHITE,true));
            info.addView(text(items[i][2],11,MUTED,false));
            c.addView(info,new LinearLayout.LayoutParams(0,-2,1));
            c.addView(text("›",25,WHITE,false));
            c.setOnClickListener(v -> {
                if(index==0) showTasbih();
                else if(index==5) showSettings();
                else if(index==6) new AlertDialog.Builder(this).setTitle("Tentang MuslimHub").setMessage("MuslimHub adalah proyek aplikasi Islami offline-first. Konten agama harus dilengkapi dengan sumber dan verifikasi yang jelas.").setPositiveButton("Tutup",null).show();
                else new AlertDialog.Builder(this).setTitle(items[index][1]).setMessage("Modul ini disiapkan dalam struktur proyek dan akan dikembangkan pada tahap berikutnya.").setPositiveButton("Tutup",null).show();
            });
        }
        LinearLayout info=card();
        info.addView(text("Mode                                      Offline (data di perangkat)",12,WHITE,true));
        info.addView(text("Versi                                                   1.0.0",12,MUTED,false));
    }

    private void showTasbih() {
        LinearLayout box=column(); box.setPadding(dp(20),dp(10),dp(20),dp(10));
        TextView count=text(String.valueOf(tasbihCount),42,GREEN,true); count.setGravity(Gravity.CENTER);
        box.addView(count,lp(-1,70));
        TextView label=text("Subhanallah · Alhamdulillah · Allahu Akbar",12,MUTED,false); label.setGravity(Gravity.CENTER);
        box.addView(label,lp(-1,40));
        new AlertDialog.Builder(this).setTitle("Dzikir & Tasbih").setView(box)
            .setPositiveButton("Hitung +", (d,w)->{tasbihCount++; showTasbih();})
            .setNegativeButton("Reset", (d,w)->{tasbihCount=0; Toast.makeText(this,"Hitungan direset",Toast.LENGTH_SHORT).show();})
            .setNeutralButton("Selesai",null).show();
    }

    private void showSettings() {
        String[] opts={"Tema gelap / terang","Tampilan latin: "+(showLatin?"Aktif":"Nonaktif"),"Terjemahan: "+(showTranslation?"Aktif":"Nonaktif"),"Tentang aplikasi"};
        new AlertDialog.Builder(this).setTitle("Pengaturan").setItems(opts,(d,w)->{
            if(w==0){darkMode=!darkMode; Toast.makeText(this,"Tema pilihan tersimpan untuk sesi ini",Toast.LENGTH_SHORT).show();}
            else if(w==1)showLatin=!showLatin;
            else if(w==2)showTranslation=!showTranslation;
            else new AlertDialog.Builder(this).setMessage("MuslimHub 1.0.0 · Native Java Android").setPositiveButton("OK",null).show();
        }).show();
    }

    private void renderBottom() {
        bottom.removeAllViews();
        String[] labels={"Qur'an","Salat","Hadis","Doa","Lainnya"};
        String[] icons={"◫","◷","▤","☆","▦"};
        for(int i=0;i<labels.length;i++){
            final int index=i;
            LinearLayout item=column();
            item.setGravity(Gravity.CENTER);
            TextView icon=text(icons[i],22,selectedTab==i?GREEN:MUTED,true); icon.setGravity(Gravity.CENTER);
            TextView label=text(labels[i],10,selectedTab==i?GREEN:MUTED,true); label.setGravity(Gravity.CENTER);
            item.addView(icon,lp(-1,27)); item.addView(label,lp(-1,18));
            bottom.addView(item,new LinearLayout.LayoutParams(0,-1,1));
            item.setOnClickListener(v->{selectedTab=index;render();});
        }
    }
}
