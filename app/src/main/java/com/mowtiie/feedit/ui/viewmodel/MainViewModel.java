package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.mowtiie.feedit.data.ArticleDao;
import com.mowtiie.feedit.data.ArticleList;
import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.data.SettingsRepository;
import com.mowtiie.feedit.model.Article;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.util.ArticleUiState;
import com.mowtiie.feedit.util.PrefsKeys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class MainViewModel extends AndroidViewModel {

    private final FeedRepository repository;
    private final ArticleList articleList;
    private final SettingsRepository settings;

    private final MediatorLiveData<List<ArticleUiState>> articleUiStates = new MediatorLiveData<>();

    private Long scopeFeedId = null;
    private Long scopeTagId = null;
    private boolean showRead;
    private boolean showUnread;
    private boolean starredOnly = false;
    private String searchQuery = null;
    private ArticleDao.SortOrder sortOrder;

    private List<Article> latestArticles = new ArrayList<>();
    private List<FeedTags> latestFeeds = new ArrayList<>();
    private boolean feedsLoaded = false;

    public MainViewModel(@NonNull Application application) {
        super(application);
        repository = FeedRepository.getInstance(application);
        articleList = repository.openArticleList();
        settings = SettingsRepository.getInstance(application);
        sortOrder = settings.getSortOrder();
        showRead = settings.isShowRead();
        showUnread = settings.isShowUnread();

        articleUiStates.addSource(articleList.getArticles(), articles -> {
            latestArticles = articles;
            articleUiStates.setValue(buildUiStates());
        });
        articleUiStates.addSource(repository.getFeedsWithTags(), feeds -> {
            latestFeeds = feeds;
            feedsLoaded = true;
            articleUiStates.setValue(buildUiStates());
        });

        repository.loadTags();
        repository.loadFeedsWithTags();
    }

    @Override
    protected void onCleared() {
        articleList.close();
    }

    public LiveData<List<ArticleUiState>> getArticleUiStates() {
        return articleUiStates;
    }

    public void selectAll() {
        scopeFeedId = null;
        scopeTagId = null;
        starredOnly = false;
        refresh();
    }

    public void selectStarred() {
        scopeFeedId = null;
        scopeTagId = null;
        starredOnly = true;
        refresh();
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

    public String getArticleLayoutStyle() {
        return settings.getArticleLayoutStyle();
    }

    public boolean isStartupPageStarred() {
        return PrefsKeys.STARTUP_PAGE_STARRED.equals(settings.getStartupPage());
    }

    /** True once, the first time it is asked; the caller then shows the notification prompt. */
    public boolean consumeNotificationPrompt() {
        return settings.consumeNotificationPrompt();
    }

    public void importOpml(Uri uri, RepositoryCallback<Integer> callback) {
        repository.importOpml(uri, callback);
    }

    public void saveTag(Tag tag, RepositoryCallback<Long> callback) {
        repository.saveTag(tag, callback);
    }

    public LiveData<Integer> getStarredCount() {
        return repository.getStarredCount();
    }

    public boolean isFeedsLoaded() {
        return feedsLoaded;
    }

    public boolean hasFeeds() {
        return !latestFeeds.isEmpty();
    }

    public void selectFeed(long feedId) {
        scopeFeedId = feedId;
        scopeTagId = null;
        starredOnly = false;
        refresh();
    }

    public void setReadStateFilter(boolean showRead, boolean showUnread) {
        this.showRead = showRead;
        this.showUnread = showUnread;
        settings.setReadStateFilter(showRead, showUnread);
        refresh();
    }

    public void setSearchQuery(String query) {
        this.searchQuery = query;
        refresh();
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSortOrder(ArticleDao.SortOrder order) {
        this.sortOrder = order;
        settings.setSortOrder(order);
        refresh();
    }

    public ArticleDao.SortOrder getSortOrder() {
        return sortOrder;
    }

    public boolean isShowRead() {
        return showRead;
    }

    public boolean isShowUnread() {
        return showUnread;
    }

    public void markRead(Article article) {
        if (article.isRead()) {
            return;
        }
        updateArticleOptimistically(article.getId(), copy -> copy.setRead(true));
        repository.setArticleRead(article.getId(), true);
    }

    public void toggleRead(Article article) {
        boolean newValue = !article.isRead();
        updateArticleOptimistically(article.getId(), copy -> copy.setRead(newValue));
        repository.setArticleRead(article.getId(), newValue);
    }

    public void toggleStarred(Article article) {
        boolean newValue = !article.isStarred();
        updateArticleOptimistically(article.getId(), copy -> copy.setStarred(newValue));
        repository.setArticleStarred(article.getId(), newValue);
    }

    /** Marks every unread article in the current view (scope, starred, search) as read and returns their ids. */
    public List<Long> markAllRead() {
        List<Long> ids = new ArrayList<>();
        for (Article article : latestArticles) {
            if (!article.isRead()) {
                ids.add(article.getId());
            }
        }
        setReadForIds(ids, true);
        return ids;
    }

    public void markUnread(List<Long> articleIds) {
        setReadForIds(articleIds, false);
    }

    private void setReadForIds(List<Long> articleIds, boolean read) {
        if (articleIds.isEmpty()) {
            return;
        }
        updateArticlesOptimistically(new HashSet<>(articleIds), copy -> copy.setRead(read));
        repository.setArticlesRead(articleIds, read);
    }

    public void refresh() {
        articleList.load(scopeFeedId, scopeTagId, showRead, showUnread, starredOnly, searchQuery, sortOrder);
    }

    private void updateArticleOptimistically(long articleId, Consumer<Article> mutator) {
        updateArticlesOptimistically(Collections.singleton(articleId), mutator);
    }

    private void updateArticlesOptimistically(Set<Long> articleIds, Consumer<Article> mutator) {
        for (int i = 0; i < latestArticles.size(); i++) {
            Article original = latestArticles.get(i);
            if (articleIds.contains(original.getId())) {
                Article copy = new Article(original);
                mutator.accept(copy);
                latestArticles.set(i, copy);
            }
        }
        articleUiStates.setValue(buildUiStates());
    }

    private List<ArticleUiState> buildUiStates() {
        Map<Long, FeedTags> feedById = new HashMap<>();
        for (FeedTags ft : latestFeeds) {
            feedById.put(ft.getFeed().getId(), ft);
        }
        List<ArticleUiState> result = new ArrayList<>();
        for (Article article : latestArticles) {
            if (!matchesCurrentFilter(article)) {
                continue;
            }
            FeedTags ft = feedById.get(article.getFeedId());
            String feedTitle = (ft != null && ft.getFeed().getTitle() != null) ? ft.getFeed().getTitle() : "";
            int openMode = ft != null ? ft.getFeed().getOpenMode() : 0;
            result.add(new ArticleUiState(article, feedTitle, openMode));
        }
        return result;
    }

    private boolean matchesCurrentFilter(Article article) {
        if (showRead != showUnread && article.isRead() != showRead) {
            return false;
        }
        return !starredOnly || article.isStarred();
    }
}