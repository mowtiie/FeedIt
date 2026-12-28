package com.mowtiie.feedit.ui.fragments;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.google.android.material.snackbar.Snackbar;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.data.ArticleDao;
import com.mowtiie.feedit.data.RepositoryCallback;
import com.mowtiie.feedit.databinding.FragmentArticlesBinding;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.sync.SyncLog;
import com.mowtiie.feedit.sync.SyncScheduler;
import com.mowtiie.feedit.sync.SyncWorker;
import com.mowtiie.feedit.ui.activities.ArticleDetailActivity;
import com.mowtiie.feedit.ui.adapters.ArticleAdapter;
import com.mowtiie.feedit.ui.viewmodel.MainViewModel;
import com.mowtiie.feedit.util.ArticleActionsBottomSheet;
import com.mowtiie.feedit.util.ArticleSwipeCallback;
import com.mowtiie.feedit.util.ArticleUiState;
import com.mowtiie.feedit.util.BrowserUtil;
import com.mowtiie.feedit.util.FabMenuController;
import com.mowtiie.feedit.util.InsetsUtil;
import com.mowtiie.feedit.util.TagEditorDialog;

import java.util.Arrays;
import java.util.List;

/**
 * The article list for one scope: everything, starred, or a single feed. The nav graph has one
 * destination per scope, all backed by this class; the {@code scope} argument picks the behavior.
 */
public class ArticlesFragment extends Fragment implements ArticleAdapter.Listener {

    public static final String ARG_SCOPE = "scope";
    public static final String ARG_FEED_ID = "feedId";
    public static final String ARG_FEED_TITLE = "feedTitle";

    public static final String SCOPE_ALL = "all";
    public static final String SCOPE_STARRED = "starred";
    public static final String SCOPE_FEED = "feed";

    private static final long SEARCH_DEBOUNCE_MS = 250L;
    /** Room under the list for the two stacked buttons (56 + 24 + 56 + 16) plus a little air. */
    private static final int FAB_CLEARANCE_DP = 160;
    /** Ask for the next page when this few rows remain below the last visible one. */
    private static final int LOAD_MORE_THRESHOLD = 20;

    private FragmentArticlesBinding binding;
    private MainViewModel viewModel;
    private ArticleAdapter adapter;
    private FabMenuController fabMenu;

    private String scope = SCOPE_ALL;
    private long feedId = -1L;

    private SearchView searchView;
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;

    private boolean skipNextResumeRefresh;
    private boolean syncWasRunning;

    private final ActivityResultLauncher<String[]> importOpmlLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    importOpml(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentArticlesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        if (args != null) {
            scope = args.getString(ARG_SCOPE, SCOPE_ALL);
            feedId = args.getLong(ARG_FEED_ID, -1L);
        }

        int fabClearance = (int) (FAB_CLEARANCE_DP * getResources().getDisplayMetrics().density);
        InsetsUtil.applyBottomInsets(binding.recyclerArticles, fabClearance);
        InsetsUtil.applyFabInsets(binding.fabMenuContainer);

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        setupRecyclerView();
        setupAddFab();
        setupSwipeRefresh();
        observeViewModel();
        applyScope();
        addMenu();
    }

    @Override
    public void onResume() {
        super.onResume();
        adapter.setLayoutStyle(viewModel.getArticleLayoutStyle());
        fabMenu.setShown(!SCOPE_FEED.equals(scope));
        if (skipNextResumeRefresh) {
            // onViewCreated already selected the scope, which loaded the list.
            skipNextResumeRefresh = false;
        } else {
            viewModel.refresh();
        }
    }

    @Override
    public void onDestroyView() {
        cancelPendingSearch();
        searchView = null;
        binding = null;
        super.onDestroyView();
    }

    private void applyScope() {
        if (SCOPE_STARRED.equals(scope)) {
            viewModel.selectStarred();
        } else if (SCOPE_FEED.equals(scope)) {
            viewModel.selectFeed(feedId);
            String title = getArguments() != null ? getArguments().getString(ARG_FEED_TITLE) : null;
            if (title != null) {
                // Activity.setTitle is ignored once NavigationUI has set the action bar title.
                ((AppCompatActivity) requireActivity()).getSupportActionBar().setTitle(title);
            }
        } else {
            viewModel.selectAll();
        }
        skipNextResumeRefresh = true;
    }

    private void setupRecyclerView() {
        adapter = new ArticleAdapter(this);
        binding.recyclerArticles.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerArticles.setAdapter(adapter);
        binding.recyclerArticles.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                boolean wasScrolledDown = fabMenu.isScrollShrunk();
                if (dy > 0) {
                    fabMenu.setScrollShrunk(true);
                    maybeLoadMore((LinearLayoutManager) recyclerView.getLayoutManager());
                } else if (dy < 0 || !recyclerView.canScrollVertically(-1)) {
                    fabMenu.setScrollShrunk(false);
                }
                if (fabMenu.isScrollShrunk() != wasScrolledDown) {
                    syncMarkAllReadFab();
                }
            }
        });
        ArticleSwipeCallback.attach(binding.recyclerArticles, adapter, new ArticleSwipeCallback.Actions() {
            @Override
            public void onSwipeToggleRead(ArticleUiState item) {
                viewModel.toggleRead(item.getArticle());
            }

            @Override
            public void onSwipeToggleStar(ArticleUiState item) {
                viewModel.toggleStarred(item.getArticle());
            }
        });
    }

    private void maybeLoadMore(LinearLayoutManager layoutManager) {
        if (layoutManager != null
                && layoutManager.findLastVisibleItemPosition() >= adapter.getItemCount() - LOAD_MORE_THRESHOLD) {
            viewModel.loadMore();
        }
    }

    private void setupAddFab() {
        fabMenu = new FabMenuController(binding.fabAdd, binding.fabScrim,
                Arrays.asList(binding.fabMenuFeed, binding.fabMenuTag));
        binding.fabMenuFeed.setOnClickListener(v -> {
            fabMenu.collapse();
            NavHostFragment.findNavController(this).navigate(R.id.addEditFeedFragment);
        });
        binding.fabMenuTag.setOnClickListener(v -> {
            fabMenu.collapse();
            showAddTagDialog();
        });

        OnBackPressedCallback closeMenuOnBack = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                fabMenu.collapse();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), closeMenuOnBack);

        fabMenu.setOnExpandedChangedListener(() -> {
            closeMenuOnBack.setEnabled(fabMenu.isExpanded());
            syncMarkAllReadFab();
        });
        binding.fabMarkAllRead.setOnClickListener(v -> viewModel.markAllRead(new RepositoryCallback<List<Long>>() {
            @Override
            public void onComplete(List<Long> ids) {
                if (binding != null) {
                    syncMarkAllReadFab();
                    showMarkedReadSnackbar(ids);
                }
            }

            @Override
            public void onError(Exception e) {
                // nothing was changed; the button stays available to try again
            }
        }));
    }

    /**
     * Mark-all-read sits above the add button. It shows only while something visible is unread, and
     * hides while the list is scrolled down.
     */
    private void syncMarkAllReadFab() {
        if (binding == null) {
            return;
        }
        if (viewModel.hasUnreadInView() && !fabMenu.isExpanded() && !fabMenu.isScrollShrunk()) {
            binding.fabMarkAllRead.show();
        } else {
            binding.fabMarkAllRead.hide();
        }
    }

    private void showAddTagDialog() {
        TagEditorDialog.show(requireContext(), null, tag ->
                viewModel.saveTag(tag, new RepositoryCallback<Long>() {
                    @Override
                    public void onComplete(Long result) {
                        // the drawer's tag counter refreshes through the tags LiveData
                    }

                    @Override
                    public void onError(Exception e) {
                        if (binding != null) {
                            Toast.makeText(requireContext(),
                                    getString(R.string.error_tag_create_failed, e.getMessage()),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                }));
    }

    private void setupSwipeRefresh() {
        boolean feedScope = SCOPE_FEED.equals(scope);
        binding.emptyState.buttonEmptyAddFeed.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.addEditFeedFragment));
        binding.emptyState.buttonEmptyImport.setOnClickListener(v ->
                importOpmlLauncher.launch(new String[]{"*/*"}));

        binding.swipeRefresh.setOnRefreshListener(() -> {
            SyncLog.d("refresh triggered by pull-to-refresh, scope=" + scope);
            syncWasRunning = true;
            if (feedScope) {
                SyncScheduler.triggerFeedSync(requireContext(), feedId);
            } else {
                SyncScheduler.triggerManualSync(requireContext());
            }
        });

        String workName = feedScope ? SyncScheduler.feedSyncWorkName(feedId) : SyncScheduler.MANUAL_SYNC_WORK_NAME;
        WorkManager.getInstance(requireContext())
                .getWorkInfosForUniqueWorkLiveData(workName)
                .observe(getViewLifecycleOwner(), workInfos -> {
                    if (workInfos == null || workInfos.isEmpty()) {
                        return;
                    }

                    boolean anyRunning = false;
                    int failedFeeds = 0;
                    for (WorkInfo info : workInfos) {
                        WorkInfo.State state = info.getState();
                        failedFeeds += info.getOutputData().getInt(SyncWorker.KEY_FAILED_COUNT, 0);
                        if (state == WorkInfo.State.ENQUEUED
                                || state == WorkInfo.State.RUNNING
                                || state == WorkInfo.State.BLOCKED) {
                            anyRunning = true;
                        }
                    }

                    if (anyRunning) {
                        syncWasRunning = true;
                        return;
                    }

                    if (syncWasRunning) {
                        syncWasRunning = false;
                        SyncLog.d("sync finished, scope=" + scope + " -> stopping spinner, refreshing list");
                        binding.swipeRefresh.setRefreshing(false);
                        viewModel.refresh();
                        if (failedFeeds > 0) {
                            snackbar(getResources().getQuantityString(R.plurals.snackbar_refresh_failed, failedFeeds, failedFeeds),
                                            Snackbar.LENGTH_LONG)
                                    .setAction(R.string.action_details, v ->
                                            NavHostFragment.findNavController(this).navigate(R.id.feedsFragment))
                                    .show();
                        }
                    }
                });
    }

    private void importOpml(Uri uri) {
        viewModel.importOpml(uri, new RepositoryCallback<Integer>() {
            @Override
            public void onComplete(Integer count) {
                if (binding == null) {
                    return;
                }
                Toast.makeText(requireContext(),
                        getResources().getQuantityString(R.plurals.opml_imported, count, count),
                        Toast.LENGTH_LONG).show();
                if (count > 0) {
                    syncWasRunning = true;
                    binding.swipeRefresh.setRefreshing(true);
                    SyncScheduler.triggerManualSync(requireContext());
                }
            }

            @Override
            public void onError(Exception e) {
                if (binding == null) {
                    return;
                }
                Toast.makeText(requireContext(), getString(R.string.opml_import_failed, e.getMessage()),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void observeViewModel() {
        viewModel.getArticleUiStates().observe(getViewLifecycleOwner(), items -> {
            adapter.submitList(items);
            updateEmptyState(items);
            syncMarkAllReadFab();
        });
    }

    private void updateEmptyState(List<ArticleUiState> items) {
        if (!items.isEmpty()) {
            binding.emptyState.getRoot().setVisibility(View.GONE);
            return;
        }
        binding.emptyState.getRoot().setVisibility(View.VISIBLE);

        boolean feedScope = SCOPE_FEED.equals(scope);
        boolean noFeeds = !feedScope && viewModel.isFeedsLoaded() && !viewModel.hasFeeds();
        binding.emptyState.buttonEmptyAddFeed.setVisibility(noFeeds ? View.VISIBLE : View.GONE);
        binding.emptyState.buttonEmptyImport.setVisibility(noFeeds ? View.VISIBLE : View.GONE);
        if (noFeeds) {
            binding.emptyState.textEmptyKaomoji.setText(R.string.empty_state_no_feeds_kaomoji);
            binding.emptyState.textEmptyCaption.setText(R.string.empty_state_no_feeds_caption);
            return;
        }

        String query = viewModel.getSearchQuery();
        int kaomojiRes;
        int captionRes;
        if (query != null && !query.trim().isEmpty()) {
            kaomojiRes = R.string.empty_state_no_results_kaomoji;
            captionRes = R.string.empty_state_no_results;
        } else if (!viewModel.isShowRead() && viewModel.isShowUnread()) {
            kaomojiRes = R.string.empty_state_all_caught_up_kaomoji;
            captionRes = R.string.empty_state_all_caught_up;
        } else if (feedScope) {
            kaomojiRes = R.string.empty_state_no_articles_for_feed_kaomoji;
            captionRes = R.string.empty_state_no_articles_for_feed;
        } else {
            kaomojiRes = R.string.empty_state_no_articles_kaomoji;
            captionRes = R.string.empty_state_no_articles;
        }
        binding.emptyState.textEmptyKaomoji.setText(kaomojiRes);
        binding.emptyState.textEmptyCaption.setText(captionRes);
    }

    private void addMenu() {
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.menu_articles, menu);
                searchView = (SearchView) menu.findItem(R.id.action_search).getActionView();
                if (searchView == null) {
                    return;
                }
                updateSearchHint();
                searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                    @Override
                    public boolean onQueryTextSubmit(String query) {
                        cancelPendingSearch();
                        viewModel.setSearchQuery(query);
                        return true;
                    }

                    @Override
                    public boolean onQueryTextChange(String newText) {
                        scheduleSearch(newText);
                        return true;
                    }
                });
            }

            @Override
            public void onPrepareMenu(@NonNull Menu menu) {
                menu.findItem(R.id.filter_show_read).setChecked(viewModel.isShowRead());
                menu.findItem(R.id.filter_show_unread).setChecked(viewModel.isShowUnread());
                menu.findItem(sortItemId(viewModel.getSortOrder())).setChecked(true);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.filter_show_read || id == R.id.filter_show_unread) {
                    return handleReadStateFilterClick(item);
                }
                ArticleDao.SortOrder order = sortOrderFor(id);
                if (order != null) {
                    item.setChecked(true);
                    viewModel.setSortOrder(order);
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }

    private static int sortItemId(ArticleDao.SortOrder order) {
        switch (order) {
            case OLDEST:
                return R.id.sort_oldest;
            case UNREAD_FIRST:
                return R.id.sort_unread_first;
            case BY_FEED:
                return R.id.sort_by_feed;
            case NEWEST:
            default:
                return R.id.sort_newest;
        }
    }

    @Nullable
    private static ArticleDao.SortOrder sortOrderFor(int itemId) {
        if (itemId == R.id.sort_newest) {
            return ArticleDao.SortOrder.NEWEST;
        } else if (itemId == R.id.sort_oldest) {
            return ArticleDao.SortOrder.OLDEST;
        } else if (itemId == R.id.sort_unread_first) {
            return ArticleDao.SortOrder.UNREAD_FIRST;
        } else if (itemId == R.id.sort_by_feed) {
            return ArticleDao.SortOrder.BY_FEED;
        }
        return null;
    }

    /** Toggles one read-state filter item, keeping at least one of the two checked. */
    private boolean handleReadStateFilterClick(MenuItem item) {
        boolean newChecked = !item.isChecked();
        boolean otherChecked = item.getItemId() == R.id.filter_show_unread
                ? viewModel.isShowRead() : viewModel.isShowUnread();
        if (!newChecked && !otherChecked) {
            return true;
        }

        item.setChecked(newChecked);
        boolean showRead = item.getItemId() == R.id.filter_show_read ? newChecked : viewModel.isShowRead();
        boolean showUnread = item.getItemId() == R.id.filter_show_unread ? newChecked : viewModel.isShowUnread();
        viewModel.setReadStateFilter(showRead, showUnread);
        return true;
    }

    private void updateSearchHint() {
        if (searchView != null) {
            searchView.setQueryHint(getString(R.string.hint_search_in, requireActivity().getTitle()));
        }
    }

    private void scheduleSearch(String query) {
        cancelPendingSearch();
        pendingSearch = () -> viewModel.setSearchQuery(query);
        searchHandler.postDelayed(pendingSearch, SEARCH_DEBOUNCE_MS);
    }

    private void cancelPendingSearch() {
        if (pendingSearch != null) {
            searchHandler.removeCallbacks(pendingSearch);
            pendingSearch = null;
        }
    }

    /** A Snackbar that sits above the topmost visible button instead of underneath the stack. */
    private Snackbar snackbar(CharSequence text, int duration) {
        View anchor = binding.fabMarkAllRead.getVisibility() == View.VISIBLE ? binding.fabMarkAllRead : addButtonOrStack();
        return Snackbar.make(binding.getRoot(), text, duration).setAnchorView(anchor);
    }

    /**
     * The anchor for a Snackbar that appears while mark-all-read is on its way out: the add button,
     * so the Snackbar doesn't stay high above where the stack ends up. A single feed has no add
     * button, so fall back to the whole stack.
     */
    private View addButtonOrStack() {
        return binding.fabAdd.getVisibility() == View.VISIBLE ? binding.fabAdd : binding.fabMenuContainer;
    }

    private void showMarkedReadSnackbar(List<Long> markedIds) {
        if (markedIds.isEmpty()) {
            return;
        }
        // Marking everything read hides the mark-all-read button, so anchor to what stays.
        Snackbar.make(binding.getRoot(),
                        getResources().getQuantityString(R.plurals.snackbar_marked_read, markedIds.size(), markedIds.size()),
                        Snackbar.LENGTH_LONG)
                .setAnchorView(addButtonOrStack())
                .setAction(R.string.action_undo, v -> viewModel.markUnread(markedIds))
                .show();
    }

    @Override
    public void onArticleClicked(ArticleUiState item) {
        viewModel.markRead(item.getArticle());

        if (item.getFeedOpenMode() == Feed.OPEN_MODE_BROWSER) {
            BrowserUtil.openUrl(requireContext(), item.getArticle().getLink());
        } else {
            Intent intent = ArticleDetailActivity.newIntent(requireContext(), adapter.getCurrentList(),
                    item.getArticle().getId());
            startActivity(intent);
        }
    }

    @Override
    public void onArticleLongClicked(ArticleUiState item) {
        ArticleActionsBottomSheet.show(requireActivity(), item.getArticle(), viewModel);
    }
}
