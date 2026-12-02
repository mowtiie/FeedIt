package com.mowtiie.feedit.sync;

import android.content.Context;

import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.mowtiie.feedit.data.SettingsRepository;

import java.util.concurrent.TimeUnit;

public final class SyncScheduler {

    private static final String PERIODIC_WORK_NAME = "feedit_periodic_sync";
    public static final String MANUAL_SYNC_WORK_NAME = "feedit_manual_sync";
    private static final String FEED_SYNC_WORK_NAME_PREFIX = "feedit_feed_sync_";

    private SyncScheduler() {
    }

    public static void schedulePeriodicSync(Context context) {
        long intervalMinutes = SettingsRepository.getInstance(context).getSyncIntervalMinutes();
        long clampedMinutes = Math.max(intervalMinutes, PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS / 60000L);

        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                SyncWorker.class, clampedMinutes, TimeUnit.MINUTES)
                .setConstraints(buildConstraints(context))
                .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request);
    }

    public static void triggerManualSync(Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork(MANUAL_SYNC_WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    public static void triggerFeedSync(Context context, long feedId) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setInputData(new Data.Builder().putLong(SyncWorker.KEY_FEED_ID, feedId).build())
                .setConstraints(new Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build())
                .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork(feedSyncWorkName(feedId), ExistingWorkPolicy.REPLACE, request);
    }

    public static String feedSyncWorkName(long feedId) {
        return FEED_SYNC_WORK_NAME_PREFIX + feedId;
    }

    private static Constraints buildConstraints(Context context) {
        boolean wifiOnly = SettingsRepository.getInstance(context).isSyncWifiOnly();
        NetworkType networkType = wifiOnly ? NetworkType.UNMETERED : NetworkType.CONNECTED;
        return new Constraints.Builder().setRequiredNetworkType(networkType).build();
    }
}