# BOS fork audit

- Outlook: added `Remove Facebook and AdMob trackers` (default on).
  Removes Facebook/AudienceNetwork/AdMob manifest providers, activities,
  app-id meta-data and AD_ID/AdServices permissions when present, and depends
  on the existing analytics-collection-off patch. Absent components are skipped.
  SDK classes remain in the APK, so scanners may still list the libraries;
  they no longer auto-init or collect an advertising ID.
- Floating navigation bar blank: do not combine with Hide navigation buttons.
  Use Floating only, labels on, Material 3 style if Liquid glass icons vanish.
  Patch the supported Outlook APKS version.
- Summarize with AI sends mail text to the chosen provider. Leave it unselected
  unless that is explicitly wanted. GmsCore is only for devices without Play services.

## Privacy defaults (2026-12-17)

Criterion: secure/private, no third-party access by default. Opt-in only.

Patch `default = false` now (50 of 822 entries flipped; 679 on / 143 off):

- `GmsCore support` x28 (all of them; was 28 on / 20 off, now 0 on).
  Only for devices without Play services, selected explicitly.
- `Spoof signature` x9 and `Remove app protection` x3 (signature/protection
  bypass is opt-in; other patches that depend on a spoof still pull it in
  when they themselves are selected).
- `Enable message translation` (imo), `Custom location` (BeReal),
  `Inspect AI requests` and `Speed up AI tools` (Photo Editor Pro),
  `Export downloaded songs` (Audiomack), `Export results`,
  `External IP details`, `Speed test` and `Visual traceroute`
  (Network Analyzer; speedtest.net / IP lookup / OpenStreetMap tiles),
  `Use Mapbox map` (what3words).

Already off and kept off: `Summarize messages with AI (BYOK)` (Outlook),
`Override certificate pinning` (proxy), `Enable debug menu` / `Enable debug
mode`, `Sign-in token` (Yuka), `Export chat database backup` (DeepSeek),
`Clone app`, floating navigation bars. No external-downloader patch exists
in this bundle.

In-app settings default OFF for third-party services:

- Patches-menu update checker: `updateCheckEnabled` now defaults to false
  for every app, so patched apps no longer contact
  raw.githubusercontent.com (hxreborn) for bundle/changelog checks.
- Outlook `Summarize with AI` switch now defaults off even when the BYOK
  patch is selected; it must be turned on in the patches menu first.
- Already off in-app and unchanged: AliExpress daily coins / spin / GoGo
  check-in, Duolingo debug mode, Photo Editor Pro AI endpoint logging,
  BeReal custom location.

Kept default-on: privacy protections (disable analytics/telemetry/tracking,
block telemetry, hide/remove ads, Perplexity `Disable tracking`, Outlook
`Remove Facebook and AdMob trackers`, `Hide Copilot`, Viber
`Disable AI features`, disable update prompts/checks) and local UI patches.
Outlook floating navigation bar fix is unchanged.

Note: turning GmsCore/spoof/protection patches off by default can break
sign-in or startup on some patched apps until they are selected explicitly.
That is the accepted trade-off for no third-party/bypass access by default.

## Privacy defaults, second pass (2026-12-17)

Security-weakening patches are now `default = false` (opt-in only, 18
entries): `Fix weather` (Muviz Widgets; Open-Meteo/BigDataCloud),
`Remove root detection` (MBC Shahid), `Remove screenshot restriction`
(Connected2.me, imo/imo HD, NEETprep Essential, Public),
`Prevent screenshot detection` (Duolingo, imo/imo HD),
`Remove chat protection`, `Remove forwarding restrictions` and
`Allow sending APK files` (imo/imo HD), `Keep timed media`
(Graph Messenger), `Keep deleted messages` (Connected2.me, Viber),
`Save disappearing media` (Viber), `Bypass session expiry`
(Realme Link), `Lower Android requirement` (Clip Studio Paint) and
`Store encryption key in TEE` (Proton Lumo; weaker than StrongBox).
No other patch depends on these, so nothing pulls them in by default;
selecting one explicitly still pulls its own dependencies (for example
Viber/Graph patches pull `Spoof signature`).

Privacy protections flipped to `default = true`: botim
`Disable background logging` and Pepper-family `Randomize hardware ID`
(one entry covering Pepper, Pepper NL/PL/SE, Mydealz, Dealabs,
Chollometro, HotUKDeals, Preisjäger and PromoDescuentos; its in-app
toggle already defaulted on).

BeReal in-app settings now default ON: `Disable view receipts` and
`Disable typing indicator` (both patches were already default-on; the
switches inside the app defaulted off). Already-patched installs keep
their saved switch values until re-patched or toggled.

Raindrop.io: `Unlock pro` stays default-on, but its automatic network
work is split into the new opt-in patch
`Automatic link checks and Wayback copies` (`default = false`, depends
on `Unlock pro`). Without it, saved pages are not fetched for
broken-link/full-text indexing and no Wayback lookup, save or archive
redirect reaches web.archive.org. Duplicate filters, suggestions and
the weekly export still use only the Raindrop account API. A previously
built local index can still surface old broken/cache/full-text results
locally; it is not refreshed or sent anywhere.

`Spoof signature` and `Remove app protection` stay opt-in from the
first pass; patches that require them still pull them in when selected.
Counts after this pass: 823 entries, 663 on / 160 off.

## Outlook rollback to working version (2026-12-17)

Bos confirmed Outlook opened only in the early build (empty floating
pill, bundle 1.0.4 era, hx commit 6989a0ff); every later build closes
on launch on his Find X9 Pro / Android 17, including fail-open 1.0.27.
Outlook extension and shared-glass extension files are therefore
reverted byte-for-byte to 6989a0ff (upstream code + tracker patch),
dropping the empty-pill fixes, launch hardening and fail-open latch
changes. Kept, as they only deselect patches / default a switch off
and cannot crash launch: GmsCore, Hide navigation buttons and Add
custom themes default=false, Summarize AI switch default off, and
the Remove Facebook and AdMob trackers patch default on. Proton
extension and SpoofSignature fail-open changes are untouched. Do not
re-apply Outlook/shared-glass changes without a device test.

## Update to upstream v1.111.0 as BOS v1.111.1 (2026-12-25)

Tree = upstream v1.111.0 (203ab4056175) merged with the BOS delta from
v1.108.2 (merge base 512fa07a; 119 BOS files, 12 overlapping files merged).
Outlook extension, Meetup and shared-glass paths are byte-identical to
v1.108.2; upstream did not change them. Shared patches-menu upstream
changes were taken, with the BOS update-checker default kept off
(`updateCheckEnabled = false`).

MovieBox is removed entirely: `extensions/moviebox`,
`patches/.../moviebox` and `movieboxtv` (16 patches for
`com.community.oneroom` / `com.community.mbox.tv`), the
`moviebox/dashhook.dex` binary and resources, and the MOVIEBOX /
MOVIEBOX_TV compatibility entries. Historical mentions remain in
CHANGELOG/README/NOTICE and .github triage scripts only.

New default-off (opt-in) on top of all preserved BOS defaults:
Keepa `Amazon wishlist sync` and `Multiple accounts`, CleverTanken
`GmsCore support`, DataLake `Allow mock locations`, Proton VPN
`Enable guest mode`, Pepper `Mark alerts read on open` (state-changing
network action), and TradingView/AliExpress `Floating navigation bar`
(upstream flipped them on; BOS keeps floating bars opt-in).
DeepSeek `GmsCore support` stays off and account switching was already
off. TradingView `Material You colors`, `Show Ultimate badge` and the
Hide Community/Minds/watchlist patches stay on: local UI only, the
first two start only after an in-app switch. New `Disable tracking`
patches stay on. Pepper `Hide Club popups` / `Hide deal page prompts`
/ `Hide deal suggestions` and Proton VPN `Split tunneling rules` /
`Unlock split tunneling` / `Disable telemetry` are on.

Host audit: the only new http(s) hosts in upstream v1.111.0 versus BOS
v1.108.2 were inside the removed `dashhook.dex`
(tv/h5-api.aoneroom.com, moviebox01.com, ipinfo.io) and Amazon in the
Keepa wishlist-sync payload, which is now default-off. CandyCrush
native libraries were reorganised per ABI by upstream; no new hosts.
Not device-tested.

## Update to upstream v1.112.0 as BOS v1.112.1 (2026-12-26)

Tree = upstream v1.112.0 (92d614e3083b) with the BOS delta from v1.111.1
re-applied (132 BOS files; 12 overlapping files three-way merged, conflicts
resolved as upstream text plus BOS `default = false`). MovieBox stays removed
entirely: 269 upstream paths excluded, including the changed
`moviebox/dashhook.dex` binary, the new Hide home items and MovieBox TV
region patches. Outlook extension, Meetup and shared-glass paths are
unchanged from v1.111.1 (upstream did not touch them).

Upstream v1.111.0..v1.112.0 audit (37 commits, 132 files): majority MovieBox
(cut). Non-MovieBox: GmsCore MicroG version option, Proton Mail
`Choose launcher icon` (default off, local component enable/disable),
Duolingo `Linear lesson progress` (default off), Ultimate Guitar silent-audio
fix, Terabox sign-in rework. No new network hosts in added non-MovieBox lines
except documentation/download links (github.com/MorpheApp/MicroG-RE,
morphe.software/microg, opened only from the missing-MicroG notice on tap).
No new permissions, clipboard/input/location/token access or
tracker/analytics code. Gradle/Actions: version bump and changelog scripts
only; the BOS build.gradle.kts (no MovieBox API check) is kept.

BOS delta on top of upstream: the MicroG version option defaults to MicroG 8
(`app.morphe.android.gms`, the MicroG already used for YouTube/Gmail/Maps)
instead of upstream MicroG 7; MicroG 7 stays selectable in patch options.
`GmsCore support` itself stays default off everywhere, as do all other BOS
privacy defaults. New runtime code is local: missing-MicroG notice, stale
push-token prefs cleared after a MicroG reinstall, sign-in through the
selected MicroG package. Not device-tested.

## Outlook top progressive fade (BOS v1.112.2, 2026-12-26)

BOS-only extension change on top of v1.112.1, requested by the user from a
device screenshot: a thin progressive blur/fade band directly under the
Outlook header, in the iPhone/ColorOS character. Only the top edge band is
affected; the list dissolves as it scrolls under the header, with no hard
strip and no whole-screen smearing.

Implementation (`TopFadeView`, attached from `GlassBar.prepare` when the
floating navigation bar is prepared): a non-touchable overlay above the
content and below the floating capsule, offset by the status-bar inset plus
the header height, 58dp tall. On Android 12+ it draws a blurred copy of
`fragments_holder` through the existing shared `GlassBackdrop`, masked by a
vertical alpha gradient so blur and tint fade to zero at the bottom of the
band; where blur is unavailable it is a plain gradient fade in the window
background colour. Redraws only when the content is dirty or scrolled.
Setting `top_progressive_fade` in the patches menu, on by default, restart
on leave like the floating bar setting. No new permissions, hosts, trackers
or data collection; the bottom capsule and all privacy defaults are
unchanged. Not device-tested; candidate first.

## Outlook top fade gradient-only (BOS v1.112.3, 2026-12-26)

Candidate1 device verdict: the blurred copy of the list lagged
scrolling and ghosted a second image of the mail over the real one.
Blur and content copy removed entirely from TopFadeView. The band is
now a 48dp multi-stop vertical gradient in the window background
colour (alpha 238 -> 205 -> 150 -> 92 -> 44 -> 0), non-touchable,
no scroll redraws, setting top_progressive_fade unchanged and on by
default. No new permissions, hosts or trackers. Candidate only;
production stays 1.0.45 until the device verdict.

## Outlook top fade candidate5 (BOS v1.112.6, 2026-12-26)

Device/render verdict on candidate4: vertical lines visible at the
left and right edges of the blurred zone, and while scrolling the
Inbox header collapses temporarily, leaving a gap between the
shrunken header and the fade band. Fixes: the band is laid out with
a 28dp side bleed beyond both screen edges and its alpha dissolves
across the bleed, so no vertical edge line can stand at either
screen edge; the band top tracks the current header bottom every
frame (layout bounds of header-height views near the top, else the
mail list scroll offset) and glides smoothly, staying directly
under the header at rest and while scrolling, no gap. Power-curve
density upwards, readable header, no bottom seam unchanged.
Candidate only; production stays 1.0.45, not device-tested.

## Outlook top fade candidate6, no bottom line (BOS v1.112.7, 2026-12-26)

Device verdict on candidate5: a line is still visible where the
bar ends; it must dissolve into a soft blurred background with no
visible edge. Cause: nine piecewise-linear gradient stops put
slope kinks where the tint crosses visibility, the tint colour
stayed fully saturated until its alpha vanished (last visible
alpha steps against the white list), blur radius was constant
until its ghost vanished, and the 72dp band made every slope
steep. Fixes in TopFadeView only: band 72dp -> 108dp; masks
sampled at 65 stops from the smooth power curve alpha=(1-t)^2.4
(no kinks, alpha and derivative zero at the bottom edge, dither
on); tint drawn in 72 slices whose colour lerps to the exact list
background colour while alpha fades (double fade, peak 150 ->
110), so the bottom edge is background colour at zero alpha;
background-colour wash (alpha 235*(1-t)^1.6) under the blur
suppresses the sharp list where blur is strong, no ghosting;
blur strength ramps through crossfaded 20/10/3dp layers with
smootherstep windows closing before the bottom edge, so blur
converges to the sharp list instead of ending. Side bleed (no
left/right lines), collapsing-header tracking (fade tight under
the header), frame-synchronous redraw and readable header kept.
No new permissions, hosts, trackers or data collection; defaults
unchanged. Candidate only; production stays BOS 1.0.46
(hxreborn v1.112.1), not device-tested.
