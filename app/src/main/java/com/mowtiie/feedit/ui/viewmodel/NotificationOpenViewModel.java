package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.mowtiie.feedit.data.FeedRepository;

public class NotificationOpenViewModel extends AndroidViewModel {

    private final FeedRepository repository;

    public NotificationOpenViewModel(@NonNull Application application) {
        super(application);
        repository = FeedRepository.getInstance(application);
    }

    public void markRead(long articleId) {
        repository.setArticleRead(articleId, true);
    }
}
