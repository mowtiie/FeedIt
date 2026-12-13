package com.mowtiie.feedit.ui.adapters;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.listitem.ListItemLayout;
import com.google.android.material.textview.MaterialTextView;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.ItemArticleCardBinding;
import com.mowtiie.feedit.databinding.ItemArticleListBinding;
import com.mowtiie.feedit.databinding.ItemArticleMagazineBinding;
import com.mowtiie.feedit.model.Article;
import com.mowtiie.feedit.util.ArticleUiState;
import com.mowtiie.feedit.util.PrefsKeys;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Objects;

public class ArticleAdapter extends ListAdapter<ArticleUiState, ArticleAdapter.ArticleViewHolder> {

    private static final int VIEW_TYPE_LIST = 0;
    private static final int VIEW_TYPE_CARD = 1;
    private static final int VIEW_TYPE_MAGAZINE = 2;

    /** Rebinds only the segmented-list shape when an item's neighbours change. */
    private static final Object PAYLOAD_POSITION = new Object();

    public interface Listener {
        void onArticleClicked(ArticleUiState item);

        void onArticleLongClicked(ArticleUiState item);
    }

    private static final DiffUtil.ItemCallback<ArticleUiState> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ArticleUiState>() {
                @Override
                public boolean areItemsTheSame(@NonNull ArticleUiState oldItem, @NonNull ArticleUiState newItem) {
                    return oldItem.getArticle().getId() == newItem.getArticle().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull ArticleUiState oldItem, @NonNull ArticleUiState newItem) {
                    Article a = oldItem.getArticle();
                    Article b = newItem.getArticle();
                    return a.isRead() == b.isRead()
                            && a.isStarred() == b.isStarred()
                            && Objects.equals(a.getTitle(), b.getTitle())
                            && Objects.equals(a.getImageUrl(), b.getImageUrl())
                            && Objects.equals(oldItem.getFeedTitle(), newItem.getFeedTitle());
                }
            };

    private final Listener listener;
    private String layoutStyle = PrefsKeys.DEFAULT_LAYOUT;

    public ArticleAdapter(Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setLayoutStyle(String style) {
        if (!style.equals(layoutStyle)) {
            layoutStyle = style;
            notifyDataSetChanged();
        }
    }

    @Override
    public int getItemViewType(int position) {
        if (PrefsKeys.LAYOUT_LIST.equals(layoutStyle)) {
            return VIEW_TYPE_LIST;
        } else if (PrefsKeys.LAYOUT_MAGAZINE.equals(layoutStyle)) {
            return VIEW_TYPE_MAGAZINE;
        } else {
            return VIEW_TYPE_CARD;
        }
    }

    @NonNull
    @Override
    public ArticleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_LIST) {
            return new ListViewHolder(ItemArticleListBinding.inflate(inflater, parent, false));
        } else if (viewType == VIEW_TYPE_MAGAZINE) {
            return new MagazineViewHolder(ItemArticleMagazineBinding.inflate(inflater, parent, false));
        } else {
            return new CardViewHolder(ItemArticleCardBinding.inflate(inflater, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull ArticleViewHolder holder, int position) {
        shapeListItem(holder, position);
        holder.bind(getItem(position), listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ArticleViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.stream().allMatch(p -> p == PAYLOAD_POSITION)) {
            shapeListItem(holder, position);
            return;
        }
        onBindViewHolder(holder, position);
    }

    @Override
    public void onCurrentListChanged(@NonNull List<ArticleUiState> previousList,
                                     @NonNull List<ArticleUiState> currentList) {
        notifyItemRangeChanged(0, currentList.size(), PAYLOAD_POSITION);
    }

    /** Segmented list rows are rounded by position; magazine cards are left alone. */
    private void shapeListItem(ArticleViewHolder holder, int position) {
        if (holder.itemView instanceof ListItemLayout) {
            ((ListItemLayout) holder.itemView).updateAppearance(position, getItemCount());
        }
    }

    abstract static class ArticleViewHolder extends RecyclerView.ViewHolder {
        ArticleViewHolder(View itemView) {
            super(itemView);
        }

        abstract void bind(ArticleUiState item, Listener listener);
    }

    private static void bindTitleAndMeta(MaterialTextView titleView, MaterialTextView metaView, ArticleUiState item) {
        Article article = item.getArticle();
        titleView.setText(article.getTitle());
        titleView.setTypeface(null, article.isRead() ? Typeface.NORMAL : Typeface.BOLD);

        String meta = item.getFeedTitle();
        if (article.getPublishedAt() != null) {
            String date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(new Date(article.getPublishedAt()));
            meta = meta.isEmpty() ? date : meta + " · " + date;
        }
        metaView.setText(meta);
    }

    private static void applyReadAlpha(View root, Article article) {
        root.setAlpha(article.isRead() ? 0.6f : 1f);
    }

    private static void bindThumbnail(ImageView imageView, Article article) {
        String imageUrl = article.getImageUrl();
        if (imageUrl == null || imageUrl.isEmpty()) {
            // Text-only article: drop the thumbnail slot instead of showing an empty placeholder.
            Glide.with(imageView.getContext()).clear(imageView);
            imageView.setImageDrawable(null);
            imageView.setVisibility(View.GONE);
            return;
        }
        imageView.setVisibility(View.VISIBLE);
        Glide.with(imageView.getContext())
                .load(imageUrl)
                .placeholder(R.drawable.placeholder_thumbnail_loading)
                .error(R.drawable.placeholder_thumbnail_error)
                .centerCrop()
                .into(imageView);
    }

    private static void bindStarAndClick(MaterialCardView card, ImageView starIndicator, ArticleUiState item, Listener listener) {
        Article article = item.getArticle();
        starIndicator.setVisibility(article.isStarred() ? View.VISIBLE : View.GONE);
        Context context = card.getContext();
        String state = context.getString(article.isRead() ? R.string.state_read : R.string.state_unread);
        if (article.isStarred()) {
            state += ", " + context.getString(R.string.content_desc_starred);
        }
        ViewCompat.setStateDescription(card, state);
        card.setOnClickListener(v -> listener.onArticleClicked(item));
        card.setOnLongClickListener(v -> {
            listener.onArticleLongClicked(item);
            return true;
        });
    }

    private static int resolveThemeColor(Context context, int attrResId) {
        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(attrResId, typedValue, true);
        return typedValue.data;
    }

    static class ListViewHolder extends ArticleViewHolder {
        private final ItemArticleListBinding binding;

        ListViewHolder(ItemArticleListBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        @Override
        void bind(ArticleUiState item, Listener listener) {
            bindTitleAndMeta(binding.textTitle, binding.textMeta, item);
            applyReadAlpha(binding.cardArticle, item.getArticle());
            bindStarAndClick(binding.cardArticle, binding.imageStarIndicator, item, listener);
        }
    }

    static class CardViewHolder extends ArticleViewHolder {
        private final ItemArticleCardBinding binding;

        CardViewHolder(ItemArticleCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        @Override
        void bind(ArticleUiState item, Listener listener) {
            bindTitleAndMeta(binding.textTitle, binding.textMeta, item);
            applyReadAlpha(binding.cardArticle, item.getArticle());
            bindThumbnail(binding.imageThumbnail, item.getArticle());
            bindStarAndClick(binding.cardArticle, binding.imageStarIndicator, item, listener);
        }
    }

    static class MagazineViewHolder extends ArticleViewHolder {
        private final ItemArticleMagazineBinding binding;

        MagazineViewHolder(ItemArticleMagazineBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        @Override
        void bind(ArticleUiState item, Listener listener) {
            bindTitleAndMeta(binding.textTitle, binding.textMeta, item);
            applyReadAlpha(binding.getRoot(), item.getArticle());
            bindThumbnail(binding.imageThumbnail, item.getArticle());
            MaterialCardView card = binding.getRoot();
            card.setCardBackgroundColor(resolveThemeColor(card.getContext(),
                    com.google.android.material.R.attr.colorSurface));
            bindStarAndClick(card, binding.imageStarIndicator, item, listener);
        }
    }
}