package com.mowtiie.feedit.data;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Objects;

/**
 * One screen's own article query and result. Each owner gets an independent LiveData, so two
 * screens loading at once never overwrite each other. The repository reloads every open list
 * when data changes behind its back (sync). Call {@link #close()} when the owner is cleared.
 *
 * <p>The list is paged: it starts at {@link #PAGE_SIZE} rows and {@link #loadMore()} widens the
 * window. A reload of the same query keeps the window, so a refresh doesn't snap the list back.
 */
public final class ArticleList {

    public static final int PAGE_SIZE = 100;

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

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Query)) {
                return false;
            }
            Query q = (Query) other;
            return showRead == q.showRead && showUnread == q.showUnread && starredOnly == q.starredOnly
                    && Objects.equals(feedId, q.feedId) && Objects.equals(tagId, q.tagId)
                    && Objects.equals(searchQuery, q.searchQuery) && sortOrder == q.sortOrder;
        }

        @Override
        public int hashCode() {
            return Objects.hash(feedId, tagId, showRead, showUnread, starredOnly, searchQuery, sortOrder);
        }
    }

    private final FeedRepository repository;
    private final MutableLiveData<ArticlePage> page = new MutableLiveData<>();
    private volatile Query query;
    private volatile int limit = PAGE_SIZE;
    private volatile boolean hasMore;
    private volatile boolean loadingMore;

    ArticleList(FeedRepository repository) {
        this.repository = repository;
    }

    public LiveData<ArticlePage> getPage() {
        return page;
    }

    public void load(Long feedId, Long tagId, boolean showRead, boolean showUnread, boolean starredOnly,
                     String searchQuery, ArticleDao.SortOrder sortOrder) {
        Query next = new Query(feedId, tagId, showRead, showUnread, starredOnly, searchQuery, sortOrder);
        if (!next.equals(query)) {
            // A different query starts over from the top; the same one keeps however far the user scrolled.
            limit = PAGE_SIZE;
            loadingMore = false;
        }
        query = next;
        repository.reloadArticleList(this);
    }

    /** Widens the window by one page, if the last load said there is more and none is in flight. */
    public void loadMore() {
        if (query == null || !hasMore || loadingMore) {
            return;
        }
        loadingMore = true;
        limit += PAGE_SIZE;
        repository.reloadArticleList(this);
    }

    public void close() {
        repository.closeArticleList(this);
    }

    Query getQuery() {
        return query;
    }

    int getLimit() {
        return limit;
    }

    void post(ArticlePage result) {
        hasMore = result.hasMore();
        loadingMore = false;
        page.postValue(result);
    }
}
