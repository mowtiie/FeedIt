package com.mowtiie.feedit.ui.adapters;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;

import com.google.android.material.listitem.ListItemViewHolder;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.ItemFeedManagementBinding;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;

import java.util.List;
import java.util.Objects;

public class FeedAdapter extends ListAdapter<FeedTags, FeedAdapter.ViewHolder> {

    public interface Listener {
        void onFeedClicked(FeedTags item);

        /** Swipe left. Call {@code close} to slide the item back. */
        void onEditRequested(FeedTags item, Runnable close);

        /** Swipe right. Call {@code close} if the delete is cancelled. */
        void onDeleteRequested(FeedTags item, Runnable close);
    }

    /** Rebinds only the segmented-list shape when an item's neighbours change. */
    private static final Object PAYLOAD_POSITION = new Object();

    private static final DiffUtil.ItemCallback<FeedTags> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<FeedTags>() {
                @Override
                public boolean areItemsTheSame(@NonNull FeedTags oldItem, @NonNull FeedTags newItem) {
                    return oldItem.getFeed().getId() == newItem.getFeed().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull FeedTags oldItem, @NonNull FeedTags newItem) {
                    return Objects.equals(oldItem.getFeed().getTitle(), newItem.getFeed().getTitle())
                            && Objects.equals(oldItem.getFeed().getUrl(), newItem.getFeed().getUrl())
                            && Objects.equals(oldItem.getFeed().getLastError(), newItem.getFeed().getLastError())
                            && tagNames(oldItem).equals(tagNames(newItem));
                }
            };

    private final Listener listener;

    public FeedAdapter(Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @Override
    public void onCurrentListChanged(@NonNull List<FeedTags> previousList, @NonNull List<FeedTags> currentList) {
        notifyItemRangeChanged(0, currentList.size(), PAYLOAD_POSITION);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFeedManagementBinding binding = ItemFeedManagementBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(position, getItemCount());
        holder.bindFeed(getItem(position));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.stream().allMatch(p -> p == PAYLOAD_POSITION)) {
            holder.bind(position, getItemCount());
            return;
        }
        onBindViewHolder(holder, position);
    }

    private static String tagNames(FeedTags item) {
        StringBuilder sb = new StringBuilder();
        for (Tag tag : item.getTags()) {
            if (sb.length() > 0) {
                sb.append(" · ");
            }
            sb.append(tag.getName());
        }
        return sb.toString();
    }

    static class ViewHolder extends ListItemViewHolder {

        private final ItemFeedManagementBinding binding;
        private final ListItemSwipeActions swipeActions;
        private FeedTags item;

        ViewHolder(ItemFeedManagementBinding binding, Listener listener) {
            super(binding.getRoot());
            this.binding = binding;
            swipeActions = new ListItemSwipeActions(binding.getRoot(), binding.cardFeed);
            swipeActions.add(binding.revealDelete, binding.buttonDeleteFeed, Gravity.START,
                    close -> listener.onDeleteRequested(item, close));
            swipeActions.add(binding.revealEdit, binding.buttonEditFeed, Gravity.END,
                    close -> listener.onEditRequested(item, close));
            binding.cardFeed.setOnClickListener(v -> listener.onFeedClicked(item));
        }

        void bindFeed(FeedTags item) {
            this.item = item;
            swipeActions.resetClosed();

            binding.textFeedTitle.setText(item.getFeed().getTitle() != null ? item.getFeed().getTitle() : item.getFeed().getUrl());
            binding.textFeedUrl.setText(item.getFeed().getUrl());

            String tags = tagNames(item);
            binding.textFeedTags.setVisibility(tags.isEmpty() ? View.GONE : View.VISIBLE);
            binding.textFeedTags.setText(tags);

            String lastError = item.getFeed().getLastError();
            binding.textFeedError.setVisibility(lastError != null ? View.VISIBLE : View.GONE);
            if (lastError != null) {
                binding.textFeedError.setText(binding.getRoot().getContext()
                        .getString(R.string.feed_sync_failed, lastError));
            }
        }
    }
}
