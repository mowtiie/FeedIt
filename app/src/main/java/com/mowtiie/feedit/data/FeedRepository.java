package com.mowtiie.feedit.data;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mowtiie.feedit.model.Article;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FeedRepository {

    private static volatile FeedRepository instance;

    private final FeedDao feedDao;
    private final TagDao tagDao;
    private final ArticleDao articleDao;
    private final OpmlBackup opmlBackup;
    private final SettingsRepository settings;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final Set<ArticleList> openArticleLists = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final MutableLiveData<List<FeedTags>> feedsWithTags = new MutableLiveData<>();
    private final MutableLiveData<List<Tag>> tags = new MutableLiveData<>();
    private final MutableLiveData<Map<Long, Integer>> unreadCounts = new MutableLiveData<>();
    private final MutableLiveData<Integer> starredCount = new MutableLiveData<>();

    private FeedRepository(Context context) {
        DatabaseHelper dbHelper = DatabaseHelper.getInstance(context);
        this.feedDao = new FeedDao(dbHelper);
        this.tagDao = new TagDao(dbHelper);
        this.articleDao = new ArticleDao(dbHelper);
        this.opmlBackup = new OpmlBackup(context, feedDao, tagDao);
        this.settings = SettingsRepository.getInstance(context);
    }

    public static synchronized FeedRepository getInstance(Context context) {
        if (instance == null) {
            instance = new FeedRepository(context.getApplicationContext());
        }
        return instance;
    }

    public ArticleList openArticleList() {
        ArticleList list = new ArticleList(this);
        openArticleLists.add(list);
        return list;
    }

    void closeArticleList(ArticleList list) {
        openArticleLists.remove(list);
    }

    void reloadArticleList(ArticleList list) {
        // Counts only change when articles are written, and every write path posts them itself.
        executor.execute(() -> reloadOnBackground(list));
    }

    /** Call after code outside the repository (SyncWorker) wrote to the database. Safe from any thread. */
    public void onExternalDataChanged() {
        executor.execute(() -> {
            for (ArticleList list : openArticleLists) {
                reloadOnBackground(list);
            }
            feedsWithTags.postValue(feedDao.getAllFeedsWithTags());
            postCounts();
        });
    }

    private void reloadOnBackground(ArticleList list) {
        ArticleList.Query q = list.getQuery();
        if (q == null || !openArticleLists.contains(list)) {
            return;
        }
        list.post(articleDao.getPage(q.feedId, q.tagId, q.showRead, q.showUnread,
                q.starredOnly, q.searchQuery, q.sortOrder, list.getLimit()));
    }

    private void postCounts() {
        unreadCounts.postValue(articleDao.getUnreadCountsByFeed());
        starredCount.postValue(articleDao.getStarredCount());
    }

    public LiveData<Map<Long, Integer>> getUnreadCounts() {
        return unreadCounts;
    }

    public LiveData<Integer> getStarredCount() {
        return starredCount;
    }

    public void loadUnreadCounts() {
        executor.execute(this::postCounts);
    }

    public void setArticleRead(long articleId, boolean read) {
        executor.execute(() -> {
            articleDao.setRead(articleId, read);
            unreadCounts.postValue(articleDao.getUnreadCountsByFeed());
        });
    }

    public void setArticleStarred(long articleId, boolean starred) {
        executor.execute(() -> {
            articleDao.setStarred(articleId, starred);
            starredCount.postValue(articleDao.getStarredCount());
        });
    }

    public void setArticlesRead(Collection<Long> articleIds, boolean read) {
        executor.execute(() -> {
            articleDao.setReadForIds(articleIds, read);
            unreadCounts.postValue(articleDao.getUnreadCountsByFeed());
        });
    }

    /** Ids of every unread article the given view matches, loaded or not (for "mark all read"). */
    public void getUnreadArticleIds(Long feedId, Long tagId, boolean showRead, boolean showUnread,
                                    boolean starredOnly, String searchQuery, RepositoryCallback<List<Long>> callback) {
        executor.execute(() -> runCallback(() -> articleDao.getUnreadArticleIds(
                feedId, tagId, showRead, showUnread, starredOnly, searchQuery), callback));
    }

    public void getArticleById(long articleId, RepositoryCallback<Article> callback) {
        executor.execute(() -> runCallback(() -> articleDao.getArticleById(articleId), callback));
    }

    public LiveData<List<FeedTags>> getFeedsWithTags() {
        return feedsWithTags;
    }

    public void loadFeedsWithTags() {
        executor.execute(() -> feedsWithTags.postValue(feedDao.getAllFeedsWithTags()));
    }

    public void setFeedNotifyNew(long feedId, boolean enabled) {
        executor.execute(() -> {
            feedDao.setNotifyNew(feedId, enabled);
            feedsWithTags.postValue(feedDao.getAllFeedsWithTags());
        });
    }

    public void setOpenModeForAllFeeds(int openMode, RepositoryCallback<Integer> callback) {
        executor.execute(() -> runCallback(() -> feedDao.setOpenModeForAll(openMode),
                callback, this::loadFeedsWithTags));
    }

    public void getFeedById(long feedId, RepositoryCallback<Feed> callback) {
        executor.execute(() -> runCallback(() -> feedDao.getFeedById(feedId), callback));
    }

    public void saveFeed(Feed feed, List<Long> tagIds, RepositoryCallback<Long> callback) {
        executor.execute(() -> runCallback(() -> {
            long feedId = feed.getId() != 0 ? feed.getId() : feedDao.insertFeed(feed);
            if (feed.getId() != 0) {
                feedDao.updateFeed(feed);
            }
            feedDao.setTagsForFeed(feedId, tagIds);
            return feedId;
        }, callback, this::loadFeedsWithTags));
    }

    public void deleteFeed(long feedId, RepositoryCallback<Void> callback) {
        executor.execute(() -> runCallback(() -> {
            feedDao.deleteFeed(feedId);
            return null;
        }, callback, () -> {
            // The feed's articles went with it, so the drawer counts change too.
            feedsWithTags.postValue(feedDao.getAllFeedsWithTags());
            postCounts();
        }));
    }

    public LiveData<List<Tag>> getTags() {
        return tags;
    }

    public void loadTags() {
        executor.execute(() -> tags.postValue(tagDao.getAllTags()));
    }

    public void saveTag(Tag tag, RepositoryCallback<Long> callback) {
        executor.execute(() -> runCallback(() -> {
            if (tag.getId() != 0) {
                tagDao.updateTag(tag);
                return tag.getId();
            }
            return tagDao.insertTag(tag);
        }, callback, this::loadTags));
    }

    public void deleteTag(long tagId, RepositoryCallback<Void> callback) {
        executor.execute(() -> runCallback(() -> {
            tagDao.deleteTag(tagId);
            return null;
        }, callback, this::loadTags));
    }

    private interface DbAction<T> {
        T run();
    }

    private <T> void runCallback(DbAction<T> action, RepositoryCallback<T> callback) {
        runCallback(action, callback, null);
    }

    private <T> void runCallback(DbAction<T> action, RepositoryCallback<T> callback,
                                 Runnable afterSuccessOnBgThread) {
        try {
            T result = action.run();
            if (afterSuccessOnBgThread != null) {
                afterSuccessOnBgThread.run();
            }
            if (callback != null) {
                mainHandler.post(() -> callback.onComplete(result));
            }
        } catch (Exception e) {
            if (callback != null) {
                mainHandler.post(() -> callback.onError(e));
            }
        }
    }

    /** Exports all feeds to the document; the callback gets the number of feeds written. */
    public void exportOpml(Uri targetUri, RepositoryCallback<Integer> callback) {
        executor.execute(() -> runCallback(() -> {
            try {
                return opmlBackup.exportTo(targetUri);
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage(), e);
            }
        }, callback));
    }

    /** Imports feeds from the document; the callback gets the number of feeds added. */
    public void importOpml(Uri sourceUri, RepositoryCallback<Integer> callback) {
        executor.execute(() -> runCallback(() -> {
            try {
                return opmlBackup.importFrom(sourceUri, settings.getDefaultOpenMode());
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage(), e);
            }
        }, callback, () -> {
            feedsWithTags.postValue(feedDao.getAllFeedsWithTags());
            tags.postValue(tagDao.getAllTags());
        }));
    }

    public void insertArticles(List<Article> newArticles, RepositoryCallback<Integer> callback) {
        executor.execute(() -> runCallback(() -> articleDao.insertAllOrIgnore(newArticles).size(), callback, this::postCounts));
    }
}