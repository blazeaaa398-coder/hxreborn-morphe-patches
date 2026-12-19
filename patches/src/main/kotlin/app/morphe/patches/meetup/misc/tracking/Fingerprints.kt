/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.meetup.misc.tracking

import app.morphe.patcher.Fingerprint

/**
 * Optional tracker entry points found in the Meetup APK audit
 * (Firebase Analytics, Facebook App Events, Braze, AdMob, Crashlytics).
 * Every fingerprint is matched with matchAll(), so a missing SDK in a
 * newer Meetup version simply matches nothing instead of failing patching.
 */
internal val TrackerFingerprints = listOf(
    Fingerprint(
        definingClass = "Lcom/google/firebase/analytics/FirebaseAnalytics;",
        name = "logEvent",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/google/firebase/analytics/FirebaseAnalytics;",
        name = "setUserProperty",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/google/firebase/analytics/FirebaseAnalytics;",
        name = "setUserId",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/facebook/appevents/AppEventsLogger;",
        name = "logEvent",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/facebook/appevents/AppEventsLogger;",
        name = "activateApp",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/braze/Braze;",
        name = "logCustomEvent",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/braze/Braze;",
        name = "logPurchase",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/google/android/gms/ads/MobileAds;",
        name = "initialize",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/google/firebase/crashlytics/FirebaseCrashlytics;",
        name = "recordException",
        returnType = "V",
    ),
    Fingerprint(
        definingClass = "Lcom/google/firebase/crashlytics/FirebaseCrashlytics;",
        name = "log",
        returnType = "V",
    ),
)
