package com.mowtiie.feedit.util;

public final class PrefsKeys {

    public static final String PREFS_NAME = "feedit_prefs";

    public static final String SORT_ORDER = "sort_order";
    public static final String SHOW_READ = "show_read";
    public static final String SHOW_UNREAD = "show_unread";
    public static final String SYNC_WIFI_ONLY = "sync_wifi_only";
    public static final String SYNC_INTERVAL_MINUTES = "sync_interval_minutes";
    public static final String NOTIFICATION_PROMPT_SHOWN = "notification_prompt_shown";
    public static final String DEFAULT_OPEN_MODE = "default_open_mode";
    public static final String READER_TEXT_SIZE = "reader_text_size";
    public static final String TEXT_SIZE_SMALL = "small";
    public static final String TEXT_SIZE_DEFAULT = "default";
    public static final String TEXT_SIZE_LARGE = "large";
    public static final String TEXT_SIZE_XLARGE = "xlarge";
    public static final String RETENTION_DAYS = "retention_days";
    public static final long DEFAULT_RETENTION_DAYS = 90L;
    public static final String NOTIFICATIONS_ENABLED = "notifications_enabled";
    public static final String DARK_MODE = "dark_mode";

    public static final String STARRED_ONLY = "starred_only";
    /** Written up to 1.4; still read so that "Starred" users keep their view. */
    public static final String STARTUP_PAGE = "startup_page";
    public static final String STARTUP_PAGE_STARRED = "starred";

    public static final String CONTRAST_LEVEL = "contrast_level";
    public static final String CONTRAST_STANDARD = "standard";
    public static final String CONTRAST_MEDIUM = "medium";
    public static final String CONTRAST_HIGH = "high";

    public static final String DYNAMIC_COLORS_ENABLED = "dynamic_colors_enabled";

    public static final String ARTICLE_LAYOUT_STYLE = "article_layout_style"; // one of the LAYOUT_* values below
    public static final String LAYOUT_LIST = "list";
    public static final String LAYOUT_CARD = "card";
    public static final String LAYOUT_MAGAZINE = "magazine";
    public static final String DEFAULT_LAYOUT = LAYOUT_CARD;

    private PrefsKeys() {
    }
}