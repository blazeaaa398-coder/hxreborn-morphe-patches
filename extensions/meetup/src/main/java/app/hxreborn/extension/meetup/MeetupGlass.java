package app.hxreborn.extension.meetup;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.WeakHashMap;

/**
 * BOS Meetup glass bottom bar, dump-first.
 *
 * Finds the bottom navigation view in the activity hierarchy and gives it a
 * frosted translucent capsule background (Telegram-style, like the approved
 * YouTube bar). Icons and labels are children above the background, so they
 * stay sharp. If the bar lives inside a Compose surface there is no separate
 * View to style; the diagnostic dump then proves that and records the exact
 * hierarchy so the next build can target it precisely instead of guessing.
 */
public final class MeetupGlass {
    private static final WeakHashMap<Activity, Boolean> SEEN = new WeakHashMap<>();
    private static boolean installed;

    private MeetupGlass() {
    }

    public static synchronized void install(Application app) {
        if (installed) return;
        installed = true;
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) { }
            @Override public void onActivityStarted(Activity a) { }
            @Override public void onActivityResumed(Activity a) { schedule(a); }
            @Override public void onActivityPaused(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            @Override public void onActivityDestroyed(Activity a) { SEEN.remove(a); }
        });
    }

    private static void schedule(Activity activity) {
        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(() -> apply(activity), 400);
        handler.postDelayed(() -> apply(activity), 1600);
    }

    private static boolean dumpEnabled(Context context) {
        try {
            ApplicationInfo info = context.getPackageManager()
                    .getApplicationInfo(context.getPackageName(), PackageManager.GET_META_DATA);
            return info.metaData != null && info.metaData.getBoolean("bos.meetup.dump", false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void apply(Activity activity) {
        try {
            View decor = activity.getWindow().getDecorView();
            int rootH = decor.getHeight();
            int rootW = decor.getWidth();
            if (rootH == 0 || rootW == 0) return;

            List<View> all = new ArrayList<>();
            collect(decor, all, 0);

            View best = null;
            int bestScore = -1;
            boolean composeSeen = false;
            StringBuilder dump = new StringBuilder();
            dump.append("meetup-bar-dump activity=").append(activity.getClass().getName())
                    .append(" root=").append(rootW).append('x').append(rootH)
                    .append(" night=").append(isNight(activity)).append('\n');

            for (View v : all) {
                String cls = v.getClass().getName();
                if (cls.contains("AndroidComposeView")) composeSeen = true;
                int[] loc = new int[2];
                v.getLocationOnScreen(loc);
                int top = loc[1];
                int h = v.getHeight();
                int w = v.getWidth();
                String idName = idName(v);
                boolean nearBottom = top + h >= rootH - dp(activity, 24) && top > rootH / 2;
                if (nearBottom && h >= dp(activity, 36) && h <= dp(activity, 140)
                        && w >= rootW * 0.7f && v.getVisibility() == View.VISIBLE) {
                    int score = 0;
                    String lower = (cls + " " + idName).toLowerCase(Locale.ROOT);
                    if (cls.contains("BottomNavigationView")) score += 100;
                    if (lower.contains("bottom")) score += 40;
                    if (lower.contains("navigation")) score += 40;
                    if (lower.contains("tab")) score += 20;
                    if (lower.contains("nav")) score += 10;
                    if (v instanceof ViewGroup && ((ViewGroup) v).getChildCount() >= 3) score += 20;
                    dump.append("candidate score=").append(score)
                            .append(" class=").append(cls)
                            .append(" id=").append(idName)
                            .append(" bounds=[").append(loc[0]).append(',').append(top)
                            .append(',').append(loc[0] + w).append(',').append(top + h).append(']')
                            .append(" children=")
                            .append(v instanceof ViewGroup ? ((ViewGroup) v).getChildCount() : 0)
                            .append('\n');
                    if (score > bestScore) {
                        bestScore = score;
                        best = v;
                    }
                }
            }
            dump.append("composeSeen=").append(composeSeen)
                    .append(" bestScore=").append(bestScore).append('\n');

            if (best != null && bestScore >= 20) {
                styleBar(activity, best);
                dump.append("applied=glass class=").append(best.getClass().getName())
                        .append(" id=").append(idName(best)).append('\n');
            } else {
                dump.append("applied=none reason=no bottom navigation view found")
                        .append(composeSeen ? " (bar may be inside Compose)" : "").append('\n');
                dump.append("== bottom region hierarchy ==\n");
                for (View v : all) {
                    int[] loc = new int[2];
                    v.getLocationOnScreen(loc);
                    if (loc[1] > rootH * 0.55f && v.getHeight() > 0) {
                        dump.append(v.getClass().getName())
                                .append(" id=").append(idName(v))
                                .append(" bounds=[").append(loc[0]).append(',').append(loc[1])
                                .append(',').append(loc[0] + v.getWidth()).append(',')
                                .append(loc[1] + v.getHeight()).append("]\n");
                    }
                }
            }

            if (dumpEnabled(activity) && !Boolean.TRUE.equals(SEEN.get(activity))) {
                SEEN.put(activity, Boolean.TRUE);
                writeDump(activity, dump.toString());
            }
        } catch (Throwable ignored) {
        }
    }

    private static void styleBar(Activity activity, View bar) {
        boolean night = isNight(activity);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setColor(night ? Color.argb(196, 28, 28, 32) : Color.argb(186, 246, 246, 250));
        float r = dp(activity, 28);
        bg.setCornerRadii(new float[]{r, r, r, r, r, r, r, r});
        bg.setStroke(Math.max(1, dp(activity, 1)),
                night ? Color.argb(70, 255, 255, 255) : Color.argb(50, 0, 0, 0));
        bar.setBackground(bg);
        bar.setElevation(dp(activity, 10));
        bar.setClipToOutline(true);

        ViewGroup.LayoutParams lp = bar.getLayoutParams();
        ViewGroup parent = bar.getParent() instanceof ViewGroup ? (ViewGroup) bar.getParent() : null;
        if (parent != null && lp instanceof MarginLayoutParams) {
            String parentCls = parent.getClass().getName();
            if (parentCls.contains("FrameLayout") || parentCls.contains("RelativeLayout")
                    || parentCls.contains("CoordinatorLayout")) {
                MarginLayoutParams mlp = (MarginLayoutParams) lp;
                mlp.leftMargin = dp(activity, 12);
                mlp.rightMargin = dp(activity, 12);
                mlp.bottomMargin = dp(activity, 12);
                bar.setLayoutParams(mlp);
            }
        }
    }

    private static void collect(View v, List<View> out, int depth) {
        if (depth > 14 || out.size() > 4000) return;
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out, depth + 1);
        }
    }

    private static String idName(View v) {
        try {
            if (v.getId() == View.NO_ID) return "none";
            return v.getResources().getResourceEntryName(v.getId());
        } catch (Throwable ignored) {
            return String.valueOf(v.getId());
        }
    }

    private static boolean isNight(Context context) {
        int mode = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static void writeDump(Context context, String text) {
        try {
            File dir = context.getExternalFilesDir(null);
            if (dir == null) dir = context.getFilesDir();
            File file = new File(dir, "meetup-bar-dump.txt");
            try (FileWriter writer = new FileWriter(file, false)) {
                writer.write(text);
            }
        } catch (Throwable ignored) {
        }
    }
}
