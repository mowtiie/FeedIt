package com.mowtiie.feedit.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import com.mowtiie.feedit.model.Article;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.model.Tag;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The list query returns lean rows; the reader's by-id query still returns the full article. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class ArticleListQueryTest {

    private DatabaseHelper helper;
    private ArticleDao articleDao;
    private FeedDao feedDao;
    private long feedId;

    @Before
    public void setUp() throws Exception {
        Field instance = DatabaseHelper.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);

        Context context = RuntimeEnvironment.getApplication();
        helper = DatabaseHelper.getInstance(context);
        articleDao = new ArticleDao(helper);
        feedDao = new FeedDao(helper);

        Feed feed = new Feed();
        feed.setUrl("https://example.com/feed");
        feed.setTitle("Example");
        feed.setCreatedAt(1L);
        feedId = feedDao.insertFeed(feed);
    }

    private Article article(String guid, long publishedAt) {
        Article a = new Article();
        a.setFeedId(feedId);
        a.setGuid(guid);
        a.setTitle("title " + guid);
        a.setLink("https://example.com/" + guid);
        a.setAuthor("author " + guid);
        a.setImageUrl("https://example.com/" + guid + ".png");
        a.setSummary("<p>summary " + guid + "</p>");
        a.setContent("<p>content " + guid + "</p>");
        a.setPublishedAt(publishedAt);
        a.setFetchedAt(1L);
        return a;
    }

    private List<Article> list(Long tagId) {
        return articleDao.getArticles(null, tagId, true, true, false, null, ArticleDao.SortOrder.NEWEST);
    }

    @Test
    public void listRows_keepEverythingTheListShowsButNotTheHtml() {
        articleDao.insertAllOrIgnore(Collections.singletonList(article("a", 100L)));

        Article row = list(null).get(0);

        assertEquals("title a", row.getTitle());
        assertEquals("https://example.com/a", row.getLink());
        assertEquals("author a", row.getAuthor());
        assertEquals("https://example.com/a.png", row.getImageUrl());
        assertEquals(Long.valueOf(100L), row.getPublishedAt());
        assertEquals(feedId, row.getFeedId());
        assertFalse(row.isRead());
        assertFalse(row.isStarred());
        assertNull(row.getSummary());
        assertNull(row.getContent());
    }

    @Test
    public void getArticleById_stillReturnsTheFullBody() {
        articleDao.insertAllOrIgnore(Collections.singletonList(article("a", 100L)));
        long id = list(null).get(0).getId();

        Article full = articleDao.getArticleById(id);

        assertNotNull(full);
        assertEquals("<p>summary a</p>", full.getSummary());
        assertEquals("<p>content a</p>", full.getContent());
    }

    @Test
    public void searchStillMatchesTheBodyEvenThoughItIsNotReturned() {
        articleDao.insertAllOrIgnore(Arrays.asList(article("a", 100L), article("b", 200L)));

        List<Article> hits = articleDao.getArticles(null, null, true, true, false, "content b",
                ArticleDao.SortOrder.NEWEST);

        assertEquals(1, hits.size());
        assertEquals("title b", hits.get(0).getTitle());
        assertNull(hits.get(0).getContent());
    }

    @Test
    public void tagFilter_returnsEachArticleOnceEvenWhenTheFeedHasSeveralTags() {
        articleDao.insertAllOrIgnore(Arrays.asList(article("a", 100L), article("b", 200L)));
        TagDao tagDao = new TagDao(helper);
        long first = tagDao.insertTag(new Tag("first", null));
        long second = tagDao.insertTag(new Tag("second", null));
        feedDao.setTagsForFeed(feedId, Arrays.asList(first, second));

        List<Article> rows = list(first);

        assertEquals(2, rows.size());
        assertEquals("title b", rows.get(0).getTitle());
        assertEquals("title a", rows.get(1).getTitle());
        assertTrue(list(second).size() == 2);
    }
}
