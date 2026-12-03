package com.mowtiie.feedit.ui.activities;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Spanned;
import android.text.method.LinkMovementMethod;
import android.util.TypedValue;
import android.view.Menu;
import android.view.View;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.widget.TooltipCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.google.android.material.behavior.HideViewOnScrollBehavior;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.ActivityArticleDetailBinding;
import com.mowtiie.feedit.model.Article;
import com.mowtiie.feedit.ui.viewmodel.ArticleViewModel;
import com.mowtiie.feedit.util.ArticleImageReflow;
import com.mowtiie.feedit.util.ArticleNavigation;
import com.mowtiie.feedit.util.BrowserUtil;
import com.mowtiie.feedit.util.ArticleUiState;
import com.mowtiie.feedit.util.HorizontalSwipeDetector;
import com.mowtiie.feedit.util.InsetsUtil;
import com.mowtiie.feedit.util.ReaderTextSize;
import com.mowtiie.feedit.util.ReaderTextSizeDialog;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ArticleDetailActivity extends FeedItActivity {

    public static final String EXTRA_ARTICLE_ID = "extra_article_id";
    public static final String EXTRA_ARTICLE_IDS = "extra_article_ids";
    private static final String STATE_ARTICLE_ID = "state_article_id";

    private ActivityArticleDetailBinding binding;
    private ArticleViewModel viewModel;
    private long[] articleIds;
    private long currentArticleId;
    private ArticleImageReflow imageReflow;
    private float baseTextSizePx;
    private HorizontalSwipeDetector swipeDetector;
    /** Whether the gesture in progress started somewhere a swipe may change the article. */
    private boolean swipeAllowed;

    /** Intent that opens an article and lets the reader step through the list it came from. */
    public static Intent newIntent(Context context, List<ArticleUiState> items, long articleId) {
        List<Long> ids = new ArrayList<>(items.size());
        for (ArticleUiState item : items) {
            ids.add(item.getArticle().getId());
        }
        Intent intent = new Intent(context, ArticleDetailActivity.class);
        intent.putExtra(EXTRA_ARTICLE_ID, articleId);
        intent.putExtra(EXTRA_ARTICLE_IDS, ArticleNavigation.window(ids, articleId));
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityArticleDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            // The title is in the article; the bar shows it only once that has scrolled away.
            getSupportActionBar().setTitle("");
        }

        viewModel = new ViewModelProvider(this).get(ArticleViewModel.class);

        long articleId = savedInstanceState != null
                ? savedInstanceState.getLong(STATE_ARTICLE_ID, -1L)
                : getIntent().getLongExtra(EXTRA_ARTICLE_ID, -1L);
        if (articleId == -1L) {
            finish();
            return;
        }
        currentArticleId = articleId;
        articleIds = getIntent().getLongArrayExtra(EXTRA_ARTICLE_IDS);

        binding.textContent.setMovementMethod(LinkMovementMethod.getInstance());
        baseTextSizePx = binding.textContent.getTextSize();
        applyReaderTextSize(viewModel.getReaderTextSize());
        setupActionBar();
        swipeDetector = new HorizontalSwipeDetector(getResources().getDisplayMetrics().density);
        binding.buttonOpenEmptyArticle.setOnClickListener(v -> openInBrowser());
        binding.scrollContent.setOnScrollChangeListener(
                (NestedScrollView.OnScrollChangeListener) (v, x, y, oldX, oldY) -> {
                    updateBarTitle();
                    // Next is wanted at the end of an article, so bring the bar back there.
                    // Posted so it runs after the bar has reacted to this same scroll.
                    if (y > oldY && !v.canScrollVertically(1)) {
                        binding.barArticleActions.post(this::showActionBar);
                    }
                });
        viewModel.load(articleId);
        viewModel.getArticle().observe(this, this::renderArticle);
        viewModel.getFeedName().observe(this, name -> renderByline());
        viewModel.getRenderedContent().observe(this, this::renderContent);
        imageReflow = new ArticleImageReflow(binding.scrollContent, binding.textContent);
        viewModel.getImageLoadTick().observe(this, tick -> {
            if (tick > 0) {
                imageReflow.reflow();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_ARTICLE_ID, currentArticleId);
    }

    private void applyReaderTextSize(String size) {
        binding.textContent.setTextSize(TypedValue.COMPLEX_UNIT_PX, baseTextSizePx * ReaderTextSize.scaleFor(size));
    }

    private void pickTextSize() {
        ReaderTextSizeDialog.show(this, viewModel.getReaderTextSize(), size -> {
            viewModel.setReaderTextSize(size);
            // Keep the reader's place while the lines above grow or shrink.
            imageReflow.holdTopLine();
            applyReaderTextSize(size);
        });
    }

    private void setupActionBar() {
        InsetsUtil.applySideInsets(binding.scrollContent);
        int stepVisibility = articleIds != null && articleIds.length > 1 ? View.VISIBLE : View.GONE;
        binding.buttonPreviousArticle.setVisibility(stepVisibility);
        binding.buttonNextArticle.setVisibility(stepVisibility);

        binding.buttonPreviousArticle.setOnClickListener(v -> step(-1));
        binding.buttonStar.setOnClickListener(v -> viewModel.toggleStarred());
        binding.buttonOpenBrowser.setOnClickListener(v -> openInBrowser());
        binding.buttonShare.setOnClickListener(v -> shareArticle());
        binding.buttonNextArticle.setOnClickListener(v -> step(1));
        for (View button : new View[]{binding.buttonPreviousArticle, binding.buttonStar,
                binding.buttonOpenBrowser, binding.buttonShare, binding.buttonNextArticle}) {
            TooltipCompat.setTooltipText(button, button.getContentDescription());
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.barArticleActions, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), v.getPaddingTop() + bars.bottom);
            return windowInsets;
        });
        // Text scrolls under the bar, which slides away; the padding lets the last lines clear it.
        binding.barArticleActions.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            View content = binding.scrollContent;
            int height = bottom - top;
            if (content.getPaddingBottom() != height) {
                v.post(() -> content.setPadding(content.getPaddingLeft(), content.getPaddingTop(),
                        content.getPaddingRight(), height));
            }
        });
    }

    private void showActionBar() {
        HideViewOnScrollBehavior.from(binding.barArticleActions).slideIn(binding.barArticleActions);
    }

    private void updateStarButton(boolean starred) {
        String label = getString(starred ? R.string.action_unstar : R.string.action_star);
        binding.buttonStar.setIconResource(starred ? R.drawable.ic_star_filled : R.drawable.ic_star_outlined);
        binding.buttonStar.setSelected(starred);
        binding.buttonStar.setContentDescription(label);
        TooltipCompat.setTooltipText(binding.buttonStar, label);
    }

    private void updateNavigationButtons() {
        int index = ArticleNavigation.indexOf(articleIds, currentArticleId);
        binding.buttonPreviousArticle.setEnabled(ArticleNavigation.neighbor(articleIds, index, -1) != -1L);
        binding.buttonNextArticle.setEnabled(ArticleNavigation.neighbor(articleIds, index, 1) != -1L);
    }

    /** Swiping across the article steps to its neighbour: leftwards for the next one. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (swipeDetector == null) {
            return super.dispatchTouchEvent(event);
        }
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            // Checked before the text sees the touch: pressing a link selects it for a moment.
            swipeAllowed = isOnArticle(event) && !binding.textContent.hasSelection();
        }
        int direction = swipeDetector.onTouchEvent(event);
        if (direction == 0 || !swipeAllowed || articleIds == null || articleIds.length < 2) {
            return super.dispatchTouchEvent(event);
        }
        // Cancel rather than lift, so a link under the finger doesn't open.
        MotionEvent cancel = MotionEvent.obtain(event);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        super.dispatchTouchEvent(cancel);
        cancel.recycle();

        boolean rtl = binding.getRoot().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        int delta = (direction < 0) != rtl ? 1 : -1;
        if (ArticleNavigation.neighbor(articleIds, ArticleNavigation.indexOf(articleIds, currentArticleId), delta) != -1L) {
            step(delta);
            slideIn(-direction);
        }
        return true;
    }

    /** Inside the scrolling article, not on the top bar or the bottom bar over it. */
    private boolean isOnArticle(MotionEvent event) {
        Rect content = new Rect();
        binding.scrollContent.getGlobalVisibleRect(content);
        Rect bar = new Rect();
        boolean onBar = binding.barArticleActions.getGlobalVisibleRect(bar)
                && bar.contains((int) event.getX(), (int) event.getY());
        return content.contains((int) event.getX(), (int) event.getY()) && !onBar;
    }

    /** Brings the new article in from the side it was pulled from: 1 is the right. */
    private void slideIn(int fromSide) {
        View content = binding.scrollContent;
        content.animate().cancel();
        content.setTranslationX(fromSide * 48 * getResources().getDisplayMetrics().density);
        content.setAlpha(0f);
        content.animate().translationX(0f).alpha(1f).setDuration(180L);
    }

    private void step(int delta) {
        long target = ArticleNavigation.neighbor(articleIds, ArticleNavigation.indexOf(articleIds, currentArticleId), delta);
        if (target == -1L) {
            return;
        }
        currentArticleId = target;
        // A fling still coasting would otherwise carry on into the next article.
        binding.scrollContent.fling(0);
        binding.scrollContent.scrollTo(0, 0);
        showActionBar();
        viewModel.load(target, true);
    }

    private void renderArticle(Article article) {
        if (article == null) {
            return;
        }

        currentArticleId = article.getId();
        updateNavigationButtons();
        String title = article.getTitle() != null ? article.getTitle() : "";
        // The window title, for accessibility and the recents screen.
        setTitle(title);
        binding.textTitle.setText(title);
        binding.textTitle.setVisibility(title.isEmpty() ? View.GONE : View.VISIBLE);
        updateBarTitle();
        updateStarButton(article.isStarred());
        boolean hasLink = article.getLink() != null && !article.getLink().isEmpty();
        binding.buttonOpenBrowser.setEnabled(hasLink);
        binding.buttonShare.setEnabled(hasLink);

        bindHeroImage(article.getImageUrl());

        renderByline();

        invalidateOptionsMenu();
    }

    /** Shows the article's text, or says there is none. Null means it is still loading. */
    private void renderContent(Spanned content) {
        binding.textContent.setText(content);
        if (content == null) {
            binding.progressContent.show();
        } else {
            binding.progressContent.hide();
        }
        boolean empty = content != null && content.toString().trim().isEmpty();
        binding.textContent.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.layoutNoContent.setVisibility(empty ? View.VISIBLE : View.GONE);

        Article article = viewModel.getArticle().getValue();
        binding.textNoContent.setText(article == null ? R.string.article_unavailable : R.string.article_no_content);
        boolean hasLink = article != null && article.getLink() != null && !article.getLink().isEmpty();
        binding.buttonOpenEmptyArticle.setVisibility(hasLink ? View.VISIBLE : View.GONE);
    }

    /** Feed name on its own line, then author and date. */
    private void renderByline() {
        Article article = viewModel.getArticle().getValue();
        if (article == null) {
            return;
        }
        String feedName = viewModel.getFeedName().getValue();
        boolean hasFeedName = feedName != null && !feedName.isEmpty();
        binding.textFeedName.setText(feedName);
        binding.textFeedName.setVisibility(hasFeedName ? View.VISIBLE : View.GONE);

        StringBuilder meta = new StringBuilder();
        String author = article.getAuthor();
        // Channels and personal blogs often name the author after the feed; don't say it twice.
        if (author != null && !author.isEmpty() && !author.equalsIgnoreCase(feedName)) {
            meta.append(author);
        }
        if (article.getPublishedAt() != null) {
            Date published = new Date(article.getPublishedAt());
            // The time format follows the phone's 12 or 24-hour setting.
            String date = getString(R.string.article_date_time,
                    DateFormat.getDateInstance(DateFormat.MEDIUM).format(published),
                    android.text.format.DateFormat.getTimeFormat(this).format(published));
            if (meta.length() > 0) {
                meta.append(" · ");
            }
            meta.append(date);
        }
        binding.textMeta.setText(meta.toString());
        binding.textMeta.setVisibility(meta.length() > 0 ? View.VISIBLE : View.GONE);
    }

    /** Shows the title in the top bar only while the one in the article is scrolled out of view. */
    private void updateBarTitle() {
        if (getSupportActionBar() == null) {
            return;
        }
        boolean scrolledPast = binding.textTitle.getBottom() > 0
                && binding.scrollContent.getScrollY() >= binding.textTitle.getBottom();
        getSupportActionBar().setTitle(scrolledPast ? binding.textTitle.getText() : "");
    }

    private void bindHeroImage(String imageUrl) {
        if (imageUrl == null || imageUrl.isEmpty()) {
            binding.imageHero.setVisibility(View.GONE);
            return;
        }
        binding.imageHero.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(imageUrl)
                .centerCrop()
                .listener(new RequestListener<Drawable>() {
                    @Override
                    public boolean onLoadFailed(GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                        binding.imageHero.setVisibility(View.GONE);
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                        return false;
                    }
                })
                .into(binding.imageHero);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_article_detail, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        Article article = viewModel.getArticle().getValue();
        if (article != null) {
            menu.findItem(R.id.action_toggle_read).setTitle(article.isRead()
                    ? R.string.action_mark_unread
                    : R.string.action_mark_read);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_toggle_read) {
            viewModel.toggleRead();
            return true;
        } else if (id == R.id.action_text_size) {
            pickTextSize();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void shareArticle() {
        Article article = viewModel.getArticle().getValue();
        if (article == null || article.getLink() == null) {
            return;
        }
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_TEXT, article.getLink());
        if (article.getTitle() != null) {
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, article.getTitle());
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.action_share)));
    }

    private void openInBrowser() {
        Article article = viewModel.getArticle().getValue();
        if (article != null) {
            BrowserUtil.openUrl(this, article.getLink());
        }
    }
}