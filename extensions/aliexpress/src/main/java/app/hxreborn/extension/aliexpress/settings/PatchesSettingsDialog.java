/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to
 * this code.
 */
package app.hxreborn.extension.aliexpress.settings;

import java.util.Collection;
import java.util.Currency;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import app.hxreborn.extension.aliexpress.PatchSettings;
import app.hxreborn.extension.aliexpress.navigation.NavigationTab;
import app.hxreborn.extension.shared.glass.NavigationBarPage;
import app.hxreborn.extension.shared.patchesmenu.MenuRestart;
import app.hxreborn.extension.shared.patchesmenu.MenuStrings;
import app.hxreborn.extension.shared.patchesmenu.PatchesSettingsDialogBase;
import app.hxreborn.extension.shared.patchesmenu.RestartPolicy;
import app.hxreborn.extension.shared.patchesmenu.RestartSetting;
import app.hxreborn.extension.shared.patchesmenu.SettingsMenu;

@SuppressWarnings("deprecation")
final class PatchesSettingsDialog extends PatchesSettingsDialogBase {

    private static final String FLOATING_NAVIGATION_BAR_ICON = "hx_aliexpress_ic_floating_navigation";

    private static final String NAVIGATION_BAR_ICON = "hx_aliexpress_ic_tune";

    private static final String HIDE_NAVIGATION_BUTTONS_ICON = "hx_aliexpress_ic_bottom_navigation";

    private static final String CHECKOUT_CURRENCY_ICON = "hx_aliexpress_ic_currency";

    private static final String REWARD_CHECKS_ICON = "hx_aliexpress_ic_timer";

    private final Activity activity;

    private final SettingsStyle style;

    private final SettingsRows rows;

    private final Dialog dialog;

    private final ScrollView scroll;

    PatchesSettingsDialog(Activity activity, TextView nativeTitle) {
        super(activity, createMenuDialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar));
        this.activity = activity;
        configureRestart("AliExpress must restart to apply the change", PatchSettings.LOG_TAG, this::restartApp);
        this.style = new SettingsStyle(activity, nativeTitle);
        this.rows = new SettingsRows(activity, this.style);
        this.dialog = dialog();
        this.dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        this.scroll = new ScrollView(activity);
    }

    void show() {
        View root = createLargeTitleScreen(PatchesMenu.SETTINGS_ROW_TITLE, this.scroll);
        refreshContent(this.scroll);
        root.setBackgroundColor(this.style.screenBackground);
        root.setOnApplyWindowInsetsListener(PatchesSettingsDialog::applySystemBarInsets);
        this.dialog.setContentView(root);
        this.dialog.show();
        Window window = this.dialog.getWindow();
        if (window == null) {
            return;
        }
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        window.setBackgroundDrawable(new ColorDrawable(this.style.screenBackground));
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(this.style.screenBackground);
        window.setNavigationBarColor(this.style.screenBackground);
        window.getDecorView().setSystemUiVisibility(systemBarIconFlags());
    }

    private int systemBarIconFlags() {
        if (!this.style.lightScreen) {
            return View.SYSTEM_UI_FLAG_VISIBLE;
        }
        int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        return flags;
    }

    @Override
    protected View createContent() {
        LinearLayout column = new LinearLayout(this.activity);
        column.setOrientation(LinearLayout.VERTICAL);
        int inset = this.style.dp(SettingsStyle.SCREEN_INSET_DP);
        column.setPadding(inset, 0, inset, inset);
        LinearLayout browsing = this.rows.card();
        if (AppliedPatches.removeSponsoredItems()) {
            addSwitch(browsing, "hx_aliexpress_ic_sponsored", AppliedPatches.removeSponsoredItemsName(),
                    AppliedPatches.removeSponsoredItemsDescription(), AppliedPatches.REMOVE_SPONSORED_ITEMS,
                    RestartPolicy.LIVE);
        }
        if (AppliedPatches.removeBundleDeals()) {
            addSwitch(browsing, "hx_aliexpress_ic_bundles", AppliedPatches.removeBundleDealsName(),
                    AppliedPatches.removeBundleDealsDescription(), AppliedPatches.REMOVE_BUNDLE_DEALS,
                    RestartPolicy.LIVE);
            addSuperDealsSwitch(browsing);
        }
        if (AppliedPatches.removePromotionalPopups()) {
            addSwitch(browsing, "hx_aliexpress_ic_promotions", AppliedPatches.removePromotionalPopupsName(),
                    AppliedPatches.removePromotionalPopupsDescription(), AppliedPatches.REMOVE_PROMOTIONAL_POPUPS,
                    RestartPolicy.LIVE);
        }
        if (AppliedPatches.enableImageSaving()) {
            addSwitch(browsing, "hx_aliexpress_ic_images", AppliedPatches.enableImageSavingName(),
                    AppliedPatches.enableImageSavingDescription(), AppliedPatches.ENABLE_IMAGE_SAVING,
                    RestartPolicy.LIVE);
        }
        addSection(column, "Browsing", browsing);
        LinearLayout navigation = this.rows.card();
        if (AppliedPatches.floatingNavigationBar()) {
            addNavigationSettings(navigation);
        }
        if (AppliedPatches.hideNavigationButtons()) {
            this.rows.choiceRow(navigation, HIDE_NAVIGATION_BUTTONS_ICON, AppliedPatches.hideNavigationButtonsName(),
                    AppliedPatches.hideNavigationButtonsDescription(),
                    setting(AppliedPatches.HIDE_NAVIGATION_BUTTONS, RestartPolicy.REQUIRED, PatchSettings::hiddenTabs),
                    this::showHiddenTabSelection);
        }
        addSection(column, MenuStrings.text(this.activity, "hx_aliexpress_section_navigation", "Navigation"),
                navigation);
        LinearLayout rewards = this.rows.card();
        if (AppliedPatches.collectDailyCoins()) {
            addSwitch(rewards, "hx_aliexpress_ic_coins", AppliedPatches.collectDailyCoinsName(),
                    withLastResult(withLastResult(AppliedPatches.collectDailyCoinsDescription(),
                            AppliedPatches.COLLECT_DAILY_COINS), AppliedPatches.BROWSE_TASKS),
                    AppliedPatches.COLLECT_DAILY_COINS, RestartPolicy.LIVE);
        }
        if (AppliedPatches.useDailySpin()) {
            addSwitch(rewards, "hx_aliexpress_ic_spin", AppliedPatches.useDailySpinName(),
                    withLastResult(AppliedPatches.useDailySpinDescription(), AppliedPatches.USE_DAILY_SPIN),
                    AppliedPatches.USE_DAILY_SPIN, RestartPolicy.LIVE);
        }
        if (AppliedPatches.claimGoGoMatchCheckIn()) {
            addSwitch(rewards, "hx_aliexpress_ic_check_in", AppliedPatches.claimGoGoMatchCheckInName(),
                    withLastResult(AppliedPatches.claimGoGoMatchCheckInDescription(),
                            AppliedPatches.CLAIM_GOGO_MATCH_CHECK_IN),
                    AppliedPatches.CLAIM_GOGO_MATCH_CHECK_IN, RestartPolicy.LIVE);
        }
        if (rewards.getChildCount() > 0) {
            addRewardChecksRow(rewards);
            addRewardMessagesSwitch(rewards);
        }
        addSection(column, "Rewards", rewards);
        LinearLayout checkout = this.rows.card();
        if (AppliedPatches.chooseCheckoutCurrency()) {
            addCheckoutCurrencyRow(checkout);
        }
        addSection(column, "Checkout", checkout);
        LinearLayout launch = this.rows.card();
        if (AppliedPatches.skipSplashPromotions()) {
            addSwitch(launch, "hx_aliexpress_ic_splash", AppliedPatches.skipSplashPromotionsName(),
                    AppliedPatches.skipSplashPromotionsDescription(), AppliedPatches.SKIP_SPLASH_PROMOTIONS,
                    RestartPolicy.LIVE);
        }
        if (AppliedPatches.disableUpdatePrompts()) {
            addSwitch(launch, "hx_aliexpress_ic_updates", AppliedPatches.disableUpdatePromptsName(),
                    AppliedPatches.disableUpdatePromptsDescription(), AppliedPatches.DISABLE_UPDATE_PROMPTS,
                    RestartPolicy.LIVE);
        }
        addSection(column, "Launch", launch);
        LinearLayout privacy = this.rows.card();
        if (AppliedPatches.disableAnalytics()) {
            addSwitch(privacy, "hx_aliexpress_ic_analytics", AppliedPatches.disableAnalyticsName(),
                    AppliedPatches.disableAnalyticsDescription(), AppliedPatches.DISABLE_ANALYTICS, RestartPolicy.LIVE);
        }
        if (AppliedPatches.sanitizeSharingLinks()) {
            addSwitch(privacy, "hx_aliexpress_ic_link", AppliedPatches.sanitizeSharingLinksName(),
                    AppliedPatches.sanitizeSharingLinksDescription(), AppliedPatches.SANITIZE_SHARING_LINKS,
                    RestartPolicy.LIVE);
        }
        addSection(column, "Privacy", privacy);
        column.addView(this.rows.resetButton(() -> confirmReset(PatchSettings::resetToDefaults,
                () -> refreshContent(this.scroll), this::requestRestartIfPending)));
        this.rows.addAboutSection(column, aboutRows());
        return column;
    }

    @Override
    public SettingsStyle style() {
        return this.style;
    }

    @Override
    public SettingsRows rows() {
        return this.rows;
    }

    @Override
    protected Collection<String> extraAppliedPatchNames() {
        return AppliedPatches.patchNames();
    }

    private void addSwitch(LinearLayout card, String icon, String title, String description, String key,
            RestartPolicy policy) {
        this.rows.patchSwitchRow(card, icon, title, description, PatchSettings.isEnabled(key),
                setting(key, policy, () -> PatchSettings.isEnabled(key)),
                (checked) -> PatchSettings.setEnabled(key, checked));
    }

    private void addSuperDealsSwitch(LinearLayout card) {
        String key = AppliedPatches.HIDE_SUPER_DEALS;
        this.rows.switchRow(card, "hx_aliexpress_ic_deals",
                MenuStrings.text(this.activity, "hx_aliexpress_hide_super_deals", "Hide SuperDeals"),
                MenuStrings.text(this.activity, "hx_aliexpress_hide_super_deals_summary",
                        "Hides the SuperDeals tile on Home"),
                PatchSettings.isEnabled(key), setting(key, RestartPolicy.LIVE, () -> PatchSettings.isEnabled(key)),
                (checked) -> PatchSettings.setEnabled(key, checked));
    }

    private void addNavigationSettings(LinearLayout card) {
        String key = AppliedPatches.FLOATING_NAVIGATION_BAR;
        this.rows.patchSwitchRow(card, FLOATING_NAVIGATION_BAR_ICON, AppliedPatches.floatingNavigationBarName(),
                AppliedPatches.floatingNavigationBarDescription(), PatchSettings.isEnabled(key),
                setting(key, RestartPolicy.REQUIRED, () -> PatchSettings.isEnabled(key)), (checked) -> {
                    PatchSettings.setEnabled(key, checked);
                    card.removeAllViews();
                    addNavigationSettings(card);
                });
        if (PatchSettings.isEnabled(key)) {
            this.rows.pageRow(card, NAVIGATION_BAR_ICON, NavigationBarPage.TITLE, NavigationBarPage.STYLES_SUMMARY,
                    () -> openNavigationBar(this.activity, this, this.style, this.rows));
        }
    }

    private void addCheckoutCurrencyRow(LinearLayout card) {
        String name = AppliedPatches.chooseCheckoutCurrencyName();
        String saved = PatchSettings.checkoutCurrency();
        this.rows.choiceRow(card, CHECKOUT_CURRENCY_ICON, MenuStrings.patchName(this.activity, name),
                MenuStrings.text(this.activity, "hx_aliexpress_checkout_currency_summary",
                        "Used only for checkout and payment"),
                saved.isEmpty() ? checkoutCurrencyLabel(saved) : saved,
                setting(PatchSettings.CHECKOUT_CURRENCY_KEY, RestartPolicy.LIVE, PatchSettings::checkoutCurrency),
                this::showCheckoutCurrencySelection);
        this.rows.patchStates().report(name, !saved.isEmpty());
    }

    private void showCheckoutCurrencySelection(RestartSetting change) {
        List<String> currencies = PatchSettings.CHECKOUT_CURRENCIES;
        String[] labels = new String[currencies.size()];
        for (int index = 0; index < labels.length; index++) {
            labels[index] = checkoutCurrencyLabel(currencies.get(index));
        }
        showChoices(change, MenuStrings.patchName(this.activity, AppliedPatches.chooseCheckoutCurrencyName()), labels,
                currencies.indexOf(PatchSettings.checkoutCurrency()),
                (shown, index) -> PatchSettings.setCheckoutCurrency(currencies.get(index)));
    }

    private void showChoices(RestartSetting change, String title, String[] labels, int checked,
            DialogInterface.OnClickListener save) {
        AlertDialog selection = new AlertDialog.Builder(this.activity, this.style.dialogTheme()).setTitle(title)
            .setSingleChoiceItems(labels, checked, (shown, index) -> {
                save.onClick(shown, index);
                change.changed();
                shown.dismiss();
                refreshContent(this.scroll);
            })
            .setNegativeButton(MenuStrings.text(this.activity, "hx_menu_cancel", "Cancel"), null)
            .show();
        this.style.styleDialog(selection);
    }

    private String checkoutCurrencyLabel(String currency) {
        if (currency.isEmpty()) {
            return MenuStrings.text(this.activity, "hx_aliexpress_checkout_currency_app", "App currency");
        }
        return Currency.getInstance(currency).getDisplayName() + " (" + currency + ")";
    }

    private void addRewardChecksRow(LinearLayout card) {
        int minutes = PatchSettings.rewardCheckMinutes();
        boolean onReturn = minutes == PatchSettings.CHECK_ON_RETURN;
        TextView value = this.rows.choiceRow(card, REWARD_CHECKS_ICON, rewardChecksTitle(),
                MenuStrings.text(this.activity, "hx_aliexpress_reward_checks_summary",
                        "Sets how often rewards are checked"),
                onReturn ? MenuStrings.text(this.activity, "hx_aliexpress_reward_checks_on_open", "On open")
                        : rewardChecksLabel(minutes),
                setting(PatchSettings.REWARD_CHECK_MINUTES_KEY, RestartPolicy.LIVE, PatchSettings::rewardCheckMinutes),
                this::showRewardChecksSelection);
        this.rows.showAsDefault(value, onReturn);
        if (!onReturn) {
            this.rows.addRiskMark((LinearLayout) SettingsRows.lastRow(card),
                    MenuStrings.text(this.activity, "hx_aliexpress_reward_checks_risk",
                            "Checks for rewards by itself while the app is open. "
                                    + "AliExpress may notice the regular requests, so a longer gap is safer"));
        }
    }

    private void addRewardMessagesSwitch(LinearLayout card) {
        String key = AppliedPatches.SHOW_REWARD_MESSAGES;
        this.rows.switchRow(card, "hx_aliexpress_ic_messages",
                MenuStrings.text(this.activity, "hx_aliexpress_reward_messages", "Show reward messages"),
                MenuStrings.text(this.activity, "hx_aliexpress_reward_messages_summary",
                        "Shows a short message when rewards are collected"),
                PatchSettings.isEnabled(key), setting(key, RestartPolicy.LIVE, () -> PatchSettings.isEnabled(key)),
                (checked) -> PatchSettings.setEnabled(key, checked));
    }

    private void showRewardChecksSelection(RestartSetting change) {
        List<Integer> choices = PatchSettings.REWARD_CHECK_MINUTES;
        String[] labels = new String[choices.size()];
        for (int index = 0; index < labels.length; index++) {
            labels[index] = rewardChecksLabel(choices.get(index));
        }
        showChoices(change, rewardChecksTitle(), labels, choices.indexOf(PatchSettings.rewardCheckMinutes()),
                (shown, index) -> PatchSettings.setRewardCheckMinutes(choices.get(index)));
    }

    private String rewardChecksTitle() {
        return MenuStrings.text(this.activity, "hx_aliexpress_reward_checks", "Check for rewards");
    }

    private String rewardChecksLabel(int minutes) {
        return switch (minutes) {
            case PatchSettings.CHECK_ON_RETURN -> MenuStrings.text(this.activity, "hx_aliexpress_reward_checks_return",
                    "When the app opens or comes back");
            case 1 -> MenuStrings.text(this.activity, "hx_aliexpress_reward_checks_minute", "Every minute");
            default ->
                MenuStrings.text(this.activity, "hx_aliexpress_reward_checks_minutes", "Every %1$s minutes", minutes);
        };
    }

    private void showHiddenTabSelection(RestartSetting change) {
        List<NavigationTab> tabs = PatchSettings.offeredTabs();
        Set<NavigationTab> saved = PatchSettings.hiddenTabs();
        Set<NavigationTab> hidden = EnumSet.copyOf(saved);
        String[] labels = new String[tabs.size()];
        boolean[] checked = new boolean[tabs.size()];
        for (int index = 0; index < tabs.size(); index++) {
            labels[index] = PatchSettings.tabLabel(tabs.get(index), this.activity);
            checked[index] = saved.contains(tabs.get(index));
        }
        AlertDialog selection = new AlertDialog.Builder(this.activity)
            .setTitle(AppliedPatches.hideNavigationButtonsName())
            .setMultiChoiceItems(labels, checked, (shown, index, enabled) -> {
                if (enabled) {
                    hidden.add(tabs.get(index));
                } else {
                    hidden.remove(tabs.get(index));
                }
            })
            .setPositiveButton(MenuStrings.text(this.activity, "hx_menu_save", "Save"), (shown, which) -> {
                if (hidden.equals(saved)) {
                    return;
                }
                PatchSettings.setHiddenTabs(hidden);
                change.changed();
            })
            .setNegativeButton(MenuStrings.text(this.activity, "hx_menu_cancel", "Cancel"), null)
            .show();
        styleConfirmation(selection);
    }

    private static void openNavigationBar(Activity activity, SettingsMenu menu,
            app.hxreborn.extension.shared.patchesmenu.SettingsStyle style,
            app.hxreborn.extension.shared.patchesmenu.SettingsRows rows) {
    }

    private static String withLastResult(String description, String key) {
        String result = PatchSettings.lastResult(key);
        return (result != null) ? description + "\n" + result : description;
    }

    private void addSection(LinearLayout column, String title, LinearLayout card) {
        if (card.getChildCount() == 0) {
            return;
        }
        column.addView(this.rows.sectionHeader(title));
        column.addView(card);
    }

    @Override
    protected void styleConfirmation(AlertDialog dialog) {
        super.styleConfirmation(dialog);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(this.style.accent);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(this.style.accent);
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTypeface(this.style.medium);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTypeface(this.style.medium);
    }

    private void restartApp() {
        MenuRestart.restart(this.activity, this.activity.getSharedPreferences(PatchSettings.PREFERENCES_NAME,
                android.content.Context.MODE_PRIVATE), PatchSettings.LOG_TAG);
    }

    private static WindowInsets applySystemBarInsets(View view, WindowInsets insets) {
        view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
        return insets.consumeSystemWindowInsets();
    }

}
