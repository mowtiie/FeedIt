package com.mowtiie.feedit.util;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** The reader's column: fills narrow screens, and stops growing before lines get hard to read. */
public class ReadingColumnLayout extends LinearLayout {

    /** 600dp of text plus the reader's 20dp padding on each side. */
    public static final int MAX_WIDTH_DP = 640;

    public ReadingColumnLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int maxWidth = Math.round(MAX_WIDTH_DP * getResources().getDisplayMetrics().density);
        if (MeasureSpec.getSize(widthMeasureSpec) > maxWidth) {
            widthMeasureSpec = MeasureSpec.makeMeasureSpec(maxWidth, MeasureSpec.getMode(widthMeasureSpec));
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }
}
