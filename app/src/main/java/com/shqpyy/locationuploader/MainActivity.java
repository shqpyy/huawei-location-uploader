package com.shqpyy.locationuploader;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Switch;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.LocationSettingsResponse;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.Task;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    public static final String PREFS_NAME = "LocationUploaderPrefs";
    public static final String KEY_UPLOAD_INTERVAL = "upload_interval_minutes";
    public static final String KEY_QUIET_START = "quiet_start_hour";
    public static final String KEY_QUIET_END = "quiet_end_hour";
    public static final String KEY_SERVER_URL = "server_url";
    public static final String KEY_IS_RUNNING = "is_running";

    private Switch switchRunning;
    private TextView textStatus;
    private Button btnSettings;
    private Button btnRequestBattery;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION));
                boolean post = Boolean.TRUE.equals(result.get(Manifest.permission.POST_NOTIFICATIONS));
                if (fine && post) {
                    updateStatus();
                } else {
                    Toast.makeText(this, "需要位置和通知权限", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Intent> batteryLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                updateStatus();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_main);

            switchRunning = findViewById(R.id.switch_running);
            textStatus = findViewById(R.id.text_status);
            btnSettings = findViewById(R.id.btn_settings);
            btnRequestBattery = findViewById(R.id.btn_request_battery);

            btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
            btnRequestBattery.setOnClickListener(v -> requestBatteryOptimization());

            switchRunning.setOnCheckedChangeListener((buttonView, isChecked) -> {
                SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
                prefs.edit().putBoolean(KEY_IS_RUNNING, isChecked).apply();
                if (isChecked) {
                    String server = prefs.getString(KEY_SERVER_URL, "");
                    if (server == null || server.trim().isEmpty()) {
                        Toast.makeText(this, "请先在设置里填写服务器地址", Toast.LENGTH_LONG).show();
                        switchRunning.setChecked(false);
                        prefs.edit().putBoolean(KEY_IS_RUNNING, false).apply();
                        return;
                    }
                    ensurePermissionsAndStart();
                } else {
                    stopService(new Intent(this, LocationService.class));
                    updateStatus();
                }
            });

            updateStatus();
        } catch (Throwable t) {
            Toast.makeText(this, "启动失败: " + t.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void ensurePermissionsAndStart() {
        boolean fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean post = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;

        if (!fine || !post) {
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS
            });
            return;
        }
        startLocationService();
    }

    private void startLocationService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Task<LocationSettingsResponse> task = LocationServices.getSettingsClient(this)
                    .checkLocationSettings(new LocationSettingsRequest.Builder()
                            .addLocationRequest(LocationRequest.create()
                                    .setInterval(10000)
                                    .setPriority(Priority.PRIORITY_HIGH_ACCURACY))
                            .build());
            task.addOnSuccessListener(response -> startService(new Intent(MainActivity.this, LocationService.class)))
               .addOnFailureListener(e -> {
                   Toast.makeText(this, "请开启位置服务", Toast.LENGTH_LONG).show();
                   switchRunning.setChecked(false);
               });
        } else {
            startService(new Intent(this, LocationService.class));
        }
    }

    private void requestBatteryOptimization() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (!pm.isIgnoringBatteryOptimizations(getPackageName())) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(Uri.parse("package:" + getPackageName()));
                batteryLauncher.launch(intent);
            } else {
                Toast.makeText(this, "已忽略电池优化", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateStatus() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean running = prefs.getBoolean(KEY_IS_RUNNING, false);
        switchRunning.setChecked(running);

        int interval = prefs.getInt(KEY_UPLOAD_INTERVAL, 10);
        int quietStart = prefs.getInt(KEY_QUIET_START, 23);
        int quietEnd = prefs.getInt(KEY_QUIET_END, 8);
        String server = prefs.getString(KEY_SERVER_URL, "");

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        StringBuilder sb = new StringBuilder();
        sb.append("状态：").append(running ? "运行中" : "已停止").append("\n");
        sb.append("上传间隔：").append(interval).append(" 分钟\n");
        sb.append("免打扰：").append(quietStart).append(":00 - ").append(quietEnd).append(":00\n");
        sb.append("服务器：").append(server.isEmpty() ? "未设置" : server).append("\n");
        sb.append("时间：").append(sdf.format(new Date())).append("\n");

        boolean hasFine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean hasBattery = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            hasBattery = pm.isIgnoringBatteryOptimizations(getPackageName());
        }
        sb.append("权限：位置=").append(hasFine ? "✅" : "❌").append(" 电池=").append(hasBattery ? "✅" : "❌").append("\n");

        textStatus.setText(sb.toString());
    }
}
