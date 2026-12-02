package com.mowtiie.feedit.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import com.mowtiie.feedit.model.Article;
import com.mowtiie.feedit.model.Feed;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Paged list queries: the window, the "is there more" and "is any of it unread" answers. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class ArticlePagingTest {

    private ArticleDao dao;
    private long feedA;
    private long feedB;

    @Before
    public void setUp() throws Exception {
        Field instance = DatabaseHelper.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);

        Context context = RuntimeEnvironment.getApplication();
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        dao = new ArticleDao(helper);
        FeedDao feedDao = new FeedDao(helper);
        feedA = feedDao.insertFeed(feed("a"));
        feedB = feedDao.insertFeed(feed("b"));
    }

    private static Feed feed(String name) {
        Feed feed = new Feed();
        feed.setUrl("https://example.com/" + name);
        feed.setTitle(name);
        feed.setCreatedAt(1L);
        return feed;
    }

    private Article article(long feedId, String guid, Long publishedAt, boolean read, boolean starred) {
        Article a = new Article();
        a.setFeedId(feedId);
        a.setGuid(guid);
        a.setTitle("title " + guid);
        a.setPublishedAt(publishedAt);
        a.setFetchedAt(1L);
        a.setRead(read);
        a.setStarred(starred);
        return a;
    }

    private ArticlePage page(int limit, ArticleDao.SortOrder order) {
        return dao.getPage(null, null, true, true, false, null, order, limit);
    }

    private static List<Long> ids(List<Article> articles) {
        List<Long> ids = new ArrayList<>();
        for (Article article : articles) {
            ids.add(article.getId());
        }
        return ids;
    }

    private void insertRange(long feedId, String prefix, int count, long firstTime, boolean read) {
        List<Article> batch = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            batch.add(article(feedId, prefix + i, firstTime + i, read, false));
        }
        dao.insertAllOrIgnore(batch);
    }

    @Test
    public void page_reportsWhetherMoreRowsExist() {
        insertRange(feedA, "g", 250, 1_000L, false);

        ArticlePage first = page(100, ArticleDao.SortOrder.NEWEST);
        assertEquals(100, first.getArticles().size());
        assertTrue(first.hasMore());

        ArticlePage exact = page(250, ArticleDao.SortOrder.NEWEST);
        assertEquals(250, exact.getArticles().size());
        assertFalse(exact.hasMore());

        ArticlePage beyond = page(300, ArticleDao.SortOrder.NEWEST);
        assertEquals(250, beyond.getArticles().size());
        assertFalse(beyond.hasMore());
    }

    @Test
    public void widerWindow_alwaysStartsWithTheSameRows_evenWithTiedTimestamps() {
        // Many identical timestamps and a null one: only a total order keeps pages consistent.
        List<Article> batch = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            batch.add(article(i % 2 == 0 ? feedA : feedB, "t" + i, 5_000L + (i % 3), i % 5 == 0, false));
        }
        batch.add(article(feedA, "undated", null, false, false));
        dao.insertAllOrIgnore(batch);

        for (ArticleDao.SortOrder order : ArticleDao.SortOrder.values()) {
            List<Long> narrow = ids(page(20, order).getArticles());
            List<Long> wide = ids(page(40, order).getArticles());
            assertEquals("prefix mismatch for " + order, narrow, wide.subList(0, 20));
        }
    }

    @Test
    public void hasUnread_looksPastThePageOnlyWhenThePageHasNoUnread() {
        insertRange(feedA, "old", 50, 1_000L, false);   // older, unread
        insertRange(feedA, "new", 100, 2_000L, true);   // newer, read: fills the first page

        ArticlePage first = page(100, ArticleDao.SortOrder.NEWEST);

        assertEquals(100, first.getArticles().size());
        assertTrue(first.hasMore());
        for (Article article : first.getArticles()) {
            assertTrue(article.isRead());
        }
        assertTrue("unread rows beyond the page still count", first.hasUnread());
    }

    @Test
    public void hasUnread_isFalseWhenEverythingMatchingIsRead() {
        insertRange(feedA, "r", 150, 1_000L, true);

        ArticlePage first = page(100, ArticleDao.SortOrder.NEWEST);

        assertTrue(first.hasMore());
        assertFalse(first.hasUnread());
    }

    @Test
    public void unreadIds_coverTheWholeViewNotJustTheLoadedPage() {
        insertRange(feedA, "a", 130, 1_000L, false);
        insertRange(feedB, "b", 20, 5_000L, false);
        dao.insertAllOrIgnore(java.util.Collections.singletonList(article(feedA, "done", 9_000L, true, false)));

        List<Long> all = dao.getUnreadArticleIds(null, null, true, true, false, null);
        List<Long> onlyA = dao.getUnreadArticleIds(feedA, null, true, true, false, null);

        assertEquals(150, all.size());
        assertEquals(130, onlyA.size());
    }

    @Test
    public void unreadIds_followTheReadFilterStarredAndSearch() {
        dao.insertAllOrIgnore(java.util.Arrays.asList(
                article(feedA, "u1", 1L, false, true),
                article(feedA, "u2", 2L, false, false),
                article(feedA, "r1", 3L, true, true)));

        // Showing only read articles: nothing unread is in the view.
        assertTrue(dao.getUnreadArticleIds(null, null, true, false, false, null).isEmpty());
        // Starred view: only the unread starred one.
        assertEquals(1, dao.getUnreadArticleIds(null, null, true, true, true, null).size());
        // Search narrows it to a single title.
        assertEquals(1, dao.getUnreadArticleIds(null, null, true, true, false, "u2").size());
    }
}
