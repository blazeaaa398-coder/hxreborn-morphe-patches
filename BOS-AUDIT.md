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
