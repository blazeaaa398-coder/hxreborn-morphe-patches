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
package app.hxreborn.extension.proton.settings;

import java.lang.ref.WeakReference;

import android.app.Activity;
import android.app.Application;
import android.os.Build;
import android.os.Bundle;
import app.morphe.extension.shared.Utils;

import app.hxreborn.extension.proton.accent.AccentOverlay;
import app.hxreborn.extension.proton.theme.AmoledBackgroundOverlay;

@SuppressWarnings("unused")
public final class PatchContext {

    private static WeakReference<Activity> resumedActivityReference = new WeakReference<>(null);

    // BOS fail-open latches: first overlay failure disables it for the process.
    private static volatile boolean accentDisabled;

    private static volatile boolean amoledDisabled;

    private PatchContext() {

    }

    public static Activity resumedActivity() {
        try {
            return resumedActivityReference.get();
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings("NullableProblems")
    public static void attach(Application application) {
        try {
            Utils.setContext(application);
        } catch (Throwable ignored) {
            // BOS launch hardening: settings setup must never kill Proton at startup.
        }
        try {
            if (!accentDisabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                AccentOverlay.install(application);
            }
        } catch (Throwable ignored) {
            accentDisabled = true;
            // Fall back to the stock accent.
        }
        try {
            registerCallbacks(application);
        } catch (Throwable ignored) {
            accentDisabled = true;
            amoledDisabled = true;
        }
    }

    private static void registerCallbacks(Application application) {
        application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityPreCreated(Activity activity, Bundle bundle) {
                try {
                    if (!accentDisabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        AccentOverlay.applyTo(activity);
                    }
                } catch (Throwable ignored) {
                    accentDisabled = true;
                    // Fall back to the stock accent.
                }
            }

            @Override
            public void onActivityCreated(Activity activity, Bundle bundle) {
                try {
                    if (!amoledDisabled) {
                        AmoledBackgroundOverlay.apply(activity);
                    }
                } catch (Throwable ignored) {
                    amoledDisabled = true;
                    // Fall back to the stock background.
                }
            }

            @Override
            public void onActivityStarted(Activity activity) {
            }

            @Override
            public void onActivityResumed(Activity activity) {
                try {
                    resumedActivityReference = new WeakReference<>(activity);
                } catch (Throwable ignored) {
                }
            }

            @Override
            public void onActivityPaused(Activity activity) {
                clearResumedActivity(activity);
            }

            @Override
            public void onActivityStopped(Activity activity) {
                clearResumedActivity(activity);
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle bundle) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
                clearResumedActivity(activity);
            }
        });
    }

    private static void clearResumedActivity(Activity activity) {
        try {
            if (resumedActivityReference.get() == activity) {
                resumedActivityReference = new WeakReference<>(null);
            }
        } catch (Throwable ignored) {
        }
    }

}
