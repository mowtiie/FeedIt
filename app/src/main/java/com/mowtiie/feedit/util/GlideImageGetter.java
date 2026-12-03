package com.mowtiie.feedit.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Html;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads inline article images with Glide. Images start as empty placeholders, sized from the HTML
 * when it says how big they are, and are filled in as they arrive. {@code onImageLoaded} runs on the
 * main thread after each one so the text can re-layout.
 */
public class GlideImageGetter implements Html.ImageGetter {

    private static final int MIN_IMAGE_SIZE_PX = 16;
    private static final Pattern IMG_TAG = Pattern.compile("<img\\b[^>]*>", Pattern.CASE_INSENSITIVE);
    /** Not preceded by a word or dash, so data-src and data-width don't count. */
    private static final Pattern IMG_ATTRIBUTE = Pattern.compile(
            "(?<![\\w-])(src|width|height)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))",
            Pattern.CASE_INSENSITIVE);

    private final Context appContext;
    private final int maxWidthPx;
    private final String skipUrl;
    private final Runnable onImageLoaded;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<CustomTarget<Drawable>> targets = new ArrayList<>();
    private final Map<String, int[]> declaredSizes = new HashMap<>();
    private boolean cancelled;

    public GlideImageGetter(Context context, int maxWidthPx, @Nullable String skipUrl, Runnable onImageLoaded) {
        this.appContext = context.getApplicationContext();
        this.maxWidthPx = maxWidthPx;
        this.skipUrl = skipUrl;
        this.onImageLoaded = onImageLoaded;
    }

    /** Call before parsing {@code html}, so its images can hold their space while they load. */
    public void reserveSizesFrom(String html) {
        declaredSizes.putAll(declaredSizes(html));
    }

    /** Image URL to {width, height}, for the images that give both as plain numbers. */
    static Map<String, int[]> declaredSizes(String html) {
        Map<String, int[]> sizes = new HashMap<>();
        Matcher tag = IMG_TAG.matcher(html);
        while (tag.find()) {
            String source = null;
            int width = 0;
            int height = 0;
            Matcher attribute = IMG_ATTRIBUTE.matcher(tag.group());
            while (attribute.find()) {
                String value = attribute.group(2) != null ? attribute.group(2)
                        : attribute.group(3) != null ? attribute.group(3) : attribute.group(4);
                String name = attribute.group(1).toLowerCase(Locale.ROOT);
                if ("src".equals(name)) {
                    source = value.replace("&amp;", "&");
                } else if ("width".equals(name)) {
                    width = pixels(value);
                } else {
                    height = pixels(value);
                }
            }
            if (source != null && width >= MIN_IMAGE_SIZE_PX && height >= MIN_IMAGE_SIZE_PX) {
                sizes.put(source, new int[]{width, height});
            }
        }
        return sizes;
    }

    /** "640" or "640px"; 0 for percentages and anything else. */
    private static int pixels(String value) {
        String number = value.trim();
        if (number.endsWith("px")) {
            number = number.substring(0, number.length() - 2);
        }
        return number.matches("\\d{1,5}") ? Integer.parseInt(number) : 0;
    }

    @Override
    public Drawable getDrawable(String source) {
        ImageHolder holder = new ImageHolder();
        if (!isLoadable(source)) {
            return holder;
        }
        int[] size = declaredSizes.get(source);
        if (size != null) {
            holder.reserve(size[0], size[1], maxWidthPx);
        }
        mainHandler.post(() -> {
            if (cancelled) {
                return;
            }
            CustomTarget<Drawable> target = new CustomTarget<Drawable>(maxWidthPx, maxWidthPx) {
                @Override
                public void onResourceReady(@NonNull Drawable resource, @Nullable Transition<? super Drawable> transition) {
                    if (holder.setImage(resource, maxWidthPx)) {
                        onImageLoaded.run();
                    }
                }

                @Override
                public void onLoadFailed(@Nullable Drawable errorDrawable) {
                    // Give back the space held for it.
                    if (holder.collapse()) {
                        onImageLoaded.run();
                    }
                }

                @Override
                public void onLoadCleared(@Nullable Drawable placeholder) {
                }
            };
            targets.add(target);
            Glide.with(appContext).load(source).into(target);
        });
        return holder;
    }

    /** Must be called on the main thread. */
    public void cancelAll() {
        cancelled = true;
        for (CustomTarget<Drawable> target : targets) {
            Glide.with(appContext).clear(target);
        }
        targets.clear();
    }

    private boolean isLoadable(String source) {
        if (source == null || source.equals(skipUrl)) {
            return false;
        }
        String lower = source.toLowerCase(Locale.ROOT);
        return lower.startsWith("https://") || lower.startsWith("http://");
    }

    static final class ImageHolder extends Drawable {

        private Drawable image;

        /** Takes up the space the image is expected to need. */
        void reserve(int width, int height, int maxWidth) {
            if (width > maxWidth) {
                height = (int) ((long) height * maxWidth / width);
                width = maxWidth;
            }
            setBounds(0, 0, width, height);
        }

        /** Drops any reserved space; returns false when there was none. */
        boolean collapse() {
            if (getBounds().isEmpty()) {
                return false;
            }
            setBounds(0, 0, 0, 0);
            return true;
        }

        /** Scales the image to fit {@code maxWidth}; returns false when nothing changes size. */
        boolean setImage(Drawable drawable, int maxWidth) {
            int width = drawable.getIntrinsicWidth();
            int height = drawable.getIntrinsicHeight();
            if (width < MIN_IMAGE_SIZE_PX || height < MIN_IMAGE_SIZE_PX) {
                return collapse();
            }
            if (width > maxWidth) {
                height = height * maxWidth / width;
                width = maxWidth;
            }
            drawable.setBounds(0, 0, width, height);
            image = drawable;
            setBounds(0, 0, width, height);
            invalidateSelf();
            return true;
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            if (image != null) {
                image.draw(canvas);
            }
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
}
