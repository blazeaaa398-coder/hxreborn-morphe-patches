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
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import app.hxreborn.extension.outlook.settings.PatchSettings;
import app.hxreborn.extension.shared.glass.FloatingNavigationView;

/**
 * Thin progressive fade directly under the Outlook header, in the
 * iPhone/ColorOS character: only the top edge band is affected, the
 * list dissolves as it scrolls under the header, and there is no
 * hard strip or whole-screen smearing.
 *
 * <p>Gradient only, deliberately no blur and no copy of the
 * content: a blurred copy lags scrolling and ghosts a second image
 * of the list over the real one (candidate1 device verdict). The
 * band is a multi-stop vertical gradient in the window background
 * colour whose alpha eases to zero at the bottom edge, so rows
 * dissolve into the header background with no doubling and no
 * visible strip. The view never takes touches and never redraws
 * on scroll.
 */
final class TopFadeView extends View {

    /** Header height below the status bar that stays fully clear. */
    private static final float HEADER_CLEAR_DP = 54f;

    /** Height of the dissolving band under the header. */
    private static final float BAND_DP = 64f;

    /**
     * Alpha curve of the gradient, top to bottom: near-opaque where
     * rows meet the header, easing out so the bottom edge is
     * invisible. Multi-stop keeps it from reading as a flat veil.
     */
    private static final int[] ALPHAS = {225, 200, 155, 100, 48, 0};

    private static final float[] STOPS = {0f, 0.28f, 0.52f, 0.72f, 0.88f, 1f};

    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int backdropColor;

    private int statusInset;

    private TopFadeView(Context context) {
        super(context);
        this.backdropColor = resolveBackdropColor(context);
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    static void attach(FloatingNavigationView bar) {
        if (!PatchSettings.topProgressiveFade()) {
            return;
        }
        if (!(bar.getParent() instanceof ViewGroup parent)) {
            return;
        }
        for (int index = 0; index < parent.getChildCount(); index++) {
            if (parent.getChildAt(index) instanceof TopFadeView) {
                return;
            }
        }
        TopFadeView fade = new TopFadeView(bar.getContext());
        ViewGroup.MarginLayoutParams params = new ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(fade.dp(BAND_DP)));
        setTopGravity(params);
        // Above the content, below the floating capsule and its sheet.
        parent.addView(fade, parent.indexOfChild(bar), params);
        fade.requestApplyInsets();
    }

    private static void setTopGravity(ViewGroup.MarginLayoutParams params) {
        try {
            params.getClass().getField("gravity").setInt(params, android.view.Gravity.TOP);
        } catch (ReflectiveOperationException ignored) {
            // Parent layouts without gravity keep the band at the top
            // through the top margin alone.
        }
    }

    @Override
    public WindowInsets onApplyWindowInsets(WindowInsets insets) {
        int top = GlassBar.systemBarsTop(insets);
        if (top != this.statusInset) {
            this.statusInset = top;
            applyTopMargin();
        }
        return insets;
    }

    private void applyTopMargin() {
        if (getLayoutParams() instanceof ViewGroup.MarginLayoutParams params) {
            int margin = this.statusInset + Math.round(dp(HEADER_CLEAR_DP));
            if (params.topMargin != margin) {
                params.topMargin = margin;
                setLayoutParams(params);
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        applyTopMargin();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        // Header tint, not window background: a white gradient over the
        // white list was invisible on device (candidate2). Light theme
        // extends the pastel header gradient (blue to pink); dark theme
        // extends the dark header.
        boolean night = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int left = night ? 0xFF23242E : 0xFFD0DCFA;
        int right = night ? 0xFF2A2430 : 0xFFF0CCF2;
        int layer = canvas.saveLayer(0f, 0f, width, height, null);
        this.fadePaint.setXfermode(null);
        this.fadePaint.setShader(new LinearGradient(0f, 0f, width, 0f,
                left, right, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, width, height, this.fadePaint);
        int[] mask = new int[ALPHAS.length];
        for (int i = 0; i < ALPHAS.length; i++) {
            mask[i] = Color.argb(ALPHAS[i], 0, 0, 0);
        }
        this.fadePaint.setShader(new LinearGradient(0f, 0f, 0f, height,
                mask, STOPS, Shader.TileMode.CLAMP));
        this.fadePaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        canvas.drawRect(0f, 0f, width, height, this.fadePaint);
        this.fadePaint.setXfermode(null);
        canvas.restoreToCount(layer);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private static int resolveBackdropColor(Context context) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.windowBackground, value, true)
                && value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return value.data | 0xFF000000;
        }
        boolean night = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return night ? Color.BLACK : Color.WHITE;
    }
}
