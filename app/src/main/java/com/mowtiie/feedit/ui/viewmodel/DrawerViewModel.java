package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.SettingsRepository;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.util.PrefsKeys;

import java.util.List;
import java.util.Map;

/** What the navigation drawer and the host activity need: badge counts and a few app-wide settings. */
public class DrawerViewModel extends AndroidViewModel {

    private final FeedRepository repository;
    private final SettingsRepository settings;

    public DrawerViewModel(@NonNull Application application) {
        super(application);
        repository = FeedRepository.getInstance(application);
        settings = SettingsRepository.getInstance(application);
        repository.loadFeedsWithTags();
        repository.loadTags();
        repository.loadUnreadCounts();
    }

    public LiveData<List<FeedTags>> getFeeds() {
        return repository.getFeedsWithTags();
    }

    public LiveData<List<Tag>> getTags() {
        return repository.getTags();
    }

    public LiveData<Map<Long, Integer>> getUnreadCounts() {
        return repository.getUnreadCounts();
    }

    public LiveData<Integer> getStarredCount() {
        return repository.getStarredCount();
    }

    public boolean isStartupPageStarred() {
        return PrefsKeys.STARTUP_PAGE_STARRED.equals(settings.getStartupPage());
    }

    /** True once, the first time it is asked; the caller then shows the notification prompt. */
    public boolean consumeNotificationPrompt() {
        return settings.consumeNotificationPrompt();
    }
}
