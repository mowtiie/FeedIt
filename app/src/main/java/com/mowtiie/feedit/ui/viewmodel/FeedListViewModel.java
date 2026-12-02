package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.model.FeedTags;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class FeedListViewModel extends AndroidViewModel {

    public enum SortOrder {
        NAME_ASC, NAME_DESC, RECENTLY_ADDED
    }

    private final FeedRepository repository;
    private final MediatorLiveData<List<FeedTags>> displayedFeeds = new MediatorLiveData<>();

    private List<FeedTags> latestFeeds = new ArrayList<>();
    private String searchQuery = null;
    private SortOrder sortOrder = SortOrder.NAME_ASC;

    public FeedListViewModel(@NonNull Application application) {
        super(application);
        repository = FeedRepository.getInstance(application);

        displayedFeeds.addSource(repository.getFeedsWithTags(), feeds -> {
            latestFeeds = feeds != null ? feeds : new ArrayList<>();
            displayedFeeds.setValue(buildDisplayedList());
        });

        repository.loadFeedsWithTags();
    }

    /** Feeds after the search query and sort order are applied. */
    public LiveData<List<FeedTags>> getFeeds() {
        return displayedFeeds;
    }

    public void refresh() {
        repository.loadFeedsWithTags();
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String query) {
        searchQuery = query;
        displayedFeeds.setValue(buildDisplayedList());
    }

    public SortOrder getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(SortOrder order) {
        sortOrder = order;
        displayedFeeds.setValue(buildDisplayedList());
    }

    public void deleteFeed(long feedId, Runnable onDone) {
        repository.deleteFeed(feedId, new RepositoryCallback<Void>() {
            @Override
            public void onComplete(Void result) {
                if (onDone != null) {
                    onDone.run();
                }
            }

            @Override
            public void onError(Exception e) {
                if (onDone != null) {
                    onDone.run();
                }
            }
        });
    }

    private List<FeedTags> buildDisplayedList() {
        List<FeedTags> result = new ArrayList<>(latestFeeds);

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String needle = searchQuery.trim().toLowerCase(Locale.getDefault());
            result.removeIf(item -> !contains(item.getFeed().getTitle(), needle)
                    && !contains(item.getFeed().getUrl(), needle));
        }

        Comparator<FeedTags> byName = Comparator.comparing(
                (FeedTags f) -> displayName(f), String.CASE_INSENSITIVE_ORDER);
        switch (sortOrder) {
            case NAME_DESC:
                result.sort(byName.reversed());
                break;
            case RECENTLY_ADDED:
                result.sort(Comparator.comparingLong((FeedTags f) -> f.getFeed().getCreatedAt())
                        .thenComparingLong(f -> f.getFeed().getId())
                        .reversed());
                break;
            case NAME_ASC:
            default:
                result.sort(byName);
                break;
        }
        return result;
    }

    /** What the list shows as the headline: the title, or the URL for untitled feeds. */
    private static String displayName(FeedTags item) {
        String title = item.getFeed().getTitle();
        return title != null ? title : item.getFeed().getUrl();
    }

    private static boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(Locale.getDefault()).contains(needle);
    }
}
