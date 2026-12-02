package com.mowtiie.feedit.util;

import android.app.Activity;
import android.app.Application;
import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.DynamicColorsOptions;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.data.SettingsRepository;

public final class ThemeManager {

    private ThemeManager() {
    }

    public static void applyPersistedDarkMode(Context context) {
        applyDarkMode(SettingsRepository.getInstance(context).getDarkMode());
    }

    public static void applyDarkMode(String mode) {
        int nightMode;
        if ("light".equals(mode)) {
            nightMode = AppCompatDelegate.MODE_NIGHT_NO;
        } else if ("dark".equals(mode)) {
            nightMode = AppCompatDelegate.MODE_NIGHT_YES;
        } else {
            nightMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
        }
        AppCompatDelegate.setDefaultNightMode(nightMode);
    }

    public static void setupDynamicColors(Application application) {
        DynamicColorsOptions options = new DynamicColorsOptions.Builder()
                .setPrecondition((activity, theme) ->
                        SettingsRepository.getInstance(activity).isDynamicColorsEnabled())
                .build();
        DynamicColors.applyToActivitiesIfAvailable(application, options);
    }

    public static void applyDynamicColorsToActivityIfEnabled(Activity activity) {
        if (SettingsRepository.getInstance(activity).isDynamicColorsEnabled()) {
            DynamicColors.applyToActivityIfAvailable(activity);
        }
    }

    public static void applyPersistedContrast(Activity activity) {
        String contrast = SettingsRepository.getInstance(activity).getContrastLevel();
        if (PrefsKeys.CONTRAST_MEDIUM.equals(contrast)) {
            activity.setTheme(R.style.Theme_FeedIt_MediumContrast);
        } else if (PrefsKeys.CONTRAST_HIGH.equals(contrast)) {
            activity.setTheme(R.style.Theme_FeedIt_HighContrast);
        }
    }
}