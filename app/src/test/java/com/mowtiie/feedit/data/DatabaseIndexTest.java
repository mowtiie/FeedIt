package com.mowtiie.feedit.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class DatabaseIndexTest {

    private static final Set<String> ARTICLE_INDEXES = new HashSet<>(Arrays.asList(
            "idx_articles_published_desc",
            "idx_articles_feed_published",
            "idx_articles_read_published",
            "idx_articles_unread_feed",
            "idx_articles_starred_published"));

    private DatabaseHelper helper;
    private SQLiteDatabase db;

    @Before
    public void setUp() throws Exception {
        Field instance = DatabaseHelper.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);

        Context context = RuntimeEnvironment.getApplication();
        helper = DatabaseHelper.getInstance(context);
        db = helper.getWritableDatabase();
    }

    private Set<String> articleIndexNames() {
        Set<String> names = new HashSet<>();
        try (Cursor cursor = db.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'articles' "
                        + "AND name LIKE 'idx_%'", null)) {
            while (cursor.moveToNext()) {
                names.add(cursor.getString(0));
            }
        }
        return names;
    }

    @Test
    public void freshDatabase_hasTheQueryShapedIndexesOnly() {
        assertEquals(ARTICLE_INDEXES, articleIndexNames());
    }

    @Test
    public void upgradeFromV2_swapsTheOldSingleColumnIndexesForTheNewOnes() {
        // Put the database back into its v2 shape, then run the real upgrade step.
        for (String name : ARTICLE_INDEXES) {
            if (!name.equals("idx_articles_published")) {
                db.execSQL("DROP INDEX " + name);
            }
        }
        db.execSQL("CREATE INDEX idx_articles_feed ON articles(feed_id)");
        db.execSQL("CREATE INDEX idx_articles_unread ON articles(is_read)");

        helper.onUpgrade(db, 2, 3);

        assertEquals(ARTICLE_INDEXES, articleIndexNames());
    }

    @Test
    public void upgradeFromV3_replacesTheAscendingPublishedIndexWithTheDescendingOne() {
        db.execSQL("DROP INDEX idx_articles_published_desc");
        db.execSQL("CREATE INDEX idx_articles_published ON articles(published_at)");

        helper.onUpgrade(db, 3, 4);

        assertEquals(ARTICLE_INDEXES, articleIndexNames());
    }

    @Test
    public void writeAheadLogging_isOn() {
        assertTrue(db.isWriteAheadLoggingEnabled());
    }

    @Test
    public void listAndCountQueries_useTheirIndexes() {
        seedArticles();

        assertPlanUses("SELECT a.id FROM articles a WHERE a.feed_id = 2 ORDER BY a.published_at DESC, a.id ASC",
                "idx_articles_feed_published");
        assertPlanUses("SELECT a.id FROM articles a WHERE a.is_read = 0 ORDER BY a.published_at DESC, a.id ASC",
                "idx_articles_read_published");
        assertPlanUses("SELECT a.id FROM articles a ORDER BY a.is_read ASC, a.published_at DESC, a.id ASC",
                "idx_articles_read_published");
        assertPlanUses("SELECT feed_id, COUNT(*) FROM articles WHERE is_read = 0 GROUP BY feed_id",
                "idx_articles_unread_feed");
        assertPlanUses("SELECT a.id FROM articles a WHERE a.is_starred = 1 ORDER BY a.published_at DESC, a.id ASC",
                "idx_articles_starred_published");
        assertPlanUses("SELECT COUNT(*) FROM articles WHERE is_starred = 1",
                "idx_articles_starred_published");
    }

    /**
     * Sort and filter pairs that still sort, on purpose: starred rows are few, and the other two
     * would each need another index that every article write has to maintain.
     */
    private static final Set<String> KNOWN_TO_SORT = new HashSet<>(Arrays.asList(
            "UNREAD_FIRST + one feed",
            "UNREAD_FIRST + starred",
            "BY_FEED + unread only",
            "BY_FEED + starred"));

    @Test
    public void everySortOrder_walksAnIndexInsteadOfSorting_exceptTheKnownPairs() {
        seedArticles();

        String[][] filters = {
                {"everything", ""},
                {"one feed", "WHERE a.feed_id = 2 "},
                {"unread only", "WHERE a.is_read = 0 "},
                {"starred", "WHERE a.is_starred = 1 "}};
        Set<String> sorted = new HashSet<>();
        for (ArticleDao.SortOrder order : ArticleDao.SortOrder.values()) {
            for (String[] filter : filters) {
                String sql = "SELECT a.id FROM articles a " + filter[1] + "ORDER BY " + ArticleDao.orderByClause(order);
                if (plan(sql).contains("TEMP B-TREE")) {
                    sorted.add(order + " + " + filter[0]);
                }
            }
        }
        sorted.removeAll(KNOWN_TO_SORT);
        assertTrue("these sort/filter pairs now need a temporary sort: " + sorted, sorted.isEmpty());
    }

    private void seedArticles() {
        for (long feed = 1; feed <= 5; feed++) {
            ContentValues feedValues = new ContentValues();
            feedValues.put("id", feed);
            feedValues.put("url", "https://example.com/" + feed);
            feedValues.put("title", "Feed " + feed);
            feedValues.put("created_at", 1L);
            db.insert("feeds", null, feedValues);
        }
        db.beginTransaction();
        try {
            for (int i = 0; i < 400; i++) {
                ContentValues values = new ContentValues();
                values.put("feed_id", (i % 5) + 1);
                values.put("guid", "g" + i);
                values.put("title", "t" + i);
                values.put("published_at", 1_000L + i);
                values.put("fetched_at", 1L);
                values.put("is_read", i % 4 == 0 ? 0 : 1);
                values.put("is_starred", i % 10 == 0 ? 1 : 0);
                db.insert("articles", null, values);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        // Let the planner see realistic row counts and selectivity.
        db.execSQL("ANALYZE");
    }

    private String plan(String sql) {
        StringBuilder plan = new StringBuilder();
        try (Cursor cursor = db.rawQuery("EXPLAIN QUERY PLAN " + sql, null)) {
            int detail = cursor.getColumnIndexOrThrow("detail");
            while (cursor.moveToNext()) {
                plan.append(cursor.getString(detail)).append('\n');
            }
        }
        return plan.toString();
    }

    private void assertPlanUses(String sql, String indexName) {
        String plan = plan(sql);
        assertTrue("expected " + indexName + " in the plan for: " + sql + "\n" + plan, plan.contains(indexName));
    }

    private void assertNoTempSort(String sql) {
        String plan = plan(sql);
        assertFalse("unexpected temporary sort for: " + sql + "\n" + plan, plan.contains("TEMP B-TREE"));
    }
}
