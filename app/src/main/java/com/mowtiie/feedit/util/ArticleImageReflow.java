package com.mowtiie.feedit.util;

import android.text.Layout;
import android.text.Spannable;
import android.text.style.ImageSpan;
import android.view.ViewTreeObserver;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.widget.NestedScrollView;

/**
 * Re-lays out article text after an inline image changes size. Only the image spans are touched, so
 * a selection survives, and the line at the top of the screen stays where it is. Other changes that
 * move the text, such as its size, can hold that line with {@link #holdTopLine}.
 */
public class ArticleImageReflow {

    private final NestedScrollView scroll;
    private final TextView textView;
    private boolean anchorPending;

    public ArticleImageReflow(@NonNull NestedScrollView scroll, @NonNull TextView textView) {
        this.scroll = scroll;
        this.textView = textView;
    }

    public void reflow() {
        CharSequence text = textView.getText();
        if (!(text instanceof Spannable)) {
            textView.setText(text);
            return;
        }
        holdTopLine();
        Spannable spannable = (Spannable) text;
        for (ImageSpan span : spannable.getSpans(0, spannable.length(), ImageSpan.class)) {
            // Setting a span again is how the layout learns that its size changed.
            spannable.setSpan(span, spannable.getSpanStart(span), spannable.getSpanEnd(span),
                    spannable.getSpanFlags(span));
        }
    }

    /** Scrolls by however far the line now at the top of the screen moves in the next layout. */
    public void holdTopLine() {
        // Several changes can land in one frame; the first anchor covers them all.
        if (anchorPending) {
            return;
        }
        Layout layout = textView.getLayout();
        int intoText = scroll.getScrollY() - textView.getTop();
        // Above the text there is nothing to hold: the title and header don't move.
        if (layout == null || intoText <= 0) {
            return;
        }
        int line = layout.getLineForVertical(intoText);
        // A line cut off by the top edge may be the image itself; hold the first whole one.
        if (layout.getLineTop(line) < intoText && line + 1 < layout.getLineCount()) {
            line++;
        }
        int offset = layout.getLineStart(line);
        int oldTop = layout.getLineTop(line);
        CharSequence anchoredText = textView.getText();
        anchorPending = true;
        textView.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                textView.getViewTreeObserver().removeOnPreDrawListener(this);
                anchorPending = false;
                Layout updated = textView.getLayout();
                // Stepping to another article replaces the text; leave its position alone.
                if (updated != null && textView.getText() == anchoredText) {
                    int moved = updated.getLineTop(updated.getLineForOffset(offset)) - oldTop;
                    scroll.scrollBy(0, moved);
                }
                return true;
            }
        });
        textView.invalidate();
    }
}
