# JDSG College · campus companion

An independent alternative to browsing the college website, built by a JDSG College student for the community in Bokakhat, Assam. The college’s [own website](https://jdsgcollege.edu.in/) is authoritative for notices, admissions, examination dates and academic records. This repository does not establish college endorsement.

| Component | Purpose |
| --- | --- |
| [Android app](app/) | Native Kotlin/Compose client, package `in.edu.jdsgcollege.bokakhat`. |
| [Companion service](worker/) | The v3 service for configured Android installations; isolated from the older portal. |
| [Legacy portal](backend/) | Go/Python service and web pages. Its `/api/*` routes and storage are separate from the v3 API. |
| [Release checklist](docs/RELEASE_CHECKLIST.md) | Build inputs, verification, privacy and production handoff. |
| [History](HISTORY/) | Historical specifications, not current deployment evidence. |

### Try the code

Use JDK 17, Android SDK 34 and Gradle 8.7. In `app/`, run `gradle :app:assembleDebug :app:lintDebug :app:testDebugUnitTest`. To exercise the installed UI, run `gradle :app:connectedDebugAndroidTest` on a booted emulator or device. For server tests use Node 24: run `npm test` inside `worker/`, and `node --test backend/tests/portal.test.cjs` from the repository root. No student data is required for these checks.

An installable build is not proof of a live service. Use the release checklist to verify the intended endpoint, sign-in, account deletion, source notices and exact build before distributing. Do not put personal details, sign-in tokens or keys in issues, screenshots or fixtures.
