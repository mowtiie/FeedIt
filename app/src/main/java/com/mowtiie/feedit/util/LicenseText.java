package com.mowtiie.feedit.util;

import androidx.annotation.NonNull;

/** Undoes the fixed line width of a plain-text license so it wraps to the screen instead. */
public final class LicenseText {

    /** A line at least this long was broken to fit the file's width, not on purpose. */
    private static final int WRAPPED_LENGTH = 55;

    /** Lines indented this far are centred headings. */
    private static final int HEADING_INDENT = 10;

    private LicenseText() {
    }

    @NonNull
    public static String reflow(@NonNull String text) {
        StringBuilder result = new StringBuilder();
        boolean continues = false;
        for (String line : text.split("\r?\n")) {
            String content = line.trim();
            int indent = content.isEmpty() ? 0 : line.indexOf(content.charAt(0));
            boolean standsAlone = content.isEmpty() || indent >= HEADING_INDENT;
            if (result.length() > 0 || continues) {
                result.append(continues && !standsAlone ? ' ' : '\n');
            }
            result.append(content);
            // A line ending in a bracketed address is complete, however long it is.
            continues = !standsAlone && line.length() >= WRAPPED_LENGTH && !content.endsWith(">");
        }
        return result.toString();
    }
}
