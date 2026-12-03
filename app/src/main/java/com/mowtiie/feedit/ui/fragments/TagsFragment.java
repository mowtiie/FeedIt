package com.mowtiie.feedit.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SearchView;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.databinding.FragmentTagsBinding;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.ui.adapters.TagAdapter;
import com.mowtiie.feedit.ui.viewmodel.TagListViewModel;
import com.mowtiie.feedit.util.InsetsUtil;
import com.mowtiie.feedit.util.TagEditorDialog;

import java.util.List;

public class TagsFragment extends Fragment implements TagAdapter.Listener {

    private static final int FAB_CLEARANCE_DP = 96;

    private FragmentTagsBinding binding;
    private TagListViewModel viewModel;
    private TagAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTagsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        InsetsUtil.applyBottomInsets(binding.recyclerTags,
                (int) (FAB_CLEARANCE_DP * getResources().getDisplayMetrics().density));
        InsetsUtil.applyFabInsets(binding.fabAdd);
        binding.fabAdd.setOnClickListener(v -> showTagDialog(null));

        viewModel = new ViewModelProvider(this).get(TagListViewModel.class);

        adapter = new TagAdapter(this);
        binding.recyclerTags.setLayoutManager(new LinearLayoutManager(requireContext()));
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

        viewModel.getTags().observe(getViewLifecycleOwner(), tags -> {
            adapter.submitList(tags);
            updateEmptyState(tags);
        });

        addMenu();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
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

    private void addMenu() {
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.menu_tags, menu);
                SearchView searchView = (SearchView) menu.findItem(R.id.action_search).getActionView();
                if (searchView == null) {
                    return;
                }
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
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                menu.findItem(sortItemId(viewModel.getSortOrder())).setChecked(true);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                TagListViewModel.SortOrder order = sortOrderFor(item.getItemId());
                if (order == null) {
                    return false;
                }
                item.setChecked(true);
                viewModel.setSortOrder(order);
                return true;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private static int sortItemId(TagListViewModel.SortOrder order) {
        switch (order) {
            case NAME_DESC:
                return R.id.sort_name_desc;
            case RECENTLY_ADDED:
                return R.id.sort_recent;
            case NAME_ASC:
            default:
                return R.id.sort_name_asc;
        }
    }

    @Nullable
    private static TagListViewModel.SortOrder sortOrderFor(int itemId) {
        if (itemId == R.id.sort_name_asc) {
            return TagListViewModel.SortOrder.NAME_ASC;
        } else if (itemId == R.id.sort_name_desc) {
            return TagListViewModel.SortOrder.NAME_DESC;
        } else if (itemId == R.id.sort_recent) {
            return TagListViewModel.SortOrder.RECENTLY_ADDED;
        }
        return null;
    }

    @Override
    public void onEditClicked(Tag tag) {
        showTagDialog(tag);
    }

    @Override
    public void onDeleteRequested(Tag tag, Runnable close) {
        boolean[] confirmed = {false};
        new MaterialAlertDialogBuilder(requireContext())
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
        TagEditorDialog.show(requireContext(), existingTag, tag ->
                viewModel.saveTag(tag, new RepositoryCallback<Long>() {
                    @Override
                    public void onComplete(Long result) {
                        // list refreshes on its own: saveTag's repository call reloads tags internally
                    }

                    @Override
                    public void onError(Exception e) {
                        if (binding != null) {
                            Snackbar.make(binding.getRoot(),
                                    getString(R.string.error_tag_create_failed, e.getMessage()),
                                    Snackbar.LENGTH_SHORT).setAnchorView(binding.fabAdd).show();
                        }
                    }
                }));
    }
}
