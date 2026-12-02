package com.mowtiie.feedit.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mowtiie.feedit.model.Article;

import java.util.List;

/**
 * One screen's own article query and result. Each owner gets an independent LiveData, so two
 * screens loading at once never overwrite each other. The repository reloads every open list
 * when data changes behind its back (sync). Call {@link #close()} when the owner is cleared.
 */
public final class ArticleList {

    static final class Query {
        final Long feedId;
        final Long tagId;
        final boolean showRead;
        final boolean showUnread;
        final boolean starredOnly;
        final String searchQuery;
        final ArticleDao.SortOrder sortOrder;

        Query(Long feedId, Long tagId, boolean showRead, boolean showUnread, boolean starredOnly,
              String searchQuery, ArticleDao.SortOrder sortOrder) {
            this.feedId = feedId;
            this.tagId = tagId;
            this.showRead = showRead;
            this.showUnread = showUnread;
            this.starredOnly = starredOnly;
            this.searchQuery = searchQuery;
            this.sortOrder = sortOrder;
        }
    }

    private final FeedRepository repository;
    private final MutableLiveData<List<Article>> articles = new MutableLiveData<>();
    private volatile Query query;

    ArticleList(FeedRepository repository) {
        this.repository = repository;
    }

    public LiveData<List<Article>> getArticles() {
        return articles;
    }

    public void load(Long feedId, Long tagId, boolean showRead, boolean showUnread, boolean starredOnly,
                     String searchQuery, ArticleDao.SortOrder sortOrder) {
        query = new Query(feedId, tagId, showRead, showUnread, starredOnly, searchQuery, sortOrder);
        repository.reloadArticleList(this);
    }

    public void close() {
        repository.closeArticleList(this);
    }

    Query getQuery() {
        return query;
    }

    void post(List<Article> result) {
        articles.postValue(result);
    }
}
