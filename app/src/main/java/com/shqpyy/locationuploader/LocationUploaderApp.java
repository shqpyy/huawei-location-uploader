package com.shqpyy.locationuploader;

import android.app.Application;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.work.Configuration;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class LocationUploaderApp extends Application {
    public static final String TAG = "LocationUploader";

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            WorkManager.initialize(this, new Configuration.Builder().build());
            scheduleWorkIfNeeded();
        } catch (Throwable t) {
            Log.e(TAG, "Application init failed", t);
        }
    }

    private void scheduleWorkIfNeeded() {
        try {
            SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
            if (!prefs.getBoolean(MainActivity.KEY_IS_RUNNING, false)) {
                return;
            }

            int interval = prefs.getInt(MainActivity.KEY_UPLOAD_INTERVAL, 10);
            long flex = Math.max(interval / 2, 5);
            PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                    LocationWorker.class, interval, TimeUnit.MINUTES, flex, TimeUnit.MINUTES
            )
            .setConstraints(new androidx.work.Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build())
            .build();

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                    "location_upload_work",
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
            );
        } catch (Throwable t) {
            Log.e(TAG, "Schedule work failed", t);
        }
    }
}
