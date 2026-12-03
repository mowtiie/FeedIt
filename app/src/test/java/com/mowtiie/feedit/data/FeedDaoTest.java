package com.mowtiie.feedit.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import com.mowtiie.feedit.model.Feed;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;

@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class FeedDaoTest {

    private Context context;

    @Before
    public void resetSingleton() throws Exception {
        Field instance = DatabaseHelper.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);
        context = RuntimeEnvironment.getApplication();
    }

    private static Feed feed(String url) {
        Feed feed = new Feed();
        feed.setUrl(url);
        feed.setTitle("Feed");
        feed.setCreatedAt(1L);
        return feed;
    }

    @Test
    public void lastError_roundTripsAndClears() {
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        FeedDao dao = new FeedDao(helper);
        long id = dao.insertFeed(feed("https://example.com/a"));
        assertNull(dao.getFeedById(id).getLastError());

        dao.setLastError(id, "HTTP 404 fetching https://example.com/a");
        assertEquals("HTTP 404 fetching https://example.com/a", dao.getFeedById(id).getLastError());

        Feed loaded = dao.getFeedById(id);
        loaded.setLastError(null);
        dao.updateFeed(loaded);
        assertNull(dao.getFeedById(id).getLastError());
    }

    @Test
    public void setOpenModeForAll_updatesEveryFeed() {
        FeedDao dao = new FeedDao(DatabaseHelper.getInstance(context));
        Feed browser = feed("https://example.com/a");
        browser.setOpenMode(Feed.OPEN_MODE_BROWSER);
        long a = dao.insertFeed(browser);
        long b = dao.insertFeed(feed("https://example.com/b"));

        assertEquals(2, dao.setOpenModeForAll(Feed.OPEN_MODE_IN_APP));
        assertEquals(Feed.OPEN_MODE_IN_APP, dao.getFeedById(a).getOpenMode());
        assertEquals(Feed.OPEN_MODE_IN_APP, dao.getFeedById(b).getOpenMode());

        assertEquals(2, dao.setOpenModeForAll(Feed.OPEN_MODE_BROWSER));
        assertEquals(Feed.OPEN_MODE_BROWSER, dao.getFeedById(b).getOpenMode());
    }

    @Test
    public void upgradeFromV1_addsLastErrorColumnAndKeepsFeeds() {
        SQLiteDatabase v1 = context.openOrCreateDatabase("feedit.db", Context.MODE_PRIVATE, null);
        v1.execSQL("CREATE TABLE feeds (id INTEGER PRIMARY KEY AUTOINCREMENT, url TEXT NOT NULL UNIQUE,"
                + " title TEXT, site_url TEXT, description TEXT, favicon_url TEXT, image_url TEXT,"
                + " etag TEXT, last_modified TEXT, last_fetched INTEGER,"
                + " notify_new INTEGER NOT NULL DEFAULT 0, open_mode INTEGER NOT NULL DEFAULT 0,"
                + " created_at INTEGER NOT NULL)");
        v1.execSQL("INSERT INTO feeds (url, title, created_at) VALUES ('https://old.example/feed', 'Old', 5)");
        // A real v1 install also has the articles table and its original indexes.
        v1.execSQL("CREATE TABLE articles (id INTEGER PRIMARY KEY AUTOINCREMENT, feed_id INTEGER NOT NULL,"
                + " guid TEXT, title TEXT, link TEXT, author TEXT, summary TEXT, content TEXT, image_url TEXT,"
                + " published_at INTEGER, fetched_at INTEGER NOT NULL, is_read INTEGER NOT NULL DEFAULT 0,"
                + " is_starred INTEGER NOT NULL DEFAULT 0,"
                + " FOREIGN KEY (feed_id) REFERENCES feeds(id) ON DELETE CASCADE, UNIQUE (feed_id, guid))");
        v1.execSQL("CREATE INDEX idx_articles_feed ON articles(feed_id)");
        v1.execSQL("CREATE INDEX idx_articles_unread ON articles(is_read)");
        v1.execSQL("CREATE INDEX idx_articles_published ON articles(published_at)");
        v1.execSQL("INSERT INTO articles (feed_id, guid, title, fetched_at) VALUES (1, 'g1', 'Old article', 5)");
        v1.setVersion(1);
        v1.close();

        FeedDao dao = new FeedDao(DatabaseHelper.getInstance(context));

        Feed migrated = dao.getAllFeeds().get(0);
        assertEquals("https://old.example/feed", migrated.getUrl());
        assertNull(migrated.getLastError());
        dao.setLastError(migrated.getId(), "boom");
        assertEquals("boom", dao.getFeedById(migrated.getId()).getLastError());

        // The v3 index step ran against the old articles table without losing its rows.
        ArticleDao articles = new ArticleDao(DatabaseHelper.getInstance(context));
        assertEquals("Old article", articles.getArticles(null, null, true, true, false, null,
                ArticleDao.SortOrder.NEWEST).get(0).getTitle());
    }
}
