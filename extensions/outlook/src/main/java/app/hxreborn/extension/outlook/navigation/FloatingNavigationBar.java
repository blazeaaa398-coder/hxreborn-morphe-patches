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
package app.hxreborn.extension.outlook.navigation;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.AbsListView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import app.hxreborn.extension.outlook.settings.PatchSettings;
import app.hxreborn.extension.shared.glass.FloatingNavigationView;
import app.hxreborn.extension.shared.glass.GlassSetting;
import app.hxreborn.extension.shared.glass.LabelsSetting;

@SuppressWarnings("unused")
public final class FloatingNavigationBar {

    private static final int OPAQUE_ALPHA = 255;

    private static final int LABELS_HIDDEN = 1;

    private static volatile Boolean enabledAtLaunch;

    // BOS fail-open latch: first failure disables the glass bar for the process.
    private static volatile boolean disabled;

    static void disable() {
        disabled = true;
        enabledAtLaunch = false;
    }

    static boolean isDisabled() {
        return disabled;
    }

    private FloatingNavigationBar() {
    }

    static int navigationBarId() {
        return 0;
    }

    static int mainViewId() {
        return 0;
    }

    static int appsTabId() {
        return 0;
    }

    static int actionViewId() {
        return 0;
    }

    static int sheetHostId() {
        return 0;
    }

    static int glassBarId() {
        return 0;
    }

    static int dynamicBarId() {
        return 0;
    }

    static int blurSourceId() {
        return 0;
    }

    static int conversationListId() {
        return 0;
    }

    static int floatingBarContentId() {
        return 0;
    }

    static int calendarContentId() {
        return 0;
    }

    static int contactsContentId() {
        return 0;
    }

    static int dabPlaceholderId() {
        return 0;
    }

    static int composeGlyphId() {
        return 0;
    }

    static int calendarGlyphId() {
        return 0;
    }

    static int contactsGlyphId() {
        return 0;
    }

    static int footerGlyphId(Object target) {
        return 0;
    }

    static int drawableImageId(Object image) {
        return 0;
    }

    static Object noImage() {
        return null;
    }

    static boolean isActionViewExpanded(View menu) {
        return false;
    }

    static void attachScrimBehavior(View bar, View menu) {
    }

    public static void menuElevation(View menu, float elevation) {
        try {
            if (!disabled) {
                SheetPanel.setElevation(menu, elevation);
            }
        } catch (Throwable ignored) {
            disable();
        }
    }

    public static boolean isInSheet(View menu, int x, int y) {
        try {
            return !disabled && SheetPanel.contains(menu, x, y);
        } catch (Throwable ignored) {
            disable();
            return false;
        }
    }

    static Object newSnapshotState(Object value) {
        return null;
    }

    static Object readSnapshotState(Object state) {
        return null;
    }

    static void writeSnapshotState(Object state, Object value) {
    }

    private static int glassLayout(int stockLayout) {
        return stockLayout;
    }

    private static boolean isAndroidxScrollingContainer(View view) {
        return false;
    }

    public static boolean isEnabled() {
        if (disabled) {
            return false;
        }
        try {
            Boolean enabled = enabledAtLaunch;
            if (enabled == null) {
                enabled = PatchSettings.floatingNavigationBar();
                enabledAtLaunch = enabled;
            }
            return enabled;
        } catch (Throwable ignored) {
            disable();
            return false;
        }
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

    public static SharedPreferences preferences(Context context) {
        try {
            return PatchSettings.preferences(context);
        } catch (Throwable ignored) {
            disable();
            try {
                return context.getSharedPreferences("hx_outlook_patches", Context.MODE_PRIVATE);
            } catch (Throwable ignoredAgain) {
                return null;
            }
        }
    }

    public static int centralLayout(int stockLayout) {
        try {
            return isEnabled() ? glassLayout(stockLayout) : stockLayout;
        } catch (Throwable ignored) {
            disable();
            return stockLayout;
        }
    }

    public static long dynamicBarColor(long color) {
        try {
            return disabled ? color : ComposeButtonGlass.surfaceColor(color);
        } catch (Throwable ignored) {
            disable();
            return color;
        }
    }

    public static Object dynamicBarBorder(Object border) {
        try {
            return disabled ? border : ComposeButtonGlass.surfaceBorder(border);
        } catch (Throwable ignored) {
            disable();
            return border;
        }
    }

    public static float dynamicBarElevation(float elevation) {
        try {
            return disabled ? elevation : ComposeButtonGlass.surfaceElevation(elevation);
        } catch (Throwable ignored) {
            disable();
            return elevation;
        }
    }

    public static float footerPaddingEnd(Object target, float stock) {
        try {
            return disabled ? stock : ComposeButtonGlass.footerEnd(footerGlyphId(target), stock);
        } catch (Throwable ignored) {
            disable();
            return stock;
        }
    }

    public static float footerPaddingBottom(Object target, float stock) {
        try {
            return disabled ? stock : ComposeButtonGlass.footerBottom(footerGlyphId(target), stock);
        } catch (Throwable ignored) {
            disable();
            return stock;
        }
    }

    public static Object dabIcon(Object image) {
        try {
            return (!disabled && ComposeButtonGlass.hidesFooterIcon(drawableImageId(image))) ? noImage() : image;
        } catch (Throwable ignored) {
            disable();
            return image;
        }
    }

    public static void menuAttached(View menu) {
        if (disabled) {
            return;
        }
        try {
            if (!isBottomBar(menu)) {
                return;
            }
            NavigationPreview.remember(menu);
            if (menu.getParent() instanceof FloatingNavigationView bar) {
                GlassBar.prepare(menu, bar);
            }
        } catch (Throwable ignored) {
            // BOS: fall back to stock bar instead of crashing.
            disable();
        }
    }

    public static int labelVisibility(Object menu, int stockVisibility) {
        try {
            if (disabled || !isEnabled() || !(menu instanceof View view) || !isBottomBar(view)
                    || LabelsSetting.isShown(view.getContext())) {
                return stockVisibility;
            }
            return LABELS_HIDDEN;
        } catch (Throwable ignored) {
            disable();
            return stockVisibility;
        }
    }

    public static View dependency(View dependency) {
        try {
            if (!disabled && dependency instanceof FloatingNavigationView bar && bar.getChildCount() > 0) {
                return bar.getChildAt(0);
            }
            return dependency;
        } catch (Throwable ignored) {
            disable();
            return dependency;
        }
    }

    public static int rowWidth(View row) {
        int width = 0;
        try {
            width = row.getWidth();
            if (disabled || !(row instanceof LinearLayout linear) || linear.getOrientation() != LinearLayout.HORIZONTAL
                    || !(row.getParent() instanceof View menu)
                    || !(menu.getParent() instanceof FloatingNavigationView bar)) {
                return width;
            }
            return Math.max(width, bar.getWidth());
        } catch (Throwable ignored) {
            disable();
            return width;
        }
    }

    public static int dependentOffset(View menu, int stockOffset) {
        try {
            if (disabled || stockOffset <= 0 || !(menu.getParent() instanceof FloatingNavigationView bar)) {
                return stockOffset;
            }
            return bar.getMeasuredHeight() + GlassBar.bottomMargin(bar);
        } catch (Throwable ignored) {
            disable();
            return stockOffset;
        }
    }

    public static int contentOffset(View content, int offset) {
        try {
            return disabled ? offset : ContentReserve.behindBar(content, offset);
        } catch (Throwable ignored) {
            disable();
            return offset;
        }
    }

    static boolean isScrollingContainer(View view) {
        return view instanceof AbsListView || view instanceof ScrollView || isAndroidxScrollingContainer(view);
    }

    private static boolean isBottomBar(View view) {
        return view.getId() == navigationBarId() && view instanceof LinearLayout menu
                && menu.getOrientation() == LinearLayout.VERTICAL;
    }

    static boolean isGlassBarIn(View view) {
        return view.getRootView().findViewById(glassBarId()) != null;
    }

}
