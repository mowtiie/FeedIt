package com.mowtiie.feedit.util;

import android.content.res.ColorStateList;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.mowtiie.feedit.R;

import java.util.List;

/**
 * Drives the M3-style FAB menu: an extended toggle FAB that morphs between add and close,
 * staggered action items above it, and an invisible layer behind them that closes the menu on a
 * tap outside. The toggle shrinks to its icon while the menu is open or while the list is scrolled
 * down ({@link #setScrollShrunk}); while open it is also the round, primary-colored close button.
 */
public final class FabMenuController {

    private static final long DURATION_MS = 200L;
    private static final long STAGGER_MS = 40L;
    private static final int CLOSE_ICON_DP = 20;

    private final ExtendedFloatingActionButton toggle;
    private final View scrim;
    private final List<View> items;
    private final float slidePx;
    private final int closeIconPx;
    private final ShapeAppearanceModel closedShape;
    private final ColorStateList closedBackground;
    private final ColorStateList closedIconTint;
    private final int closedIconSize;
    private boolean expanded;
    private boolean scrollShrunk;
    private Runnable onExpandedChanged;

    /** @param itemsNearestFirst action items ordered from the one closest to the toggle outward */
    public FabMenuController(ExtendedFloatingActionButton toggle, View scrim, List<View> itemsNearestFirst) {
        this.toggle = toggle;
        this.scrim = scrim;
        this.items = itemsNearestFirst;
        float density = toggle.getResources().getDisplayMetrics().density;
        this.slidePx = 24 * density;
        this.closeIconPx = Math.round(CLOSE_ICON_DP * density);
        this.closedShape = toggle.getShapeAppearanceModel();
        this.closedBackground = toggle.getBackgroundTintList();
        this.closedIconTint = toggle.getIconTint();
        this.closedIconSize = toggle.getIconSize();

        toggle.setOnClickListener(v -> toggle());
        scrim.setOnClickListener(v -> collapse());
    }

    public boolean isExpanded() {
        return expanded;
    }

    /** Runs after the menu opens or closes. */
    public void setOnExpandedChangedListener(Runnable listener) {
        onExpandedChanged = listener;
    }

    public boolean isScrollShrunk() {
        return scrollShrunk;
    }

    /** Shrinks the toggle to its icon while the list is scrolled down; extends it again otherwise. */
    public void setScrollShrunk(boolean shrunk) {
        if (scrollShrunk == shrunk) {
            return;
        }
        scrollShrunk = shrunk;
        syncToggleExtended();
    }

    private void syncToggleExtended() {
        if (expanded || scrollShrunk) {
            if (toggle.isExtended()) {
                toggle.shrink();
            }
        } else if (!toggle.isExtended()) {
            toggle.extend();
        }
    }

    private void notifyExpandedChanged() {
        if (onExpandedChanged != null) {
            onExpandedChanged.run();
        }
    }

    public void toggle() {
        if (expanded) {
            collapse();
        } else {
            expand();
        }
    }

    public void expand() {
        if (expanded) {
            return;
        }
        expanded = true;
        styleAsCloseButton(true);
        syncToggleExtended();
        playToggleIcon(R.drawable.avd_fab_add_to_close);
        toggle.setContentDescription(toggle.getContext().getString(R.string.content_desc_close_menu));

        scrim.setVisibility(View.VISIBLE);

        for (int i = 0; i < items.size(); i++) {
            View item = items.get(i);
            item.animate().cancel();
            item.setVisibility(View.VISIBLE);
            item.setAlpha(0f);
            item.setTranslationY(slidePx);
            item.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(i * STAGGER_MS)
                    .setDuration(DURATION_MS);
        }
        notifyExpandedChanged();
    }

    public void collapse() {
        if (!expanded) {
            return;
        }
        expanded = false;
        styleAsCloseButton(false);
        syncToggleExtended();
        playToggleIcon(R.drawable.avd_fab_close_to_add);
        toggle.setContentDescription(toggle.getContext().getString(R.string.action_add));

        scrim.setVisibility(View.GONE);

        for (int i = 0; i < items.size(); i++) {
            View item = items.get(i);
            item.animate().cancel();
            item.animate()
                    .alpha(0f)
                    .translationY(slidePx)
                    .setStartDelay((items.size() - 1 - i) * STAGGER_MS)
                    .setDuration(DURATION_MS)
                    .withEndAction(() -> {
                        if (!expanded) {
                            item.setVisibility(View.GONE);
                        }
                    });
        }
        notifyExpandedChanged();
    }

    /** Shows or hides the whole menu button; hiding also resets an open menu without animating. */
    public void setShown(boolean shown) {
        if (shown) {
            toggle.show();
            return;
        }
        resetImmediately();
        toggle.hide();
    }

    private void resetImmediately() {
        boolean wasExpanded = expanded;
        expanded = false;
        styleAsCloseButton(false);
        scrim.setVisibility(View.GONE);
        for (View item : items) {
            item.animate().cancel();
            item.setVisibility(View.GONE);
        }
        toggle.setIconResource(R.drawable.ic_fab_plus);
        toggle.setContentDescription(toggle.getContext().getString(R.string.action_add));
        syncToggleExtended();
        if (wasExpanded) {
            notifyExpandedChanged();
        }
    }

    /** Colors come from the theme, so dynamic color and the contrast levels apply. */
    private void styleAsCloseButton(boolean close) {
        if (close) {
            toggle.setShapeAppearanceModel(ShapeAppearanceModel.builder()
                    .setAllCornerSizes(ShapeAppearanceModel.PILL)
                    .build());
            toggle.setBackgroundTintList(ColorStateList.valueOf(
                    MaterialColors.getColor(toggle, androidx.appcompat.R.attr.colorPrimary)));
            toggle.setIconTint(ColorStateList.valueOf(
                    MaterialColors.getColor(toggle, com.google.android.material.R.attr.colorOnPrimary)));
            toggle.setIconSize(closeIconPx);
        } else {
            toggle.setShapeAppearanceModel(closedShape);
            toggle.setBackgroundTintList(closedBackground);
            toggle.setIconTint(closedIconTint);
            toggle.setIconSize(closedIconSize);
        }
    }

    private void playToggleIcon(int drawableRes) {
        toggle.setIconResource(drawableRes);
        Drawable drawable = toggle.getIcon();
        if (drawable instanceof Animatable) {
            ((Animatable) drawable).start();
        }
    }
}
