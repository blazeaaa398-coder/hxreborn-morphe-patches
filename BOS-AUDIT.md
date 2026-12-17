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
