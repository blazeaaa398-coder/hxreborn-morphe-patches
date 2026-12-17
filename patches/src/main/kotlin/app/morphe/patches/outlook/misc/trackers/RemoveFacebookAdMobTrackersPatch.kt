/*
 * Copyright (C) 2026 BOS fork contributors
 * SPDX-License-Identifier: GPL-3.0-only
 */
package app.morphe.patches.outlook.misc.trackers

import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.analytics.disableAnalyticsCollectionPatch
import app.morphe.util.asSequence
import app.morphe.util.removeFromParent
import org.w3c.dom.Element

private val TRACKER_COMPONENTS = setOf(
    "com.facebook.FacebookContentProvider",
    "com.facebook.internal.FacebookInitProvider",
    "com.facebook.ads.AudienceNetworkContentProvider",
    "com.facebook.ads.AudienceNetworkActivity",
    "com.google.android.gms.ads.AdActivity",
    "com.google.android.gms.ads.MobileAdsInitProvider",
)
private val TRACKER_META = setOf(
    "com.facebook.sdk.ApplicationId",
    "com.google.android.gms.ads.APPLICATION_ID",
)
private val TRACKER_PERMISSIONS = setOf(
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_ADSERVICES_TOPICS",
)

/**
 * BOS fork patch. Stops Facebook and AdMob SDK auto-init and ad-id collection.
 * Libraries stay in the APK, so install scanners may still list them.
 * Every removal is optional: absent components never fail patching.
 * Removing the AD_ID permissions makes the system return no advertising ID
 * to these SDKs, which is the spoof equivalent without faking an identifier.
 */
@Suppress("unused")
val removeFacebookAdMobTrackersPatch = patch(
    name = "Remove Facebook and AdMob trackers",
    description = "Stops Facebook and AdMob SDK auto-init and ad-id collection. " +
        "Libraries stay in the APK, so install scanners may still list them.",
    default = true,
) {
    compatibleWith(AppCompatibilities.OUTLOOK)
    dependsOn(disableAnalyticsCollectionPatch)
    execute {
        document("AndroidManifest.xml").use { document ->
            listOf("provider", "activity", "meta-data", "uses-permission").forEach { tag ->
                document.getElementsByTagName(tag).asSequence()
                    .filterIsInstance<Element>()
                    .filter {
                        val name = it.getAttribute("android:name")
                        name in TRACKER_COMPONENTS || name in TRACKER_META || name in TRACKER_PERMISSIONS
                    }
                    .toList()
                    .forEach { it.removeFromParent() }
            }
        }
    }
}
