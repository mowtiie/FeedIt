package com.mowtiie.feedit.ui.viewmodel;

import android.app.Application;
import android.text.Html;
import android.text.Spannable;
import android.text.Spanned;
import android.text.SpannedString;
import android.text.style.BulletSpan;

import androidx.annotation.NonNull;
import androidx.core.text.HtmlCompat;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mowtiie.feedit.data.FeedRepository;
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.data.SettingsRepository;
import com.mowtiie.feedit.model.Article;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.util.GlideImageGetter;
import com.mowtiie.feedit.util.ReadingColumnLayout;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class ArticleViewModel extends AndroidViewModel {

    private static final int CONTENT_HORIZONTAL_PADDING_DP = 20;
    private static final int BULLET_GAP_DP = 8;

    private final FeedRepository repository;
    private final MutableLiveData<Article> article = new MutableLiveData<>();
    private final MutableLiveData<String> feedName = new MutableLiveData<>();
    private final MutableLiveData<Spanned> renderedContent = new MutableLiveData<>();
    private final MutableLiveData<Integer> imageLoadTick = new MutableLiveData<>(0);
    private final ExecutorService renderExecutor = Executors.newSingleThreadExecutor();
    private final AtomicInteger loadGeneration = new AtomicInteger();
    private GlideImageGetter imageGetter;

    public ArticleViewModel(@NonNull Application application) {
        super(application);
        repository = FeedRepository.getInstance(application);
    }

    public String getReaderTextSize() {
        return SettingsRepository.getInstance(getApplication()).getReaderTextSize();
    }

    public void setReaderTextSize(String size) {
        SettingsRepository.getInstance(getApplication()).setReaderTextSize(size);
    }

    public LiveData<Article> getArticle() {
        return article;
    }

    /** The name of the current article's feed; null until it is known. */
    public LiveData<String> getFeedName() {
        return feedName;
    }

    public LiveData<Spanned> getRenderedContent() {
        return renderedContent;
    }

    /** Changes each time an inline image finishes loading, so the view can re-layout its text. */
    public LiveData<Integer> getImageLoadTick() {
        return imageLoadTick;
    }

    /** Picks the HTML to show: full content when present, otherwise the summary. */
    static String htmlOf(Article article) {
        String content = article.getContent();
        return content != null && !content.trim().isEmpty() ? content : article.getSummary();
    }

    /** Leaves a blank line between paragraphs, headings and quotes; list items stay together. */
    static Spanned toSpanned(String html, Html.ImageGetter getter, int bulletGapPx) {
        Spanned spanned = HtmlCompat.fromHtml(html,
                HtmlCompat.FROM_HTML_SEPARATOR_LINE_BREAK_LIST_ITEM, getter, null);
        spaceBullets((Spannable) spanned, bulletGapPx);
        // The last block's separator would only add empty space under the article.
        int end = spanned.length();
        while (end > 0 && spanned.charAt(end - 1) == '\n') {
            end--;
        }
        return end == spanned.length() ? spanned : (Spanned) spanned.subSequence(0, end);
    }

    /** The platform's bullets all but touch their text, so swap in ones with a wider gap. */
    private static void spaceBullets(Spannable text, int gapPx) {
        for (BulletSpan bullet : text.getSpans(0, text.length(), BulletSpan.class)) {
            text.setSpan(new BulletSpan(gapPx), text.getSpanStart(bullet), text.getSpanEnd(bullet),
                    text.getSpanFlags(bullet));
            text.removeSpan(bullet);
        }
    }

    @Override
    protected void onCleared() {
        renderExecutor.shutdownNow();
        if (imageGetter != null) {
            imageGetter.cancelAll();
        }
    }

    public void load(long articleId) {
        load(articleId, false);
    }

    /** Loads an article; {@code markRead} is used when stepping to it from another article. */
    public void load(long articleId, boolean markRead) {
        int generation = loadGeneration.incrementAndGet();
        if (imageGetter != null) {
            imageGetter.cancelAll();
            imageGetter = null;
        }
        renderedContent.setValue(null);
        feedName.setValue(null);
        repository.getArticleById(articleId, new RepositoryCallback<Article>() {
            @Override
            public void onComplete(Article result) {
                if (generation != loadGeneration.get()) {
                    return;
                }
                if (markRead && result != null && !result.isRead()) {
                    repository.setArticleRead(result.getId(), true);
                    result.setRead(true);
                }
                article.setValue(result);
                renderContent(result, generation);
                if (result != null) {
                    loadFeedName(result.getFeedId(), generation);
                }
            }

            @Override
            public void onError(Exception e) {
                if (generation == loadGeneration.get()) {
                    article.setValue(null);
                    renderContent(null, generation);
                }
            }
        });
    }

    private void loadFeedName(long feedId, int generation) {
        repository.getFeedById(feedId, new RepositoryCallback<Feed>() {
            @Override
            public void onComplete(Feed feed) {
                if (generation == loadGeneration.get() && feed != null) {
                    feedName.setValue(feed.getTitle());
                }
            }

            @Override
            public void onError(Exception e) {
                // The article still reads without its feed's name.
            }
        });
    }

    private void renderContent(Article loaded, int generation) {
        if (loaded == null) {
            // Nothing is coming; empty ends the loading state.
            renderedContent.setValue(new SpannedString(""));
            return;
        }
        String html = htmlOf(loaded);
        if (html == null) {
            // Empty, not null: null means the text is still loading.
            renderedContent.setValue(new SpannedString(""));
            return;
        }
        float density = getApplication().getResources().getDisplayMetrics().density;
        // Inline images fit the reading column, which is narrower than a wide screen.
        int columnWidth = Math.min(getApplication().getResources().getDisplayMetrics().widthPixels,
                Math.round(ReadingColumnLayout.MAX_WIDTH_DP * density));
        int maxWidth = columnWidth - (int) (2 * CONTENT_HORIZONTAL_PADDING_DP * density);
        int bulletGap = Math.round(BULLET_GAP_DP * density);
        GlideImageGetter getter = new GlideImageGetter(getApplication(), maxWidth, loaded.getImageUrl(),
                () -> imageLoadTick.setValue(imageLoadTick.getValue() + 1));
        imageGetter = getter;
        renderExecutor.execute(() -> {
            getter.reserveSizesFrom(html);
            Spanned spanned = toSpanned(html, getter, bulletGap);
            if (generation == loadGeneration.get()) {
                renderedContent.postValue(spanned);
            }
        });
    }

    public void toggleStarred() {
        Article current = article.getValue();
        if (current == null) {
            return;
        }
        boolean newValue = !current.isStarred();
        repository.setArticleStarred(current.getId(), newValue);
        current.setStarred(newValue);
        article.setValue(current);
    }

    public void toggleRead() {
        Article current = article.getValue();
        if (current == null) {
            return;
        }
        boolean newValue = !current.isRead();
        repository.setArticleRead(current.getId(), newValue);
        current.setRead(newValue);
        article.setValue(current);
    }
}
