# Handoff: build, verify, then decide whether to release

The Android app, its v3 service and the legacy web portal are separate deliverables. An Android build or green test run does not provision Cloudflare, configure Google Cloud, verify a student’s college role, or publish a release. Never repoint the existing web portal, migrate its users or change DNS as a side effect of testing Android.

## 1. Stage with no college records

- Use an isolated Worker deployment and separate D1, KV and private R2 resources. Follow the [Worker provisioning guide](../worker/README.md) and its [config template](../worker/wrangler.example.jsonc). Bind only the resources named there and apply its migrations to the matching **staging** D1 database. Never reuse a production database, avatar bucket or privileged verification credential for local tests.
- Keep the Worker’s server-only credentials in the platform’s secret store. Keep profiles and pictures out of public buckets, static hosting and diagnostic logs. The notice feed is public; account profiles, avatars and any verification requests are not.
- Configure Google OAuth in the appropriate project. The **Android client** uses application ID `in.edu.jdsgcollege.bokakhat` plus the SHA-1 of the certificate signing that installation. Debug, direct release and Play App Signing certificates may differ. The **Web/server client ID** is the expected ID-token audience: supply that same public ID as the Android build’s `WEB_CLIENT_ID` and the Worker’s `GOOGLE_CLIENT_ID`. The Android client ID, a client secret and a signing key are **not substitutes** for the Web client ID. Never commit or put a secret in the APK.
- Android reads `JDSG_API_BASE_URL` (the stage’s **HTTPS origin**, no path, query or fragment) and `WEB_CLIENT_ID` as build inputs; see `app/app/build.gradle.kts`. Build after changing either. If credentials or service are absent, show an honest unavailable state. Do not substitute test accounts, example notices or a made-up endpoint.

## 2. Record evidence at one commit

| Check | Passing evidence |
| --- | --- |
| Local build | Debug assembly, lint, JVM tests, Worker tests and portal tests all pass on the candidate SHA. |
| Android UI | Mandatory instrumentation and screenshot checks on an emulator. Test keyboard/TalkBack labels, 200% text, small screen and dark mode; report untested combinations separately. |
| Public notices | Compare a displayed entry and its link with the college’s public noticeboard. Confirm true empty, network failure, stale data and reconnect have distinguishable states. A fetched notice is not a notification delivery receipt. |
| Accounts | With a consenting test account, verify successful Google sign-in, cancel, sign-out, expiry, an optional profile edit, and deletion across sign-in/relaunch. Verify that an unavailable backend does not appear to save an account. |
| Separation | Use two disposable test accounts to establish that profile and media access is account-scoped. Never use real student records, request a student roster, or attach identity documents as test fixtures. |
| Verification & alerts | Unverified and pending are not verified; self-selecting a role never grants privileges. Test the operator decision with synthetic data under appropriate authorization. Test Android notification permission denied/granted and duplicate suppression on a device. |
| Legacy web | In the legacy Go service, sign in with a controlled account, reload, follow an official source link, sign out, then confirm Back does not restore that session. Retest the old published routes before a separate portal rollout. |

Record the exact SHA, CI link, build artifact/checksum, devices and backend origin used. Keep failures and inaccessible services explicit: a mocked integration or static check is not a live identity-provider/device/deployment test.

## 3. Public release is a separate decision

1. Obtain an authorized operator and contact channel for assistance, private account/verification handling, deletion and incident response. Obtain permission for use of insignia/photography and any institutional verification process. Do not imply that this repository speaks for JDSG College.
2. Confirm minimal data collection, retention, deletion from all account stores, backup access/retention and treatment of student information with the operator. Never use a public GitHub issue for account IDs, roll numbers, photos, phone numbers, keys or tokens.
3. Select the production HTTPS origin and audience independently of staging. Check storage isolation, rate controls, recovery procedures and monitoring without identifying students. Perform an end-to-end smoke test with consenting, purpose-created accounts.
4. Confirm the Android upgrade path using the actual deployed package name, monotonically increasing version code and matching signing identity. Use the existing release signing process **only after approval**; test install/update on a non-production device. Never pass private keys in chat or commit keystores.
5. Keep the previous verified build, service version and backups. On a failed rollout, stop further distribution, route back to the compatible service and investigate before releasing again. Android normally cannot downgrade in place; do not ask users to uninstall and lose local data as a routine rollback.

The v2 web portal remains under `backend/` and serves its own same-origin `/api/` routes. Its operational and privacy model is different from the v3 Android service; old account roles and sessions are not evidence of v3 verification. Do not run release, keystore, merge or deployment workflows merely to validate this checklist.
