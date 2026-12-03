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
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.FragmentFeedsBinding;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.ui.adapters.FeedAdapter;
import com.mowtiie.feedit.ui.viewmodel.FeedListViewModel;
import com.mowtiie.feedit.util.InsetsUtil;

import java.util.List;

public class FeedsFragment extends Fragment implements FeedAdapter.Listener {

    private static final int FAB_CLEARANCE_DP = 96;

    private FragmentFeedsBinding binding;
    private FeedListViewModel viewModel;
    private FeedAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFeedsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        InsetsUtil.applyBottomInsets(binding.recyclerFeeds,
                (int) (FAB_CLEARANCE_DP * getResources().getDisplayMetrics().density));
        InsetsUtil.applyFabInsets(binding.fabAdd);
        binding.fabAdd.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.addEditFeedFragment));

        viewModel = new ViewModelProvider(this).get(FeedListViewModel.class);

        adapter = new FeedAdapter(this);
        binding.recyclerFeeds.setLayoutManager(new LinearLayoutManager(requireContext()));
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

        viewModel.getFeeds().observe(getViewLifecycleOwner(), feeds -> {
            adapter.submitList(feeds);
            updateEmptyState(feeds);
        });

        addMenu();
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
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

    private void addMenu() {
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.menu_feeds, menu);
                SearchView searchView = (SearchView) menu.findItem(R.id.action_search).getActionView();
                if (searchView == null) {
                    return;
                }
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
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                menu.findItem(sortItemId(viewModel.getSortOrder())).setChecked(true);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                FeedListViewModel.SortOrder order = sortOrderFor(item.getItemId());
                if (order == null) {
                    return false;
                }
                item.setChecked(true);
                viewModel.setSortOrder(order);
                return true;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private static int sortItemId(FeedListViewModel.SortOrder order) {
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
    private static FeedListViewModel.SortOrder sortOrderFor(int itemId) {
        if (itemId == R.id.sort_name_asc) {
            return FeedListViewModel.SortOrder.NAME_ASC;
        } else if (itemId == R.id.sort_name_desc) {
            return FeedListViewModel.SortOrder.NAME_DESC;
        } else if (itemId == R.id.sort_recent) {
            return FeedListViewModel.SortOrder.RECENTLY_ADDED;
        }
        return null;
    }

    @Override
    public void onFeedClicked(FeedTags item) {
        Bundle args = new Bundle();
        args.putLong(ArticlesFragment.ARG_FEED_ID, item.getFeed().getId());
        args.putString(ArticlesFragment.ARG_FEED_TITLE, item.getFeed().getTitle());
        NavHostFragment.findNavController(this).navigate(R.id.feedArticlesFragment, args);
    }

    @Override
    public void onEditRequested(FeedTags item, Runnable close) {
        close.run();
        Bundle args = new Bundle();
        args.putLong("feedId", item.getFeed().getId());
        NavHostFragment.findNavController(this).navigate(R.id.addEditFeedFragment, args);
    }

    @Override
    public void onDeleteRequested(FeedTags item, Runnable close) {
        boolean[] confirmed = {false};
        new MaterialAlertDialogBuilder(requireContext())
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
