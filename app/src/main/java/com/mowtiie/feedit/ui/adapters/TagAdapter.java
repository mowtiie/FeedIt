package com.mowtiie.feedit.ui.adapters;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import com.google.android.material.listitem.ListItemViewHolder;
import com.mowtiie.feedit.databinding.ItemTagManagementBinding;
import com.mowtiie.feedit.model.Tag;

import java.util.List;
import java.util.Objects;

public class TagAdapter extends ListAdapter<Tag, TagAdapter.ViewHolder> {

    public interface Listener {
        void onEditClicked(Tag tag);

        /** Swipe right. Call {@code close} if the delete is cancelled. */
        void onDeleteRequested(Tag tag, Runnable close);
    }

    /** Rebinds only the segmented-list shape when an item's neighbours change. */
    private static final Object PAYLOAD_POSITION = new Object();

    private static final DiffUtil.ItemCallback<Tag> DIFF_CALLBACK = new DiffUtil.ItemCallback<Tag>() {
        @Override
        public boolean areItemsTheSame(@NonNull Tag oldItem, @NonNull Tag newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull Tag oldItem, @NonNull Tag newItem) {
            return Objects.equals(oldItem.getName(), newItem.getName());
        }
    };

    private final Listener listener;

    public TagAdapter(Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @Override
    public void onCurrentListChanged(@NonNull List<Tag> previousList, @NonNull List<Tag> currentList) {
        notifyItemRangeChanged(0, currentList.size(), PAYLOAD_POSITION);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTagManagementBinding binding =
                ItemTagManagementBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(position, getItemCount());
        holder.bindTag(getItem(position));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.stream().allMatch(p -> p == PAYLOAD_POSITION)) {
            holder.bind(position, getItemCount());
            return;
        }
        onBindViewHolder(holder, position);
    }

    static class ViewHolder extends ListItemViewHolder {

        private final ItemTagManagementBinding binding;
        private final ListItemSwipeActions swipeActions;
        private Tag tag;

        ViewHolder(ItemTagManagementBinding binding, Listener listener) {
            super(binding.getRoot());
            this.binding = binding;
            swipeActions = new ListItemSwipeActions(binding.getRoot(), binding.cardTag);
            swipeActions.add(binding.revealDelete, binding.buttonDeleteTag, Gravity.START,
                    close -> listener.onDeleteRequested(tag, close));
            binding.cardTag.setOnClickListener(v -> listener.onEditClicked(tag));
        }

        void bindTag(Tag tag) {
            this.tag = tag;
            swipeActions.resetClosed();
            binding.textTagName.setText(tag.getName());
        }
    }
}
