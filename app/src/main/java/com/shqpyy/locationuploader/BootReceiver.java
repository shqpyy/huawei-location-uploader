package com.shqpyy.locationuploader;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import java.util.concurrent.TimeUnit;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                || Intent.ACTION_QUICKBOOT_POWERON.equals(intent.getAction())) {
            SharedPreferences prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE);
            if (prefs.getBoolean(MainActivity.KEY_IS_RUNNING, false)) {
                int interval = prefs.getInt(MainActivity.KEY_UPLOAD_INTERVAL, 10);
                long flex = Math.max(interval / 2, 5);
                PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                        LocationWorker.class, interval, TimeUnit.MINUTES, flex, TimeUnit.MINUTES
                )
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .build();

                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                        "location_upload_work",
                        ExistingPeriodicWorkPolicy.REPLACE,
                        request
                );
            }
        }
    }
}
