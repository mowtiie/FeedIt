package com.mowtiie.feedit.util;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mowtiie.feedit.R;

import java.util.Arrays;

/** The article text size picker, shared by Settings and the reader. */
public final class ReaderTextSizeDialog {

    private static final String[] VALUES = {
            PrefsKeys.TEXT_SIZE_SMALL, PrefsKeys.TEXT_SIZE_DEFAULT,
            PrefsKeys.TEXT_SIZE_LARGE, PrefsKeys.TEXT_SIZE_XLARGE
    };

    private ReaderTextSizeDialog() {
    }

    public static void show(@NonNull Context context, @Nullable String current, @NonNull Consumer<String> onPicked) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.dialog_reader_text_size_title)
                .setSingleChoiceItems(labels(context), indexOf(current), (dialog, which) -> {
                    onPicked.accept(VALUES[which]);
                    dialog.dismiss();
                })
                .show();
    }

    @NonNull
    public static String labelFor(@NonNull Context context, @Nullable String size) {
        return labels(context)[indexOf(size)];
    }

    private static String[] labels(Context context) {
        return new String[]{
                context.getString(R.string.option_text_size_small), context.getString(R.string.option_text_size_default),
                context.getString(R.string.option_text_size_large), context.getString(R.string.option_text_size_xlarge)
        };
    }

    /** Unknown or missing sizes count as the default. */
    private static int indexOf(String size) {
        int index = Arrays.asList(VALUES).indexOf(size);
        return index >= 0 ? index : 1;
    }
}
