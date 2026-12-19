/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.meetup.misc.tracking

import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.analytics.deactivateFirebaseAnalyticsPatch
import app.morphe.patches.shared.misc.analytics.disableAnalyticsCollectionPatch
import app.morphe.patches.shared.misc.analytics.disableCrashlyticsCollectionPatch
import app.morphe.patches.shared.misc.analytics.disableFirebaseSessionsPatch
import app.morphe.util.asSequence
import org.w3c.dom.Element

@Suppress("unused")
val disableTrackingPatch = patch(
    name = "Disable tracking",
    description = "Stops usage analytics, ad tracking and crash reporting " +
        "(Firebase Analytics, Facebook App Events, Braze, AdMob, Crashlytics). " +
        "Meetup servers still see your account, IP and in-app actions.",
) {
    compatibleWith(AppCompatibilities.MEETUP)
    dependsOn(
        disableAnalyticsCollectionPatch,
        deactivateFirebaseAnalyticsPatch,
        disableCrashlyticsCollectionPatch,
        disableFirebaseSessionsPatch,
    )
    execute {
        TrackerFingerprints.forEach { fingerprint ->
            fingerprint.matchAll().forEach { it.method.returnEarly() }
        }
        // Drop the advertising ID permission so no SDK can read it.
        document("AndroidManifest.xml").use { document ->
            val manifest = document.documentElement
            manifest.childNodes.asSequence().filterIsInstance<Element>()
                .filter {
                    it.tagName == "uses-permission" &&
                        it.getAttribute("android:name") == "com.google.android.gms.permission.AD_ID"
                }
                .toList()
                .forEach { manifest.removeChild(it) }
        }
    }
}
