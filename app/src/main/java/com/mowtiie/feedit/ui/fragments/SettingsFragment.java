package com.mowtiie.feedit.ui.fragments;

import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Switch;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.listitem.ListItemLayout;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.mowtiie.feedit.BuildConfig;
import com.mowtiie.feedit.R;
import com.mowtiie.feedit.databinding.DialogOpenModeBinding;
import com.mowtiie.feedit.databinding.FragmentSettingsBinding;
import com.mowtiie.feedit.databinding.ItemSettingBinding;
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
import java.util.ArrayList;
import java.util.List;

public class SettingsFragment extends Fragment {

    private static final float DISABLED_ALPHA = 0.38f;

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

        setupRows();
        setupListeners();
        observeViewModel();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void setupRows() {
        bindRow(binding.rowContrast, R.string.label_contrast);
        bindRow(binding.rowDynamicColors, R.string.label_dynamic_colors_title);
        setSupporting(binding.rowDynamicColors, getString(R.string.label_dynamic_colors_subtitle));
        bindSwitchRow(binding.rowDynamicColors);
        // Only Android 12 and newer can take colors from the wallpaper.
        binding.rowDynamicColors.getRoot().setVisibility(
                DynamicColors.isDynamicColorAvailable() ? View.VISIBLE : View.GONE);

        bindRow(binding.rowStartupPage, R.string.label_startup_page);
        bindRow(binding.rowArticleLayout, R.string.label_article_layout_title);
        bindRow(binding.rowReaderTextSize, R.string.label_reader_text_size_title);
        bindRow(binding.rowDefaultOpenMode, R.string.label_default_open_mode_title);
        bindRow(binding.rowRetention, R.string.label_retention_title);

        bindRow(binding.rowBatteryOptimization, R.string.label_battery_optimization_title);
        showBatteryWarning();
        bindRow(binding.rowSyncFrequency, R.string.label_sync_frequency_title);
        bindRow(binding.rowWifiOnly, R.string.label_sync_wifi_only_title);
        setSupporting(binding.rowWifiOnly, getString(R.string.label_sync_wifi_only_subtitle));
        bindSwitchRow(binding.rowWifiOnly);
        bindRow(binding.rowNotifications, R.string.label_notifications_master_title);
        setSupporting(binding.rowNotifications, getString(R.string.label_notifications_master_subtitle));
        bindSwitchRow(binding.rowNotifications);
        bindRow(binding.rowFeedNotifications, R.string.label_feed_notifications_title);
        setIcon(binding.rowFeedNotifications, R.drawable.ic_chevron_forward);

        bindRow(binding.rowImportOpml, R.string.action_import_opml);
        bindRow(binding.rowExportOpml, R.string.action_export_opml);

        bindRow(binding.rowVersion, R.string.preferences_app_version);
        setSupporting(binding.rowVersion, BuildConfig.VERSION_NAME);
        bindRow(binding.rowLicense, R.string.preferences_app_license);
        setSupporting(binding.rowLicense, getString(R.string.app_license));
        bindRow(binding.rowSourceCode, R.string.preference_app_source_code);
        setIcon(binding.rowSourceCode, R.drawable.ic_open_in_new);
        bindRow(binding.rowSupport, R.string.preference_support);
        setIcon(binding.rowSupport, R.drawable.ic_open_in_new);
        bindRow(binding.rowAuthor, R.string.preference_app_author);
        setSupporting(binding.rowAuthor, getString(R.string.app_author));
        setIcon(binding.rowAuthor, R.drawable.ic_open_in_new);

        updateSegments();
    }

    private static void bindRow(ItemSettingBinding row, @StringRes int title) {
        row.textSettingTitle.setText(title);
    }

    private static void setSupporting(ItemSettingBinding row, CharSequence text) {
        row.textSettingSupporting.setText(text);
        row.textSettingSupporting.setVisibility(View.VISIBLE);
    }

    private static void setIcon(ItemSettingBinding row, @DrawableRes int icon) {
        row.iconSetting.setImageResource(icon);
        row.iconSetting.setVisibility(View.VISIBLE);
    }

    private static void onClick(ItemSettingBinding row, Runnable action) {
        row.cardSetting.setOnClickListener(v -> action.run());
    }

    /** Rounds the outer corners of each group, counting only the rows that are shown. */
    private void updateSegments() {
        ViewGroup[] groups = {binding.groupAppearance, binding.groupArticles, binding.groupSync,
                binding.groupFeedList, binding.groupAbout};
        for (ViewGroup group : groups) {
            List<ListItemLayout> rows = new ArrayList<>();
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child instanceof ListItemLayout && child.getVisibility() == View.VISIBLE) {
                    rows.add((ListItemLayout) child);
                }
            }
            for (int i = 0; i < rows.size(); i++) {
                rows.get(i).updateAppearance(i, rows.size());
            }
        }
    }

    private void setupListeners() {
        onClick(binding.rowContrast, this::showContrastDialog);
        onClick(binding.rowStartupPage, this::showStartupPageDialog);
        // Shade alone doesn't say which button is selected, so it also gets a checkmark.
        binding.toggleDarkMode.addOnButtonCheckedListener((group, id, checked) -> showCheckmarks(group));
        binding.rowWifiOnly.switchSetting.setOnCheckedChangeListener(
                (button, checked) -> viewModel.setWifiOnly(checked));
        binding.rowNotifications.switchSetting.setOnCheckedChangeListener(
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

        binding.rowDynamicColors.switchSetting.setOnCheckedChangeListener((button, checked) -> {
            boolean actuallyChanged = checked != Boolean.TRUE.equals(viewModel.getDynamicColorsEnabled().getValue());
            viewModel.setDynamicColorsEnabled(checked);
            if (actuallyChanged) {
                requireActivity().recreate();
            }
        });

        onClick(binding.rowArticleLayout, this::showArticleLayoutDialog);
        onClick(binding.rowFeedNotifications, () ->
                NavHostFragment.findNavController(this).navigate(R.id.feedNotificationsFragment));
        onClick(binding.rowSyncFrequency, this::showSyncFrequencyDialog);
        onClick(binding.rowRetention, this::showRetentionDialog);
        onClick(binding.rowDefaultOpenMode, this::showDefaultOpenModeDialog);
        onClick(binding.rowReaderTextSize, () -> ReaderTextSizeDialog.show(requireContext(),
                viewModel.getReaderTextSize().getValue(), viewModel::setReaderTextSize));
        onClick(binding.rowBatteryOptimization, () -> startActivity(
                BatteryOptimizationHelper.buildRequestExemptionIntent(requireContext())));

        onClick(binding.rowImportOpml, () -> openOpmlLauncher.launch(new String[]{"*/*"}));
        onClick(binding.rowExportOpml, () -> createOpmlLauncher.launch("feedit-subscriptions.opml"));

        onClick(binding.rowVersion, this::onVersionClicked);
        onClick(binding.rowLicense, this::showLicenseDialog);
        onClick(binding.rowSourceCode, () -> BrowserUtil.openUrl(requireContext(), getString(R.string.url_source_code)));
        onClick(binding.rowSupport, () -> BrowserUtil.openUrl(requireContext(), getString(R.string.url_support)));
        onClick(binding.rowAuthor, () -> BrowserUtil.openUrl(requireContext(), getString(R.string.url_author)));
    }

    /** The whole row toggles its switch, and screen readers see the row as that switch. */
    private void bindSwitchRow(ItemSettingBinding row) {
        MaterialSwitch toggle = row.switchSetting;
        toggle.setVisibility(View.VISIBLE);
        toggle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        onClick(row, toggle::toggle);
        ViewCompat.setAccessibilityDelegate(row.cardSetting, new AccessibilityDelegateCompat() {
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

    @Override
    public void onResume() {
        super.onResume();
        updateBatteryOptimizationRow();
    }

    /** Restricted can quietly stop syncing, so the row is marked as a warning. */
    private void showBatteryWarning() {
        ItemSettingBinding row = binding.rowBatteryOptimization;
        int color = MaterialColors.getColor(row.getRoot(), androidx.appcompat.R.attr.colorError);
        setSupporting(row, getString(R.string.battery_optimization_restricted));
        row.textSettingSupporting.setTextColor(color);
        setIcon(row, R.drawable.ic_error);
        row.iconSetting.setImageTintList(ColorStateList.valueOf(color));
    }

    /** The row is only there while there is something to fix. */
    private void updateBatteryOptimizationRow() {
        boolean unrestricted = BatteryOptimizationHelper.isIgnoringBatteryOptimizations(requireContext());
        binding.rowBatteryOptimization.getRoot().setVisibility(unrestricted ? View.GONE : View.VISIBLE);
        updateSegments();
    }

    private void observeViewModel() {
        viewModel.getWifiOnly().observe(getViewLifecycleOwner(), checked -> binding.rowWifiOnly.switchSetting.setChecked(checked));
        viewModel.getNotificationsEnabled().observe(getViewLifecycleOwner(), checked -> binding.rowNotifications.switchSetting.setChecked(checked));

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
                setSupporting(binding.rowStartupPage, startupPageName(page)));

        viewModel.getContrastLevel().observe(getViewLifecycleOwner(), level -> updateContrastRow());

        viewModel.getDynamicColorsEnabled().observe(getViewLifecycleOwner(), enabled -> {
            binding.rowDynamicColors.switchSetting.setChecked(enabled);
            updateContrastRow();
        });

        viewModel.getArticleLayoutStyle().observe(getViewLifecycleOwner(), style ->
                setSupporting(binding.rowArticleLayout, articleLayoutDisplayName(style)));

        viewModel.getSyncIntervalMinutes().observe(getViewLifecycleOwner(), minutes ->
                setSupporting(binding.rowSyncFrequency, syncFrequencyDisplayName(minutes)));

        viewModel.getDefaultOpenMode().observe(getViewLifecycleOwner(), mode ->
                setSupporting(binding.rowDefaultOpenMode, getString(mode == Feed.OPEN_MODE_BROWSER
                        ? R.string.option_open_browser
                        : R.string.option_open_in_app)));
        viewModel.getReaderTextSize().observe(getViewLifecycleOwner(), size ->
                setSupporting(binding.rowReaderTextSize, ReaderTextSizeDialog.labelFor(requireContext(), size)));
        viewModel.getRetentionDays().observe(getViewLifecycleOwner(), days ->
                setSupporting(binding.rowRetention, retentionDisplayName(days)));

        viewModel.getOpmlBusy().observe(getViewLifecycleOwner(), busy -> {
            binding.progressOpml.setVisibility(busy ? View.VISIBLE : View.GONE);
            setRowEnabled(binding.rowImportOpml, !busy);
            setRowEnabled(binding.rowExportOpml, !busy);
        });

        viewModel.getStatusMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private static void setRowEnabled(ItemSettingBinding row, boolean enabled) {
        row.cardSetting.setEnabled(enabled);
        row.contentSetting.setAlpha(enabled ? 1f : DISABLED_ALPHA);
    }

    /** Dynamic colors replace the contrast theme's colors, so the choice would do nothing. */
    private void updateContrastRow() {
        boolean overridden = DynamicColors.isDynamicColorAvailable()
                && Boolean.TRUE.equals(viewModel.getDynamicColorsEnabled().getValue());
        setRowEnabled(binding.rowContrast, !overridden);
        setSupporting(binding.rowContrast, getString(overridden
                ? R.string.contrast_unavailable
                : contrastLabel(viewModel.getContrastLevel().getValue())));
    }

    @StringRes
    private static int contrastLabel(String level) {
        if (PrefsKeys.CONTRAST_MEDIUM.equals(level)) {
            return R.string.option_contrast_medium;
        } else if (PrefsKeys.CONTRAST_HIGH.equals(level)) {
            return R.string.option_contrast_high;
        }
        return R.string.option_contrast_standard;
    }

    private void showContrastDialog() {
        String[] values = {PrefsKeys.CONTRAST_STANDARD, PrefsKeys.CONTRAST_MEDIUM, PrefsKeys.CONTRAST_HIGH};
        String[] labels = new String[values.length];
        int checked = 0;
        for (int i = 0; i < values.length; i++) {
            labels[i] = getString(contrastLabel(values[i]));
            if (values[i].equals(viewModel.getContrastLevel().getValue())) {
                checked = i;
            }
        }
        int current = checked;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.label_contrast)
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which != current) {
                        viewModel.setContrastLevel(values[which]);
                        requireActivity().recreate();
                    }
                })
                .show();
    }

    private void showArticleLayoutDialog() {
        String[] values = {
                PrefsKeys.LAYOUT_LIST,
                PrefsKeys.LAYOUT_CARD,
                PrefsKeys.LAYOUT_MAGAZINE
        };
        String[] labels = {
                getString(R.string.option_layout_list), getString(R.string.option_layout_card),
                getString(R.string.option_layout_magazine)
        };

        String current = viewModel.getArticleLayoutStyle().getValue();
        int checkedIndex = 1;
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
        } else if (PrefsKeys.LAYOUT_MAGAZINE.equals(style)) {
            return getString(R.string.option_layout_magazine);
        } else {
            return getString(R.string.option_layout_card);
        }
    }

    private void showDefaultOpenModeDialog() {
        DialogOpenModeBinding content = DialogOpenModeBinding.inflate(getLayoutInflater());
        Integer current = viewModel.getDefaultOpenMode().getValue();
        content.groupOpenMode.check(current != null && current == Feed.OPEN_MODE_BROWSER
                ? R.id.radio_open_browser
                : R.id.radio_open_in_app);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_default_open_mode_title)
                .setView(content.getRoot())
                .setPositiveButton(R.string.action_save, (dialog, which) -> {
                    boolean browser = content.groupOpenMode.getCheckedRadioButtonId() == R.id.radio_open_browser;
                    viewModel.setDefaultOpenMode(browser ? Feed.OPEN_MODE_BROWSER : Feed.OPEN_MODE_IN_APP);
                    if (content.checkApplyOpenMode.isChecked()) {
                        viewModel.applyDefaultOpenModeToAllFeeds();
                    }
                })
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
