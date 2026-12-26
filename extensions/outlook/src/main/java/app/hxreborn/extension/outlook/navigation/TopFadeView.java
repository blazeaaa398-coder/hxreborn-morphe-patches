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
 * (1 - t)^2.4 from the top edge, so the top is dense and readable
 * and the middle thins fast. Candidate5 still showed a line where
 * the bar ends: nine piecewise-linear gradient stops put slope
 * kinks where the tint crosses visibility, the tint colour stayed
 * fully saturated until its alpha vanished (so the last visible
 * alpha steps stood against the white list), the blur radius was
 * constant until its ghost vanished, and 72dp made every slope
 * steep. Candidate6 removes the line itself, not just its alpha:
 * the transition zone is 108dp tall, masks are sampled at 65
 * stops from the smooth curve (no kinks), alpha reaches zero at
 * the bottom edge with zero derivative, the tint colour itself
 * lerps to the exact list background colour towards the bottom
 * (double fade, so the last alpha steps are the background colour
 * and cannot form a step), a background-colour wash under the blur
 * suppresses the sharp list where the blur is strong (so no sharp
 * copy ghosts through the blurred one, and the wash itself is the
 * exact background colour, invisible against it), and blur
 * strength ramps down through
 * crossfaded 20/10/3dp layers whose windows close with smootherstep
 * (zero derivative at both ends), so the blurred copy converges
 * to the sharp list instead of ending. Nothing is left to draw a
 * seam, step or divider at the bottom edge: it dissolves into a
 * soft blurred background.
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

    /**
     * Height of the dissolving zone under the header. Tall on
     * purpose: the same alpha drop spread over 108dp instead of
     * 72dp halves every slope, and the visible part of the fade
     * ends well above the bottom edge, leaving a long invisible
     * tail instead of an edge.
     */
    private static final float BAND_DP = 108f;

    /**
     * Side bleed: the band is laid out wider than the screen by this
     * much on each side and its alpha dissolves across the bleed, so
     * no vertical edge line can appear at the left or right screen
     * edge even if the parent pads the band.
     */
    private static final float SIDE_BLEED_DP = 28f;

    /**
     * Blur layers, weakest first. Each stronger layer is masked by
     * a smootherstep window that closes before the bottom edge, so
     * effective blur strength ramps 20dp at the top down to the
     * weakest layer at a vanishing alpha: blur and alpha both reach
     * zero at the bottom edge with zero derivative.
     */
    private static final float[] BLUR_RADII_DP = {3f, 10f, 20f};

    /** Window [start, end] in t for each blur layer; start < 0 = full band. */
    private static final float[][] BLUR_WINDOWS =
            {{-1f, 1f}, {0.35f, 0.70f}, {0.10f, 0.45f}};

    /** Power exponent: density grows accelerated towards the top. */
    private static final double POWER = 2.4;

    /** Mask gradient samples: dense enough that no slope kink can show. */
    private static final int MASK_STOPS = 65;

    /** Header tint peak alpha at the top edge. */
    private static final int TINT_PEAK = 110;

    /** Tint slices: colour and alpha step by less than one level in the tail. */
    private static final int TINT_SLICES = 72;

    private final View source;

    private final GlassBackdrop[] backdrops;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final int backdropColor;

    private int statusInset;

    /** Current top margin, smoothed towards the tracked header. */
    private float currentTop = -1f;

    private final int[] tmpLocation = new int[2];

    private final int[] parentLocation = new int[2];

    private boolean frameLoop;

    private TopFadeView(Context context, View source) {
        super(context);
        this.source = source;
        this.backdropColor = resolveBackdropColor(context);
        if (GlassBackdrop.isSupported() && GlassBackdrop.canBlur(source)) {
            this.backdrops = new GlassBackdrop[BLUR_RADII_DP.length];
            for (int i = 0; i < BLUR_RADII_DP.length; i++) {
                this.backdrops[i] = new GlassBackdrop(dp(BLUR_RADII_DP[i]), 0f);
            }
        } else {
            this.backdrops = null;
        }
        this.paint.setDither(true);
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
        int bleed = Math.round(fade.dp(SIDE_BLEED_DP));
        params.leftMargin = -bleed;
        params.rightMargin = -bleed;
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
        float target = trackedHeaderBottom();
        if (this.currentTop < 0f) {
            this.currentTop = target;
        }
        // Smooth follow: the band glides with the collapsing header
        // instead of jumping, and never detaches from it.
        this.currentTop += (target - this.currentTop) * 0.4f;
        if (Math.abs(target - this.currentTop) < 1f) {
            this.currentTop = target;
        }
        if (getLayoutParams() instanceof ViewGroup.MarginLayoutParams params) {
            int margin = Math.round(this.currentTop);
            if (params.topMargin != margin) {
                params.topMargin = margin;
                setLayoutParams(params);
            }
        }
    }

    /**
     * Bottom edge of the header as it currently is, in parent
     * coordinates. Outlook collapses the Inbox title and the
     * Focused/Other chips while scrolling, so a fixed 54dp offset
     * leaves a gap between the shrunken header and the fade band.
     * Two provable signals, in order: layout bounds of header-height
     * views near the top of the content, and the mail list scroll
     * offset (collapse grows with the first HEADER_CLEAR_DP of
     * scroll and returns at the top). Falls back to the resting
     * header height when neither is readable.
     */
    private float trackedHeaderBottom() {
        float resting = this.statusInset + dp(HEADER_CLEAR_DP);
        if (this.source == null || !(getParent() instanceof View parent)) {
            return resting;
        }
        parent.getLocationOnScreen(this.parentLocation);
        float byLayout = scanHeaderBottom(this.source, 0);
        if (byLayout > 0f) {
            return clamp(byLayout - this.parentLocation[1] - dp(2f),
                    this.statusInset, resting);
        }
        int offset = scanScrollOffset(this.source, 0);
        if (offset >= 0) {
            float collapse = Math.min(offset, dp(HEADER_CLEAR_DP));
            return resting - collapse;
        }
        return resting;
    }

    private float scanHeaderBottom(View view, int depth) {
        if (depth > 6 || view.getVisibility() != View.VISIBLE || view == this) {
            return -1f;
        }
        view.getLocationOnScreen(this.tmpLocation);
        int top = this.tmpLocation[1];
        int bottom = top + view.getHeight();
        float minH = dp(20f);
        float maxH = dp(160f);
        boolean headerLike = view.getHeight() >= minH && view.getHeight() <= maxH
                && view.getWidth() > getResources().getDisplayMetrics().widthPixels * 0.6f
                && top <= this.statusInset + dp(90f)
                && bottom >= this.statusInset + dp(20f)
                && bottom <= this.statusInset + dp(150f);
        float best = headerLike ? bottom : -1f;
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                float child = scanHeaderBottom(group.getChildAt(i), depth + 1);
                if (child > best) {
                    best = child;
                }
            }
        }
        return best;
    }

    private int scanScrollOffset(View view, int depth) {
        if (depth > 8 || view.getVisibility() != View.VISIBLE) {
            return -1;
        }
        if (view.getHeight() > dp(300f) && view.canScrollVertically(-1)) {
            try {
                Object value = view.getClass()
                        .getMethod("computeVerticalScrollOffset").invoke(view);
                if (value instanceof Integer offset) {
                    return offset;
                }
            } catch (ReflectiveOperationException ignored) {
                // Not a scrollable list view; keep scanning.
            }
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                int child = scanScrollOffset(group.getChildAt(i), depth + 1);
                if (child >= 0) {
                    return child;
                }
            }
        }
        return -1;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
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
        if (isShown()) {
            applyTopMargin();
            if (this.source != null && this.source.isDirty()) {
                invalidate();
            }
        }
        Choreographer.getInstance().postFrameCallback(this);
    }

    /** Power-curve alpha at t (0 = top, 1 = bottom). */
    private static float powerAlpha(float t, int peak) {
        return peak * (float) Math.pow(1f - t, POWER);
    }

    /** Smootherstep: zero derivative at both ends, no kink anywhere. */
    private static float smootherstep(float x) {
        float c = clamp(x, 0f, 1f);
        return c * c * c * (c * (c * 6f - 15f) + 10f);
    }

    /**
     * Window that is 1 above {@code start} and closes to 0 at
     * {@code end} with zero derivative at both ends. A negative
     * start means the layer spans the whole band.
     */
    private static float fadeWindow(float t, float start, float end) {
        if (start < 0f) {
            return 1f;
        }
        return 1f - smootherstep((t - start) / (end - start));
    }

    private int[] maskColors(int peak, float windowStart, float windowEnd,
                             double exponent) {
        int[] colors = new int[MASK_STOPS];
        for (int i = 0; i < MASK_STOPS; i++) {
            float t = i / (float) (MASK_STOPS - 1);
            int alpha = Math.round(peak * (float) Math.pow(1f - t, exponent)
                    * fadeWindow(t, windowStart, windowEnd));
            colors[i] = Color.argb(alpha, 0, 0, 0);
        }
        return colors;
    }

    private static float[] maskStops() {
        float[] stops = new float[MASK_STOPS];
        for (int i = 0; i < MASK_STOPS; i++) {
            stops[i] = i / (float) (MASK_STOPS - 1);
        }
        return stops;
    }

    private void dissolve(Canvas canvas, int width, int height, int peak,
                          float windowStart, float windowEnd) {
        dissolve(canvas, width, height, peak, windowStart, windowEnd, POWER);
    }

    private void dissolve(Canvas canvas, int width, int height, int peak,
                          float windowStart, float windowEnd, double exponent) {
        this.paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        this.paint.setShader(new LinearGradient(0f, 0f, 0f, height,
                maskColors(peak, windowStart, windowEnd, exponent), maskStops(),
                Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, width, height, this.paint);
        sideDissolve(canvas, width, height);
        this.paint.setXfermode(null);
    }

    private void sideDissolve(Canvas canvas, int width, int height) {
        // Side dissolve across the bleed zone only: alpha reaches
        // zero at the band edges outside the screen, so no vertical
        // line can stand at the left or right screen edge.
        float edge = Math.min(dp(SIDE_BLEED_DP) / Math.max(width, 1), 0.25f);
        int full = Color.argb(255, 0, 0, 0);
        int none = Color.argb(0, 0, 0, 0);
        this.paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        this.paint.setShader(new LinearGradient(0f, 0f, width, 0f,
                new int[]{none, full, full, none},
                new float[]{0f, edge, 1f - edge, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0f, 0f, width, height, this.paint);
        this.paint.setXfermode(null);
    }

    private static int lerpColor(int from, int to, float fraction) {
        int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * fraction);
        int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * fraction);
        int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * fraction);
        return Color.rgb(r, g, b);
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
        // Background wash: exact list background colour, alpha on a
        // shallower power curve. It suppresses the sharp list where
        // the blur is strong so no sharp copy ghosts through, and
        // because its colour is the background itself it can never
        // draw an edge against the background; alpha and derivative
        // both reach zero at the bottom edge.
        int washLayer = canvas.saveLayer(0f, 0f, width, height, null);
        this.paint.setXfermode(null);
        this.paint.setShader(null);
        this.paint.setColor(this.backdropColor);
        canvas.drawRect(0f, 0f, width, height, this.paint);
        dissolve(canvas, width, height, 235, -1f, 1f, 1.6);
        canvas.restoreToCount(washLayer);
        // Blurred list in crossfaded strength layers, weakest
        // first, each dissolved on the power curve inside its
        // smootherstep window: blur strength and alpha both reach
        // zero at the bottom edge with zero derivative.
        if (this.backdrops != null && this.source != null) {
            for (int i = 0; i < this.backdrops.length; i++) {
                int layer = canvas.saveLayer(0f, 0f, width, height, null);
                this.backdrops[i].draw(canvas, this.source, this, this.backdropColor);
                dissolve(canvas, width, height, 255,
                        BLUR_WINDOWS[i][0], BLUR_WINDOWS[i][1]);
                canvas.restoreToCount(layer);
            }
        }
        // Header tint in thin slices. Both its alpha (power curve)
        // and its colour fade downwards: the colour lerps to the
        // exact list background, so at the bottom edge the tint is
        // the background colour at zero alpha -- no seam, step or
        // divider can stand there, and the last visible alpha steps
        // are background-coloured. Dense at the top, so contrast
        // near the header stays readable.
        int tintLayer = canvas.saveLayer(0f, 0f, width, height, null);
        int tintLeft = night ? 0xFF23242E : 0xFFD0DCFA;
        int tintRight = night ? 0xFF2A2430 : 0xFFF0CCF2;
        this.paint.setXfermode(null);
        for (int i = 0; i < TINT_SLICES; i++) {
            float t = (i + 0.5f) / TINT_SLICES;
            int alpha = Math.round(powerAlpha(t, TINT_PEAK));
            if (alpha <= 0) {
                continue;
            }
            float colour = (float) Math.pow(1f - t, 1.5);
            int left = lerpColor(this.backdropColor, tintLeft, colour);
            int right = lerpColor(this.backdropColor, tintRight, colour);
            this.paint.setAlpha(alpha);
            this.paint.setShader(new LinearGradient(0f, 0f, width, 0f,
                    left, right, Shader.TileMode.CLAMP));
            float top = height * i / (float) TINT_SLICES;
            float bottom = height * (i + 1) / (float) TINT_SLICES;
            canvas.drawRect(0f, top, width, bottom + 1f, this.paint);
        }
        this.paint.setAlpha(255);
        sideDissolve(canvas, width, height);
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
