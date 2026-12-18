# Maintainer: signing an Android release

A CI verification run never publishes a release or needs a signing key. The debug APK is for testing; do not install it over a real installation expecting a data-preserving update. The release workflow runs only after the maintainer publishes a versioned GitHub Release.

Use the **existing app signing key** for updates. Do not generate a replacement, upload a keystore artifact, or commit your keystore, encoded key, passwords, OAuth tokens, or private signing files. Keep a protected offline backup of the key and recovery information. For a new app identity only, Android Studio's Generate Signed Bundle / APK dialog can create a key on the maintainer's private computer.

Configure GitHub Actions secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` from the existing keystore and keep them out of PR workflows. Configure `WEB_CLIENT_ID` (secret or Actions variable) and the `JDSG_API_BASE_URL` Actions variable for the deployed v3 service. Register the package name and release certificate with Google. The client ID is public; never embed an OAuth client secret.

The maintainer must increment Android versionCode, set versionName to match the intended tag (e.g. 3.0.0 for v3.0.0), merge the verified change, and confirm the expected commit before creating a release. The workflow builds the tag, not the tip of main, checks the prior versionCode when a previous version tag exists, runs lint/unit tests, verifies the APK signature, and uploads only the APK and its SHA-256 checksum. It fails rather than overwriting an existing release asset.

Older versions of this repository contained a manual key-generation workflow that uploaded credentials in an artifact. This was an unsafe design, not evidence that any key was generated or accessed. If a maintainer actually ran it, review their own artifact/access history privately, consult the Android app signing recovery process if necessary, and do not rotate an established signing identity blindly.
