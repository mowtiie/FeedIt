package com.mowtiie.feedit.sync;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.mowtiie.feedit.model.Feed;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class DueFeedsTest {

    private static final long NOW = 1_000_000L;
    private static final long MIN_AGE = 60_000L;

    private static Feed feed(String url, Long lastFetched, String lastError) {
        Feed feed = new Feed();
        feed.setUrl(url);
        feed.setLastFetched(lastFetched);
        feed.setLastError(lastError);
        return feed;
    }

    @Test
    public void noMinimumAge_keepsEveryFeed() {
        List<Feed> feeds = Arrays.asList(feed("a", NOW, null), feed("b", null, null));

        assertSame(feeds, SyncWorker.selectDueFeeds(feeds, NOW, 0L));
    }

    @Test
    public void recentlyFetchedFeedsAreSkipped() {
        Feed fresh = feed("fresh", NOW - 10_000L, null);
        Feed stale = feed("stale", NOW - 120_000L, null);

        List<Feed> due = SyncWorker.selectDueFeeds(Arrays.asList(fresh, stale), NOW, MIN_AGE);

        assertEquals(Collections.singletonList(stale), due);
    }

    @Test
    public void neverFetchedFeedsAlwaysSync() {
        Feed neverFetched = feed("new", null, null);

        assertEquals(Collections.singletonList(neverFetched),
                SyncWorker.selectDueFeeds(Collections.singletonList(neverFetched), NOW, MIN_AGE));
    }

    @Test
    public void feedsWhoseLastAttemptFailedAreRetriedEvenIfFetchedRecently() {
        Feed failing = feed("failing", NOW - 5_000L, "HTTP 500");

        assertEquals(Collections.singletonList(failing),
                SyncWorker.selectDueFeeds(Collections.singletonList(failing), NOW, MIN_AGE));
    }

    @Test
    public void exactlyAtTheMinimumAgeCountsAsDue() {
        Feed boundary = feed("boundary", NOW - MIN_AGE, null);

        assertEquals(Collections.singletonList(boundary),
                SyncWorker.selectDueFeeds(Collections.singletonList(boundary), NOW, MIN_AGE));
    }
}
