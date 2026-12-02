package com.mowtiie.feedit.data;

import com.mowtiie.feedit.model.Article;

import java.util.List;

/** The first N rows of an article query, and what is known about the rest. */
public final class ArticlePage {

    private final List<Article> articles;
    private final boolean hasMore;
    private final boolean hasUnread;

    public ArticlePage(List<Article> articles, boolean hasMore, boolean hasUnread) {
        this.articles = articles;
        this.hasMore = hasMore;
        this.hasUnread = hasUnread;
    }

    public List<Article> getArticles() {
        return articles;
    }

    /** True when more rows match the query than were returned. */
    public boolean hasMore() {
        return hasMore;
    }

    /** True when any article matching the query is unread, loaded or not. */
    public boolean hasUnread() {
        return hasUnread;
    }
}
