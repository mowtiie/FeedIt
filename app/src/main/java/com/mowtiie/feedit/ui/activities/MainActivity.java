package com.mowtiie.feedit.ui.activities;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavGraph;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.crash.CrashReporter;
import com.mowtiie.feedit.databinding.ActivityMainBinding;
import com.mowtiie.feedit.model.FeedTags;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.ui.fragments.ArticlesFragment;
import com.mowtiie.feedit.ui.viewmodel.DrawerViewModel;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The only screen host: the app bar, the navigation drawer and the Navigation component's
 * fragment container. Everything the user sees (articles, feeds, tags, settings, the add/edit
 * form) is a Fragment in {@code nav_graph}. Only the article reader and the notification
 * trampoline are separate Activities.
 */
public class MainActivity extends FeedItActivity {

    public static final String EXTRA_OPEN_FEED_ID = "extra_open_feed_id";

    private ActivityMainBinding binding;
    private DrawerViewModel viewModel;
    private NavController navController;
    private AppBarConfiguration appBarConfiguration;

    private List<FeedTags> drawerFeeds = Collections.emptyList();
    private List<Tag> drawerTags = Collections.emptyList();
    private Map<Long, Integer> unreadCounts = new HashMap<>();
    private int starredCount;

    private boolean crashDialogShown;

    private final ActivityResultLauncher<String> requestNotificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // No-op either way: if denied, sync still runs, notifications just won't show.
            });

    private final ActivityResultLauncher<Intent> saveCrashLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) return;
                Uri uri = result.getData().getData();
                if (uri == null) return;

                if (CrashReporter.writeReportToUri(this, uri)) {
                    Toast.makeText(this, R.string.toast_crash_save_success, Toast.LENGTH_SHORT).show();
                    CrashReporter.deleteReport(this);
                } else {
                    Toast.makeText(this, R.string.toast_crash_save_failure, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        padDrawerHeaderForStatusBar();

        viewModel = new ViewModelProvider(this).get(DrawerViewModel.class);

        setSupportActionBar(binding.toolbar);
        setupNavigation();
        setupDrawer();
        setupBackNavigation();
        observeViewModel();

        if (savedInstanceState == null) {
            handleOpenFeedIntent(getIntent());
        }

        if (!crashDialogShown) {
            crashDialogShown = true;
            CrashReporter.showDialogIfPending(this, saveCrashLauncher);
        }
    }

    /** NavigationView leaves the status bar to its header. Top only: the bottom inset is the menu's. */
    private void padDrawerHeaderForStatusBar() {
        View header = binding.navView.getHeaderView(0);
        int paddingTop = header.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(header, (view, insets) -> {
            int statusBar = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars() | WindowInsetsCompat.Type.displayCutout()).top;
            view.setPadding(view.getPaddingLeft(), paddingTop + statusBar,
                    view.getPaddingRight(), view.getPaddingBottom());
            return insets;
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpenFeedIntent(intent);
    }

    private void setupNavigation() {
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.nav_host_fragment);
        navController = host.getNavController();

        NavGraph graph = navController.getNavInflater().inflate(R.navigation.nav_graph);
        graph.setStartDestination(viewModel.isStartupPageStarred()
                ? R.id.starredArticlesFragment : R.id.allArticlesFragment);
        navController.setGraph(graph, null);

        appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.allArticlesFragment, R.id.starredArticlesFragment,
                R.id.feedsFragment, R.id.tagsFragment, R.id.settingsFragment)
                .setOpenableLayout(binding.drawerLayout)
                .build();
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> onDestinationChanged(destination));
    }

    @Override
    public boolean onSupportNavigateUp() {
        return NavigationUI.navigateUp(navController, appBarConfiguration) || super.onSupportNavigateUp();
    }

    /** Keeps the drawer's highlight in step with the screen, and only lets it open on top-level screens. */
    private void onDestinationChanged(NavDestination destination) {
        boolean topLevel = appBarConfiguration.getTopLevelDestinations().contains(destination.getId());
        binding.drawerLayout.setDrawerLockMode(topLevel
                ? DrawerLayout.LOCK_MODE_UNLOCKED : DrawerLayout.LOCK_MODE_LOCKED_CLOSED);

        int navId = navItemFor(destination.getId());
        if (navId != 0) {
            binding.navView.setCheckedItem(navId);
        } else {
            uncheckDrawerItems();
        }
    }

    private static int navItemFor(int destinationId) {
        if (destinationId == R.id.allArticlesFragment) {
            return R.id.nav_all;
        } else if (destinationId == R.id.starredArticlesFragment) {
            return R.id.nav_starred;
        } else if (destinationId == R.id.feedsFragment) {
            return R.id.nav_manage_feeds;
        } else if (destinationId == R.id.tagsFragment) {
            return R.id.nav_manage_tags;
        } else if (destinationId == R.id.settingsFragment) {
            return R.id.nav_settings;
        }
        return 0;
    }

    private static int destinationFor(int navItemId) {
        if (navItemId == R.id.nav_all) {
            return R.id.allArticlesFragment;
        } else if (navItemId == R.id.nav_starred) {
            return R.id.starredArticlesFragment;
        } else if (navItemId == R.id.nav_manage_feeds) {
            return R.id.feedsFragment;
        } else if (navItemId == R.id.nav_manage_tags) {
            return R.id.tagsFragment;
        } else if (navItemId == R.id.nav_settings) {
            return R.id.settingsFragment;
        }
        return 0;
    }

    private void setupDrawer() {
        binding.navView.setNavigationItemSelectedListener(this::onDrawerItemSelected);
    }

    private boolean onDrawerItemSelected(MenuItem item) {
        int destinationId = destinationFor(item.getItemId());
        if (destinationId != 0) {
            navigateTopLevel(destinationId);
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return destinationId != 0;
    }

    /** Switches between drawer destinations without stacking them: back returns to the start screen. */
    private void navigateTopLevel(int destinationId) {
        NavDestination current = navController.getCurrentDestination();
        if (current != null && current.getId() == destinationId) {
            return;
        }
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(navController.getGraph().getStartDestinationId(), false)
                .build();
        navController.navigate(destinationId, null, options);
    }

    private void handleOpenFeedIntent(Intent intent) {
        long feedId = intent.getLongExtra(EXTRA_OPEN_FEED_ID, -1L);
        if (feedId == -1L) {
            return;
        }
        intent.removeExtra(EXTRA_OPEN_FEED_ID);
        Bundle args = new Bundle();
        args.putLong(ArticlesFragment.ARG_FEED_ID, feedId);
        navController.navigate(R.id.feedArticlesFragment, args);
    }

    private void setupBackNavigation() {
        OnBackPressedCallback closeDrawerOnBack = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                binding.drawerLayout.closeDrawer(GravityCompat.START);
            }
        };
        // Added after the NavHostFragment's own callback, so it wins while the drawer is open.
        getOnBackPressedDispatcher().addCallback(this, closeDrawerOnBack);
        binding.drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                closeDrawerOnBack.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                closeDrawerOnBack.setEnabled(false);
            }
        });
    }

    private void observeViewModel() {
        viewModel.getFeeds().observe(this, feeds -> {
            drawerFeeds = feeds;
            rebuildDrawerBadges();
            if (!feeds.isEmpty()) {
                maybePromptForNotifications();
            }
        });
        viewModel.getTags().observe(this, tags -> {
            drawerTags = tags;
            rebuildDrawerBadges();
        });
        viewModel.getUnreadCounts().observe(this, counts -> {
            unreadCounts = counts;
            rebuildDrawerBadges();
        });
        viewModel.getStarredCount().observe(this, count -> {
            starredCount = count != null ? count : 0;
            rebuildDrawerBadges();
        });
    }

    private void maybePromptForNotifications() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (!viewModel.consumeNotificationPrompt()) {
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_notification_title)
                .setMessage(R.string.dialog_notification_message)
                .setPositiveButton(R.string.action_allow, (dialog, which) ->
                        requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS))
                .setNegativeButton(R.string.action_not_now, null)
                .show();
    }

    private void rebuildDrawerBadges() {
        Menu menu = binding.navView.getMenu();
        int totalUnread = 0;
        for (int count : unreadCounts.values()) {
            totalUnread += count;
        }
        setBadge(menu.findItem(R.id.nav_all), totalUnread);
        setBadge(menu.findItem(R.id.nav_starred), starredCount);
        setBadge(menu.findItem(R.id.nav_manage_feeds), drawerFeeds.size());
        setBadge(menu.findItem(R.id.nav_manage_tags), drawerTags.size());
    }

    private void uncheckDrawerItems() {
        Menu menu = binding.navView.getMenu();
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            item.setChecked(false);
            if (item.hasSubMenu()) {
                for (int j = 0; j < item.getSubMenu().size(); j++) {
                    item.getSubMenu().getItem(j).setChecked(false);
                }
            }
        }
    }

    private void setBadge(MenuItem item, int count) {
        if (item == null) {
            return;
        }
        if (count <= 0) {
            item.setActionView(null);
            return;
        }
        if (item.getActionView() == null) {
            TextView badge = (TextView) getLayoutInflater().inflate(R.layout.view_nav_badge, binding.navView, false);
            badge.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            item.setActionView(badge);
        }
        ((TextView) item.getActionView()).setText(String.valueOf(count));
    }
}
