package com.mowtiie.feedit.util;

import android.content.Context;
import android.animation.ArgbEvaluator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.HapticFeedbackConstants;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.ui.adapters.ArticleAdapter;

/** Swipe right toggles read, swipe left toggles starred. */
public class ArticleSwipeCallback extends ItemTouchHelper.SimpleCallback {

    public interface Actions {
        void onSwipeToggleRead(ArticleUiState item);

        void onSwipeToggleStar(ArticleUiState item);
    }

    private final ArticleAdapter adapter;
    private final Actions actions;
    private static final float ARMED_ICON_SCALE = 1.15f;
    private static final float MIN_ICON_SCALE = 0.6f;

    private final Drawable markReadIcon;
    private final Drawable markUnreadIcon;
    private final Drawable starIcon;
    private final Drawable unstarIcon;
    private final int idleBackground;
    private final int idleIconColor;
    private final int readBackground;
    private final int readIconColor;
    private final int starBackground;
    private final int starIconColor;
    private final int iconMargin;
    private final float defaultCornerRadius;
    private final ArgbEvaluator colorBlender = new ArgbEvaluator();
    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF backgroundRect = new RectF();
    private boolean armed;
    private RecyclerView recyclerView;
    private ItemTouchHelper helper;

    /**
     * Attaches swipe handling to the list. Change animations are turned off so a toggled row is
     * rebound in place instead of crossfading with its swiped-out copy.
     */
    public static void attach(RecyclerView recyclerView, ArticleAdapter adapter, Actions actions) {
        RecyclerView.ItemAnimator animator = recyclerView.getItemAnimator();
        if (animator instanceof SimpleItemAnimator) {
            ((SimpleItemAnimator) animator).setSupportsChangeAnimations(false);
        }
        ArticleSwipeCallback callback = new ArticleSwipeCallback(recyclerView.getContext(), adapter, actions);
        callback.recyclerView = recyclerView;
        callback.helper = new ItemTouchHelper(callback);
        callback.helper.attachToRecyclerView(recyclerView);
    }

    public ArticleSwipeCallback(Context context, ArticleAdapter adapter, Actions actions) {
        super(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT);
        this.adapter = adapter;
        this.actions = actions;
        float density = context.getResources().getDisplayMetrics().density;
        this.iconMargin = (int) (24 * density);
        this.defaultCornerRadius = 12 * density;

        idleBackground = MaterialColors.getColor(context, com.google.android.material.R.attr.colorSurfaceContainerHighest, 0);
        idleIconColor = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurfaceVariant, 0);
        readBackground = MaterialColors.getColor(context, com.google.android.material.R.attr.colorSecondaryContainer, 0);
        readIconColor = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSecondaryContainer, 0);
        starBackground = MaterialColors.getColor(context, com.google.android.material.R.attr.colorTertiaryContainer, 0);
        starIconColor = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnTertiaryContainer, 0);
        markReadIcon = icon(context, R.drawable.ic_check);
        markUnreadIcon = icon(context, R.drawable.ic_unread_dot);
        starIcon = icon(context, R.drawable.ic_star_filled);
        unstarIcon = icon(context, R.drawable.ic_star_outlined);
    }

    private static Drawable icon(Context context, int resId) {
        Drawable icon = AppCompatResources.getDrawable(context, resId);
        return icon == null ? null : DrawableCompat.wrap(icon.mutate());
    }

    @Override
    public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder,
                          @NonNull RecyclerView.ViewHolder target) {
        return false;
    }

    @Override
    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
        int position = viewHolder.getBindingAdapterPosition();
        if (position == RecyclerView.NO_POSITION || position >= adapter.getCurrentList().size()) {
            return;
        }
        ArticleUiState item = adapter.getCurrentList().get(position);
        if (direction == ItemTouchHelper.RIGHT) {
            actions.onSwipeToggleRead(item);
        } else {
            actions.onSwipeToggleStar(item);
        }
        // The row stays in the list, but ItemTouchHelper only cleans up a swiped row when it is
        // removed, so it would stay drawn off-screen. Re-attaching forces that cleanup.
        adapter.notifyItemChanged(position);
        recyclerView.post(() -> {
            helper.attachToRecyclerView(null);
            helper.attachToRecyclerView(recyclerView);
        });
    }

    @Override
    public void clearView(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
        super.clearView(recyclerView, viewHolder);
        viewHolder.itemView.setTranslationX(0f);
        armed = false;
    }

    @Override
    public void onChildDraw(@NonNull Canvas canvas, @NonNull RecyclerView recyclerView,
                            @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY,
                            int actionState, boolean isCurrentlyActive) {
        if (dX != 0f) {
            drawActionPanel(canvas, viewHolder, dX, isCurrentlyActive);
        } else {
            armed = false;
        }
        super.onChildDraw(canvas, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
    }

    /**
     * Draws the panel revealed behind the row. It starts muted and blends to the action's color as
     * the drag nears the commit point, the icon grows and fades in with it, and a tick plays when
     * letting go would trigger the action.
     */
    private void drawActionPanel(Canvas canvas, RecyclerView.ViewHolder viewHolder, float dX, boolean isCurrentlyActive) {
        View itemView = viewHolder.itemView;
        boolean swipingRight = dX > 0;

        float commitDistance = itemView.getWidth() * getSwipeThreshold(viewHolder);
        float progress = commitDistance > 0f ? Math.min(1f, Math.abs(dX) / commitDistance) : 1f;

        boolean nowArmed = progress >= 1f;
        if (isCurrentlyActive && nowArmed && !armed) {
            itemView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        armed = nowArmed;

        int accentBackground = swipingRight ? readBackground : starBackground;
        int accentIcon = swipingRight ? readIconColor : starIconColor;
        backgroundPaint.setColor((Integer) colorBlender.evaluate(progress, idleBackground, accentBackground));

        float radius = itemView instanceof MaterialCardView
                ? ((MaterialCardView) itemView).getRadius() : defaultCornerRadius;
        float top = itemView.getTop() + itemView.getPaddingTop();
        float bottom = itemView.getBottom() - itemView.getPaddingBottom();
        if (swipingRight) {
            float left = itemView.getLeft() + itemView.getPaddingLeft();
            backgroundRect.set(left, top, left + dX, bottom);
        } else {
            float right = itemView.getRight() - itemView.getPaddingRight();
            backgroundRect.set(right + dX, top, right, bottom);
        }
        canvas.drawRoundRect(backgroundRect, radius, radius, backgroundPaint);

        Drawable icon = iconFor(viewHolder, swipingRight);
        if (icon == null) {
            return;
        }
        int width = icon.getIntrinsicWidth();
        int height = icon.getIntrinsicHeight();
        float revealed = Math.abs(dX);

        // Slide in from the panel's middle until there is room for the full margin, then pin.
        float centerFromEdge = Math.min(revealed / 2f, iconMargin + width / 2f);
        float centerX = swipingRight ? backgroundRect.left + centerFromEdge : backgroundRect.right - centerFromEdge;
        float centerY = (top + bottom) / 2f;

        float scale = nowArmed ? ARMED_ICON_SCALE : MIN_ICON_SCALE + (1f - MIN_ICON_SCALE) * progress;
        icon.setBounds((int) (centerX - width / 2f), (int) (centerY - height / 2f),
                (int) (centerX + width / 2f), (int) (centerY + height / 2f));
        DrawableCompat.setTint(icon, (Integer) colorBlender.evaluate(progress, idleIconColor, accentIcon));
        icon.setAlpha((int) (255 * Math.min(1f, progress * 2f)));

        canvas.save();
        canvas.scale(scale, scale, centerX, centerY);
        icon.draw(canvas);
        canvas.restore();
    }

    /** The icon shows what the swipe will do: check or dot for read state, filled or outlined star. */
    private Drawable iconFor(RecyclerView.ViewHolder viewHolder, boolean swipingRight) {
        int position = viewHolder.getBindingAdapterPosition();
        if (position == RecyclerView.NO_POSITION || position >= adapter.getCurrentList().size()) {
            return swipingRight ? markReadIcon : starIcon;
        }
        ArticleUiState item = adapter.getCurrentList().get(position);
        if (swipingRight) {
            return item.getArticle().isRead() ? markUnreadIcon : markReadIcon;
        }
        return item.getArticle().isStarred() ? unstarIcon : starIcon;
    }
}
