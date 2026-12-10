package com.shqpyy.locationuploader;

import android.app.Application;
import android.content.SharedPreferences;

import androidx.work.Configuration;
import androidx.work.WorkManager;

public class LocationUploaderApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        WorkManager.initialize(this, new Configuration.Builder().build());

        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        if (prefs.getBoolean(MainActivity.KEY_IS_RUNNING, false)) {
            int interval = prefs.getInt(MainActivity.KEY_UPLOAD_INTERVAL, 10);
            long flex = Math.max(interval / 2, 5);
            androidx.work.PeriodicWorkRequest request = new androidx.work.PeriodicWorkRequest.Builder(
                    LocationWorker.class, interval, java.util.concurrent.TimeUnit.MINUTES, flex, java.util.concurrent.TimeUnit.MINUTES
            )
            .setConstraints(new androidx.work.Constraints.Builder()
                    .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                    .build())
            .build();

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                    "location_upload_work",
                    androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                    request
            );
        }
    }
}
