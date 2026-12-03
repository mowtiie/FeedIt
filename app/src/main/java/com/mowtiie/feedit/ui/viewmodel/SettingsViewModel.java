package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mowtiie.feedit.R;
import com.mowtiie.feedit.data.SettingsRepository;
import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.sync.SyncScheduler;
import com.mowtiie.feedit.util.ThemeManager;


public class SettingsViewModel extends AndroidViewModel {

    private final SettingsRepository settings;

    private final MutableLiveData<Boolean> wifiOnly = new MutableLiveData<>();
    private final MutableLiveData<Long> syncIntervalMinutes = new MutableLiveData<>();
    private final MutableLiveData<Long> retentionDays = new MutableLiveData<>();
    private final MutableLiveData<Integer> defaultOpenMode = new MutableLiveData<>();
    private final MutableLiveData<String> readerTextSize = new MutableLiveData<>();
    private final MutableLiveData<Boolean> notificationsEnabled = new MutableLiveData<>();
    private final MutableLiveData<String> darkMode = new MutableLiveData<>();
    private final MutableLiveData<String> startupPage = new MutableLiveData<>();
    private final MutableLiveData<String> contrastLevel = new MutableLiveData<>();
    private final MutableLiveData<Boolean> dynamicColorsEnabled = new MutableLiveData<>();
    private final MutableLiveData<String> articleLayoutStyle = new MutableLiveData<>();
    private final MutableLiveData<Boolean> opmlBusy = new MutableLiveData<>(false);
    private final MutableLiveData<String> statusMessage = new MutableLiveData<>();

    public SettingsViewModel(@NonNull Application application) {
        super(application);
        settings = SettingsRepository.getInstance(application);
        wifiOnly.setValue(settings.isSyncWifiOnly());
        syncIntervalMinutes.setValue(settings.getSyncIntervalMinutes());
        retentionDays.setValue(settings.getRetentionDays());
        defaultOpenMode.setValue(settings.getDefaultOpenMode());
        readerTextSize.setValue(settings.getReaderTextSize());
        notificationsEnabled.setValue(settings.areNotificationsEnabled());
        darkMode.setValue(settings.getDarkMode());
        startupPage.setValue(settings.getStartupPage());
        contrastLevel.setValue(settings.getContrastLevel());
        dynamicColorsEnabled.setValue(settings.isDynamicColorsEnabled());
        articleLayoutStyle.setValue(settings.getArticleLayoutStyle());
    }

    public LiveData<Boolean> getWifiOnly() {
        return wifiOnly;
    }

    public LiveData<Integer> getDefaultOpenMode() {
        return defaultOpenMode;
    }

    public void setDefaultOpenMode(int mode) {
        settings.setDefaultOpenMode(mode);
        defaultOpenMode.setValue(mode);
    }

    /** Replaces every feed's own open mode with the default one. */
    public void applyDefaultOpenModeToAllFeeds() {
        FeedRepository.getInstance(getApplication()).setOpenModeForAllFeeds(settings.getDefaultOpenMode(),
                new RepositoryCallback<Integer>() {
                    @Override
                    public void onComplete(Integer count) {
                        statusMessage.setValue(getApplication().getResources()
                                .getQuantityString(R.plurals.open_mode_applied, count, count));
                    }

                    @Override
                    public void onError(Exception e) {
                        statusMessage.setValue(getApplication().getString(R.string.open_mode_apply_failed, e.getMessage()));
                    }
                });
    }

    public LiveData<String> getReaderTextSize() {
        return readerTextSize;
    }

    public void setReaderTextSize(String size) {
        settings.setReaderTextSize(size);
        readerTextSize.setValue(size);
    }

    public LiveData<Long> getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(long days) {
        settings.setRetentionDays(days);
        retentionDays.setValue(days);
    }

    public LiveData<Long> getSyncIntervalMinutes() {
        return syncIntervalMinutes;
    }

    public LiveData<Boolean> getNotificationsEnabled() {
        return notificationsEnabled;
    }

    public LiveData<String> getDarkMode() {
        return darkMode;
    }

    public LiveData<String> getStartupPage() {
        return startupPage;
    }

    public LiveData<String> getContrastLevel() {
        return contrastLevel;
    }

    public LiveData<Boolean> getDynamicColorsEnabled() {
        return dynamicColorsEnabled;
    }

    public LiveData<String> getArticleLayoutStyle() {
        return articleLayoutStyle;
    }

    public LiveData<Boolean> getOpmlBusy() {
        return opmlBusy;
    }

    public LiveData<String> getStatusMessage() {
        return statusMessage;
    }

    public void setWifiOnly(boolean value) {
        settings.setSyncWifiOnly(value);
        wifiOnly.setValue(value);
        SyncScheduler.schedulePeriodicSync(getApplication());
    }

    public void setSyncIntervalMinutes(long minutes) {
        settings.setSyncIntervalMinutes(minutes);
        syncIntervalMinutes.setValue(minutes);
        SyncScheduler.schedulePeriodicSync(getApplication());
    }

    public void setNotificationsEnabled(boolean value) {
        settings.setNotificationsEnabled(value);
        notificationsEnabled.setValue(value);
    }

    public void setDarkMode(String mode) {
        settings.setDarkMode(mode);
        darkMode.setValue(mode);
        ThemeManager.applyDarkMode(mode);
    }

    public void setStartupPage(String page) {
        settings.setStartupPage(page);
        startupPage.setValue(page);
    }

    public void setContrastLevel(String level) {
        settings.setContrastLevel(level);
        contrastLevel.setValue(level);
    }

    public void setDynamicColorsEnabled(boolean enabled) {
        settings.setDynamicColorsEnabled(enabled);
        dynamicColorsEnabled.setValue(enabled);
    }

    public void setArticleLayoutStyle(String style) {
        settings.setArticleLayoutStyle(style);
        articleLayoutStyle.setValue(style);
    }

    public void exportOpml(Uri targetUri) {
        opmlBusy.setValue(true);
        FeedRepository.getInstance(getApplication()).exportOpml(targetUri, new RepositoryCallback<Integer>() {
            @Override
            public void onComplete(Integer count) {
                opmlBusy.setValue(false);
                statusMessage.setValue(getApplication().getResources().getQuantityString(R.plurals.opml_exported, count, count));
            }

            @Override
            public void onError(Exception e) {
                opmlBusy.setValue(false);
                statusMessage.setValue(getApplication().getString(R.string.opml_export_failed, e.getMessage()));
            }
        });
    }

    public void importOpml(Uri sourceUri) {
        opmlBusy.setValue(true);
        FeedRepository.getInstance(getApplication()).importOpml(sourceUri, new RepositoryCallback<Integer>() {
            @Override
            public void onComplete(Integer count) {
                opmlBusy.setValue(false);
                statusMessage.setValue(getApplication().getResources().getQuantityString(R.plurals.opml_imported, count, count));
            }

            @Override
            public void onError(Exception e) {
                opmlBusy.setValue(false);
                statusMessage.setValue(getApplication().getString(R.string.opml_import_failed, e.getMessage()));
            }
        });
    }
}