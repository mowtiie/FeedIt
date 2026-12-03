package com.mowtiie.feedit.ui.fragments;

import android.content.Intent;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.mowtiie.feedit.BuildConfig;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.FragmentSettingsBinding;
import com.mowtiie.feedit.model.Feed;
import com.mowtiie.feedit.ui.viewmodel.SettingsViewModel;
import com.mowtiie.feedit.util.BatteryOptimizationHelper;
import com.mowtiie.feedit.util.BrowserUtil;
import com.mowtiie.feedit.util.InsetsUtil;
import com.mowtiie.feedit.util.PrefsKeys;
import com.mowtiie.feedit.util.ReaderTextSizeDialog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private SettingsViewModel viewModel;
    private int easterEggCounter;

    private final ActivityResultLauncher<String[]> openOpmlLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) {
                    viewModel.importOpml(uri);
                }
            });

    private final ActivityResultLauncher<String> createOpmlLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/xml"), uri -> {
                if (uri != null) {
                    viewModel.exportOpml(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        InsetsUtil.applyBottomInsets(binding.scrollContent, 0);

        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);

        setupListeners();
        observeViewModel();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void setupListeners() {
        bindSwitchRow(binding.rowWifiOnly, binding.switchWifiOnly);
        bindSwitchRow(binding.rowNotifications, binding.switchNotifications);
        bindSwitchRow(binding.rowDynamicColors, binding.switchDynamicColors);
        // Only Android 12 and newer can take colors from the wallpaper.
        int dynamicVisibility = DynamicColors.isDynamicColorAvailable() ? View.VISIBLE : View.GONE;
        binding.rowDynamicColors.setVisibility(dynamicVisibility);
        binding.dividerDynamicColors.setVisibility(dynamicVisibility);
        binding.rowStartupPage.setOnClickListener(v -> showStartupPageDialog());
        // Shade alone doesn't say which button is selected, so it also gets a checkmark.
        binding.toggleDarkMode.addOnButtonCheckedListener((group, id, checked) -> showCheckmarks(group));
        binding.toggleContrast.addOnButtonCheckedListener((group, id, checked) -> showCheckmarks(group));
        binding.switchWifiOnly.setOnCheckedChangeListener((button, checked) -> viewModel.setWifiOnly(checked));
        binding.switchNotifications.setOnCheckedChangeListener(
                (button, checked) -> viewModel.setNotificationsEnabled(checked));

        binding.toggleDarkMode.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            String mode;
            if (checkedId == R.id.button_dark_light) {
                mode = "light";
            } else if (checkedId == R.id.button_dark_dark) {
                mode = "dark";
            } else {
                mode = "system";
            }
            viewModel.setDarkMode(mode);
        });

        binding.toggleContrast.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            String level;
            if (checkedId == R.id.button_contrast_medium) {
                level = PrefsKeys.CONTRAST_MEDIUM;
            } else if (checkedId == R.id.button_contrast_high) {
                level = PrefsKeys.CONTRAST_HIGH;
            } else {
                level = PrefsKeys.CONTRAST_STANDARD;
            }
            boolean changed = !level.equals(viewModel.getContrastLevel().getValue());
            viewModel.setContrastLevel(level);
            if (changed) {
                requireActivity().recreate();
            }
        });

        binding.switchDynamicColors.setOnCheckedChangeListener((button, checked) -> {
            boolean actuallyChanged = checked != Boolean.TRUE.equals(viewModel.getDynamicColorsEnabled().getValue());
            viewModel.setDynamicColorsEnabled(checked);
            if (actuallyChanged) {
                requireActivity().recreate();
            }
        });

        binding.rowArticleLayout.setOnClickListener(v -> showArticleLayoutDialog());
        binding.rowFeedNotifications.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.feedNotificationsFragment));
        binding.rowSyncFrequency.setOnClickListener(v -> showSyncFrequencyDialog());
        binding.rowRetention.setOnClickListener(v -> showRetentionDialog());
        binding.rowDefaultOpenMode.setOnClickListener(v -> showDefaultOpenModeDialog());
        binding.rowApplyOpenMode.setOnClickListener(v -> showApplyOpenModeDialog());
        binding.rowReaderTextSize.setOnClickListener(v -> ReaderTextSizeDialog.show(requireContext(),
                viewModel.getReaderTextSize().getValue(), viewModel::setReaderTextSize));
        binding.rowBatteryOptimization.setOnClickListener(v -> handleBatteryOptimizationClick());

        binding.buttonImportOpml.setOnClickListener(v -> openOpmlLauncher.launch(new String[]{"*/*"}));
        binding.buttonExportOpml.setOnClickListener(v -> createOpmlLauncher.launch("feedit-subscriptions.opml"));

        binding.textVersionValue.setText(BuildConfig.VERSION_NAME);
        binding.rowVersion.setOnClickListener(v -> onVersionClicked());
        binding.rowLicense.setOnClickListener(v -> showLicenseDialog());
        binding.rowSourceCode.setOnClickListener(v -> BrowserUtil.openUrl(requireContext(), getString(R.string.url_source_code)));
        binding.rowSupport.setOnClickListener(v -> BrowserUtil.openUrl(requireContext(), getString(R.string.url_support)));
        binding.rowAuthor.setOnClickListener(v -> BrowserUtil.openUrl(requireContext(), getString(R.string.url_author)));
    }

    /** The whole row toggles its switch, and screen readers see the row as that switch. */
    private void bindSwitchRow(View row, MaterialSwitch toggle) {
        row.setOnClickListener(v -> toggle.toggle());
        ViewCompat.setAccessibilityDelegate(row, new AccessibilityDelegateCompat() {
            @Override
            public void onInitializeAccessibilityNodeInfo(@NonNull View host, @NonNull AccessibilityNodeInfoCompat info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Switch.class.getName());
                info.setCheckable(true);
                info.setChecked(toggle.isChecked());
            }
        });
    }

    private static void showCheckmarks(MaterialButtonToggleGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            MaterialButton button = (MaterialButton) group.getChildAt(i);
            if (button.isChecked()) {
                button.setIconResource(R.drawable.ic_check);
            } else {
                button.setIcon(null);
            }
        }
    }

    private String startupPageName(String page) {
        return getString(PrefsKeys.STARTUP_PAGE_STARRED.equals(page) ? R.string.nav_starred : R.string.nav_all);
    }

    private void showStartupPageDialog() {
        String[] values = {PrefsKeys.STARTUP_PAGE_ALL, PrefsKeys.STARTUP_PAGE_STARRED};
        String[] labels = {getString(R.string.nav_all), getString(R.string.nav_starred)};
        int checked = PrefsKeys.STARTUP_PAGE_STARRED.equals(viewModel.getStartupPage().getValue()) ? 1 : 0;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.label_startup_page)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    viewModel.setStartupPage(values[which]);
                    dialog.dismiss();
                })
                .show();
    }

    private void onVersionClicked() {
        easterEggCounter++;
        if (easterEggCounter == 7) {
            Toast.makeText(requireContext(), R.string.app_easter_egg, Toast.LENGTH_SHORT).show();
        }
    }

    private void showLicenseDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.preferences_app_license)
                .setMessage(readLicenseFromAssets())
                .setPositiveButton(R.string.button_close, null)
                .show();
    }

    private String readLicenseFromAssets() {
        StringBuilder stringBuilder = new StringBuilder();
        AssetManager assetManager = requireContext().getAssets();

        try (InputStream inputStream = assetManager.open("license.txt");
             BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                stringBuilder.append(line).append("\n");
            }
        } catch (IOException e) {
            Toast.makeText(requireContext(), e.getMessage(), Toast.LENGTH_SHORT).show();
        }
        return stringBuilder.toString();
    }

    private void handleBatteryOptimizationClick() {
        Intent intent = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(requireContext())
                ? BatteryOptimizationHelper.buildAppSettingsIntent(requireContext())
                : BatteryOptimizationHelper.buildRequestExemptionIntent(requireContext());
        startActivity(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateBatteryOptimizationRow();
    }

    private void updateBatteryOptimizationRow() {
        boolean unrestricted = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(requireContext());
        TextView value = binding.textBatteryOptimizationValue;
        value.setText(unrestricted
                ? R.string.battery_optimization_unrestricted
                : R.string.battery_optimization_restricted);
        // Restricted can quietly stop syncing, so it is marked as a warning.
        int color = MaterialColors.getColor(value, unrestricted
                ? com.google.android.material.R.attr.colorOnSurfaceVariant
                : androidx.appcompat.R.attr.colorError);
        value.setTextColor(color);
        value.setCompoundDrawablesRelativeWithIntrinsicBounds(unrestricted ? 0 : R.drawable.ic_error, 0, 0, 0);
        TextViewCompat.setCompoundDrawableTintList(value, ColorStateList.valueOf(color));
    }

    private void observeViewModel() {
        viewModel.getWifiOnly().observe(getViewLifecycleOwner(), checked -> binding.switchWifiOnly.setChecked(checked));
        viewModel.getNotificationsEnabled().observe(getViewLifecycleOwner(), checked -> binding.switchNotifications.setChecked(checked));

        viewModel.getDarkMode().observe(getViewLifecycleOwner(), mode -> {
            int id;
            if ("light".equals(mode)) {
                id = R.id.button_dark_light;
            } else if ("dark".equals(mode)) {
                id = R.id.button_dark_dark;
            } else {
                id = R.id.button_dark_system;
            }
            binding.toggleDarkMode.check(id);
        });

        viewModel.getStartupPage().observe(getViewLifecycleOwner(), page ->
                binding.textStartupPageValue.setText(startupPageName(page)));

        viewModel.getContrastLevel().observe(getViewLifecycleOwner(), level -> {
            int id;
            if (PrefsKeys.CONTRAST_MEDIUM.equals(level)) {
                id = R.id.button_contrast_medium;
            } else if (PrefsKeys.CONTRAST_HIGH.equals(level)) {
                id = R.id.button_contrast_high;
            } else {
                id = R.id.button_contrast_standard;
            }
            binding.toggleContrast.check(id);
        });

        viewModel.getDynamicColorsEnabled().observe(getViewLifecycleOwner(), enabled -> binding.switchDynamicColors.setChecked(enabled));

        viewModel.getArticleLayoutStyle().observe(getViewLifecycleOwner(), style ->
                binding.textArticleLayoutValue.setText(articleLayoutDisplayName(style)));

        viewModel.getSyncIntervalMinutes().observe(getViewLifecycleOwner(), minutes ->
                binding.textSyncFrequencyValue.setText(syncFrequencyDisplayName(minutes)));

        viewModel.getDefaultOpenMode().observe(getViewLifecycleOwner(), mode ->
                binding.textDefaultOpenModeValue.setText(mode == Feed.OPEN_MODE_BROWSER
                        ? R.string.option_open_browser
                        : R.string.option_open_in_app));
        viewModel.getReaderTextSize().observe(getViewLifecycleOwner(), size ->
                binding.textReaderTextSizeValue.setText(ReaderTextSizeDialog.labelFor(requireContext(), size)));
        viewModel.getRetentionDays().observe(getViewLifecycleOwner(), days ->
                binding.textRetentionValue.setText(retentionDisplayName(days)));

        viewModel.getOpmlBusy().observe(getViewLifecycleOwner(), busy -> {
            binding.progressOpml.setVisibility(busy ? View.VISIBLE : View.GONE);
            binding.buttonImportOpml.setEnabled(!busy);
            binding.buttonExportOpml.setEnabled(!busy);
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showArticleLayoutDialog() {
        String[] values = {
                PrefsKeys.LAYOUT_LIST,
                PrefsKeys.LAYOUT_COMPACT,
                PrefsKeys.LAYOUT_CARD,
                PrefsKeys.LAYOUT_MAGAZINE
        };
        String[] labels = {
                getString(R.string.option_layout_list), getString(R.string.option_layout_compact),
                getString(R.string.option_layout_card), getString(R.string.option_layout_magazine)
        };

        String current = viewModel.getArticleLayoutStyle().getValue();
        int checkedIndex = 2;
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                checkedIndex = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_article_layout_title)
                .setSingleChoiceItems(labels, checkedIndex, (dialog, which) -> {
                    viewModel.setArticleLayoutStyle(values[which]);
                    dialog.dismiss();
                })
                .show();
    }

    private String articleLayoutDisplayName(String style) {
        if (PrefsKeys.LAYOUT_LIST.equals(style)) {
            return getString(R.string.option_layout_list);
        } else if (PrefsKeys.LAYOUT_COMPACT.equals(style)) {
            return getString(R.string.option_layout_compact);
        } else if (PrefsKeys.LAYOUT_MAGAZINE.equals(style)) {
            return getString(R.string.option_layout_magazine);
        } else {
            return getString(R.string.option_layout_card);
        }
    }

    private void showDefaultOpenModeDialog() {
        String[] labels = {getString(R.string.option_open_in_app), getString(R.string.option_open_browser)};
        Integer current = viewModel.getDefaultOpenMode().getValue();
        int checked = current != null && current == Feed.OPEN_MODE_BROWSER ? 1 : 0;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_default_open_mode_title)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    viewModel.setDefaultOpenMode(which == 1 ? Feed.OPEN_MODE_BROWSER : Feed.OPEN_MODE_IN_APP);
                    dialog.dismiss();
                })
                .show();
    }

    private void showApplyOpenModeDialog() {
        Integer mode = viewModel.getDefaultOpenMode().getValue();
        boolean browser = mode != null && mode == Feed.OPEN_MODE_BROWSER;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_apply_open_mode_title)
                .setMessage(browser
                        ? R.string.dialog_apply_open_mode_browser
                        : R.string.dialog_apply_open_mode_in_app)
                .setPositiveButton(R.string.action_apply, (dialog, which) -> viewModel.applyDefaultOpenModeToAllFeeds())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private static final long[] RETENTION_DAYS_OPTIONS = {30L, 90L, 180L, 365L, 0L};

    private String[] retentionLabels() {
        return new String[]{
                getString(R.string.option_retention_30), getString(R.string.option_retention_90),
                getString(R.string.option_retention_180), getString(R.string.option_retention_365),
                getString(R.string.option_retention_forever)
        };
    }

    private String retentionDisplayName(Long days) {
        long value = days != null ? days : 90L;
        String[] labels = retentionLabels();
        for (int i = 0; i < RETENTION_DAYS_OPTIONS.length; i++) {
            if (RETENTION_DAYS_OPTIONS[i] == value) {
                return labels[i];
            }
        }
        return getString(R.string.option_retention_90);
    }

    private void showRetentionDialog() {
        Long current = viewModel.getRetentionDays().getValue();
        int checkedIndex = 1;
        for (int i = 0; i < RETENTION_DAYS_OPTIONS.length; i++) {
            if (current != null && RETENTION_DAYS_OPTIONS[i] == current) {
                checkedIndex = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_retention_title)
                .setSingleChoiceItems(retentionLabels(), checkedIndex, (dialog, which) -> {
                    viewModel.setRetentionDays(RETENTION_DAYS_OPTIONS[which]);
                    dialog.dismiss();
                })
                .show();
    }

    private void showSyncFrequencyDialog() {
        long[] values = {15L, 30L, 60L, 120L, 240L, 360L, 720L};
        String[] labels = {
                getString(R.string.option_sync_15min), getString(R.string.option_sync_30min),
                getString(R.string.option_sync_1hour), getString(R.string.option_sync_2hours),
                getString(R.string.option_sync_4hours), getString(R.string.option_sync_6hours),
                getString(R.string.option_sync_12hours)
        };

        Long current = viewModel.getSyncIntervalMinutes().getValue();
        int checkedIndex = 2;
        if (current != null) {
            for (int i = 0; i < values.length; i++) {
                if (values[i] == current) {
                    checkedIndex = i;
                    break;
                }
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_sync_frequency_title)
                .setSingleChoiceItems(labels, checkedIndex, (dialog, which) -> {
                    viewModel.setSyncIntervalMinutes(values[which]);
                    dialog.dismiss();
                })
                .show();
    }

    private String syncFrequencyDisplayName(Long minutes) {
        if (minutes == null) {
            return getString(R.string.option_sync_1hour);
        }
        if (minutes == 15L) {
            return getString(R.string.option_sync_15min);
        } else if (minutes == 30L) {
            return getString(R.string.option_sync_30min);
        } else if (minutes == 120L) {
            return getString(R.string.option_sync_2hours);
        } else if (minutes == 240L) {
            return getString(R.string.option_sync_4hours);
        } else if (minutes == 360L) {
            return getString(R.string.option_sync_6hours);
        } else if (minutes == 720L) {
            return getString(R.string.option_sync_12hours);
        } else {
            return getString(R.string.option_sync_1hour);
        }
    }
}
