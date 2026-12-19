/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.meetup.layout.navigation

import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.extension.meetupGlassBarExtensionPatch
import app.morphe.util.asSequence
import org.w3c.dom.Element

private const val PROVIDER_CLASS = "app.hxreborn.extension.meetup.MeetupGlassProvider"
private const val PROVIDER_AUTHORITY = "com.meetup.bos.meetupglass"
private const val DUMP_META = "bos.meetup.dump"

private fun org.w3c.dom.Document.declareGlassProvider(dump: Boolean) {
    val application = getElementsByTagName("application").item(0) as Element
    val declared = application.childNodes.asSequence().filterIsInstance<Element>()
        .any {
            it.tagName == "provider" &&
                it.getAttribute("android:name") == PROVIDER_CLASS
        }
    if (!declared) {
        application.appendChild(
            createElement("provider").apply {
                setAttribute("android:name", PROVIDER_CLASS)
                setAttribute("android:authorities", PROVIDER_AUTHORITY)
                setAttribute("android:exported", "false")
                setAttribute("android:initOrder", "100")
            },
        )
    }
    val meta = application.childNodes.asSequence().filterIsInstance<Element>()
        .firstOrNull {
            it.tagName == "meta-data" && it.getAttribute("android:name") == DUMP_META
        } ?: createElement("meta-data").also {
        it.setAttribute("android:name", DUMP_META)
        application.appendChild(it)
    }
    meta.setAttribute("android:value", dump.toString())
}

@Suppress("unused")
val glassBottomBarPatch = patch(
    name = "Frosted glass menu bar",
    description = "Shows the bottom menu bar as a frosted translucent floating capsule, " +
        "Telegram-style. Restart Meetup after patching.",
) {
    compatibleWith(AppCompatibilities.MEETUP)
    dependsOn(meetupGlassBarExtensionPatch)
    execute {
        document("AndroidManifest.xml").use { it.declareGlassProvider(dump = false) }
    }
}

@Suppress("unused")
val glassBarDiagnosticDumpPatch = patch(
    name = "Glass bar diagnostic dump",
    description = "Writes meetup-bar-dump.txt to Android/data/com.meetup/files with the " +
        "bottom bar hierarchy, so a failed glass bar can be fixed from evidence.",
    default = false,
) {
    compatibleWith(AppCompatibilities.MEETUP)
    dependsOn(glassBottomBarPatch)
    execute {
        document("AndroidManifest.xml").use { it.declareGlassProvider(dump = true) }
    }
}
