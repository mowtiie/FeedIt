package com.mowtiie.feedit.data;

import android.content.Context;
import android.database.sqlite.SQLiteConstraintException;
import android.net.Uri;

import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.parser.OpmlEntry;
import com.mowtiie.feedit.parser.OpmlExportEntry;
import com.mowtiie.feedit.parser.OpmlParser;
import com.mowtiie.feedit.parser.OpmlWriter;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Blocking OPML import/export. Run it off the main thread (FeedRepository does). */
final class OpmlBackup {

    private final Context context;
    private final FeedDao feedDao;
    private final TagDao tagDao;

    OpmlBackup(Context context, FeedDao feedDao, TagDao tagDao) {
        this.context = context;
        this.feedDao = feedDao;
        this.tagDao = tagDao;
    }

    /** Writes every feed and its tags to the document; returns the number of feeds written. */
    int exportTo(Uri targetUri) throws Exception {
        List<FeedTags> feeds = feedDao.getAllFeedsWithTags();

        List<OpmlExportEntry> entries = new ArrayList<>();
        for (FeedTags ft : feeds) {
            List<String> tagNames = new ArrayList<>();
            for (Tag tag : ft.getTags()) {
                tagNames.add(tag.getName());
            }
            entries.add(new OpmlExportEntry(
                    ft.getFeed().getUrl(), ft.getFeed().getTitle(), ft.getFeed().getSiteUrl(), tagNames));
        }

        try (OutputStream out = context.getContentResolver().openOutputStream(targetUri)) {
            if (out == null) {
                throw new IOException("Couldn't open the chosen file for writing");
            }
            new OpmlWriter().write(out, entries);
        }
        return entries.size();
    }

    /** Adds every feed in the document that isn't already subscribed; returns the number added. */
    int importFrom(Uri sourceUri, int defaultOpenMode) throws Exception {
        try (InputStream in = context.getContentResolver().openInputStream(sourceUri)) {
            if (in == null) {
                throw new IOException("Couldn't open the chosen file for reading");
            }
            List<OpmlEntry> entries = new OpmlParser().parse(in);

            Map<String, Long> tagIdByLowerName = new HashMap<>();
            for (Tag tag : tagDao.getAllTags()) {
                tagIdByLowerName.put(tag.getName().toLowerCase(Locale.US), tag.getId());
            }

            int imported = 0;
            for (OpmlEntry entry : entries) {
                if (entry.getFeedUrl() == null || entry.getFeedUrl().trim().isEmpty()) {
                    continue;
                }

                List<Long> tagIds = new ArrayList<>();
                for (String tagName : entry.getTagNames()) {
                    String key = tagName.toLowerCase(Locale.US);
                    Long tagId = tagIdByLowerName.get(key);
                    if (tagId == null) {
                        tagId = tagDao.insertTag(new Tag(tagName, null));
                        tagIdByLowerName.put(key, tagId);
                    }
                    tagIds.add(tagId);
                }

                Feed feed = new Feed();
                feed.setOpenMode(defaultOpenMode);
                feed.setUrl(entry.getFeedUrl());
                feed.setTitle(entry.getTitle());
                feed.setSiteUrl(entry.getSiteUrl());
                feed.setCreatedAt(System.currentTimeMillis());
                feed.setNotifyNew(true);
                feed.setOpenMode(Feed.OPEN_MODE_BROWSER);

                try {
                    long feedId = feedDao.insertFeed(feed);
                    feedDao.setTagsForFeed(feedId, tagIds);
                    imported++;
                } catch (SQLiteConstraintException ignored) {
                }
            }
            return imported;
        }
    }
}
