package com.mowtiie.feedit.util;

import android.app.Activity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.DialogTagEditorBinding;
import com.mowtiie.feedit.model.Tag;

import java.util.function.Consumer;

/** Create/edit tag dialog shared by Main and Tag management. */
public final class TagEditorDialog {

    private TagEditorDialog() {
    }

    /** Pass a null {@code existingTag} to create one. {@code onSave} gets the tag to persist. */
    public static void show(Activity activity, Tag existingTag, Consumer<Tag> onSave) {
        DialogTagEditorBinding dialogBinding = DialogTagEditorBinding.inflate(activity.getLayoutInflater());

        if (existingTag != null) {
            dialogBinding.editTagName.setText(existingTag.getName());
        }

        new MaterialAlertDialogBuilder(activity)
                .setTitle(existingTag == null ? R.string.dialog_create_tag_title : R.string.dialog_edit_tag_title)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    String name = dialogBinding.editTagName.getText() != null
                            ? dialogBinding.editTagName.getText().toString().trim() : "";
                    if (name.isEmpty()) {
                        return;
                    }
                    Tag tag = existingTag != null ? existingTag : new Tag();
                    tag.setName(name);
                    if (tag.getCreatedAt() == 0) {
                        tag.setCreatedAt(System.currentTimeMillis());
                    }
                    onSave.accept(tag);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
