package com.mowtiie.feedit.util;

import android.content.Context;
import android.view.LayoutInflater;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.DialogTagEditorBinding;
import com.mowtiie.feedit.model.Tag;

import java.util.function.Consumer;

/** Create/edit tag dialog shared by the article list and Tag management. */
public final class TagEditorDialog {

    private TagEditorDialog() {
    }

    /** Pass a null {@code existingTag} to create one. {@code onSave} gets the tag to persist. */
    public static void show(Context context, Tag existingTag, Consumer<Tag> onSave) {
        DialogTagEditorBinding dialogBinding = DialogTagEditorBinding.inflate(LayoutInflater.from(context));

        if (existingTag != null) {
            dialogBinding.editTagName.setText(existingTag.getName());
        }

        new MaterialAlertDialogBuilder(context)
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
