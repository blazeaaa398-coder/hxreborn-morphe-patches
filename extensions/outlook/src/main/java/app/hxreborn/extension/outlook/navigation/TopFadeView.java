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
import android.view.ViewTreeObserver;
import android.view.WindowInsets;

import app.hxreborn.extension.outlook.settings.PatchSettings;
import app.hxreborn.extension.shared.glass.FloatingNavigationView;
import app.hxreborn.extension.shared.glass.GlassBackdrop;

/**
 * Thin progressive fade directly under the Outlook header, in the
 * iPhone/ColorOS character: only the top edge band is affected, the
 * list dissolves as it scrolls under the header, and there is no
 * hard strip or whole-screen smearing.
 *
 * <p>On Android 12+ the band draws a blurred copy of the content
 * behind it (the same {@link GlassBackdrop} the floating capsule
 * uses) masked by a vertical alpha gradient, so blur strength and
 * tint both fade to zero at the bottom of the band. Where blur is
 * unavailable the band is a plain gradient fade in the window
 * background colour. The view never takes touches.
 */
final class TopFadeView extends View implements ViewTreeObserver.OnPreDrawListener {

    /** Header height below the status bar that stays fully clear. */
    private static final float HEADER_CLEAR_DP = 54f;

    /** Height of the dissolving band under the header. */
    private static final float BAND_DP = 58f;

    private static final float BLUR_RADIUS_DP = 16f;

    /** Strongest tint at the top of the band, fading to zero. */
    private static final int TINT_ALPHA = 150;

    private final View source;

    private final GlassBackdrop backdrop;

    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int backdropColor;

    private int statusInset;

    private TopFadeView(Context context, View source) {
        super(context);
        this.source = source;
        this.backdropColor = resolveBackdropColor(context);
        this.backdrop = (GlassBackdrop.isSupported() && GlassBackdrop.canBlur(source))
                ? new GlassBackdrop(dp(BLUR_RADIUS_DP), 0f)
                : null;
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    static void attach(FloatingNavigationView bar) {
        if (!PatchSettings.topProgressiveFade()) {
            return;
        }
        View root = bar.getRootView();
        View source = root.findViewById(FloatingNavigationBar.blurSourceId());
        if (source == null || !(bar.getParent() instanceof ViewGroup parent)) {
            return;
        }
        for (int index = 0; index < parent.getChildCount(); index++) {
            if (parent.getChildAt(index) instanceof TopFadeView) {
                return;
            }
        }
        TopFadeView fade = new TopFadeView(bar.getContext(), source);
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
        getViewTreeObserver().addOnPreDrawListener(this);
        getViewTreeObserver().addOnScrollChangedListener(this::invalidate);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onPreDraw() {
        if (this.source != null && this.source.isDirty()) {
            invalidate();
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        int layer = canvas.saveLayer(0f, 0f, width, height, null);
        if (this.backdrop != null && this.source != null) {
            this.backdrop.draw(canvas, this.source, this, this.backdropColor);
        }
        this.tintPaint.setShader(new LinearGradient(0f, 0f, 0f, height,
                withAlpha(this.backdropColor, TINT_ALPHA),
                withAlpha(this.backdropColor, 0),
                Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, width, height, this.tintPaint);
        // Dissolve the whole band towards its bottom edge so neither
        // the blur nor the tint ends in a visible strip.
        this.maskPaint.setShader(new LinearGradient(0f, 0f, 0f, height,
                Color.argb(235, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP));
        this.maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        canvas.drawRect(0f, 0f, width, height, this.maskPaint);
        this.maskPaint.setXfermode(null);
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
