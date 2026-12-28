package com.mowtiie.feedit.util;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.mowtiie.feedit.R;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Sort choices, and optionally filters, as chips in a bottom sheet. A tap applies right away. */
public final class SortFilterBottomSheet {

    private SortFilterBottomSheet() {
    }

    /** The returned dialog should be dismissed with the screen that opened it. */
    public static BottomSheetDialog showSort(Context context, @StringRes int[] sortLabels,
                                             int selectedSort, IntConsumer onSort) {
        return show(context, sortLabels, selectedSort, onSort, null, null, 0, null);
    }

    /**
     * @param required at least one of this many filters, counted from the first, stays checked
     * @param onFilter receives the checked state of every filter, in the order of the labels
     */
    public static BottomSheetDialog show(Context context, @StringRes int[] sortLabels, int selectedSort,
                                         IntConsumer onSort, @Nullable @StringRes int[] filterLabels,
                                         @Nullable boolean[] filterChecked, int required,
                                         @Nullable Consumer<boolean[]> onFilter) {
        BottomSheetDialog dialog = new BottomSheetDialog(context);
        dialog.setContentView(R.layout.bottom_sheet_sort_filter);

        ChipGroup sortGroup = dialog.findViewById(R.id.group_sort_chips);
        List<Chip> sortChips = addChips(sortGroup, sortLabels);
        sortGroup.check(sortChips.get(selectedSort).getId());
        sortGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            for (int i = 0; i < sortChips.size(); i++) {
                if (checkedIds.contains(sortChips.get(i).getId())) {
                    onSort.accept(i);
                    return;
                }
            }
        });

        if (filterLabels == null || filterChecked == null || onFilter == null) {
            dialog.findViewById(R.id.section_filter).setVisibility(View.GONE);
        } else {
            ChipGroup filterGroup = dialog.findViewById(R.id.group_filter_chips);
            List<Chip> filterChips = addChips(filterGroup, filterLabels);
            for (int i = 0; i < filterChips.size(); i++) {
                if (filterChecked[i]) {
                    filterGroup.check(filterChips.get(i).getId());
                }
            }
            boolean[] applied = filterChecked.clone();
            filterGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
                boolean[] checked = new boolean[filterChips.size()];
                boolean anyRequired = false;
                for (int i = 0; i < checked.length; i++) {
                    checked[i] = checkedIds.contains(filterChips.get(i).getId());
                    anyRequired |= i < required && checked[i];
                }
                if (!anyRequired) {
                    // Put back the one just turned off; that calls this listener again.
                    for (int i = 0; i < required; i++) {
                        if (applied[i]) {
                            filterChips.get(i).setChecked(true);
                        }
                    }
                    return;
                }
                System.arraycopy(checked, 0, applied, 0, checked.length);
                onFilter.accept(checked);
            });
        }

        // Open in full, so the filters aren't below the fold in landscape or with large text.
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.show();
        return dialog;
    }

    private static List<Chip> addChips(@NonNull ChipGroup group, int[] labels) {
        List<Chip> chips = new ArrayList<>(labels.length);
        LayoutInflater inflater = LayoutInflater.from(group.getContext());
        for (int label : labels) {
            Chip chip = (Chip) inflater.inflate(R.layout.view_filter_chip, group, false);
            chip.setId(View.generateViewId());
            chip.setText(label);
            group.addView(chip);
            chips.add(chip);
        }
        return chips;
    }
}
