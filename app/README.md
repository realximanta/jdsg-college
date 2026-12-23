# JDSG College Android · v3 campus companion

Independent, student-developed app for JDSG College, Bokakhat. Use [the college website](https://jdsgcollege.edu.in/) for authoritative dates, instructions and academic records. The app does not establish college affiliation.

- **Guests:** Browse public college notices, search and filter them, save notices locally, and read selected articles, scans and supported PDFs in the native reader. The campus directory includes native college information, admissions and academic-calendar readers; only the official website tile opens a browser. Cached notice-board metadata are marked when stale. Keep a personal timetable on the device; it is not the college's published routine. Notice alerts are opt-in refresh checks, not an instant push guarantee. App-owned Settings includes theme, reading comfort and motion controls; About and Privacy are native app-specific pages.
- **Accounts:** With a configured companion Worker and Google OAuth, sign in through Android Credential Manager, manage an account and optional avatar, request verification, sign out, or delete the account. Signing in with Google and selecting a role do not confer college verification. No college roster is bundled. Missing service or sign-in configuration leaves guest access available.
- **Service boundary:** The Android companion uses the separate [v3 Worker](../worker/README.md). It does not migrate or replace the old web portal.

## Build and verify

With JDK 17 and Android SDK 34, run from `app/`:

```sh
./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
./gradlew :app:connectedDebugAndroidTest   # requires a booted device or emulator
```

On Windows use `gradlew.bat`. The Android UI workflow runs on the pull request's code: it uploads the debug APK and runs mandatory API 34 x86_64 instrumentation, using KVM if available or software emulation otherwise. The device job must pass and capture the expected fresh PNGs. Check the candidate commit's workflow and device artifacts rather than relying on an older result. The debug job does not validate a configured Google sign-in, production bindings, or release signing.

## Sign-in and signed builds

The package ID is `in.edu.jdsgcollege.bokakhat`. Follow [Account setup](ACCOUNT_SETUP.md) for the package/SHA-1 Google registration, separate Web client ID, and HTTPS service origin. Verify live sign-in only with a consenting test account on a Play Services device running an APK signed with the registered test certificate; CI debug certificates need not match.

Before any distribution, follow the [signing guide](../docs/ANDROID_SIGNING.md) and [release checklist](../docs/RELEASE_CHECKLIST.md). The tagged APK workflow validates the tag and version, requires the signing and production config inputs, verifies the built APK signature, and checks its checksum before uploading to an existing authorized release. Pull-request builds do not deploy or publish a release. Test in-place upgrade and signer continuity separately.

### Native reader verification

The reader requests public content only on selection, directly from the authoritative college website. It handles safe text and supported same-origin PDFs/images without a WebView or sign-in. Test a real image-only notice and the official calendar PDF on a physical device; mocked content tests verify rendering and errors, not live availability. An unreachable or unsupported source must be labeled honestly, without fabricating content or silently redirecting.
