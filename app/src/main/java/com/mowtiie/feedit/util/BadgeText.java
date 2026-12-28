package com.mowtiie.feedit.util;

import androidx.annotation.NonNull;

/** Label of a Material 3 large badge: at most four characters, counting the "+". */
public final class BadgeText {

    public static final int MAX_COUNT = 999;

    private BadgeText() {
    }

    @NonNull
    public static String format(int count) {
        return count > MAX_COUNT ? MAX_COUNT + "+" : String.valueOf(count);
    }
}
