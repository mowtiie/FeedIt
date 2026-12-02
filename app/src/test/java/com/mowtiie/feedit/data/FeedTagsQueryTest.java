package com.mowtiie.feedit.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class FeedTagsQueryTest {

    private FeedDao feedDao;
    private TagDao tagDao;

    @Before
    public void setUp() throws Exception {
        Field instance = DatabaseHelper.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, null);

        Context context = RuntimeEnvironment.getApplication();
        DatabaseHelper helper = DatabaseHelper.getInstance(context);
        feedDao = new FeedDao(helper);
        tagDao = new TagDao(helper);
    }

    private long feed(String title) {
        Feed feed = new Feed();
        feed.setUrl("https://example.com/" + title);
        feed.setTitle(title);
        feed.setCreatedAt(1L);
        return feedDao.insertFeed(feed);
    }

    private static FeedTags find(List<FeedTags> all, long feedId) {
        for (FeedTags item : all) {
            if (item.getFeed().getId() == feedId) {
                return item;
            }
        }
        throw new AssertionError("feed " + feedId + " not returned");
    }

    @Test
    public void getAllFeedsWithTags_groupsTagsPerFeedSortedByNameIgnoringCase() {
        long news = feed("News");
        long tech = feed("Tech");
        long bare = feed("Bare");
        long beta = tagDao.insertTag(new Tag("beta", null));
        long alpha = tagDao.insertTag(new Tag("Alpha", null));
        long gamma = tagDao.insertTag(new Tag("gamma", null));
        feedDao.setTagsForFeed(news, Arrays.asList(beta, alpha));
        feedDao.setTagsForFeed(tech, Arrays.asList(gamma, alpha));

        List<FeedTags> all = feedDao.getAllFeedsWithTags();

        assertEquals(3, all.size());
        assertEquals(Arrays.asList("Alpha", "beta"), names(find(all, news)));
        assertEquals(Arrays.asList("Alpha", "gamma"), names(find(all, tech)));
        assertTrue(find(all, bare).getTags().isEmpty());
    }

    @Test
    public void getAllFeedsWithTags_keepsFeedsInTitleOrder() {
        feed("charlie");
        feed("Alpha");
        feed("bravo");

        List<FeedTags> all = feedDao.getAllFeedsWithTags();

        assertEquals("Alpha", all.get(0).getFeed().getTitle());
        assertEquals("bravo", all.get(1).getFeed().getTitle());
        assertEquals("charlie", all.get(2).getFeed().getTitle());
    }

    private static List<String> names(FeedTags item) {
        java.util.ArrayList<String> names = new java.util.ArrayList<>();
        for (Tag tag : item.getTags()) {
            names.add(tag.getName());
        }
        return names;
    }
}
