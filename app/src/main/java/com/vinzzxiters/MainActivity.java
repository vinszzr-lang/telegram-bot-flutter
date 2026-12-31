package com.vinzzxiters;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;
import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQUEST_SHIZUKU = 100;
    private static final int BG = 0xff07101f;
    private static final int PANEL = 0xff111f35;
    private static final int BLUE = 0xff2878e8;
    private static final int MUTED = 0xff9aacc7;

    private String targetPackage = "com.vinzz.rorr";
    private static final String targetDirectory = "/sdcard/Android/data";
    private LinearLayout profileList;
    private FrameLayout root;
    private TextView shizukuStatus;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<String, Switch> profileSwitches = new HashMap<>();
    private final Map<String, Boolean> busy = new HashMap<>();

    private final Shizuku.OnRequestPermissionResultListener permissionListener = (code, result) -> {
        if (code == REQUEST_SHIZUKU) {
            refreshShizukuStatus();
            showNotice(result == PackageManager.PERMISSION_GRANTED
                    ? "Shizuku berhasil diizinkan" : "Izin Shizuku ditolak",
                    result == PackageManager.PERMISSION_GRANTED);
        }
    };
    private final Shizuku.OnBinderReceivedListener binderReceivedListener = this::refreshShizukuStatus;
    private final Shizuku.OnBinderDeadListener binderDeadListener = this::refreshShizukuStatus;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        loadConfig();
        Shizuku.addRequestPermissionResultListener(permissionListener);
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener);
        Shizuku.addBinderDeadListener(binderDeadListener);
        buildUi();
        refreshShizukuStatus();
        try {
            stageAssets();
            buildProfiles();
        } catch (Exception e) {
            showError("Gagal menyiapkan profil: " + e.getMessage());
        }
    }

    @Override protected void onResume() { super.onResume(); refreshShizukuStatus(); }

    @Override protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        Shizuku.removeBinderReceivedListener(binderReceivedListener);
        Shizuku.removeBinderDeadListener(binderDeadListener);
        super.onDestroy();
    }

    private void loadConfig() {
        try (InputStream in = getAssets().open("config.json");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            JSONObject config = new JSONObject(out.toString("UTF-8"));
            String pkg = config.optString("targetPackage", "com.vinzz.rorr").trim();
            if (!pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+"))
                throw new Exception("targetPackage di config.json tidak valid.");
            targetPackage = pkg;
            
        } catch (Exception e) {
            targetPackage = "com.vinzz.rorr";
            
        }
    }

    private void buildUi() {
        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(32), dp(22), dp(30));
        scroll.addView(page);
        root.addView(scroll);

        TextView brand = text("VINZZXITERS  /  SHIZUKU", 11, 0xff78aaff, true);
        brand.setLetterSpacing(.16f);
        page.addView(brand);
        TextView title = text("File Controller", 29, Color.WHITE, true);
        LinearLayout.LayoutParams titleLp = lp(-1, -2);
        titleLp.topMargin = dp(8);
        page.addView(title, titleLp);
        TextView subtitle = text("Apply files directly into Android/data", 13, MUTED, false);
        LinearLayout.LayoutParams subLp = lp(-1, -2);
        subLp.topMargin = dp(5); subLp.bottomMargin = dp(22);
        page.addView(subtitle, subLp);

        LinearLayout target = card();
        page.addView(target);
        target.addView(text("TARGET APK • OPEN ONLY", 10, MUTED, true));
        TextView packageName = text(targetPackage, 16, Color.WHITE, true);
        LinearLayout.LayoutParams packageLp = lp(-1, -2);
        packageLp.topMargin = dp(8); target.addView(packageName, packageLp);
        TextView targetPath = text("Android / data  (ROOT)", 11, MUTED, false);
        LinearLayout.LayoutParams pathLp = lp(-1, -2);
        pathLp.topMargin = dp(4); target.addView(targetPath, pathLp);

        LinearLayout shizukuCard = card();
        LinearLayout.LayoutParams scp = lp(-1, -2);
        scp.topMargin = dp(13); page.addView(shizukuCard, scp);
        shizukuStatus = text("Memeriksa Shizuku…", 13, Color.WHITE, true);
        shizukuCard.addView(shizukuStatus);
        Button connect = button("CONNECT SHIZUKU", BLUE);
        LinearLayout.LayoutParams connectLp = lp(-1, dp(46));
        connectLp.topMargin = dp(13); shizukuCard.addView(connect, connectLp);
        connect.setOnClickListener(v -> connectShizuku());

        TextView section = text("PROFILES", 11, MUTED, true);
        section.setLetterSpacing(.14f);
        LinearLayout.LayoutParams sectionLp = lp(-1, -2);
        sectionLp.topMargin = dp(24); sectionLp.bottomMargin = dp(10);
        page.addView(section, sectionLp);
        profileList = new LinearLayout(this);
        profileList.setOrientation(LinearLayout.VERTICAL);
        page.addView(profileList);

        Button open = button("OPEN TARGET APK", 0xff183b68);
        LinearLayout.LayoutParams openLp = lp(-1, dp(50));
        openLp.topMargin = dp(16); page.addView(open, openLp);
        open.setOnClickListener(v -> openTargetApp());
        TextView footer = text("File dari lib/1, lib/2, atau lib/3 ditempel langsung ke /sdcard/Android/data sesuai struktur folder sumber. File lama yang tertimpa akan dicadangkan sekali dan dipulihkan saat OFF; file baru akan dihapus saat OFF. Backup tetap tersimpan lokal.", 11, MUTED, false);
        LinearLayout.LayoutParams footLp = lp(-1, -2);
        footLp.topMargin = dp(15); page.addView(footer, footLp);
        setContentView(root);
    }

    private void buildProfiles() throws Exception {
        profileList.removeAllViews();
        try (InputStream in = getAssets().open("config.json");
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096]; int n;
            while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            JSONArray profiles = new JSONObject(out.toString("UTF-8")).getJSONArray("profiles");
            for (int i = 0; i < profiles.length(); i++) addProfile(profiles.getJSONObject(i));
        }
    }

    private void addProfile(JSONObject profile) throws Exception {
        String id = profile.getString("id");
        String name = profile.getString("name");
        String source = profile.getString("source");
        if (!source.matches("[123]")) throw new Exception("Source profil " + name + " harus 1, 2, atau 3.");

        LinearLayout card = card();
        LinearLayout.LayoutParams cardLp = lp(-1, -2);
        cardLp.bottomMargin = dp(11);
        profileList.addView(card, cardLp);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(row);
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        info.addView(text(name, 14, Color.WHITE, true));
        TextView folder = text("SOURCE  /  lib/" + source, 10, MUTED, true);
        LinearLayout.LayoutParams folderLp = lp(-1, -2);
        folderLp.topMargin = dp(5); info.addView(folder, folderLp);

        Switch sw = new Switch(this);
        sw.setText("OFF");
        row.addView(sw);
        profileSwitches.put(id, sw);
        sw.setOnCheckedChangeListener((button, enabled) -> handleToggle(id, source, sw, enabled));
    }

    private void handleToggle(String id, String source, Switch sw, boolean enabled) {
        if (Boolean.TRUE.equals(busy.get(id))) return;
        busy.put(id, true);
        sw.setEnabled(false);
        sw.setText(enabled ? "ON" : "OFF");
        new Thread(() -> {
            try {
                if (enabled) apply(id, source); else restore(id);
                runOnUiThread(() -> showNotice(enabled ? "Profil berhasil diterapkan" : "Backup profil dipulihkan", enabled));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    sw.setOnCheckedChangeListener(null);
                    sw.setChecked(!enabled);
                    sw.setText(!enabled ? "ON" : "OFF");
                    sw.setOnCheckedChangeListener((button, checked) -> handleToggle(id, source, sw, checked));
                    showError(e.getMessage());
                });
            } finally {
                runOnUiThread(() -> {
                    busy.put(id, false);
                    sw.setEnabled(true);
                });
            }
        }).start();
    }

    private void stageAssets() throws Exception {
        File base = new File(getExternalFilesDir(null), "lib");
        for (String folder : new String[]{"1", "2", "3"}) {
            File target = new File(base, folder);
            if (target.exists()) deleteTree(target);
            copyAssetTree("lib/" + folder, target);
        }
    }

    private void copyAssetTree(String asset, File target) throws Exception {
        String[] children = getAssets().list(asset);
        if (children == null || children.length == 0) {
            File parent = target.getParentFile();
            if (parent != null) parent.mkdirs();
            try (InputStream in = getAssets().open(asset); FileOutputStream out = new FileOutputStream(target)) {
                byte[] buffer = new byte[8192]; int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            }
            return;
        }
        target.mkdirs();
        for (String child : children) copyAssetTree(asset + "/" + child, new File(target, child));
    }

    private void deleteTree(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File child : children) deleteTree(child);
        }
        file.delete();
    }

    private void apply(String id, String sourceFolder) throws Exception {
        ensureShizuku();
        File source = new File(getExternalFilesDir(null), "lib/" + sourceFolder);
        if (!source.isDirectory()) throw new Exception("Folder lib/" + sourceFolder + " tidak ditemukan.");
        String backup = new File(getExternalFilesDir(null), "vinzz-backup/" + id).getAbsolutePath();

        // Hanya file yang akan ditimpa yang dicadangkan. Backup disimpan permanen
        // di penyimpanan aplikasi dan tidak dihapus saat profil dimatikan.
        String script = "set -eu; SRC=" + q(source.getAbsolutePath()) + "; DST=" + q(targetDirectory) + "; BK=" + q(backup) + "; " +
            "mkdir -p \"$DST\" \"$BK/files\"; " +
            "find \"$SRC\" -type f ! -name '.keep' | sed \"s#^$SRC/##\" > \"$BK/touched.list.tmp\"; " +
            "[ -s \"$BK/touched.list.tmp\" ] || { echo SOURCE_FOLDER_EMPTY; exit 9; }; " +
            "mv \"$BK/touched.list.tmp\" \"$BK/touched.list\"; " +
            "while IFS= read -r rel; do [ -n \"$rel\" ] || continue; src=\"$SRC/$rel\"; dst=\"$DST/$rel\"; saved=\"$BK/files/$rel\"; " +
            "if [ ! -f \"$saved\" ] && [ -f \"$dst\" ]; then mkdir -p \"$(dirname \"$saved\")\"; cp -p \"$dst\" \"$saved\"; fi; " +
            "mkdir -p \"$(dirname \"$dst\")\"; cp -p \"$src\" \"$dst\"; " +
            "done < \"$BK/touched.list\"";
        runShizuku(script);
    }

    private void restore(String id) throws Exception {
        ensureShizuku();
        String backup = new File(getExternalFilesDir(null), "vinzz-backup/" + id).getAbsolutePath();
        String script = "set -eu; DST=" + q(targetDirectory) + "; BK=" + q(backup) + "; " +
            "[ -f \"$BK/touched.list\" ] || { echo BACKUP_NOT_FOUND; exit 7; }; " +
            "while IFS= read -r rel; do [ -n \"$rel\" ] || continue; saved=\"$BK/files/$rel\"; target=\"$DST/$rel\"; " +
            "if [ -f \"$saved\" ]; then mkdir -p \"$(dirname \"$target\")\"; cp -p \"$saved\" \"$target\"; else rm -f \"$target\"; fi; " +
            "done < \"$BK/touched.list\"";
        runShizuku(script);
    }

    private void ensureShizuku() throws Exception {
        if (!Shizuku.pingBinder()) throw new Exception("Service Shizuku belum aktif.");
        if (Shizuku.isPreV11()) throw new Exception("Versi Shizuku terlalu lama. Perbarui Shizuku.");
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED)
            throw new Exception("VinzzXiters belum mendapat izin Shizuku. Tekan CONNECT SHIZUKU lalu izinkan.");
    }

    private void connectShizuku() {
        try {
            if (!Shizuku.pingBinder()) {
                showError("Service Shizuku belum aktif. Jalankan Shizuku terlebih dahulu.");
                refreshShizukuStatus(); return;
            }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                showNotice("Shizuku sudah authorized", true); refreshShizukuStatus(); return;
            }
            if (Shizuku.isPreV11()) { showError("Versi Shizuku terlalu lama. Perbarui Shizuku."); return; }
            Shizuku.requestPermission(REQUEST_SHIZUKU);
        } catch (Throwable e) { showError("Gagal menghubungkan Shizuku: " + e.getMessage()); }
    }

    private void refreshShizukuStatus() {
        runOnUiThread(() -> {
            if (shizukuStatus == null) return;
            try {
                if (!Shizuku.pingBinder()) shizukuStatus.setText("●  SHIZUKU BELUM AKTIF");
                else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
                    shizukuStatus.setText("●  SHIZUKU TERHUBUNG • AUTHORIZED");
                else shizukuStatus.setText("●  SHIZUKU AKTIF • BELUM AUTHORIZED");
            } catch (Throwable e) { shizukuStatus.setText("●  SHIZUKU TIDAK TERSEDIA"); }
        });
    }

    private void openTargetApp() {
        Intent intent = getPackageManager().getLaunchIntentForPackage(targetPackage);
        if (intent == null) { showNotice("APK " + targetPackage + " belum terpasang", false); return; }
        startActivity(intent);
    }

    private void runShizuku(String command) throws Exception {
        ensureShizuku();
        java.lang.Process process = Shizuku.newProcess(new String[]{"sh", "-c", command}, null, null);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (InputStream in = process.getInputStream()) {
            byte[] buffer = new byte[4096]; int n;
            while ((n = in.read(buffer)) > 0) output.write(buffer, 0, n);
        }
        int code = process.waitFor();
        String result = output.toString("UTF-8");
        if (code != 0) throw new Exception("Operasi gagal (" + code + "): " + result);
    }

    private String q(String value) { return "'" + value.replace("'", "'\\''") + "'"; }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(round(PANEL, 17));
        return card;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value); view.setTextSize(size); view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button button(String label, int color) {
        Button button = new Button(this);
        button.setText(label); button.setTextSize(12); button.setTextColor(Color.WHITE);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false); button.setBackground(round(color, 13));
        return button;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color); drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    private LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density + .5f);
    }

    private void showNotice(String message, boolean success) {
        if (root == null) return;
        TextView toast = text(message, 13, Color.WHITE, true);
        toast.setGravity(Gravity.CENTER_VERTICAL);
        toast.setPadding(dp(17), dp(13), dp(17), dp(13));
        toast.setBackground(round(success ? 0xff138653 : 0xffc0394b, 14));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        params.setMargins(dp(18), 0, dp(18), dp(22));
        root.addView(toast, params);
        toast.setAlpha(0f); toast.setTranslationY(dp(14));
        toast.animate().alpha(1f).translationY(0).setDuration(180).start();
        handler.postDelayed(() -> {
            if (toast.getParent() != null)
                toast.animate().alpha(0f).translationY(dp(10)).setDuration(180)
                    .withEndAction(() -> root.removeView(toast)).start();
        }, 2300);
    }

    private void showError(String message) {
        new AlertDialog.Builder(this).setTitle("VinzzXiters")
            .setMessage(message == null ? "Terjadi kesalahan." : message)
            .setPositiveButton("OK", null).show();
    }
}
