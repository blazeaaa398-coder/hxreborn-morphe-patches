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
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import app.hxreborn.extension.outlook.settings.PatchSettings;
import app.hxreborn.extension.shared.glass.FloatingNavigationView;
import app.hxreborn.extension.shared.glass.GlassBackdrop;

/**
 * Progressive blur of the top bar area in the iPhone/ColorOS
 * character. The Outlook header itself is Compose inside
 * {@code fragments_holder} with no view id, and the mail list does
 * not scroll under it, so the header cannot be made translucent
 * from the extension. What can be blurred is the top zone of the
 * list directly under the header: rows dissolve into the header
 * as they scroll up, the header text (Inbox, search, Focused/Other
 * chips, status bar) stays sharp and fully readable above it.
 *
 * <p>Density follows a power curve upwards: alpha(t) =
 * (1 - t)^2.4 from the top edge, so the top is dense and readable,
 * the middle thins fast, and both alpha and blur reach exactly
 * zero at the bottom edge -- no visible line or seam where the
 * band ends. The same power curve drives the header tint, so
 * contrast near the header is never below the stock header.
 *
 * <p>Redraw is frame-synchronous: a Choreographer callback checks
 * whether the content is dirty before traversal and invalidates
 * the band for the same frame, so the blurred copy is recorded
 * from the current scroll position. Candidate1 ghosted because it
 * invalidated from preDraw, one frame behind the list.
 */
final class TopFadeView extends View implements Choreographer.FrameCallback {

    /** Header height below the status bar that stays fully clear. */
    private static final float HEADER_CLEAR_DP = 54f;

    /** Height of the dissolving zone under the header. */
    private static final float BAND_DP = 72f;

    private static final float BLUR_RADIUS_DP = 20f;

    /** Power exponent: density grows accelerated towards the top. */
    private static final double POWER = 2.4;

    /** Gradient stops, top to bottom. */
    private static final float[] STOPS =
            {0f, 0.12f, 0.25f, 0.38f, 0.52f, 0.66f, 0.79f, 0.90f, 1f};

    private final View source;

    private final GlassBackdrop backdrop;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int backdropColor;

    private int statusInset;

    private boolean frameLoop;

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
        View source = bar.getRootView().findViewById(FloatingNavigationBar.blurSourceId());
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
        this.frameLoop = true;
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        this.frameLoop = false;
        Choreographer.getInstance().removeFrameCallback(this);
        super.onDetachedFromWindow();
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!this.frameLoop) {
            return;
        }
        // Before traversal: if the list scrolled or changed, redraw
        // the band in this same frame from the current position.
        if (isShown() && this.source != null && this.source.isDirty()) {
            invalidate();
        }
        Choreographer.getInstance().postFrameCallback(this);
    }

    /** Power-curve alpha at stop t (0 = top, 1 = bottom). */
    private static int powerAlpha(float t, int peak) {
        return Math.round(peak * (float) Math.pow(1f - t, POWER));
    }

    private int[] powerMask(int peak) {
        int[] colors = new int[STOPS.length];
        for (int i = 0; i < STOPS.length; i++) {
            colors[i] = Color.argb(powerAlpha(STOPS[i], peak), 0, 0, 0);
        }
        return colors;
    }

    private void dissolve(Canvas canvas, int width, int height, int peak) {
        this.paint.setShader(new LinearGradient(0f, 0f, 0f, height,
                powerMask(peak), STOPS, Shader.TileMode.CLAMP));
        this.paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        canvas.drawRect(0f, 0f, width, height, this.paint);
        this.paint.setXfermode(null);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        boolean night = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        // Blurred list, dissolved on the power curve.
        int layer = canvas.saveLayer(0f, 0f, width, height, null);
        if (this.backdrop != null && this.source != null) {
            this.backdrop.draw(canvas, this.source, this, this.backdropColor);
        }
        dissolve(canvas, width, height, 255);
        canvas.restoreToCount(layer);
        // Header tint on the same power curve at lower peak: dense
        // at the top so the header zone stays readable, zero at
        // the bottom edge, no seam line.
        int tintLayer = canvas.saveLayer(0f, 0f, width, height, null);
        int left = night ? 0xFF23242E : 0xFFD0DCFA;
        int right = night ? 0xFF2A2430 : 0xFFF0CCF2;
        this.paint.setXfermode(null);
        this.paint.setShader(new LinearGradient(0f, 0f, width, 0f,
                left, right, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, width, height, this.paint);
        dissolve(canvas, width, height, 150);
        canvas.restoreToCount(tintLayer);
        this.paint.setShader(null);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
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
