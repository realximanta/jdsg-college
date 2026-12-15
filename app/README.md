# JDSG College Android — v3 frontend

Independent student-developed campus companion. The college website is https://jdsgcollege.edu.in/.

## Two milestones

1. Android UI: native Compose navigation, emblem, guest home, notices, campus, account, profile preview, theme settings, accessibility and verification.
2. Backend: Google OAuth, Cloudflare Workers/D1/KV/R2, real notice ingestion, profile verification/storage and alerts. Review the web portal and legacy services separately.

This PR deliberately makes no API calls. Sample notices are opt-in and explicitly labeled. The live notice feed is empty until integration; website links open in the device browser. Profile forms and local image selection are previews, not account creation. The selected image is never uploaded. No credentials, actual profile data, or teacher privileges are stored. Only the appearance preference is persisted; example bookmarks and filters are retained in UI state across tab navigation.

## Build

JDK 17, Android SDK 34, Gradle 8.7 (the existing repository has no wrapper). From app/ run:
- gradle :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
- gradle :app:connectedDebugAndroidTest (requires emulator or device)

The new PR workflow runs compilation, lint, JVM tests and test-APK compilation; it uploads a debug APK. Device instrumentation must still be run. No signing secrets or backend configuration are needed for the UI preview.

Package ID remains in.edu.jdsgcollege.bokakhat. Release signing remains optional via KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD. No release or production deployment is part of this milestone.

Branding: owner-supplied college emblem, cropped/resized to 144px for this preview; original artwork should be replaced with a higher-resolution institutional source before distribution if available. Existing college building photo is reused. No claim of institutional authorization is made.

## Verification status

Source prepared for CI; no local Android SDK or Gradle available in the authoring environment. Do not treat the milestone as tested until checks and on-device UI verification complete.
