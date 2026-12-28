package com.mowtiie.feedit.util;

import android.content.res.ColorStateList;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.view.View;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.mowtiie.feedit.R;

import java.util.List;

/**
 * Drives the M3-style FAB menu: a toggle FAB that morphs between add and close, staggered action
 * items above it, and an invisible layer behind them that closes the menu on a tap outside. While
 * the menu is open the toggle is the round, primary-colored close button.
 */
public final class FabMenuController {

    private static final long DURATION_MS = 200L;
    private static final long STAGGER_MS = 40L;
    private static final int ADD_ICON_DP = 24;
    private static final int CLOSE_ICON_DP = 20;

    private final FloatingActionButton toggle;
    private final View scrim;
    private final List<View> items;
    private final float slidePx;
    private final int closeIconPx;
    private final ShapeAppearanceModel closedShape;
    private final ColorStateList closedBackground;
    private final ColorStateList closedIconTint;
    private final int addIconPx;
    private boolean expanded;
    private Runnable onExpandedChanged;

    /** @param itemsNearestFirst action items ordered from the one closest to the toggle outward */
    public FabMenuController(FloatingActionButton toggle, View scrim, List<View> itemsNearestFirst) {
        this.toggle = toggle;
        this.scrim = scrim;
        this.items = itemsNearestFirst;
        float density = toggle.getResources().getDisplayMetrics().density;
        this.slidePx = 24 * density;
        this.closeIconPx = Math.round(CLOSE_ICON_DP * density);
        this.closedShape = toggle.getShapeAppearanceModel();
        this.closedBackground = toggle.getBackgroundTintList();
        this.closedIconTint = toggle.getImageTintList();
        this.addIconPx = Math.round(ADD_ICON_DP * density);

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
        toggle.setImageResource(R.drawable.ic_fab_plus);
        toggle.setContentDescription(toggle.getContext().getString(R.string.action_add));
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
            toggle.setImageTintList(ColorStateList.valueOf(
                    MaterialColors.getColor(toggle, com.google.android.material.R.attr.colorOnPrimary)));
            toggle.setMaxImageSize(closeIconPx);
        } else {
            toggle.setShapeAppearanceModel(closedShape);
            toggle.setBackgroundTintList(closedBackground);
            toggle.setImageTintList(closedIconTint);
            toggle.setMaxImageSize(addIconPx);
        }
    }

    private void playToggleIcon(int drawableRes) {
        toggle.setImageResource(drawableRes);
        Drawable drawable = toggle.getDrawable();
        if (drawable instanceof Animatable) {
            ((Animatable) drawable).start();
        }
    }
}
