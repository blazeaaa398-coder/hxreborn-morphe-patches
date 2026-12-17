/*
 * Copyright © 2026 hxreborn
 * https://github.com/hxreborn/morphe-patches
 * SPDX-License-Identifier: GPL-3.0-only
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */
package app.morphe.patches.raindrop.misc.premium

import app.morphe.patcher.patch.patch
import app.morphe.patches.shared.compat.AppCompatibilities
import app.morphe.patches.shared.misc.returnTrueFrom

private const val EXTENSION_CLASS = "Lapp/hxreborn/extension/raindrop/premium/ProUnlock;"

@Suppress("unused")
val automaticLinkChecksPatch = patch(
    name = "Automatic link checks and Wayback copies",
    description = "Automatically fetches every saved page to check for broken links and index its full text, " +
        "and looks up and saves Wayback Machine copies. Sends saved URLs to the sites themselves and to " +
        "web.archive.org. Requires Unlock pro.",
    default = false,
) {
    compatibleWith(AppCompatibilities.RAINDROP)
    dependsOn(unlockProPatch)

    execute {
        returnTrueFrom(EXTENSION_CLASS, "isAutomaticLinkChecksIncluded")
    }
}
