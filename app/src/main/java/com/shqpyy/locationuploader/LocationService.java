package com.shqpyy.locationuploader;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class LocationService extends Service {
    public static final String TAG = "LocationUploader";
    public static final String CHANNEL_ID = "location_service_channel";
    public static final int NOTIFICATION_ID = 1;

    private FusedLocationProviderClient fusedClient;
    private SharedPreferences prefs;
    private final Executor executor = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIFICATION_ID, buildNotification("准备中..."));
        fetchAndUpload();
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopForeground(true);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "位置上传服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("后台持续上传位置");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification(String content) {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("位置上传中")
                .setContentText(content)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }

    private void fetchAndUpload() {
        int interval = prefs.getInt(MainActivity.KEY_UPLOAD_INTERVAL, 10);
        int quietStart = prefs.getInt(MainActivity.KEY_QUIET_START, 23);
        int quietEnd = prefs.getInt(MainActivity.KEY_QUIET_END, 8);

        if (isQuietHours(quietStart, quietEnd)) {
            updateNotification("免打扰中");
            stopSelf();
            return;
        }

        try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener(executor, location -> {
                        if (location != null) {
                            uploadLocation(location);
                        }
                        stopSelf();
                    })
                    .addOnFailureListener(executor, e -> {
                        Log.e(TAG, "获取位置失败", e);
                        updateNotification("获取位置失败");
                        stopSelf();
                    });
        } catch (SecurityException e) {
            Log.e(TAG, "无位置权限", e);
            updateNotification("无位置权限");
            stopSelf();
        }
    }

    private boolean isQuietHours(int start, int end) {
        java.util.Calendar cal = java.util.Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"));
        int hour = cal.get(java.util.Calendar.HOUR_OF_DAY);
        if (start > end) {
            return hour >= start || hour < end;
        } else {
            return hour >= start && hour < end;
        }
    }

    private void uploadLocation(Location location) {
        String serverUrl = prefs.getString(MainActivity.KEY_SERVER_URL, "");
        if (serverUrl == null || serverUrl.trim().isEmpty()) {
            updateNotification("未设置服务器");
            stopSelf();
            return;
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("lat", location.getLatitude());
            payload.put("lon", location.getLongitude());
            payload.put("accuracy_m", (float) location.getAccuracy());
            payload.put("source", location.getProvider());
            payload.put("timestamp", System.currentTimeMillis());

            URL url = new URL(serverUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setDoOutput(true);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(payload.toString().getBytes("UTF-8"));
            }

            int code = conn.getResponseCode();
            Log.i(TAG, "上传结果: " + code + " url=" + serverUrl);
            if (code >= 200 && code < 300) {
                updateNotification("上传成功 " + formatTime(new Date(location.getTime())));
            } else {
                updateNotification("上传失败 HTTP " + code);
            }
        } catch (Exception e) {
            Log.e(TAG, "上传异常", e);
            updateNotification("上传异常");
        }
    }

    private String formatTime(Date date) {
        return new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(date);
    }

    private void updateNotification(String text) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, buildNotification(text));
        }
    }
}
