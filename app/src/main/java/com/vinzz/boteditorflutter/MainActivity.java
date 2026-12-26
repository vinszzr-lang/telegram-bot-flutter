package com.vinzz.boteditorflutter;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private final ExecutorService downloadExecutor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<Intent> fileChooserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (filePathCallback == null) return;
                Uri[] results = null;
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    ClipData clipData = data.getClipData();
                    if (clipData != null && clipData.getItemCount() > 0) {
                        ArrayList<Uri> list = new ArrayList<>();
                        for (int i = 0; i < clipData.getItemCount(); i++) {
                            list.add(clipData.getItemAt(i).getUri());
                        }
                        results = list.toArray(new Uri[0]);
                    } else if (data.getData() != null) {
                        results = new Uri[]{data.getData()};
                    }
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            });

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestRuntimePermissions();

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        webView.addJavascriptInterface(new NativeBridge(), "AndroidBridge");

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    return true;
                }
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                try {
                    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    fileChooserLauncher.launch(Intent.createChooser(intent, "Pilih ZIP Project"));
                } catch (Exception e) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this, "Gagal buka pemilih file", Toast.LENGTH_SHORT).show();
                    return false;
                }
                return true;
            }
        });

        webView.setDownloadListener((url, userAgent, contentDisposition, mimetype, contentLength) -> {
            if (url.startsWith("blob:")) return;
            try {
                DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
                request.setMimeType(mimetype);
                String cookies = CookieManager.getInstance().getCookie(url);
                request.addRequestHeader("cookie", cookies);
                request.addRequestHeader("User-Agent", userAgent);
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "artifact.zip");
                DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
                dm.enqueue(request);
                Toast.makeText(this, "Download dimulai ke Downloads", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, "Gagal download: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    private void requestRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 301);
            }
        }
    }

    private void notifyProgress(long artifactId, String statusText, int pct) {
        String safeText = statusText.replace("'", "");
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript(
                        "window.onInstallProgress && window.onInstallProgress(" + artifactId + ", '" + safeText + "', " + pct + ");",
                        null
                );
            }
        });
    }

    private File findExistingApk(File dir) {
        if (dir == null || !dir.exists()) return null;
        File[] list = dir.listFiles();
        if (list == null) return null;
        for (File f : list) {
            if (f.isFile() && f.getName().toLowerCase().endsWith(".apk") && f.length() > 1024) {
                return f;
            }
        }
        return null;
    }

    private void installApkFile(File apkFile) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (!getPackageManager().canRequestPackageInstalls()) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()));
                startActivity(intent);
                Toast.makeText(this, "Aktifkan izin Install Unknown Apps lalu ulangi", Toast.LENGTH_LONG).show();
                return;
            }
        }
        Uri apkUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", apkFile);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(apkUri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    }

    public class NativeBridge {
        @JavascriptInterface
        public void startBackgroundMonitor(String token, String owner, String repo, String branch, String headSha, long runId, long startedAt, String title) {
            Intent intent = new Intent(MainActivity.this, BuildMonitorService.class);
            intent.putExtra("token", token);
            intent.putExtra("owner", owner);
            intent.putExtra("repo", repo);
            intent.putExtra("branch", branch);
            intent.putExtra("headSha", headSha);
            intent.putExtra("runId", runId);
            intent.putExtra("startedAt", startedAt);
            intent.putExtra("title", title);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
        }

        @JavascriptInterface
        public void stopBackgroundMonitor() {
            Intent intent = new Intent(MainActivity.this, BuildMonitorService.class);
            intent.setAction("STOP");
            startService(intent);
        }

        @JavascriptInterface
        public void downloadAndInstallArtifact(String token, String owner, String repo, long artifactId, String name) {
            downloadExecutor.execute(() -> {
                HttpURLConnection conn = null;
                try {
                    File outDir = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "artifact_" + artifactId);
                    if (!outDir.exists()) outDir.mkdirs();

                    // Cache check: kalau APK sudah pernah diekstrak, langsung install dalam <1 detik!
                    File cachedApk = findExistingApk(outDir);
                    if (cachedApk != null) {
                        notifyProgress(artifactId, "Siap (cache)!", 100);
                        runOnUiThread(() -> installApkFile(cachedApk));
                        return;
                    }

                    notifyProgress(artifactId, "Menghubungkan...", 5);
                    String apiUrl = "https://api.github.com/repos/" + owner + "/" + repo + "/actions/artifacts/" + artifactId + "/zip";

                    // Ikuti redirect 302 manual supaya header Authorization tidak bikin lambat/error di storage tujuan
                    HttpURLConnection apiConn = (HttpURLConnection) new URL(apiUrl).openConnection();
                    apiConn.setInstanceFollowRedirects(false);
                    apiConn.setRequestProperty("Authorization", "Bearer " + token);
                    apiConn.setRequestProperty("Accept", "application/vnd.github+json");
                    apiConn.setConnectTimeout(10000);
                    apiConn.setReadTimeout(15000);
                    int code = apiConn.getResponseCode();
                    if (code == HttpURLConnection.HTTP_MOVED_TEMP || code == HttpURLConnection.HTTP_MOVED_PERM || code == 307 || code == 308) {
                        String loc = apiConn.getHeaderField("Location");
                        apiConn.disconnect();
                        conn = (HttpURLConnection) new URL(loc).openConnection();
                        conn.setConnectTimeout(10000);
                        conn.setReadTimeout(30000);
                    } else {
                        conn = apiConn;
                    }

                    long totalLen = conn.getContentLengthLong();
                    File zipFile = new File(outDir, name + ".zip");
                    byte[] buf = new byte[65536];

                    try (BufferedInputStream in = new BufferedInputStream(conn.getInputStream(), 65536);
                         BufferedOutputStream fos = new BufferedOutputStream(new FileOutputStream(zipFile), 65536)) {
                        long downloaded = 0;
                        int lastPct = 0;
                        int n;
                        while ((n = in.read(buf)) != -1) {
                            fos.write(buf, 0, n);
                            downloaded += n;
                            if (totalLen > 0) {
                                int pct = (int) Math.min(90, (downloaded * 90) / totalLen);
                                if (pct >= lastPct + 10) {
                                    lastPct = pct;
                                    notifyProgress(artifactId, "Download " + pct + "%", pct);
                                }
                            }
                        }
                    }
                    conn.disconnect();
                    conn = null;

                    notifyProgress(artifactId, "Ekstrak APK...", 93);
                    File foundApk = null;
                    try (ZipInputStream zis = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile), 65536))) {
                        ZipEntry entry;
                        while ((entry = zis.getNextEntry()) != null) {
                            if (entry.isDirectory()) continue;
                            File outFile = new File(outDir, new File(entry.getName()).getName());
                            try (BufferedOutputStream fos = new BufferedOutputStream(new FileOutputStream(outFile), 65536)) {
                                int n;
                                while ((n = zis.read(buf)) != -1) fos.write(buf, 0, n);
                            }
                            if (outFile.getName().toLowerCase().endsWith(".apk")) {
                                foundApk = outFile;
                            }
                        }
                    }
                    zipFile.delete();

                    final File apkToInstall = foundApk;
                    if (apkToInstall != null) {
                        notifyProgress(artifactId, "Membuka installer...", 100);
                        runOnUiThread(() -> installApkFile(apkToInstall));
                    } else {
                        notifyProgress(artifactId, "Bukan APK", 0);
                        runOnUiThread(() -> Toast.makeText(MainActivity.this, "Tidak ada file .apk di dalam artifact", Toast.LENGTH_LONG).show());
                    }
                } catch (Exception e) {
                    if (conn != null) conn.disconnect();
                    notifyProgress(artifactId, "Gagal", 0);
                    runOnUiThread(() -> Toast.makeText(MainActivity.this, "Gagal download/install: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
            });
        }
    }

    @Override
    protected void onDestroy() {
        downloadExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
