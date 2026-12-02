package com.mowtiie.feedit;

import android.app.Application;

import com.mowtiie.feedit.crash.CrashHandler;
import com.mowtiie.feedit.sync.NotificationHelper;
import com.mowtiie.feedit.sync.SyncScheduler;
import com.mowtiie.feedit.util.ThemeManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FeedItApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        CrashHandler.install(this);
        ThemeManager.applyPersistedDarkMode(this);
        ThemeManager.setupDynamicColors(this);
        // Neither is needed to draw the first screen, and both touch disk or other processes.
        // The sync worker also ensures the channel before it posts, so the order doesn't matter.
        ExecutorService startup = Executors.newSingleThreadExecutor();
        startup.execute(() -> {
            NotificationHelper.ensureChannel(this);
            SyncScheduler.schedulePeriodicSync(this);
        });
        startup.shutdown();
    }
}