package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;
import android.database.sqlite.SQLiteConstraintException;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mowtiie.feedit.R;
import com.mowtiie.feedit.data.SettingsRepository;
import com.mowtiie.feedit.data.DatabaseHelper;
import com.mowtiie.feedit.data.FeedDao;
import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.TagDao;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.parser.OpmlEntry;
import com.mowtiie.feedit.parser.OpmlExportEntry;
import com.mowtiie.feedit.parser.OpmlParser;
import com.mowtiie.feedit.parser.OpmlWriter;
import com.mowtiie.feedit.sync.SyncScheduler;
import com.mowtiie.feedit.util.ThemeManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsViewModel extends AndroidViewModel {

    private final SettingsRepository settings;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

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
    private final MutableLiveData<String> opmlMessage = new MutableLiveData<>();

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

    @Override
    protected void onCleared() {
        // shutdown(), not shutdownNow(): an OPML import in flight finishes instead of stopping half-way.
        ioExecutor.shutdown();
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

    public LiveData<String> getOpmlMessage() {
        return opmlMessage;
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
        ioExecutor.execute(() -> {
            try {
                DatabaseHelper dbHelper = DatabaseHelper.getInstance(getApplication());
                FeedDao feedDao = new FeedDao(dbHelper);
                List<FeedTags> feeds = feedDao.getAllFeedsWithTags();

                List<OpmlExportEntry> entries = new ArrayList<>();
                for (FeedTags ft : feeds) {
                    List<String> tagNames = new ArrayList<>();
                    for (Tag tag : ft.getTags()) {
                        tagNames.add(tag.getName());
                    }
                    entries.add(new OpmlExportEntry(
                            ft.getFeed().getUrl(), ft.getFeed().getTitle(), ft.getFeed().getSiteUrl(), tagNames));
                }

                try (OutputStream out = getApplication().getContentResolver().openOutputStream(targetUri)) {
                    if (out == null) {
                        throw new IOException("Couldn't open the chosen file for writing");
                    }
                    new OpmlWriter().write(out, entries);
                }

                opmlMessage.postValue(getApplication().getResources().getQuantityString(R.plurals.opml_exported, entries.size(), entries.size()));
            } catch (Exception e) {
                opmlMessage.postValue(getApplication().getString(R.string.opml_export_failed, e.getMessage()));
            } finally {
                opmlBusy.postValue(false);
            }
        });
    }


    public void importOpml(Uri sourceUri) {
        opmlBusy.setValue(true);
        ioExecutor.execute(() -> {
            try (InputStream in = getApplication().getContentResolver().openInputStream(sourceUri)) {
                if (in == null) {
                    throw new IOException("Couldn't open the chosen file for reading");
                }
                List<OpmlEntry> entries = new OpmlParser().parse(in);

                DatabaseHelper dbHelper = DatabaseHelper.getInstance(getApplication());
                FeedDao feedDao = new FeedDao(dbHelper);
                TagDao tagDao = new TagDao(dbHelper);

                Map<String, Long> tagIdByLowerName = new HashMap<>();
                for (Tag tag : tagDao.getAllTags()) {
                    tagIdByLowerName.put(tag.getName().toLowerCase(Locale.US), tag.getId());
                }

                int imported = 0;
                for (OpmlEntry entry : entries) {
                    if (entry.getFeedUrl() == null || entry.getFeedUrl().trim().isEmpty()) {
                        continue;
                    }

                    List<Long> tagIds = new ArrayList<>();
                    for (String tagName : entry.getTagNames()) {
                        String key = tagName.toLowerCase(Locale.US);
                        Long tagId = tagIdByLowerName.get(key);
                        if (tagId == null) {
                            tagId = tagDao.insertTag(new Tag(tagName, null));
                            tagIdByLowerName.put(key, tagId);
                        }
                        tagIds.add(tagId);
                    }

                    Feed feed = new Feed();
                    feed.setOpenMode(settings.getDefaultOpenMode());
                    feed.setUrl(entry.getFeedUrl());
                    feed.setTitle(entry.getTitle());
                    feed.setSiteUrl(entry.getSiteUrl());
                    feed.setCreatedAt(System.currentTimeMillis());
                    feed.setNotifyNew(true);
                    feed.setOpenMode(Feed.OPEN_MODE_BROWSER);

                    try {
                        long feedId = feedDao.insertFeed(feed);
                        feedDao.setTagsForFeed(feedId, tagIds);
                        imported++;
                    } catch (SQLiteConstraintException ignored) {
                    }
                }

                FeedRepository.getInstance(getApplication()).loadFeedsWithTags();
                opmlMessage.postValue(getApplication().getResources().getQuantityString(R.plurals.opml_imported, imported, imported));
            } catch (Exception e) {
                opmlMessage.postValue(getApplication().getString(R.string.opml_import_failed, e.getMessage()));
            } finally {
                opmlBusy.postValue(false);
            }
        });
    }
}