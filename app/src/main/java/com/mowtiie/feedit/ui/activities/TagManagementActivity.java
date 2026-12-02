package com.mowtiie.feedit.ui.activities;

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
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.databinding.ActivityTagManagementBinding;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.ui.adapters.TagAdapter;
import com.mowtiie.feedit.ui.viewmodel.TagListViewModel;
import com.mowtiie.feedit.util.InsetsUtil;
import com.mowtiie.feedit.util.TagEditorDialog;

import java.util.List;

public class TagManagementActivity extends FeedItActivity implements TagAdapter.Listener {

    private ActivityTagManagementBinding binding;
    private TagListViewModel viewModel;
    private TagAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityTagManagementBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetsUtil.applyEdgeToEdgeInsets(binding.appBarLayout, binding.recyclerTags, (int) (88 * getResources().getDisplayMetrics().density));
        InsetsUtil.applyFabInsets(binding.fabAdd);
        binding.fabAdd.setOnClickListener(v -> showTagDialog(null));

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        setTitle(R.string.title_manage_tags);

        viewModel = new ViewModelProvider(this).get(TagListViewModel.class);

        adapter = new TagAdapter(this);
        binding.recyclerTags.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerTags.setAdapter(adapter);
        binding.recyclerTags.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0) {
                    binding.fabAdd.shrink();
                } else if (dy < 0 || !recyclerView.canScrollVertically(-1)) {
                    binding.fabAdd.extend();
                }
            }
        });

        viewModel.getTags().observe(this, tags -> {
            adapter.submitList(tags);
            updateEmptyState(tags);
        });
    }

    private void updateEmptyState(List<Tag> tags) {
        if (!tags.isEmpty()) {
            binding.emptyState.getRoot().setVisibility(View.GONE);
            return;
        }
        binding.emptyState.getRoot().setVisibility(View.VISIBLE);

        String query = viewModel.getSearchQuery();
        boolean searching = query != null && !query.trim().isEmpty();
        binding.emptyState.textEmptyKaomoji.setText(searching
                ? R.string.empty_state_no_results_kaomoji : R.string.empty_state_no_tags_kaomoji);
        binding.emptyState.textEmptyCaption.setText(searching
                ? R.string.empty_state_no_matching_tags : R.string.empty_state_no_tags);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_search_sort, menu);
        SearchView searchView = (SearchView) menu.findItem(R.id.action_search).getActionView();

        assert searchView != null;
        searchView.setQueryHint(getString(R.string.hint_search_tags));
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
        TagListViewModel.SortOrder[] values = TagListViewModel.SortOrder.values();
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
    public void onEditClicked(Tag tag) {
        showTagDialog(tag);
    }

    @Override
    public void onDeleteRequested(Tag tag, Runnable close) {
        boolean[] confirmed = {false};
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.confirm_delete_tag_title)
                .setMessage(R.string.confirm_delete_tag_message)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> {
                    confirmed[0] = true;
                    viewModel.deleteTag(tag.getId(), null);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .setOnDismissListener(dialog -> {
                    if (!confirmed[0]) {
                        close.run();
                    }
                })
                .show();
    }

    private void showTagDialog(Tag existingTag) {
        TagEditorDialog.show(this, existingTag, tag ->
                viewModel.saveTag(tag, new RepositoryCallback<Long>() {
                    @Override
                    public void onComplete(Long result) {
                        // list refreshes on its own — saveTag's repository call reloads tags internally
                    }

                    @Override
                    public void onError(Exception e) {
                        // TODO: surface a Snackbar/Toast once a shared error-display pattern exists
                    }
                }));
    }
}
