package com.mowtiie.feedit.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.DialogTagEditorBinding;
import com.mowtiie.feedit.databinding.FragmentAddEditFeedBinding;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.model.Tag;
import com.mowtiie.feedit.ui.viewmodel.FeedEditViewModel;
import com.mowtiie.feedit.util.InsetsUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AddEditFeedFragment extends Fragment {

    public static final String ARG_FEED_ID = "feedId";

    private FragmentAddEditFeedBinding binding;
    private FeedEditViewModel viewModel;

    private List<Tag> latestTags = new ArrayList<>();
    private Set<Long> latestSelectedIds = new HashSet<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAddEditFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        InsetsUtil.applyBottomInsets(binding.scrollContent, 0);

        viewModel = new ViewModelProvider(this).get(FeedEditViewModel.class);

        long feedId = getArguments() != null ? getArguments().getLong(ARG_FEED_ID, 0L) : 0L;
        if (feedId != 0L) {
            viewModel.setEditingFeedId(feedId);
            requireActivity().setTitle(R.string.title_edit_feed);
        } else {
            requireActivity().setTitle(R.string.title_add_feed);
        }

        binding.toggleOpenMode.check(viewModel.getInitialOpenMode() == Feed.OPEN_MODE_BROWSER
                ? R.id.button_open_browser
                : R.id.button_open_in_app);
        setupListeners();
        observeViewModel();
        addMenu();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void setupListeners() {
        binding.switchNotify.setOnCheckedChangeListener((buttonView, isChecked) ->
                viewModel.setNotifyNew(isChecked));

        binding.toggleOpenMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            int mode = checkedId == R.id.button_open_browser ? Feed.OPEN_MODE_BROWSER : Feed.OPEN_MODE_IN_APP;
            viewModel.setOpenMode(mode);
        });
    }

    private void observeViewModel() {
        viewModel.getAllTags().observe(getViewLifecycleOwner(), tags -> {
            latestTags = tags;
            renderTagChips();
        });
        viewModel.getSelectedTagIds().observe(getViewLifecycleOwner(), ids -> {
            latestSelectedIds = ids;
            renderTagChips();
        });
        viewModel.getFormState().observe(getViewLifecycleOwner(), this::prefillForm);
        viewModel.isLoading().observe(getViewLifecycleOwner(), this::setLoading);
        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), status -> {
            if (status != null) {
                binding.textSavingStatus.setText(status);
            }
        });
        binding.buttonCancelSaving.setOnClickListener(v -> viewModel.cancelSave());
        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
        viewModel.getSaved().observe(getViewLifecycleOwner(), saved -> {
            if (saved) {
                NavHostFragment.findNavController(this).popBackStack();
            }
        });
    }

    private void prefillForm(Feed feed) {
        if (feed == null) {
            return;
        }
        binding.editFeedUrl.setText(feed.getUrl());
        binding.editFeedTitle.setText(feed.getTitle());
        binding.switchNotify.setChecked(feed.isNotifyNew());
        binding.toggleOpenMode.check(feed.getOpenMode() == Feed.OPEN_MODE_BROWSER
                ? R.id.button_open_browser : R.id.button_open_in_app);
    }

    private void setLoading(boolean loading) {
        binding.progressSaving.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.textSavingStatus.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonCancelSaving.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.editFeedUrl.setEnabled(!loading);
        binding.editFeedTitle.setEnabled(!loading);
    }

    private void renderTagChips() {
        binding.chipGroupTags.removeAllViews();

        for (Tag tag : latestTags) {
            Chip chip = new Chip(requireContext());
            chip.setText(tag.getName());
            chip.setCheckable(true);
            chip.setChecked(latestSelectedIds.contains(tag.getId()));
            chip.setOnClickListener(v -> viewModel.toggleTag(tag.getId()));
            binding.chipGroupTags.addView(chip);
        }

        Chip addChip = new Chip(requireContext());
        addChip.setText(R.string.action_add_tag);
        addChip.setCheckable(false);
        addChip.setOnClickListener(v -> showCreateTagDialog());
        binding.chipGroupTags.addView(addChip);
    }

    private void showCreateTagDialog() {
        DialogTagEditorBinding dialogBinding = DialogTagEditorBinding.inflate(getLayoutInflater());

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_create_tag_title)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.action_create, (dialog, which) -> {
                    String name = dialogBinding.editTagName.getText() != null
                            ? dialogBinding.editTagName.getText().toString().trim() : "";
                    if (!name.isEmpty()) {
                        viewModel.createAndSelectTag(name);
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void addMenu() {
        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.menu_add_edit_feed, menu);
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                if (item.getItemId() != R.id.action_save) {
                    return false;
                }
                String url = binding.editFeedUrl.getText() != null ? binding.editFeedUrl.getText().toString() : "";
                String title = binding.editFeedTitle.getText() != null ? binding.editFeedTitle.getText().toString() : "";
                viewModel.save(url, title);
                return true;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);
    }
}
