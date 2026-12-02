package com.mowtiie.feedit.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "feedit.db";
    private static final int DATABASE_VERSION = 4;

    private static volatile DatabaseHelper instance;

    private static final String CREATE_FEEDS =
            "CREATE TABLE feeds (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "url TEXT NOT NULL UNIQUE," +
                    "title TEXT," +
                    "site_url TEXT," +
                    "description TEXT," +
                    "favicon_url TEXT," +
                    "image_url TEXT," +
                    "etag TEXT," +
                    "last_modified TEXT," +
                    "last_fetched INTEGER," +
                    "notify_new INTEGER NOT NULL DEFAULT 0," +
                    "open_mode INTEGER NOT NULL DEFAULT 0," +
                    "created_at INTEGER NOT NULL," +
                    "last_error TEXT" +
                    ")";

    private static final String CREATE_TAGS =
            "CREATE TABLE tags (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL UNIQUE," +
                    "color TEXT," +
                    "created_at INTEGER NOT NULL" +
                    ")";

    private static final String CREATE_FEED_TAGS =
            "CREATE TABLE feed_tags (" +
                    "feed_id INTEGER NOT NULL," +
                    "tag_id INTEGER NOT NULL," +
                    "PRIMARY KEY (feed_id, tag_id)," +
                    "FOREIGN KEY (feed_id) REFERENCES feeds(id) ON DELETE CASCADE," +
                    "FOREIGN KEY (tag_id) REFERENCES tags(id) ON DELETE CASCADE" +
                    ")";

    private static final String CREATE_FEED_TAGS_INDEX =
            "CREATE INDEX idx_feed_tags_tag ON feed_tags(tag_id)";

    private static final String CREATE_ARTICLES =
            "CREATE TABLE articles (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "feed_id INTEGER NOT NULL," +
                    "guid TEXT," +
                    "title TEXT," +
                    "link TEXT," +
                    "author TEXT," +
                    "summary TEXT," +
                    "content TEXT," +
                    "image_url TEXT," +
                    "published_at INTEGER," +
                    "fetched_at INTEGER NOT NULL," +
                    "is_read INTEGER NOT NULL DEFAULT 0," +
                    "is_starred INTEGER NOT NULL DEFAULT 0," +
                    "FOREIGN KEY (feed_id) REFERENCES feeds(id) ON DELETE CASCADE," +
                    "UNIQUE (feed_id, guid)" +
                    ")";

    /**
     * Indexes shaped like the article list queries (all of them sort by published_at):
     * one feed's list, the read/unread filter and "unread first" sort, the per-feed unread
     * counts (partial, so it only holds unread rows), and the starred list and count (partial).
     * idx_articles_published_desc serves the unfiltered list and retention pruning. The ORDER BY
     * clauses in ArticleDao.orderByClause are written to ride on these indexes without a sort.
     */
    private static final String[] ARTICLE_INDEXES = {
            "CREATE INDEX IF NOT EXISTS idx_articles_published_desc ON articles(published_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_articles_feed_published ON articles(feed_id, published_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_articles_read_published ON articles(is_read, published_at DESC)",
            "CREATE INDEX IF NOT EXISTS idx_articles_unread_feed ON articles(feed_id) WHERE is_read = 0",
            "CREATE INDEX IF NOT EXISTS idx_articles_starred_published ON articles(published_at DESC) WHERE is_starred = 1"
    };

    private DatabaseHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
        // Readers (the list) no longer wait for writers (a sync inserting articles on four threads).
        setWriteAheadLoggingEnabled(true);
    }

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context);
        }
        return instance;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_FEEDS);
        db.execSQL(CREATE_TAGS);
        db.execSQL(CREATE_FEED_TAGS);
        db.execSQL(CREATE_FEED_TAGS_INDEX);
        db.execSQL(CREATE_ARTICLES);
        createArticleIndexes(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE feeds ADD COLUMN last_error TEXT");
        }
        if (oldVersion < 3) {
            // The single-column feed and is_read indexes are now prefixes of the composite ones.
            db.execSQL("DROP INDEX IF EXISTS idx_articles_feed");
            db.execSQL("DROP INDEX IF EXISTS idx_articles_unread");
            createArticleIndexes(db);
        }
        if (oldVersion < 4) {
            // Replaced by the descending twin, so newest-first can walk it forward.
            db.execSQL("DROP INDEX IF EXISTS idx_articles_published");
            createArticleIndexes(db);
        }
    }

    private static void createArticleIndexes(SQLiteDatabase db) {
        for (String statement : ARTICLE_INDEXES) {
            db.execSQL(statement);
        }
    }
}