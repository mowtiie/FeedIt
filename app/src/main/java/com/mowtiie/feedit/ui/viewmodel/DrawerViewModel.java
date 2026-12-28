package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.SettingsRepository;
import com.mowtiie.feedit.model.FeedTags;

import java.util.List;

/** What the navigation drawer and the host activity need: the badge count and a few app-wide settings. */
public class DrawerViewModel extends AndroidViewModel {

    private final FeedRepository repository;
    private final SettingsRepository settings;

    public DrawerViewModel(@NonNull Application application) {
        super(application);
        repository = FeedRepository.getInstance(application);
        settings = SettingsRepository.getInstance(application);
        repository.loadFeedsWithTags();
        repository.loadUnreadCount();
    }

    public LiveData<List<FeedTags>> getFeeds() {
        return repository.getFeedsWithTags();
    }

    public LiveData<Integer> getUnreadCount() {
        return repository.getUnreadCount();
    }

    /** True once, the first time it is asked; the caller then shows the notification prompt. */
    public boolean consumeNotificationPrompt() {
        return settings.consumeNotificationPrompt();
    }
}
