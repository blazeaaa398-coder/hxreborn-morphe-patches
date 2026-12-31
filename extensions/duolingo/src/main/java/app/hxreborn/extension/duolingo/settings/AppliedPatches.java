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
package app.hxreborn.extension.duolingo.settings;

@SuppressWarnings("unused")
public final class AppliedPatches {

    public static final String ACCEPT_LAST_SPEAKING_TRY = "Accept last speaking try";

    public static final String UNLOCK_PREMIUM = "Unlock premium";

    public static final String DISABLE_DYNAMIC_APP_ICON = "Disable dynamic app icon";

    public static final String ENABLE_DEBUG_MODE = "Enable debug mode";

    public static final String UNLIMITED_RAMPUP_TIME = "Unlimited RampUp time";

    public static final String HIDE_SUGGESTED_FEED_POSTS = "Hide suggested feed posts";

    public static final String MUTE_CHARACTER_VOICES = "Mute character voices";

    public static final String SKIP_AFTER_LESSON_PROMPTS = "Skip after-lesson prompts";

    private AppliedPatches() {
    }

    private static String metadata(String key, boolean description) {
        return null;
    }

    public static boolean isApplied(String key) {
        return name(key) != null;
    }

    static String name(String key) {
        return metadata(key, false);
    }

    static String description(String key) {
        return metadata(key, true);
    }

    public static boolean acceptLastSpeakingTry() {
        return isApplied("acceptLastSpeakingTry");
    }

    public static String acceptLastSpeakingTryName() {
        return metadata("acceptLastSpeakingTry", false);
    }

    public static String acceptLastSpeakingTryDescription() {
        return metadata("acceptLastSpeakingTry", true);
    }

    public static boolean unlockPremium() {
        return isApplied("unlockPremium");
    }

    public static boolean disableDynamicAppIcon() {
        return isApplied("disableDynamicAppIcon");
    }

    public static boolean enableDebugMode() {
        return isApplied("enableDebugMode");
    }

    public static boolean unlimitedRampUpTime() {
        return isApplied("unlimitedRampUpTime");
    }

    public static String unlockPremiumDescription() {
        return description("unlockPremium");
    }

    public static String unlockPremiumName() {
        return name("unlockPremium");
    }

    public static String disableDynamicAppIconName() {
        return name("disableDynamicAppIcon");
    }

    public static String disableDynamicAppIconDescription() {
        return description("disableDynamicAppIcon");
    }

    public static String enableDebugModeDescription() {
        return description("enableDebugMode");
    }

    public static String enableDebugModeName() {
        return name("enableDebugMode");
    }

    public static String unlimitedRampUpTimeName() {
        return name("unlimitedRampUpTime");
    }

    public static String unlimitedRampUpTimeDescription() {
        return description("unlimitedRampUpTime");
    }

    public static String amoledDarkThemeName() {
        return name("amoledDarkTheme");
    }

    public static String preventScreenshotDetectionName() {
        return name("preventScreenshotDetection");
    }

    public static String skipCollectedPuzzlePiecesName() {
        return name("skipCollectedPuzzlePieces");
    }

    public static String skipLessonWidgetPromosName() {
        return name("skipLessonWidgetPromos");
    }

    public static String linearLessonProgressName() {
        return name("linearLessonProgress");
    }

    public static String disableTrackingName() {
        return name("disableTracking");
    }

    public static boolean hideSuggestedFeedPosts() {
        return isApplied("hideSuggestedFeedPosts");
    }

    public static String hideSuggestedFeedPostsName() {
        return name("hideSuggestedFeedPosts");
    }

    public static String hideSuggestedFeedPostsDescription() {
        return description("hideSuggestedFeedPosts");
    }

    public static boolean muteCharacterVoices() {
        return isApplied("muteCharacterVoices");
    }

    public static String muteCharacterVoicesName() {
        return name("muteCharacterVoices");
    }

    public static String muteCharacterVoicesDescription() {
        return description("muteCharacterVoices");
    }

    public static boolean skipAfterLessonPrompts() {
        return isApplied("skipAfterLessonPrompts");
    }

    public static String skipAfterLessonPromptsName() {
        return name("skipAfterLessonPrompts");
    }

    public static String skipAfterLessonPromptsDescription() {
        return description("skipAfterLessonPrompts");
    }

}
