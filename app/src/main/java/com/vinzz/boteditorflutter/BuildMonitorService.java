package com.vinzz.boteditorflutter;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BuildMonitorService extends Service {

    public static final String CHANNEL_RUNNING = "bef_build_running";
    public static final String CHANNEL_RESULT = "bef_build_result";
    public static final int NOTIF_FG_ID = 1001;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    private String token = "";
    private String owner = "";
    private String repo = "";
    private String branch = "main";
    private String headSha = "";
    private long runId = 0;
    private long startedAt = 0;
    private String title = "GitHub Actions";

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            executor.execute(() -> {
                try {
                    pollOnce();
                } catch (Exception ignored) {
                }
                if (running) {
                    handler.postDelayed(this, 10000);
                }
            });
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createChannels();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            if ("STOP".equals(action)) {
                stopMonitoring();
                return START_NOT_STICKY;
            }
            token = safe(intent.getStringExtra("token"));
            owner = safe(intent.getStringExtra("owner"));
            repo = safe(intent.getStringExtra("repo"));
            branch = safe(intent.getStringExtra("branch"), "main");
            headSha = safe(intent.getStringExtra("headSha"));
            runId = intent.getLongExtra("runId", 0);
            startedAt = intent.getLongExtra("startedAt", System.currentTimeMillis());
            title = safe(intent.getStringExtra("title"), "Build");
        }

        startForeground(NOTIF_FG_ID, buildRunningNotification("Memantau " + title + "...", "00:00"));
        running = true;
        handler.removeCallbacks(pollRunnable);
        handler.post(pollRunnable);
        return START_STICKY;
    }

    private void stopMonitoring() {
        running = false;
        handler.removeCallbacks(pollRunnable);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    private void pollOnce() throws Exception {
        if (token.isEmpty() || owner.isEmpty() || repo.isEmpty()) return;
        String elapsed = formatElapsed(System.currentTimeMillis() - startedAt);

        String apiUrl;
        if (runId > 0) {
            apiUrl = "https://api.github.com/repos/" + owner + "/" + repo + "/actions/runs/" + runId;
        } else if (!headSha.isEmpty()) {
            apiUrl = "https://api.github.com/repos/" + owner + "/" + repo + "/actions/runs?head_sha=" + headSha;
        } else {
            apiUrl = "https://api.github.com/repos/" + owner + "/" + repo + "/actions/runs?branch=" + branch + "&per_page=1";
        }

        JSONObject json = httpGetJson(apiUrl, token);
        JSONObject runObj = null;
        if (json.has("workflow_runs")) {
            JSONArray arr = json.getJSONArray("workflow_runs");
            if (arr.length() > 0) runObj = arr.getJSONObject(0);
        } else {
            runObj = json;
        }

        if (runObj == null) {
            updateRunningNotif("Menunggu run baru (" + title + ")", elapsed);
            return;
        }

        runId = runObj.optLong("id", runId);
        String status = runObj.optString("status", "queued");
        String conclusion = runObj.optString("conclusion", "");

        if ("completed".equals(status)) {
            boolean ok = "success".equals(conclusion);
            String msg = ok
                    ? "Build BERHASIL dalam " + elapsed + " (" + owner + "/" + repo + ")"
                    : "Build GAGAL (" + (conclusion.isEmpty() ? "failed" : conclusion) + ") dalam " + elapsed;
            showResultNotification(ok ? "Build Berhasil ✅" : "Build Gagal ❌", msg);
            stopMonitoring();
        } else {
            updateRunningNotif("Status: " + status + " • Run #" + runId, elapsed);
        }
    }

    private void updateRunningNotif(String text, String elapsed) {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIF_FG_ID, buildRunningNotification(text, elapsed));
        }
    }

    private Notification buildRunningNotification(String text, String elapsed) {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        return new NotificationCompat.Builder(this, CHANNEL_RUNNING)
                .setSmallIcon(android.R.drawable.stat_sys_upload)
                .setContentTitle(title + " • " + elapsed)
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private void showResultNotification(String heading, String body) {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(
                this, 1, openIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        Notification notif = new NotificationCompat.Builder(this, CHANNEL_RESULT)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(heading)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build();

        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify((int) (System.currentTimeMillis() % 100000) + 2000, notif);
        }
    }

    private void createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel chRun = new NotificationChannel(
                    CHANNEL_RUNNING, "Pantau Build Latar Belakang", NotificationManager.IMPORTANCE_LOW
            );
            NotificationChannel chRes = new NotificationChannel(
                    CHANNEL_RESULT, "Hasil Build GitHub Actions", NotificationManager.IMPORTANCE_HIGH
            );
            nm.createNotificationChannel(chRun);
            nm.createNotificationChannel(chRes);
        }
    }

    private JSONObject httpGetJson(String urlStr, String pat) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setRequestProperty("Authorization", "Bearer " + pat);
        conn.setRequestProperty("Accept", "application/vnd.github+json");
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        conn.disconnect();
        return new JSONObject(sb.toString());
    }

    private String formatElapsed(long ms) {
        long sec = Math.max(0, ms / 1000);
        long h = sec / 3600;
        long m = (sec % 3600) / 60;
        long s = sec % 60;
        if (h > 0) return String.format("%02d:%02d:%02d", h, m, s);
        return String.format("%02d:%02d", m, s);
    }

    private String safe(String v) { return v == null ? "" : v.trim(); }
    private String safe(String v, String def) { return (v == null || v.trim().isEmpty()) ? def : v.trim(); }

    @Override
    public void onDestroy() {
        running = false;
        handler.removeCallbacks(pollRunnable);
        executor.shutdownNow();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
