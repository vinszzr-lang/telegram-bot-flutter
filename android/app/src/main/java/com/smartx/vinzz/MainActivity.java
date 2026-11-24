package com.smartx.vinzz;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

import io.flutter.embedding.android.FlutterActivity;
import io.flutter.embedding.engine.FlutterEngine;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;

/** Native Android bridge for the Flutter Smart X application. */
public class MainActivity extends FlutterActivity {
    private static final String CHANNEL = "smartx/downloads";

    @Override
    public void configureFlutterEngine(@NonNull FlutterEngine flutterEngine) {
        super.configureFlutterEngine(flutterEngine);
        new MethodChannel(flutterEngine.getDartExecutor().getBinaryMessenger(), CHANNEL)
                .setMethodCallHandler((call, result) -> {
                    try {
                        if ("getDeviceStatus".equals(call.method)) {
                            result.success(getDeviceStatus());
                        } else if ("saveAudio".equals(call.method)) {
                            saveAudio(call, result);
                        } else {
                            result.notImplemented();
                        }
                    } catch (Exception error) {
                        result.error("SMARTX_ERROR", error.getMessage(), null);
                    }
                });
    }

    private Map<String, Object> getDeviceStatus() {
        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        int percent = (level >= 0 && scale > 0) ? Math.round(level * 100f / scale) : -1;
        int state = battery == null ? -1 : battery.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean charging = state == BatteryManager.BATTERY_STATUS_CHARGING
                || state == BatteryManager.BATTERY_STATUS_FULL;

        String networkName = "Offline";
        ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager != null) {
            Network active = manager.getActiveNetwork();
            NetworkCapabilities caps = active == null ? null : manager.getNetworkCapabilities(active);
            if (caps != null) {
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) networkName = "Wi-Fi";
                else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) networkName = "Mobile Data";
                else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) networkName = "Ethernet";
                else networkName = "Terhubung";
            }
        }

        Map<String, Object> data = new HashMap<>();
        data.put("model", (Build.MANUFACTURER + " " + Build.MODEL).trim());
        data.put("os", "Android " + Build.VERSION.RELEASE);
        data.put("battery", percent);
        data.put("charging", charging);
        data.put("network", networkName);
        return data;
    }

    private void saveAudio(MethodCall call, MethodChannel.Result result) throws Exception {
        byte[] bytes = call.argument("bytes");
        if (bytes == null || bytes.length == 0) throw new IllegalArgumentException("Audio data kosong");
        String fileName = call.argument("fileName");
        String mimeType = call.argument("mimeType");
        if (fileName == null || fileName.trim().isEmpty()) fileName = "SmartX_Audio.mp3";
        fileName = fileName.replace("/", "_").replace("\\", "_");
        if (mimeType == null || mimeType.trim().isEmpty()) mimeType = "audio/mpeg";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mimeType);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Smart X");
            values.put(MediaStore.MediaColumns.IS_PENDING, 1);
            android.net.Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IllegalStateException("Tidak dapat membuat file Download");
            try (OutputStream stream = getContentResolver().openOutputStream(uri)) {
                if (stream == null) throw new IllegalStateException("Tidak dapat membuka file Download");
                stream.write(bytes);
                stream.flush();
            }
            ContentValues complete = new ContentValues();
            complete.put(MediaStore.MediaColumns.IS_PENDING, 0);
            getContentResolver().update(uri, complete, null, null);
            result.success(uri.toString());
        } else {
            File folder = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "Smart X");
            if (!folder.exists() && !folder.mkdirs()) throw new IllegalStateException("Folder Download tidak dapat dibuat");
            File output = new File(folder, fileName);
            try (java.io.FileOutputStream stream = new java.io.FileOutputStream(output)) {
                stream.write(bytes);
                stream.flush();
            }
            result.success(output.getAbsolutePath());
        }
    }
}
