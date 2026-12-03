package com.mowtiie.feedit.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FeedDao {

    private final DatabaseHelper dbHelper;

    public FeedDao(DatabaseHelper dbHelper) {
        this.dbHelper = dbHelper;
    }

    public long insertFeed(Feed feed) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = toContentValues(feed);
        return db.insertOrThrow("feeds", null, values);
    }

    public int updateFeed(Feed feed) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = toContentValues(feed);
        return db.update("feeds", values, "id = ?", new String[]{String.valueOf(feed.getId())});
    }

    public void deleteFeed(long feedId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete("feeds", "id = ?", new String[]{String.valueOf(feedId)});
    }

    public Feed getFeedById(long feedId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor cursor = db.query("feeds", null, "id = ?",
                new String[]{String.valueOf(feedId)}, null, null, null)) {
            if (cursor.moveToFirst()) {
                return cursorToFeed(cursor);
            }
            return null;
        }
    }

    public List<Feed> getAllFeeds() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        List<Feed> feeds = new ArrayList<>();
        try (Cursor cursor = db.query("feeds", null, null, null,
                null, null, "title COLLATE NOCASE ASC")) {
            while (cursor.moveToNext()) {
                feeds.add(cursorToFeed(cursor));
            }
        }
        return feeds;
    }

    public List<FeedTags> getAllFeedsWithTags() {
        List<Feed> feeds = getAllFeeds();

        // One join for every feed's tags instead of one query per feed.
        Map<Long, List<Tag>> tagsByFeed = new HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT ft.feed_id AS link_feed_id, t.* FROM feed_tags ft "
                + "INNER JOIN tags t ON t.id = ft.tag_id "
                + "ORDER BY t.name COLLATE NOCASE ASC";
        try (Cursor cursor = db.rawQuery(sql, null)) {
            int feedIdIndex = cursor.getColumnIndexOrThrow("link_feed_id");
            while (cursor.moveToNext()) {
                tagsByFeed.computeIfAbsent(cursor.getLong(feedIdIndex), k -> new ArrayList<>())
                        .add(TagDao.cursorToTag(cursor));
            }
        }

        List<FeedTags> result = new ArrayList<>(feeds.size());
        for (Feed feed : feeds) {
            List<Tag> tags = tagsByFeed.get(feed.getId());
            result.add(new FeedTags(feed, tags != null ? tags : new ArrayList<>()));
        }
        return result;
    }

    public void setTagsForFeed(long feedId, List<Long> tagIds) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete("feed_tags", "feed_id = ?", new String[]{String.valueOf(feedId)});
            for (Long tagId : tagIds) {
                ContentValues values = new ContentValues();
                values.put("feed_id", feedId);
                values.put("tag_id", tagId);
                db.insertWithOnConflict("feed_tags", null, values, SQLiteDatabase.CONFLICT_IGNORE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    static Feed cursorToFeed(Cursor cursor) {
        Feed feed = new Feed();
        feed.setId(cursor.getLong(cursor.getColumnIndexOrThrow("id")));
        feed.setUrl(cursor.getString(cursor.getColumnIndexOrThrow("url")));
        feed.setTitle(cursor.getString(cursor.getColumnIndexOrThrow("title")));
        feed.setSiteUrl(cursor.getString(cursor.getColumnIndexOrThrow("site_url")));
        feed.setDescription(cursor.getString(cursor.getColumnIndexOrThrow("description")));
        feed.setFaviconUrl(cursor.getString(cursor.getColumnIndexOrThrow("favicon_url")));
        feed.setImageUrl(cursor.getString(cursor.getColumnIndexOrThrow("image_url")));
        feed.setEtag(cursor.getString(cursor.getColumnIndexOrThrow("etag")));
        feed.setLastModified(cursor.getString(cursor.getColumnIndexOrThrow("last_modified")));
        int lastFetchedIdx = cursor.getColumnIndexOrThrow("last_fetched");
        feed.setLastFetched(cursor.isNull(lastFetchedIdx) ? null : cursor.getLong(lastFetchedIdx));
        feed.setNotifyNew(cursor.getInt(cursor.getColumnIndexOrThrow("notify_new")) != 0);
        feed.setOpenMode(cursor.getInt(cursor.getColumnIndexOrThrow("open_mode")));
        feed.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow("created_at")));
        feed.setLastError(cursor.getString(cursor.getColumnIndexOrThrow("last_error")));
        return feed;
    }

    private ContentValues toContentValues(Feed feed) {
        ContentValues values = new ContentValues();
        values.put("url", feed.getUrl());
        values.put("title", feed.getTitle());
        values.put("site_url", feed.getSiteUrl());
        values.put("description", feed.getDescription());
        values.put("favicon_url", feed.getFaviconUrl());
        values.put("image_url", feed.getImageUrl());
        values.put("etag", feed.getEtag());
        values.put("last_modified", feed.getLastModified());
        if (feed.getLastFetched() != null) {
            values.put("last_fetched", feed.getLastFetched());
        } else {
            values.putNull("last_fetched");
        }
        values.put("notify_new", feed.isNotifyNew() ? 1 : 0);
        values.put("open_mode", feed.getOpenMode());
        values.put("created_at", feed.getCreatedAt());
        values.put("last_error", feed.getLastError());
        return values;
    }

    public void setLastError(long feedId, String error) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("last_error", error);
        db.update("feeds", values, "id = ?", new String[]{String.valueOf(feedId)});
    }

    /** Sets how every feed opens its articles; returns the number of feeds. */
    public int setOpenModeForAll(int openMode) {
        ContentValues values = new ContentValues();
        values.put("open_mode", openMode);
        return dbHelper.getWritableDatabase().update("feeds", values, null, null);
    }

    public void setNotifyNew(long feedId, boolean enabled) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("notify_new", enabled ? 1 : 0);
        db.update("feeds", values, "id = ?", new String[]{String.valueOf(feedId)});
    }
}
