package com.mowtiie.feedit.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class)
public class ImageHolderTest {

    private static final class SizedDrawable extends Drawable {
        private final int width;
        private final int height;

        SizedDrawable(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override
        public int getIntrinsicWidth() {
            return width;
        }

        @Override
        public int getIntrinsicHeight() {
            return height;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    @Test
    public void wideImageIsScaledDownKeepingAspectRatio() {
        GlideImageGetter.ImageHolder holder = new GlideImageGetter.ImageHolder();

        assertTrue(holder.setImage(new SizedDrawable(1000, 500), 400));

        assertEquals(400, holder.getBounds().width());
        assertEquals(200, holder.getBounds().height());
    }

    @Test
    public void smallImageKeepsItsSize() {
        GlideImageGetter.ImageHolder holder = new GlideImageGetter.ImageHolder();

        assertTrue(holder.setImage(new SizedDrawable(120, 80), 400));

        assertEquals(120, holder.getBounds().width());
        assertEquals(80, holder.getBounds().height());
    }

    @Test
    public void reservedSpaceIsScaledLikeTheImage() {
        GlideImageGetter.ImageHolder holder = new GlideImageGetter.ImageHolder();

        holder.reserve(1000, 500, 400);

        assertEquals(400, holder.getBounds().width());
        assertEquals(200, holder.getBounds().height());
    }

    @Test
    public void reservedSpaceIsGivenBackWhenThereIsNothingToShow() {
        GlideImageGetter.ImageHolder holder = new GlideImageGetter.ImageHolder();
        holder.reserve(300, 200, 400);

        assertTrue(holder.setImage(new SizedDrawable(1, 1), 400));

        assertTrue(holder.getBounds().isEmpty());
        assertFalse(holder.collapse());
    }

    @Test
    public void declaredSizesNeedASourceAndTwoPlainNumbers() {
        Map<String, int[]> sizes = GlideImageGetter.declaredSizes(
                "<img src=\"https://a/1.png?x=1&amp;y=2\" width=\"640\" height='360px'>"
                        + "<IMG HEIGHT=200 WIDTH=300 SRC=https://a/2.png>"
                        + "<img src=\"https://a/percent.png\" width=\"100%\" height=\"200\">"
                        + "<img src=\"https://a/lazy.png\" data-width=\"640\" data-height=\"360\">"
                        + "<img src=\"https://a/pixel.png\" width=\"1\" height=\"1\">");

        assertEquals(2, sizes.size());
        assertArrayEquals(new int[]{640, 360}, sizes.get("https://a/1.png?x=1&y=2"));
        assertArrayEquals(new int[]{300, 200}, sizes.get("https://a/2.png"));
    }

    @Test
    public void trackingPixelsAreIgnored() {
        GlideImageGetter.ImageHolder holder = new GlideImageGetter.ImageHolder();

        assertFalse(holder.setImage(new SizedDrawable(1, 1), 400));

        assertTrue(holder.getBounds().isEmpty());
    }
}
