package com.mowtiie.feedit.ui.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.ActivityFeedManagementBinding;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.ui.adapters.FeedAdapter;
import com.mowtiie.feedit.ui.viewmodel.FeedListViewModel;
import com.mowtiie.feedit.util.InsetsUtil;

import java.util.List;

public class FeedManagementActivity extends FeedItActivity implements FeedAdapter.Listener {

    private ActivityFeedManagementBinding binding;
    private FeedListViewModel viewModel;
    private FeedAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityFeedManagementBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsUtil.applyEdgeToEdgeInsets(binding.appBarLayout, binding.recyclerFeeds, (int) (88 * getResources().getDisplayMetrics().density));
        InsetsUtil.applyFabInsets(binding.fabAdd);
        binding.fabAdd.setOnClickListener(v -> startActivity(new Intent(this, AddEditFeedActivity.class)));

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.title_manage_feeds);

        viewModel = new ViewModelProvider(this).get(FeedListViewModel.class);

        adapter = new FeedAdapter(this);
        binding.recyclerFeeds.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerFeeds.setAdapter(adapter);
        binding.recyclerFeeds.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0) {
                    binding.fabAdd.shrink();
                } else if (dy < 0 || !recyclerView.canScrollVertically(-1)) {
                    binding.fabAdd.extend();
                }
            }
        });

        viewModel.getFeeds().observe(this, feeds -> {
            adapter.submitList(feeds);
            updateEmptyState(feeds);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    private void updateEmptyState(List<FeedTags> feeds) {
        if (!feeds.isEmpty()) {
            binding.emptyState.getRoot().setVisibility(View.GONE);
            return;
        }
        binding.emptyState.getRoot().setVisibility(View.VISIBLE);

        String query = viewModel.getSearchQuery();
        boolean searching = query != null && !query.trim().isEmpty();
        binding.emptyState.textEmptyKaomoji.setText(searching
                ? R.string.empty_state_no_results_kaomoji : R.string.empty_state_no_feeds_kaomoji);
        binding.emptyState.textEmptyCaption.setText(searching
                ? R.string.empty_state_no_matching_feeds : R.string.empty_state_no_feeds);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_search_sort, menu);
        SearchView searchView = (SearchView) menu.findItem(R.id.action_search).getActionView();

        assert searchView != null;
        searchView.setQueryHint(getString(R.string.hint_search_feeds));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                viewModel.setSearchQuery(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                viewModel.setSearchQuery(newText);
                return true;
            }
        });
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_sort) {
            showSortDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showSortDialog() {
        FeedListViewModel.SortOrder[] values = FeedListViewModel.SortOrder.values();
        String[] labels = {
                getString(R.string.sort_feeds_name_asc),
                getString(R.string.sort_feeds_name_desc),
                getString(R.string.sort_recently_added)
        };

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_sort_feeds_title)
                .setSingleChoiceItems(labels, viewModel.getSortOrder().ordinal(), (dialog, which) -> {
                    viewModel.setSortOrder(values[which]);
                    dialog.dismiss();
                })
                .show();
    }

    @Override
    public void onFeedClicked(FeedTags item) {
        Intent intent = new Intent(this, FeedArticlesActivity.class);
        intent.putExtra(FeedArticlesActivity.EXTRA_FEED_ID, item.getFeed().getId());
        intent.putExtra(FeedArticlesActivity.EXTRA_FEED_TITLE, item.getFeed().getTitle());
        startActivity(intent);
    }

    @Override
    public void onEditRequested(FeedTags item, Runnable close) {
        close.run();
        Intent intent = new Intent(this, AddEditFeedActivity.class);
        intent.putExtra(AddEditFeedActivity.EXTRA_FEED_ID, item.getFeed().getId());
        startActivity(intent);
    }

    @Override
    public void onDeleteRequested(FeedTags item, Runnable close) {
        boolean[] confirmed = {false};
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_delete_feed_title)
                .setMessage(R.string.confirm_delete_feed_message)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    confirmed[0] = true;
                    viewModel.deleteFeed(item.getFeed().getId(), viewModel::refresh);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .setOnDismissListener(dialog -> {
                    if (!confirmed[0]) {
                        close.run();
                    }
                })
                .show();
    }
}
