package com.mowtiie.feedit.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.util.PrefsKeys;

/** Single typed access point for every user setting. Nothing else should touch the preferences file. */
public class SettingsRepository {

    public static final long DEFAULT_SYNC_INTERVAL_MINUTES = 60L;
    public static final String DARK_MODE_SYSTEM = "system";

    private static volatile SettingsRepository instance;

    private final SharedPreferences prefs;

    private SettingsRepository(Context context) {
        prefs = context.getSharedPreferences(PrefsKeys.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static SettingsRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (SettingsRepository.class) {
                if (instance == null) {
                    instance = new SettingsRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public ArticleDao.SortOrder getSortOrder() {
        String name = prefs.getString(PrefsKeys.SORT_ORDER, ArticleDao.SortOrder.NEWEST.name());
        try {
            return ArticleDao.SortOrder.valueOf(name);
        } catch (IllegalArgumentException e) {
            return ArticleDao.SortOrder.NEWEST;
        }
    }

    public void setSortOrder(ArticleDao.SortOrder order) {
        prefs.edit().putString(PrefsKeys.SORT_ORDER, order.name()).apply();
    }

    public boolean isShowRead() {
        return prefs.getBoolean(PrefsKeys.SHOW_READ, true);
    }

    public boolean isShowUnread() {
        return prefs.getBoolean(PrefsKeys.SHOW_UNREAD, true);
    }

    public void setReadStateFilter(boolean showRead, boolean showUnread) {
        prefs.edit()
                .putBoolean(PrefsKeys.SHOW_READ, showRead)
                .putBoolean(PrefsKeys.SHOW_UNREAD, showUnread)
                .apply();
    }

    public boolean isStarredOnly() {
        return prefs.getBoolean(PrefsKeys.STARRED_ONLY,
                PrefsKeys.STARTUP_PAGE_STARRED.equals(prefs.getString(PrefsKeys.STARTUP_PAGE, null)));
    }

    public void setStarredOnly(boolean starredOnly) {
        prefs.edit().putBoolean(PrefsKeys.STARRED_ONLY, starredOnly).apply();
    }

    public boolean isSyncWifiOnly() {
        return prefs.getBoolean(PrefsKeys.SYNC_WIFI_ONLY, false);
    }

    public void setSyncWifiOnly(boolean value) {
        prefs.edit().putBoolean(PrefsKeys.SYNC_WIFI_ONLY, value).apply();
    }

    public long getSyncIntervalMinutes() {
        return prefs.getLong(PrefsKeys.SYNC_INTERVAL_MINUTES, DEFAULT_SYNC_INTERVAL_MINUTES);
    }

    public void setSyncIntervalMinutes(long minutes) {
        prefs.edit().putLong(PrefsKeys.SYNC_INTERVAL_MINUTES, minutes).apply();
    }

    public long getRetentionDays() {
        return prefs.getLong(PrefsKeys.RETENTION_DAYS, PrefsKeys.DEFAULT_RETENTION_DAYS);
    }

    public void setRetentionDays(long days) {
        prefs.edit().putLong(PrefsKeys.RETENTION_DAYS, days).apply();
    }

    public int getDefaultOpenMode() {
        return prefs.getInt(PrefsKeys.DEFAULT_OPEN_MODE, Feed.OPEN_MODE_IN_APP);
    }

    public void setDefaultOpenMode(int mode) {
        prefs.edit().putInt(PrefsKeys.DEFAULT_OPEN_MODE, mode).apply();
    }

    public String getReaderTextSize() {
        return prefs.getString(PrefsKeys.READER_TEXT_SIZE, PrefsKeys.TEXT_SIZE_DEFAULT);
    }

    public void setReaderTextSize(String size) {
        prefs.edit().putString(PrefsKeys.READER_TEXT_SIZE, size).apply();
    }

    public boolean areNotificationsEnabled() {
        return prefs.getBoolean(PrefsKeys.NOTIFICATIONS_ENABLED, true);
    }

    public void setNotificationsEnabled(boolean value) {
        prefs.edit().putBoolean(PrefsKeys.NOTIFICATIONS_ENABLED, value).apply();
    }

    /** Returns true only the first time it is called, then remembers that the prompt was shown. */
    public boolean consumeNotificationPrompt() {
        if (prefs.getBoolean(PrefsKeys.NOTIFICATION_PROMPT_SHOWN, false)) {
            return false;
        }
        prefs.edit().putBoolean(PrefsKeys.NOTIFICATION_PROMPT_SHOWN, true).apply();
        return true;
    }

    public String getDarkMode() {
        return prefs.getString(PrefsKeys.DARK_MODE, DARK_MODE_SYSTEM);
    }

    public void setDarkMode(String mode) {
        prefs.edit().putString(PrefsKeys.DARK_MODE, mode).apply();
    }

    public String getContrastLevel() {
        return prefs.getString(PrefsKeys.CONTRAST_LEVEL, PrefsKeys.CONTRAST_STANDARD);
    }

    public void setContrastLevel(String level) {
        prefs.edit().putString(PrefsKeys.CONTRAST_LEVEL, level).apply();
    }

    public boolean isDynamicColorsEnabled() {
        return prefs.getBoolean(PrefsKeys.DYNAMIC_COLORS_ENABLED, false);
    }

    public void setDynamicColorsEnabled(boolean enabled) {
        prefs.edit().putBoolean(PrefsKeys.DYNAMIC_COLORS_ENABLED, enabled).apply();
    }

    public String getArticleLayoutStyle() {
        return prefs.getString(PrefsKeys.ARTICLE_LAYOUT_STYLE, PrefsKeys.DEFAULT_LAYOUT);
    }

    public void setArticleLayoutStyle(String style) {
        prefs.edit().putString(PrefsKeys.ARTICLE_LAYOUT_STYLE, style).apply();
    }
}
