# JDSG College Android — v3 frontend

Independent student-developed campus companion. The college website is https://jdsgcollege.edu.in/.

## Two milestones

1. Android UI: native Compose navigation, emblem, guest home, notices, campus, account, profile preview, theme settings, accessibility and verification.
2. Backend: Google OAuth, Cloudflare Workers/D1/KV/R2, real notice ingestion, profile verification/storage and alerts. Review the web portal and legacy services separately.

This PR deliberately makes no API calls. Sample notices are opt-in and explicitly labeled. The live notice feed is empty until integration; website links open in the device browser. Profile forms and local image selection are previews, not account creation. The selected image is never uploaded. No credentials, actual profile data, or teacher privileges are stored. Only the appearance preference is persisted; example bookmarks and filters are retained in a ViewModel across tab navigation and activity recreation. No network services are active.

## Build

JDK 17, Android SDK 34, Gradle 8.7 (the existing repository has no wrapper). From app/ run:
- gradle :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
- gradle :app:connectedDebugAndroidTest (requires emulator or device)

The PR workflow builds the debug APK, runs lint and JVM tests, and then runs instrumentation on an API 34 x86_64 emulator using KVM when usable, with mandatory software-emulation fallback otherwise. It uploads the APK and separate device verification artifacts (raw instrumentation results, logcat, 12 real screenshots). The device gate fails if instrumentation fails or any expected screenshot is missing. No signing secrets or backend configuration are needed for the UI preview.

Package ID remains in.edu.jdsgcollege.bokakhat. Release signing remains optional via KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD. No release or production deployment is part of this milestone.

Branding: owner-supplied college emblem, cropped from the owner-supplied 1024×768 image, resized to 256×241 without redrawing the crest. The original still contains compression blur; use a higher-resolution institutional source before distribution if available. Existing college building photo is reused. No claim of institutional authorization is made.

## Architecture

`core/design` owns the palette, typography and shared components; `core/navigation` owns destination definitions. `feature/` contains independent screen files for home, notices, campus, account, profile and settings. The notices repository exposes demo-only data and its ViewModel owns search/filter/bookmark state. `data/local/AppearanceRepository` persists only the selected theme. `ui/CampusApp` assembles navigation and screen hosts. These are source-level packages, not separate Gradle modules. No backend integration is included.

## Verification status

Source prepared for CI; no local Android SDK or Gradle available in the authoring environment. Do not treat the milestone as tested until checks and on-device UI verification complete.

### Emulator acceleration and verification

CI probes the KVM API and attempts to create a VM after fixing runner device permissions. If hardware acceleration cannot be used, it boots the same API 34 x86_64 emulator with software acceleration disabled (software CPU emulation), allowing a longer boot timeout. Tests are not skipped on either path. Device artifacts include acceleration diagnostics, instrumentation output and twelve fresh, validated PNG screenshots. The gate requires at least three passing instrumentation tests and all twelve screenshots. A boot failure, test failure, or missing/invalid capture still fails CI.
