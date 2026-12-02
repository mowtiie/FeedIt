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

import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.FragmentFeedNotificationsBinding;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.ui.adapters.FeedNotificationAdapter;
import com.mowtiie.feedit.ui.viewmodel.FeedNotificationSettingsViewModel;
import com.mowtiie.feedit.util.InsetsUtil;

import java.util.List;

public class FeedNotificationsFragment extends Fragment implements FeedNotificationAdapter.Listener {

    private FragmentFeedNotificationsBinding binding;
    private FeedNotificationSettingsViewModel viewModel;
    private FeedNotificationAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFeedNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        InsetsUtil.applyBottomInsets(binding.recyclerFeedNotifications, 0);

        viewModel = new ViewModelProvider(this).get(FeedNotificationSettingsViewModel.class);

        adapter = new FeedNotificationAdapter(this);
        binding.recyclerFeedNotifications.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerFeedNotifications.setAdapter(adapter);

        viewModel.getDisplayedFeeds().observe(getViewLifecycleOwner(), feeds -> {
            adapter.submitList(feeds);
            updateEmptyState(feeds);
        });

        addMenu();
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
                menuInflater.inflate(R.menu.menu_feed_notifications, menu);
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
                FeedNotificationSettingsViewModel.SortOrder order = sortOrderFor(item.getItemId());
                if (order == null) {
                    return false;
                }
                item.setChecked(true);
                viewModel.setSortOrder(order);
                return true;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private static int sortItemId(FeedNotificationSettingsViewModel.SortOrder order) {
        switch (order) {
            case NAME_DESC:
                return R.id.sort_name_desc;
            case NOTIFY_ON_FIRST:
                return R.id.sort_notify_on;
            case NOTIFY_OFF_FIRST:
                return R.id.sort_notify_off;
            case NAME_ASC:
            default:
                return R.id.sort_name_asc;
        }
    }

    @Nullable
    private static FeedNotificationSettingsViewModel.SortOrder sortOrderFor(int itemId) {
        if (itemId == R.id.sort_name_asc) {
            return FeedNotificationSettingsViewModel.SortOrder.NAME_ASC;
        } else if (itemId == R.id.sort_name_desc) {
            return FeedNotificationSettingsViewModel.SortOrder.NAME_DESC;
        } else if (itemId == R.id.sort_notify_on) {
            return FeedNotificationSettingsViewModel.SortOrder.NOTIFY_ON_FIRST;
        } else if (itemId == R.id.sort_notify_off) {
            return FeedNotificationSettingsViewModel.SortOrder.NOTIFY_OFF_FIRST;
        }
        return null;
    }

    @Override
    public void onNotifyNewToggled(FeedTags item, boolean enabled) {
        viewModel.setFeedNotifyNew(item.getFeed().getId(), enabled);
    }
}
