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
package app.hxreborn.extension.proton.floatingbar;

import java.lang.ref.WeakReference;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;

import app.hxreborn.extension.proton.PatchSettings;
import app.hxreborn.extension.shared.glass.GlassSetting;
import app.hxreborn.extension.shared.glass.LabelsSetting;

@SuppressWarnings("unused")
public final class FloatingNavigationBar {

    public static final String ENABLED_KEY = "floating_navigation_bar";

    private static final int OPAQUE_ALPHA = 255;

    private static final float DEFAULT_PLACEHOLDER_HEIGHT_DP = 72f;

    private static volatile Boolean enabledAtLaunch;

    // BOS fail-open latch: first failure disables the floating bar for the process.
    private static volatile boolean disabled;

    static void disable() {
        disabled = true;
        enabledAtLaunch = false;
    }

    static boolean isDisabled() {
        return disabled;
    }

    private static volatile boolean blurStrengthMigrated;

    private static volatile float placeholderHeightDp = DEFAULT_PLACEHOLDER_HEIGHT_DP;

    private static volatile int sourceId = View.NO_ID;

    private static volatile BarTabs tabs;

    private static volatile boolean sheetVisible;

    private static volatile boolean onTabRoute = true;

    private static volatile WeakReference<NavigationOverlay> overlay = new WeakReference<>(null);

    private FloatingNavigationBar() {
    }

    static boolean isEnabledInSettings(Context context) {
        try {
            return !disabled && preferences(context).getBoolean(ENABLED_KEY, enabledByDefault());
        } catch (Throwable ignored) {
            disable();
            return false;
        }
    }

    static void setEnabledInSettings(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(ENABLED_KEY, enabled).apply();
    }

    public static boolean isEnabled() {
        if (disabled) {
            return false;
        }
        try {
            Boolean enabled = enabledAtLaunch;
            if (enabled == null) {
                enabled = PatchSettings.isEnabled(ENABLED_KEY, enabledByDefault());
                enabledAtLaunch = enabled;
            }
            return enabled;
        } catch (Throwable ignored) {
            disable();
            return false;
        }
    }

    public static int navigationTransitionMs(int stockMs) {
        try {
            return isEnabled() ? 0 : stockMs;
        } catch (Throwable ignored) {
            disable();
            return stockMs;
        }
    }

    public static SharedPreferences preferences(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PatchSettings.PREFERENCES_NAME,
                Context.MODE_PRIVATE);
        try {
            if (!blurStrengthMigrated) {
                LegacyBlurStrength.migrate(preferences, GlassSetting.BLUR_RADIUS.key(),
                        GlassSetting.BLUR_RADIUS.max());
                blurStrengthMigrated = true;
            }
        } catch (Throwable ignored) {
            blurStrengthMigrated = true;
        }
        return preferences;
    }

    public static int blurStrengthDp(Context context) {
        try {
            return disabled ? 0 : GlassSetting.BLUR_RADIUS.read(context);
        } catch (Throwable ignored) {
            disable();
            return 0;
        }
    }

    public static int tintAlpha(Context context) {
        try {
            return disabled ? OPAQUE_ALPHA
                    : Math.round(GlassSetting.OPACITY.read(context) * OPAQUE_ALPHA / (float) GlassSetting.OPACITY.max());
        } catch (Throwable ignored) {
            disable();
            return OPAQUE_ALPHA;
        }
    }

    public static int labelsMode(Context context) {
        try {
            return disabled ? 0 : LabelsSetting.mode(context).ordinal();
        } catch (Throwable ignored) {
            disable();
            return 0;
        }
    }

    public static int sourceId() {
        return sourceId;
    }

    public static int iconId() {
        return NavigationTabRow.ICON_ID;
    }

    public static int labelId() {
        return NavigationTabRow.LABEL_ID;
    }

    static void setSourceId(int id) {
        sourceId = id;
    }

    static BarTabs tabs() {
        BarTabs shown = tabs;
        return (shown != null) ? shown : defaultTabs();
    }

    public static void attach(Activity activity) {
        try {
            if (disabled) {
                return;
            }
            enabledAtLaunch = isEnabledInSettings(activity);
            if (!enabledAtLaunch) {
                return;
            }
            NavigationOverlay attached = NavigationOverlay.attach(activity, tabs());
            if (attached != null) {
                overlay = new WeakReference<>(attached);
                placeholderHeightDp = attached.footprintDp();
            }
        } catch (Throwable ignored) {
            disable();
        }
    }

    public static void show(BarTabs shown) {
        try {
            if (!isEnabled()) {
                return;
            }
            tabs = shown;
            NavigationOverlay current = overlay.get();
            if (current != null) {
                current.show(shown);
            }
        } catch (Throwable ignored) {
            disable();
        }
    }

    public static float navigationInsetDp() {
        try {
            NavigationOverlay current = overlay.get();
            return (!disabled && current != null) ? current.bottomInsetDp() : 0f;
        } catch (Throwable ignored) {
            disable();
            return 0f;
        }
    }

    public static void setSheetVisible(boolean visible) {
        sheetVisible = visible;
    }

    public static void setOnTabRoute(boolean onTab) {
        onTabRoute = onTab;
    }

    static boolean isOnTabRoute() {
        return onTabRoute;
    }

    static boolean isSheetVisible() {
        return sheetVisible;
    }

    static float hiddenFraction() {
        return 0f;
    }

    public static Object placeholder(Object modifier, Object composer) {
        try {
            return isEnabled() ? placeholderModifier(modifier, composer, placeholderHeightDp) : modifier;
        } catch (Throwable ignored) {
            disable();
            return modifier;
        }
    }

    private static boolean enabledByDefault() {
        return false;
    }

    private static BarTabs defaultTabs() {
        return null;
    }

    private static Object placeholderModifier(Object original, Object composer, float heightDp) {
        return original;
    }

}
