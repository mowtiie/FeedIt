package com.mowtiie.feedit.util;

import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class InsetsUtil {

    private InsetsUtil() {
    }

    /**
     * For a fragment's scrolling content: the host owns the top inset (its app bar), so this only
     * pads the sides and bottom, plus {@code extraBottomPx} so content can scroll clear of a FAB.
     */
    public static void applyBottomInsets(@NonNull View content, int extraBottomPx) {
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, v.getPaddingTop(), bars.right, bars.bottom + extraBottomPx);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(content);
    }

    /**
     * For scrolling content with a bottom bar over it: only the sides are inset here. The bar handles
     * the bottom inset, and the content's bottom padding is left to match the bar's height.
     */
    public static void applySideInsets(@NonNull View content) {
        ViewCompat.setOnApplyWindowInsetsListener(content, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, v.getPaddingTop(), bars.right, v.getPaddingBottom());
            return windowInsets;
        });
    }

    /** Keeps a floating button above the system navigation bar. */
    public static void applyFabInsets(@NonNull View fab) {
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) fab.getLayoutParams();
        int baseBottom = params.bottomMargin;
        int baseRight = params.rightMargin;
        ViewCompat.setOnApplyWindowInsetsListener(fab, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = baseBottom + bars.bottom;
            lp.rightMargin = baseRight + bars.right;
            v.setLayoutParams(lp);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(fab);
    }
}
