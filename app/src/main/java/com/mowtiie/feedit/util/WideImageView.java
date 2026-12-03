package com.mowtiie.feedit.util;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.imageview.ShapeableImageView;

/**
 * A 16:9 image as wide as its parent allows. Where that would be taller than half the screen
 * (landscape, tablets) it gets narrower instead, so the shape stays the same.
 */
public class WideImageView extends ShapeableImageView {

    public WideImageView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = Math.round(width * 9f / 16f);
        int maxHeight = getResources().getDisplayMetrics().heightPixels / 2;
        if (height > maxHeight) {
            height = maxHeight;
            width = Math.round(height * 16f / 9f);
        }
        super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
    }
}
