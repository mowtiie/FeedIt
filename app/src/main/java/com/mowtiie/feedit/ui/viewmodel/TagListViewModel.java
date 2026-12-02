package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.model.Tag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class TagListViewModel extends AndroidViewModel {

    public enum SortOrder {
        NAME_ASC, NAME_DESC, RECENTLY_ADDED
    }

    private final FeedRepository repository;
    private final MediatorLiveData<List<Tag>> displayedTags = new MediatorLiveData<>();

    private List<Tag> latestTags = new ArrayList<>();
    private String searchQuery = null;
    private SortOrder sortOrder = SortOrder.NAME_ASC;

    public TagListViewModel(@NonNull Application application) {
        super(application);
        repository = FeedRepository.getInstance(application);

        displayedTags.addSource(repository.getTags(), tags -> {
            latestTags = tags != null ? tags : new ArrayList<>();
            displayedTags.setValue(buildDisplayedList());
        });

        repository.loadTags();
    }

    /** Tags after the search query and sort order are applied. */
    public LiveData<List<Tag>> getTags() {
        return displayedTags;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(String query) {
        searchQuery = query;
        displayedTags.setValue(buildDisplayedList());
    }

    public SortOrder getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(SortOrder order) {
        sortOrder = order;
        displayedTags.setValue(buildDisplayedList());
    }

    public void saveTag(Tag tag, RepositoryCallback<Long> callback) {
        repository.saveTag(tag, callback);
    }

    public void deleteTag(long tagId, Runnable onDone) {
        repository.deleteTag(tagId, new RepositoryCallback<Void>() {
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

    private List<Tag> buildDisplayedList() {
        List<Tag> result = new ArrayList<>(latestTags);

        if (searchQuery != null && !searchQuery.trim().isEmpty()) {
            String needle = searchQuery.trim().toLowerCase(Locale.getDefault());
            result.removeIf(tag -> tag.getName() == null
                    || !tag.getName().toLowerCase(Locale.getDefault()).contains(needle));
        }

        Comparator<Tag> byName = Comparator.comparing(
                (Tag t) -> t.getName() != null ? t.getName() : "", String.CASE_INSENSITIVE_ORDER);
        switch (sortOrder) {
            case NAME_DESC:
                result.sort(byName.reversed());
                break;
            case RECENTLY_ADDED:
                result.sort(Comparator.comparingLong(Tag::getCreatedAt)
                        .thenComparingLong(Tag::getId)
                        .reversed());
                break;
            case NAME_ASC:
            default:
                result.sort(byName);
                break;
        }
        return result;
    }
}
